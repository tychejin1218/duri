package com.duri.config.security.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;

/**
 * 제공자 토큰(카카오·구글 access token)을 저장하지 않는 저장소
 *
 * <p>Duri 는 로그인할 때 사용자 정보만 받고 제공자 API 를 다시 부르지 않는다. 기본 저장소는 서버 세션에
 * 저장해 무상태 원칙과 맞지 않으므로 아무것도 저장하지 않는다.
 */
public class NoOpOauthAuthorizedClientRepository implements OAuth2AuthorizedClientRepository {

  @Override
  public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String clientRegistrationId,
      Authentication principal, HttpServletRequest request) {
    return null;
  }

  @Override
  public void saveAuthorizedClient(OAuth2AuthorizedClient authorizedClient,
      Authentication principal, HttpServletRequest request, HttpServletResponse response) {
    // 저장하지 않는다
  }

  @Override
  public void removeAuthorizedClient(String clientRegistrationId, Authentication principal,
      HttpServletRequest request, HttpServletResponse response) {
    // 저장한 것이 없다
  }
}
