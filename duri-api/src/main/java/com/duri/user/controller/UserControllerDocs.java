package com.duri.user.controller;

import com.duri.common.response.BaseResponse;
import com.duri.user.dto.UserDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 사용자 API 문서
 */
@Tag(name = "사용자", description = "내 정보")
public interface UserControllerDocs {

  /**
   * 내 정보 조회
   *
   * @param userId 로그인 사용자 번호
   * @return 사용자 응답
   */
  @Operation(summary = "내 정보 조회")
  BaseResponse<UserDto.UserResponse> getMe(@Parameter(hidden = true) Long userId);
}
