package com.duri.auth.dto;

import com.duri.auth.support.AuthSessionStore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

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

  /**
   * 로그인된 기기
   *
   * @param id         세션 번호
   * @param device     기기 이름
   * @param mobile     휴대폰·태블릿 여부
   * @param createdAt  로그인 시각
   * @param lastUsedAt 마지막 사용 시각
   * @param current    요청한 기기인지
   */
  @Schema(description = "로그인된 기기")
  public record SessionResponse(
      @Schema(description = "세션 번호") String id,
      @Schema(description = "기기 이름 (User-Agent 로 만든다)", example = "Chrome · macOS") String device,
      @Schema(description = "휴대폰·태블릿 여부") boolean mobile,
      @Schema(description = "로그인 시각 (UTC)") Instant createdAt,
      @Schema(description = "마지막 사용 시각 (토큰 갱신 기준, UTC)") Instant lastUsedAt,
      @Schema(description = "이 기기인지") boolean current) {

    /**
     * 세션을 응답으로
     *
     * @param session          세션
     * @param currentSessionId 요청한 기기의 세션 번호
     * @return 응답
     */
    public static SessionResponse from(AuthSessionStore.Session session, String currentSessionId) {
      return new SessionResponse(session.id(), session.device(), session.mobile(),
          session.createdAt(), session.lastUsedAt(), session.id().equals(currentSessionId));
    }
  }
}
