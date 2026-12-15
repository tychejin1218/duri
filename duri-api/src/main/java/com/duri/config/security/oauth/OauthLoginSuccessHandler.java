package com.duri.config.security.oauth;

import com.duri.auth.dto.AuthDto;
import com.duri.auth.service.AuthService;
import com.duri.auth.support.AuthProperties;
import com.duri.auth.support.RefreshTokenCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * 소셜 로그인 성공 처리
 *
 * <p>사용자를 가입·조회하고 리프레시 토큰을 httpOnly 쿠키로 내려준 뒤 프론트 {@value #CALLBACK_PATH} 로 보낸다.
 * 액세스 토큰은 URL 에 싣지 않는다 (브라우저 기록·로그에 남는다). 프론트가 쿠키로 {@code POST /auth/refresh}
 * 를 불러 받는다.
 */
@Component
@RequiredArgsConstructor
public class OauthLoginSuccessHandler implements AuthenticationSuccessHandler {

  /** 프론트 콜백 경로 */
  public static final String CALLBACK_PATH = "/auth/callback";

  private final AuthService authService;
  private final RefreshTokenCookie refreshTokenCookie;
  private final AuthProperties authProperties;

  @Override
  public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
      Authentication authentication) throws IOException {
    OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
    OauthUserInfo userInfo = OauthUserInfo.of(
        token.getAuthorizedClientRegistrationId(), token.getPrincipal().getAttributes());

    AuthDto.TokenPair tokenPair = authService.loginWithOauth(userInfo,
        request.getHeader(HttpHeaders.USER_AGENT));
    refreshTokenCookie.write(response, tokenPair.refreshToken());
    response.sendRedirect(authProperties.frontendUrl() + CALLBACK_PATH);
  }
}
