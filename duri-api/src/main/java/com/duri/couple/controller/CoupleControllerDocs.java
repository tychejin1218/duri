package com.duri.couple.controller;

import com.duri.common.response.BaseResponse;
import com.duri.couple.dto.CoupleDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 커플 API 문서
 */
@Tag(name = "커플", description = "초대 코드, 연결, 사귄 날, 연결 해제")
public interface CoupleControllerDocs {

  /**
   * 초대 코드 발급
   *
   * @param userId 로그인 사용자 번호
   * @return 초대 코드
   */
  @Operation(summary = "초대 코드 발급", description = "유효한 내 코드가 있으면 그 코드를 준다. 24시간 만료.")
  BaseResponse<CoupleDto.InviteResponse> issueInvite(@Parameter(hidden = true) Long userId);

  /**
   * 초대 수락
   *
   * @param userId 로그인 사용자 번호
   * @param code   초대 코드
   * @return 연결된 커플
   */
  @Operation(summary = "초대 수락", description = "코드를 입력해 커플로 연결한다. 실패는 1시간 10회까지.")
  BaseResponse<CoupleDto.CoupleResponse> acceptInvite(
      @Parameter(hidden = true) Long userId, @Parameter(description = "초대 코드") String code);

  /**
   * 내 커플 조회
   *
   * @param userId 로그인 사용자 번호
   * @return 커플 (없으면 data null)
   */
  @Operation(summary = "내 커플 조회", description = "연결된 커플이 없으면 data 가 null 이다.")
  BaseResponse<CoupleDto.CoupleResponse> getMyCouple(@Parameter(hidden = true) Long userId);

  /**
   * 사귄 날 수정
   *
   * @param userId  로그인 사용자 번호
   * @param request 사귄 날
   * @return 커플
   */
  @Operation(summary = "사귄 날 수정")
  BaseResponse<CoupleDto.CoupleResponse> updateMyCouple(
      @Parameter(hidden = true) Long userId, CoupleDto.UpdateRequest request);

  /**
   * 연결 해제
   *
   * @param userId 로그인 사용자 번호
   * @return 성공
   */
  @Operation(summary = "연결 해제", description = "30일 안에 같은 상대와 다시 연결하면 복구된다.")
  BaseResponse<Void> disconnect(@Parameter(hidden = true) Long userId);
}
