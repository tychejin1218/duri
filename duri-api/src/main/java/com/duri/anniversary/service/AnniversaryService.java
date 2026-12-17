package com.duri.anniversary.service;

import com.duri.anniversary.dto.AnniversaryDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.common.util.LunarCalendars;
import com.duri.domain.entity.Anniversary;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.User;
import com.duri.domain.repository.AnniversaryRepository;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.UserRepository;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 기념일 서비스
 *
 * <p>직접 추가한 기념일은 커플 두 사람 모두 고칠 수 있다. 다른 커플의 기념일은 404 로 숨긴다.
 */
@Service
@RequiredArgsConstructor
public class AnniversaryService {

  /** 기간 조회 최대 길이 (1년 + 여유) */
  static final long MAX_RANGE_DAYS = 400;

  private final AnniversaryRepository anniversaryRepository;
  private final CoupleRepository coupleRepository;
  private final UserRepository userRepository;
  private final Clock clock;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 기간 안의 기념일 회차 (자동 + 생일 + 직접 추가)
   *
   * @param userId 사용자 번호
   * @param from   기간 시작 (포함)
   * @param to     기간 끝 (포함)
   * @return 날짜순 회차
   */
  @Transactional(readOnly = true)
  public List<AnniversaryDto.OccurrenceResponse> getAnniversaryList(Long userId, LocalDate from,
      LocalDate to) {
    if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
      throw new ApiException(ApiStatus.ANNIVERSARY_RANGE_INVALID);
    }
    Couple couple = findActiveCouple(userId);
    User me = findUser(userId);
    User partner = findUser(couple.partnerIdOf(userId));
    List<AnniversaryCalculator.Person> people = List.of(
        new AnniversaryCalculator.Person(me.getId(), me.getNickname(), me.getBirthday(),
            me.isBirthdayLunar()),
        new AnniversaryCalculator.Person(partner.getId(), partner.getNickname(),
            partner.getBirthday(), partner.isBirthdayLunar()));
    LocalDate today = LocalDate.now(clock.withZone(ZoneId.of(me.getTimezone())));
    return AnniversaryCalculator.occurrences(couple.getStartedOn(), people,
            anniversaryRepository.findAllByCoupleId(couple.getId()), from, to).stream()
        .map(occurrence -> AnniversaryDto.OccurrenceResponse.of(occurrence, today))
        .toList();
  }

  /**
   * 직접 추가한 기념일 조회
   *
   * @param userId        사용자 번호
   * @param anniversaryId 기념일 번호
   * @return 기념일
   */
  @Transactional(readOnly = true)
  public AnniversaryDto.AnniversaryResponse getAnniversary(Long userId, Long anniversaryId) {
    return AnniversaryDto.AnniversaryResponse.from(
        findCoupleAnniversary(findActiveCouple(userId), anniversaryId));
  }

  /**
   * 기념일 추가
   *
   * @param userId  사용자 번호
   * @param request 제목·날짜·음력 여부·반복
   * @return 추가한 기념일
   */
  @Transactional
  public AnniversaryDto.AnniversaryResponse insertAnniversary(Long userId,
      AnniversaryDto.UpsertRequest request) {
    checkLunarDate(request);
    Couple couple = findActiveCouple(userId);
    Anniversary anniversary = anniversaryRepository.save(Anniversary.create(couple.getId(), userId,
        request.title().strip(), request.date(), request.lunar(), request.repeatYearly()));
    notifyChanged(couple, userId);
    return AnniversaryDto.AnniversaryResponse.from(anniversary);
  }

  /**
   * 기념일 수정
   *
   * @param userId        사용자 번호
   * @param anniversaryId 기념일 번호
   * @param request       제목·날짜·음력 여부·반복
   * @return 수정한 기념일
   */
  @Transactional
  public AnniversaryDto.AnniversaryResponse updateAnniversary(Long userId, Long anniversaryId,
      AnniversaryDto.UpsertRequest request) {
    checkLunarDate(request);
    Couple couple = findActiveCouple(userId);
    Anniversary anniversary = findCoupleAnniversary(couple, anniversaryId);
    anniversary.update(request.title().strip(), request.date(), request.lunar(),
        request.repeatYearly());
    notifyChanged(couple, userId);
    return AnniversaryDto.AnniversaryResponse.from(anniversary);
  }

  /**
   * 기념일 삭제 (논리 삭제)
   *
   * @param userId        사용자 번호
   * @param anniversaryId 기념일 번호
   */
  @Transactional
  public void deleteAnniversary(Long userId, Long anniversaryId) {
    Couple couple = findActiveCouple(userId);
    findCoupleAnniversary(couple, anniversaryId).softDelete();
    notifyChanged(couple, userId);
  }

  private static void checkLunarDate(AnniversaryDto.UpsertRequest request) {
    if (request.lunar() && !LunarCalendars.isSupported(request.date())) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST,
          "음력은 1900년부터 2100년까지 지원합니다.");
    }
  }

  private void notifyChanged(Couple couple, Long actorId) {
    realtimeNotifier.notify(RealtimeMessage.of(RealtimeType.ANNIVERSARY_CHANGED, actorId),
        couple.getFirstUserId(), couple.getSecondUserId());
  }

  private Anniversary findCoupleAnniversary(Couple couple, Long anniversaryId) {
    return anniversaryRepository.findById(anniversaryId)
        .filter(anniversary -> anniversary.getCoupleId().equals(couple.getId()))
        .orElseThrow(() -> new ApiException(ApiStatus.ANNIVERSARY_NOT_FOUND));
  }

  private Couple findActiveCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }

  private User findUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }
}
