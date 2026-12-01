package com.duri.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.auth.dto.AuthDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.config.security.oauth.OauthUserInfo;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import com.duri.domain.repository.UserRepository;
import com.duri.support.IntegrationTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("인증 서비스 테스트")
class AuthServiceTest extends IntegrationTestSupport {

  @Autowired
  private AuthService authService;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private JwtTokenProvider jwtTokenProvider;

  private static OauthUserInfo kakaoUser(String providerId, String image) {
    return new OauthUserInfo(AuthProvider.KAKAO, providerId, null, "두리", image);
  }

  private static String newProviderId() {
    return UUID.randomUUID().toString();
  }

  @Test
  @DisplayName("소셜 로그인 - 처음이면 가입하고 토큰 발급")
  void loginWithOauth_firstLogin() {
    String providerId = newProviderId();

    AuthDto.TokenPair tokenPair = authService.loginWithOauth(kakaoUser(providerId, "https://a"));

    User user = userRepository.findByProviderAndProviderId(AuthProvider.KAKAO, providerId)
        .orElseThrow();
    assertThat(user.getNickname()).isEqualTo("두리");
    assertThat(user.getTimezone()).isEqualTo("Asia/Seoul");
    assertThat(JwtTokenProvider.userIdOf(jwtTokenProvider.getValidClaims(tokenPair.accessToken())))
        .isEqualTo(user.getId());
  }

  @Test
  @DisplayName("소셜 로그인 - 재로그인은 같은 사용자, 프로필 이미지는 최신 값")
  void loginWithOauth_secondLogin() {
    String providerId = newProviderId();
    authService.loginWithOauth(kakaoUser(providerId, "https://old"));
    long count = userRepository.count();

    authService.loginWithOauth(kakaoUser(providerId, "https://new"));

    assertThat(userRepository.count()).isEqualTo(count);
    assertThat(userRepository.findByProviderAndProviderId(AuthProvider.KAKAO, providerId)
        .orElseThrow().getProfileImageUrl()).isEqualTo("https://new");
  }

  @Test
  @DisplayName("토큰 갱신 - 새 토큰 쌍을 주고 리프레시 토큰이 바뀐다")
  void refresh_rotates() {
    AuthDto.TokenPair first = authService.loginWithOauth(kakaoUser(newProviderId(), null));

    AuthDto.TokenPair second = authService.refresh(first.refreshToken());

    assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
    assertThat(second.accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("토큰 갱신 - 이미 쓴 리프레시 토큰을 다시 쓰면 세션이 끊긴다")
  void refresh_reuseInvalidatesSession() {
    AuthDto.TokenPair first = authService.loginWithOauth(kakaoUser(newProviderId(), null));
    AuthDto.TokenPair second = authService.refresh(first.refreshToken());

    assertThatThrownBy(() -> authService.refresh(first.refreshToken()))
        .isInstanceOf(ApiException.class)
        .extracting("apiStatus").isEqualTo(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    // 재사용 감지 후에는 정상 토큰도 쓸 수 없다
    assertThatThrownBy(() -> authService.refresh(second.refreshToken()))
        .isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("토큰 갱신 - 로그아웃한 뒤에는 실패")
  void refresh_afterLogout() {
    AuthDto.TokenPair tokenPair = authService.loginWithOauth(kakaoUser(newProviderId(), null));

    authService.logout(tokenPair.refreshToken(), tokenPair.accessToken());

    assertThatThrownBy(() -> authService.refresh(tokenPair.refreshToken()))
        .isInstanceOf(ApiException.class)
        .extracting("apiStatus").isEqualTo(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
  }

  @Test
  @DisplayName("토큰 갱신 - 토큰이 없거나 형식이 틀리면 실패")
  void refresh_invalidToken() {
    assertThatThrownBy(() -> authService.refresh(null)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> authService.refresh("not-a-jwt")).isInstanceOf(ApiException.class);
  }

  @Test
  @DisplayName("로그아웃 - 토큰이 없어도 예외 없이 끝난다")
  void logout_withoutTokens() {
    authService.logout(null, null);
  }

  @Test
  @DisplayName("개발 로그인 - 같은 계정은 같은 사용자")
  void loginDev_sameAccount() {
    AuthDto.TokenPair first = authService.loginDev(AuthDto.DevAccount.B);
    AuthDto.TokenPair second = authService.loginDev(AuthDto.DevAccount.B);

    assertThat(JwtTokenProvider.userIdOf(jwtTokenProvider.getValidClaims(first.accessToken())))
        .isEqualTo(JwtTokenProvider.userIdOf(
            jwtTokenProvider.getValidClaims(second.accessToken())));
  }
}
