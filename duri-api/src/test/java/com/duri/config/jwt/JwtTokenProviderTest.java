package com.duri.config.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("JWT 토큰 제공자 테스트")
class JwtTokenProviderTest {

  private static final String SECRET = "test-duri-jwt-secret-key-must-be-at-least-256-bits-long";

  private final JwtTokenProvider provider =
      new JwtTokenProvider(SECRET, 60_000L, 600_000L, 3_600_000L);

  @Test
  @DisplayName("액세스 토큰 - subject 에 사용자 번호, 세션 번호와 jti 포함")
  void createAccessToken_success() {
    String token = provider.createAccessToken(7L, "s-1");

    Claims claims = provider.getValidClaims(token);
    assertThat(claims).isNotNull();
    assertThat(JwtTokenProvider.userIdOf(claims)).isEqualTo(7L);
    assertThat(JwtTokenProvider.sessionIdOf(claims)).isEqualTo("s-1");
    assertThat(claims.getId()).isNotBlank();
  }

  @Test
  @DisplayName("리프레시 토큰 - authTime 을 유지하고 만료는 authTime + 절대 만료")
  void createRefreshToken_keepsAuthTime() {
    Instant authTime = Instant.now().minus(10, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MILLIS);

    String token = provider.createRefreshToken(7L, "s-1", authTime);

    assertThat(JwtTokenProvider.sessionIdOf(provider.getValidClaims(token))).isEqualTo("s-1");

    assertThat(provider.getAuthTime(token)).isEqualTo(authTime);
    assertThat(provider.getValidClaims(token).getExpiration().toInstant())
        .isEqualTo(authTime.plusMillis(3_600_000L).truncatedTo(ChronoUnit.SECONDS));
  }

  @Test
  @DisplayName("절대 만료가 지난 리프레시 토큰 - 무효")
  void refreshToken_absoluteExpired() {
    String token = provider.createRefreshToken(7L, "s-1", Instant.now().minus(2, ChronoUnit.HOURS));

    assertThat(provider.validateToken(token)).isFalse();
  }

  @Test
  @DisplayName("다른 키로 서명한 토큰 - 무효")
  void validateToken_wrongSignature() {
    JwtTokenProvider other = new JwtTokenProvider(
        "other-duri-jwt-secret-key-must-be-at-least-256-bits-long!", 60_000L, 600_000L, 3_600_000L);

    assertThat(provider.validateToken(other.createAccessToken(7L, "s-1"))).isFalse();
  }

  @Test
  @DisplayName("같은 사용자에게 연달아 발급해도 토큰은 서로 다르다 (jti)")
  void createAccessToken_unique() {
    assertThat(provider.createAccessToken(7L, "s-1")).isNotEqualTo(provider.createAccessToken(7L, "s-1"));
  }
}
