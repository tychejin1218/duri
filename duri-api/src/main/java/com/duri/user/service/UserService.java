package com.duri.user.service;

import com.duri.common.constants.ColorPalette;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.common.util.LunarCalendars;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.User;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.UserRepository;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import com.duri.user.dto.UserDto;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사용자 서비스
 */
@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;
  private final CoupleRepository coupleRepository;
  private final Clock clock;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 내 정보 조회
   *
   * @param userId 로그인 사용자 번호
   * @return 사용자 응답
   * @throws ApiException {@link ApiStatus#USER_NOT_FOUND}
   */
  @Transactional(readOnly = true)
  public UserDto.UserResponse getMe(Long userId) {
    return UserDto.UserResponse.from(findUser(userId));
  }

  /**
   * 내 정보 부분 수정
   *
   * @param userId  로그인 사용자 번호
   * @param request 수정 요청 (null 인 값은 그대로)
   * @return 수정된 사용자 응답
   * @throws ApiException 타임존이 잘못됐거나 생일이 오늘 이후, 색이 팔레트 밖이거나
   *                      {@link ApiStatus#USER_COLOR_TAKEN 상대가 쓰는 색}
   */
  @Transactional
  public UserDto.UserResponse updateMe(Long userId, UserDto.UpdateRequest request) {
    User user = findUser(userId);
    String timezone = request.timezone() == null ? user.getTimezone() : validZone(request.timezone());
    if (request.birthday() != null
        && !request.birthday().isBefore(LocalDate.now(clock.withZone(ZoneId.of(timezone))))) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST, "생일은 오늘 이전이어야 합니다.");
    }
    checkLunarBirthday(user, request);
    Optional<Couple> couple = coupleRepository.findActiveByUserId(userId);
    if (request.color() != null) {
      checkColor(request.color(), couple.map(c -> c.partnerIdOf(userId)).orElse(null));
    }
    user.updateProfile(request.nickname(), request.birthday(), request.birthdayLunar(),
        request.color(), request.timezone());
    couple.ifPresent(c -> realtimeNotifier.notify(
        RealtimeMessage.of(RealtimeType.PARTNER_UPDATED, userId), c.partnerIdOf(userId)));
    return UserDto.UserResponse.from(user);
  }

  private User findUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }

  /**
   * 음력 생일이면 음력으로 바꿀 수 있는 날짜인지 확인한다
   */
  private static void checkLunarBirthday(User user, UserDto.UpdateRequest request) {
    boolean lunar = request.birthdayLunar() == null
        ? user.isBirthdayLunar() : request.birthdayLunar();
    LocalDate birthday = request.birthday() == null ? user.getBirthday() : request.birthday();
    if (lunar && birthday != null && !LunarCalendars.isSupported(birthday)) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST,
          "음력은 1900년부터 2100년까지 지원합니다.");
    }
  }

  /**
   * 팔레트 안의 색인지, 상대가 이미 쓰는 색이 아닌지 확인한다
   */
  private void checkColor(String color, Long partnerId) {
    if (!ColorPalette.contains(color)) {
      throw new ApiException(ApiStatus.USER_COLOR_INVALID);
    }
    if (partnerId == null) {
      return;
    }
    String partnerColor = findUser(partnerId).getColor();
    if (color.toUpperCase(Locale.ROOT).equals(partnerColor)) {
      throw new ApiException(ApiStatus.USER_COLOR_TAKEN);
    }
  }

  private static String validZone(String timezone) {
    try {
      return ZoneId.of(timezone).getId();
    } catch (DateTimeException e) {
      throw new ApiException(ApiStatus.VALIDATION_TIMEZONE_INVALID, e);
    }
  }
}
