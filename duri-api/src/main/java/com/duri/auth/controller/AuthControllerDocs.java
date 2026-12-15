package com.duri.auth.controller;

import com.duri.auth.dto.AuthDto;
import com.duri.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 인증 API 문서
 */
@Tag(name = "인증", description = "토큰 갱신, 로그아웃, 로그인된 기기. 소셜 로그인 시작은 GET /oauth2/authorization/{kakao|google}")
public interface AuthControllerDocs {

  /**
   * 토큰 갱신
   *
   * @param refreshToken 리프레시 토큰 쿠키
   * @param response     HTTP 응답 (새 쿠키)
   * @return 액세스 토큰
   */
  @Operation(summary = "토큰 갱신",
      description = "httpOnly 쿠키의 리프레시 토큰으로 새 액세스 토큰을 받는다. 리프레시 토큰도 새로 바뀐다.")
  BaseResponse<AuthDto.AccessTokenResponse> refresh(
      @Parameter(hidden = true) String refreshToken, HttpServletResponse response);

  /**
   * 로그아웃
   *
   * @param refreshToken  리프레시 토큰 쿠키
   * @param authorization Authorization 헤더
   * @param response      HTTP 응답 (쿠키 삭제)
   * @return 성공 응답
   */
  @Operation(summary = "로그아웃", description = "이 기기 세션만 끝내고 쿠키를 지운다. 다른 기기는 그대로다. 항상 성공한다.")
  BaseResponse<Void> logout(
      @Parameter(hidden = true) String refreshToken,
      @Parameter(hidden = true) String authorization,
      HttpServletResponse response);

  /**
   * 로그인된 기기 목록
   *
   * @param userId    로그인 사용자 번호
   * @param sessionId 이 기기의 세션 번호
   * @return 세션 목록
   */
  @Operation(summary = "로그인된 기기 목록", description = "이 기기 먼저, 나머지는 마지막 사용 최신순. 최대 10개.")
  BaseResponse<List<AuthDto.SessionResponse>> getSessionList(@Parameter(hidden = true) Long userId,
      @Parameter(hidden = true) String sessionId);

  /**
   * 그 기기 로그아웃
   *
   * @param userId 로그인 사용자 번호
   * @param id     세션 번호
   * @return 성공 응답
   */
  @Operation(summary = "그 기기 로그아웃",
      description = "그 기기는 다음 요청부터 401. 없거나 이미 끝난 세션이면 404 AUTH_SESSION_NOT_FOUND.")
  BaseResponse<Void> deleteSession(@Parameter(hidden = true) Long userId,
      @Parameter(description = "세션 번호") String id);

  /**
   * 다른 기기 모두 로그아웃
   *
   * @param userId    로그인 사용자 번호
   * @param sessionId 이 기기의 세션 번호
   * @return 성공 응답
   */
  @Operation(summary = "다른 기기 모두 로그아웃", description = "이 기기만 남긴다.")
  BaseResponse<Void> deleteOtherSessions(@Parameter(hidden = true) Long userId,
      @Parameter(hidden = true) String sessionId);
}
