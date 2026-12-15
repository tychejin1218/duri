package com.duri.couple.service;

import com.duri.common.component.RedisComponent;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.common.type.RedisKeys;
import com.duri.couple.dto.CoupleDto;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.CoupleInvite;
import com.duri.domain.entity.CoupleStatus;
import com.duri.domain.entity.User;
import com.duri.domain.repository.CoupleInviteRepository;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.UserRepository;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 커플 서비스 (초대 코드, 연결, 사귄 날, 연결 해제)
 *
 * <p>규칙은 docs/spec.md "커플 연결". 한 사람은 ACTIVE 커플 1개만 가진다. 연결할 때 두 사용자 행을 번호 순서로
 * 잠근 뒤 확인하고, DB 의 생성 컬럼 유니크 키가 한 번 더 막는다.
 */
@Service
@RequiredArgsConstructor
public class CoupleService {

  /** 초대 코드 입력 실패 허용 횟수 (1시간) */
  static final int MAX_INVITE_FAILURES = 10;

  private static final int MAX_CODE_ATTEMPTS = 5;

  private final CoupleRepository coupleRepository;
  private final CoupleInviteRepository coupleInviteRepository;
  private final UserRepository userRepository;
  private final InviteCodeGenerator inviteCodeGenerator;
  private final RedisComponent redisComponent;
  private final Clock clock;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 초대 코드 발급. 아직 유효한 내 코드가 있으면 그 코드를 준다
   *
   * @param userId 사용자 번호
   * @return 초대 코드
   * @throws ApiException {@link ApiStatus#COUPLE_ALREADY_CONNECTED}
   */
  @Transactional
  public CoupleDto.InviteResponse issueInvite(Long userId) {
    if (coupleRepository.findActiveByUserId(userId).isPresent()) {
      throw new ApiException(ApiStatus.COUPLE_ALREADY_CONNECTED);
    }
    Instant now = clock.instant();
    CoupleInvite invite = coupleInviteRepository
        .findByInviterIdAndUsedAtIsNullOrderByIdDesc(userId).stream()
        .filter(candidate -> candidate.isUsable(now))
        .findFirst()
        .orElseGet(() -> coupleInviteRepository.save(
            CoupleInvite.issue(userId, newUniqueCode(), now)));
    return CoupleDto.InviteResponse.from(invite);
  }

  /**
   * 초대 수락 — 두 사람을 커플로 연결
   *
   * <p>같은 두 사람이 해제 후 30일 안에 다시 연결하면 이전 커플을 되살린다 (사귄 날 등 복구).
   *
   * @param userId 수락하는 사용자 번호
   * @param code   초대 코드 (대소문자 무관)
   * @return 연결된 커플
   * @throws ApiException 시도 초과, 없는 코드, 만료·사용됨, 내 코드, 이미 연결됨
   */
  @Transactional
  public CoupleDto.CoupleResponse acceptInvite(Long userId, String code) {
    Instant now = clock.instant();
    CoupleInvite invite = findUsableInvite(userId, code, now);
    lockAndCheckNotConnected(invite.getInviterId(), userId);

    closeOpenInvites(invite.getInviterId(), now);
    closeOpenInvites(userId, now);
    redisComponent.deleteKey(RedisKeys.COUPLE_INVITE_FAIL.key(userId));
    Couple couple = reconnectOrCreate(invite.getInviterId(), userId, now);
    notifyCouple(RealtimeType.COUPLE_CONNECTED, couple, userId);
    return toResponse(couple, userId);
  }

  /**
   * 내 커플 조회
   *
   * @param userId 사용자 번호
   * @return 커플, 연결된 커플이 없으면 null
   */
  @Transactional(readOnly = true)
  public CoupleDto.CoupleResponse getMyCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .map(couple -> toResponse(couple, userId))
        .orElse(null);
  }

  /**
   * 사귄 날 수정
   *
   * @param userId    사용자 번호
   * @param startedOn 사귄 날 (요청자 타임존의 오늘보다 뒤면 안 된다)
   * @return 커플
   * @throws ApiException {@link ApiStatus#COUPLE_NOT_FOUND}, {@link ApiStatus#VALIDATION_INVALID_REQUEST}
   */
  @Transactional
  public CoupleDto.CoupleResponse updateStartedOn(Long userId, LocalDate startedOn) {
    if (startedOn.isAfter(todayOf(findUser(userId)))) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST, "사귄 날은 오늘 이후로 정할 수 없습니다.");
    }
    Couple couple = findActiveCouple(userId);
    couple.changeStartedOn(startedOn);
    notifyCouple(RealtimeType.COUPLE_UPDATED, couple, userId);
    return toResponse(couple, userId);
  }

  /**
   * 연결 해제. 30일 안에 같은 상대와 다시 연결하면 복구된다
   *
   * @param userId 사용자 번호
   * @throws ApiException {@link ApiStatus#COUPLE_NOT_FOUND}
   */
  @Transactional
  public void disconnect(Long userId) {
    Couple couple = findActiveCouple(userId);
    couple.disconnect(clock.instant());
    notifyCouple(RealtimeType.COUPLE_DISCONNECTED, couple, userId);
  }

  private void notifyCouple(RealtimeType type, Couple couple, Long actorId) {
    realtimeNotifier.notify(RealtimeMessage.of(type, actorId),
        couple.getFirstUserId(), couple.getSecondUserId());
  }

  /**
   * D-day 계산. 사귄 날이 1일이다
   *
   * @param startedOn 사귄 날 (없으면 null)
   * @param today     오늘
   * @return D-day, 사귄 날이 없으면 null
   */
  static Integer ddayOf(LocalDate startedOn, LocalDate today) {
    if (startedOn == null) {
      return null;
    }
    return Math.toIntExact(ChronoUnit.DAYS.between(startedOn, today) + 1);
  }

  /**
   * 입력한 코드의 초대를 찾고 쓸 수 있는지 확인한다. 없는 코드·만료·사용됨은 실패 횟수에 넣는다
   */
  private CoupleInvite findUsableInvite(Long userId, String code, Instant now) {
    String failKey = RedisKeys.COUPLE_INVITE_FAIL.key(userId);
    if (isAttemptLimitExceeded(failKey)) {
      throw new ApiException(ApiStatus.COUPLE_INVITE_ATTEMPT_LIMIT_EXCEEDED);
    }
    CoupleInvite invite = coupleInviteRepository.findByCode(normalizeCode(code))
        .orElseThrow(() -> failAttempt(failKey, ApiStatus.COUPLE_INVITE_NOT_FOUND));
    if (invite.getInviterId().equals(userId)) {
      throw new ApiException(ApiStatus.COUPLE_INVITE_SELF);
    }
    if (!invite.isUsable(now)) {
      throw failAttempt(failKey, ApiStatus.COUPLE_INVITE_EXPIRED);
    }
    return invite;
  }

  /**
   * 두 사용자 행을 번호 순서로 잠가 같은 사람에 대한 동시 연결을 줄 세운 뒤, 둘 다 연결된 커플이 없는지 확인한다
   */
  private void lockAndCheckNotConnected(Long inviterId, Long userId) {
    List<User> users = userRepository.findAllByIdInOrderByIdAsc(List.of(inviterId, userId));
    if (users.size() != 2) {
      throw new ApiException(ApiStatus.USER_NOT_FOUND);
    }
    if (coupleRepository.findActiveByUserId(userId).isPresent()
        || coupleRepository.findActiveByUserId(inviterId).isPresent()) {
      throw new ApiException(ApiStatus.COUPLE_ALREADY_CONNECTED);
    }
  }

  private Couple reconnectOrCreate(Long userId1, Long userId2, Instant now) {
    Couple candidate = Couple.connect(userId1, userId2, now);
    return coupleRepository
        .findFirstByFirstUserIdAndSecondUserIdAndStatusOrderByDisconnectedAtDesc(
            candidate.getFirstUserId(), candidate.getSecondUserId(), CoupleStatus.DISCONNECTED)
        .filter(previous -> previous.isReconnectable(now))
        .map(previous -> {
          previous.reconnect();
          return coupleRepository.saveAndFlush(previous);
        })
        .orElseGet(() -> coupleRepository.saveAndFlush(candidate));
  }

  private void closeOpenInvites(Long userId, Instant now) {
    coupleInviteRepository.findByInviterIdAndUsedAtIsNullOrderByIdDesc(userId)
        .forEach(invite -> invite.use(now));
  }

  private CoupleDto.CoupleResponse toResponse(Couple couple, Long userId) {
    User me = findUser(userId);
    User partner = findUser(couple.partnerIdOf(userId));
    return CoupleDto.CoupleResponse.of(couple, partner, ddayOf(couple.getStartedOn(), todayOf(me)));
  }

  private Couple findActiveCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }

  private User findUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }

  private LocalDate todayOf(User user) {
    return LocalDate.now(clock.withZone(ZoneId.of(user.getTimezone())));
  }

  private String newUniqueCode() {
    for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
      String code = inviteCodeGenerator.generate();
      if (!coupleInviteRepository.existsByCode(code)) {
        return code;
      }
    }
    throw new ApiException(ApiStatus.SYSTEM_INTERNAL_ERROR);
  }

  private boolean isAttemptLimitExceeded(String failKey) {
    String failures = redisComponent.getStringValue(failKey);
    return failures != null && Integer.parseInt(failures) >= MAX_INVITE_FAILURES;
  }

  private ApiException failAttempt(String failKey, ApiStatus apiStatus) {
    redisComponent.increment(failKey, RedisKeys.COUPLE_INVITE_FAIL.getTtl(), TimeUnit.SECONDS);
    return new ApiException(apiStatus);
  }

  private static String normalizeCode(String code) {
    return code == null ? "" : code.strip().toUpperCase(Locale.ROOT);
  }
}
