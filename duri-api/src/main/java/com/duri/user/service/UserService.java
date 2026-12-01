package com.duri.user.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.repository.UserRepository;
import com.duri.user.dto.UserDto;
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

  /**
   * 내 정보 조회
   *
   * @param userId 로그인 사용자 번호
   * @return 사용자 응답
   * @throws ApiException {@link ApiStatus#USER_NOT_FOUND}
   */
  @Transactional(readOnly = true)
  public UserDto.UserResponse getMe(Long userId) {
    return userRepository.findById(userId)
        .map(UserDto.UserResponse::from)
        .orElseThrow(() -> new ApiException(ApiStatus.USER_NOT_FOUND));
  }
}
