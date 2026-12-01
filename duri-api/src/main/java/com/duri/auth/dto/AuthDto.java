package com.duri.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 인증 DTO
 */
public class AuthDto {

  /**
   * 서비스 내부에서 쓰는 토큰 쌍. 리프레시 토큰은 응답 본문이 아니라 쿠키로만 내려간다.
   *
   * @param accessToken  액세스 토큰
   * @param refreshToken 리프레시 토큰
   */
  public record TokenPair(String accessToken, String refreshToken) {

    /**
     * 토큰 쌍 생성
     *
     * @param accessToken  액세스 토큰
     * @param refreshToken 리프레시 토큰
     * @return 토큰 쌍
     */
    public static TokenPair of(String accessToken, String refreshToken) {
      return new TokenPair(accessToken, refreshToken);
    }
  }

  /**
   * 액세스 토큰 응답
   *
   * @param accessToken 액세스 토큰 (Authorization: Bearer 로 보낸다)
   */
  @Schema(description = "액세스 토큰 응답")
  public record AccessTokenResponse(
      @Schema(description = "액세스 토큰", example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken) {

    /**
     * 토큰 쌍에서 액세스 토큰만 응답으로
     *
     * @param tokenPair 토큰 쌍
     * @return 액세스 토큰 응답
     */
    public static AccessTokenResponse from(TokenPair tokenPair) {
      return new AccessTokenResponse(tokenPair.accessToken());
    }
  }

  /**
   * 개발 계정
   */
  public enum DevAccount {
    A, B
  }

  /**
   * 개발 로그인 요청 (local 전용)
   *
   * @param account 개발 계정 (A 또는 B)
   */
  @Schema(description = "개발 로그인 요청")
  public record DevLoginRequest(
      @Schema(description = "개발 계정", example = "A") @NotNull DevAccount account) {
  }
}
