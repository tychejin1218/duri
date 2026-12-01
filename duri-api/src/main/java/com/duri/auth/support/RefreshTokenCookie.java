package com.duri.auth.support;

import com.duri.config.jwt.JwtTokenProvider;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * 리프레시 토큰 쿠키
 *
 * <p>JS 가 읽을 수 없는 httpOnly 쿠키로 내려 XSS 로 토큰이 새지 않게 한다.
 * 경로를 {@value #PATH} 로 좁혀 토큰 갱신·로그아웃 요청에만 실린다.
 * 개발 중에는 Vite 프록시로 프론트와 같은 오리진이라 SameSite=Lax 로 충분하다.
 */
@Component
@RequiredArgsConstructor
public class RefreshTokenCookie {

  /** 쿠키 이름 */
  public static final String NAME = "duri_refresh";

  /** 쿠키 경로 (context-path 포함, 브라우저가 보는 경로) */
  public static final String PATH = "/api/auth";

  private final AuthProperties authProperties;
  private final JwtTokenProvider jwtTokenProvider;

  /**
   * 리프레시 토큰 쿠키를 응답에 싣는다
   *
   * @param response     HTTP 응답
   * @param refreshToken 리프레시 토큰
   */
  public void write(HttpServletResponse response, String refreshToken) {
    response.addHeader(HttpHeaders.SET_COOKIE,
        build(refreshToken, Duration.ofMillis(jwtTokenProvider.getSessionAbsoluteTimeoutMs()))
            .toString());
  }

  /**
   * 리프레시 토큰 쿠키를 지운다
   *
   * @param response HTTP 응답
   */
  public void clear(HttpServletResponse response) {
    response.addHeader(HttpHeaders.SET_COOKIE, build("", Duration.ZERO).toString());
  }

  private ResponseCookie build(String value, Duration maxAge) {
    return ResponseCookie.from(NAME, value)
        .httpOnly(true)
        .secure(authProperties.cookieSecure())
        .sameSite("Lax")
        .path(PATH)
        .maxAge(maxAge)
        .build();
  }
}
