package com.duri.config.security.oauth;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.auth.support.RefreshTokenCookie;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.repository.UserRepository;
import com.duri.support.IntegrationTestSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

@DisplayName("소셜 로그인 성공 처리 테스트")
class OauthLoginSuccessHandlerTest extends IntegrationTestSupport {

  @Autowired
  private OauthLoginSuccessHandler handler;

  @Autowired
  private UserRepository userRepository;

  @Test
  @DisplayName("카카오 로그인 성공 - 가입, 리프레시 쿠키, 프론트 콜백으로 리다이렉트")
  void onAuthenticationSuccess_kakao() throws Exception {
    Map<String, Object> attributes = Map.of(
        "id", 987_654_321L,
        "kakao_account", Map.of("profile", Map.of("nickname", "카카오 사용자")));
    OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(
        new DefaultOAuth2User(List.of(), attributes, "id"), List.of(), "kakao");
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

    assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/auth/callback");
    assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
        .startsWith(RefreshTokenCookie.NAME + "=")
        .contains("HttpOnly")
        .contains("Path=/api/auth");
    assertThat(response.getRedirectedUrl()).doesNotContain("token");
    assertThat(userRepository.findByProviderAndProviderId(AuthProvider.KAKAO, "987654321"))
        .get()
        .extracting("nickname").isEqualTo("카카오 사용자");
  }
}
