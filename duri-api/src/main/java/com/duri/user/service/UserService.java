package com.duri.user.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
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
   * @throws ApiException 타임존이 잘못됐거나 생일이 오늘 이후
   */
  @Transactional
  public UserDto.UserResponse updateMe(Long userId, UserDto.UpdateRequest request) {
    User user = findUser(userId);
    String timezone = request.timezone() == null ? user.getTimezone() : validZone(request.timezone());
    if (request.birthday() != null
        && !request.birthday().isBefore(LocalDate.now(clock.withZone(ZoneId.of(timezone))))) {
      throw new ApiException(ApiStatus.VALIDATION_INVALID_REQUEST, "생일은 오늘 이전이어야 합니다.");
    }
    user.updateProfile(request.nickname(), request.birthday(), request.color(), request.timezone());
    coupleRepository.findActiveByUserId(userId).ifPresent(couple -> realtimeNotifier.notify(
        RealtimeMessage.of(RealtimeType.PARTNER_UPDATED, userId), couple.partnerIdOf(userId)));
    return UserDto.UserResponse.from(user);
  }

  private User findUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }

  private static String validZone(String timezone) {
    try {
      return ZoneId.of(timezone).getId();
    } catch (DateTimeException e) {
      throw new ApiException(ApiStatus.VALIDATION_TIMEZONE_INVALID, e);
    }
  }
}
