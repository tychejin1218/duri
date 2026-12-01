package com.duri.config.security.oauth;

import com.duri.auth.support.AuthProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * 소셜 로그인 실패 처리 — 사용자가 동의를 취소했거나 제공자 응답이 잘못된 경우 프론트 로그인 화면으로 보낸다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OauthLoginFailureHandler implements AuthenticationFailureHandler {

  private final AuthProperties authProperties;

  @Override
  public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
      AuthenticationException exception) throws IOException {
    log.warn("소셜 로그인 실패: {}", exception.getMessage());
    response.sendRedirect(authProperties.frontendUrl() + "/login?error=oauth");
  }
}
