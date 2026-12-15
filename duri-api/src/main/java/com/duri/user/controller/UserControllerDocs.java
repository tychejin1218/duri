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

  /**
   * 내 정보 부분 수정
   *
   * @param userId  로그인 사용자 번호
   * @param request 수정할 값 (보낸 값만 바뀐다)
   * @return 수정된 사용자
   */
  @Operation(summary = "내 정보 수정", description = "닉네임, 생일, 색, 타임존 중 보낸 값만 바꾼다. "
      + "색은 팔레트 6색만(아니면 400 USER_COLOR_INVALID), 상대가 쓰는 색은 409 USER_COLOR_TAKEN.")
  BaseResponse<UserDto.UserResponse> updateMe(
      @Parameter(hidden = true) Long userId, UserDto.UpdateRequest request);
}
