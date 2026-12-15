package com.duri.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.auth.dto.AuthDto;
import com.duri.auth.support.AuthSessionStore;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.config.security.oauth.OauthUserInfo;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import com.duri.domain.repository.UserRepository;
import com.duri.support.IntegrationTestSupport;
import java.util.List;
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

  private static final String CHROME_MAC = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
      + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
  private static final String SAFARI_IPHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 "
      + "like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1";

  @Autowired
  private AuthSessionStore authSessionStore;

  private static OauthUserInfo kakaoUser(String providerId, String image) {
    return new OauthUserInfo(AuthProvider.KAKAO, providerId, null, "두리", image);
  }

  private AuthDto.TokenPair login(String providerId, String userAgent) {
    return authService.loginWithOauth(kakaoUser(providerId, null), userAgent);
  }

  private static String newProviderId() {
    return UUID.randomUUID().toString();
  }

  @Test
  @DisplayName("소셜 로그인 - 처음이면 가입하고 토큰 발급")
  void loginWithOauth_firstLogin() {
    String providerId = newProviderId();

    AuthDto.TokenPair tokenPair = authService.loginWithOauth(
        kakaoUser(providerId, "https://a"), CHROME_MAC);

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
    authService.loginWithOauth(kakaoUser(providerId, "https://old"), CHROME_MAC);
    long count = userRepository.count();

    authService.loginWithOauth(kakaoUser(providerId, "https://new"), CHROME_MAC);

    assertThat(userRepository.count()).isEqualTo(count);
    assertThat(userRepository.findByProviderAndProviderId(AuthProvider.KAKAO, providerId)
        .orElseThrow().getProfileImageUrl()).isEqualTo("https://new");
  }

  @Test
  @DisplayName("토큰 갱신 - 새 토큰 쌍을 주고 리프레시 토큰이 바뀐다")
  void refresh_rotates() {
    AuthDto.TokenPair first = login(newProviderId(), CHROME_MAC);

    AuthDto.TokenPair second = authService.refresh(first.refreshToken());

    assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
    assertThat(second.accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("토큰 갱신 - 이미 쓴 리프레시 토큰을 다시 쓰면 그 세션이 끊긴다")
  void refresh_reuseInvalidatesSession() {
    AuthDto.TokenPair first = login(newProviderId(), CHROME_MAC);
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
    AuthDto.TokenPair tokenPair = login(newProviderId(), CHROME_MAC);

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
    AuthDto.TokenPair first = authService.loginDev(AuthDto.DevAccount.B, CHROME_MAC);
    AuthDto.TokenPair second = authService.loginDev(AuthDto.DevAccount.B, CHROME_MAC);

    assertThat(JwtTokenProvider.userIdOf(jwtTokenProvider.getValidClaims(first.accessToken())))
        .isEqualTo(JwtTokenProvider.userIdOf(
            jwtTokenProvider.getValidClaims(second.accessToken())));
  }

  @Test
  @DisplayName("여러 기기 - 다른 기기에서 로그인해도 먼저 로그인한 기기가 계속 갱신된다")
  void multiDevice_bothRefresh() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);

    assertThat(authService.refresh(laptop.refreshToken()).accessToken()).isNotBlank();
    assertThat(authService.refresh(phone.refreshToken()).accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("여러 기기 - 재사용 감지는 그 기기 세션만 끊고 다른 기기는 그대로")
  void multiDevice_reuseKillsOnlyThatSession() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);
    authService.refresh(laptop.refreshToken());

    assertThatThrownBy(() -> authService.refresh(laptop.refreshToken()))
        .isInstanceOf(ApiException.class);

    assertThat(authService.refresh(phone.refreshToken()).accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("여러 기기 - 로그아웃은 그 기기만")
  void multiDevice_logoutOnlyThisDevice() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);

    authService.logout(laptop.refreshToken(), laptop.accessToken());

    assertThatThrownBy(() -> authService.refresh(laptop.refreshToken()))
        .isInstanceOf(ApiException.class);
    assertThat(authService.refresh(phone.refreshToken()).accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("기기 목록 - 이 기기 먼저, 기기 이름과 휴대폰 여부")
  void getSessionList_currentFirst() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);
    Long userId = userIdOf(laptop);

    List<AuthDto.SessionResponse> sessions =
        authService.getSessionList(userId, sessionIdOf(laptop));

    assertThat(sessions).hasSize(2);
    assertThat(sessions.get(0).current()).isTrue();
    assertThat(sessions.get(0).device()).isEqualTo("Chrome · macOS");
    assertThat(sessions.get(0).mobile()).isFalse();
    assertThat(sessions.get(1).id()).isEqualTo(sessionIdOf(phone));
    assertThat(sessions.get(1).device()).isEqualTo("Safari · iOS");
    assertThat(sessions.get(1).mobile()).isTrue();
  }

  @Test
  @DisplayName("기기 로그아웃 - 그 기기는 더 갱신 못 하고, 없는 세션은 404")
  void deleteSession() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);
    Long userId = userIdOf(laptop);

    authService.deleteSession(userId, sessionIdOf(phone));

    assertThatThrownBy(() -> authService.refresh(phone.refreshToken()))
        .isInstanceOf(ApiException.class);
    assertThat(authService.getSessionList(userId, sessionIdOf(laptop))).hasSize(1);
    assertThatThrownBy(() -> authService.deleteSession(userId, sessionIdOf(phone)))
        .isInstanceOf(ApiException.class)
        .extracting("apiStatus").isEqualTo(ApiStatus.AUTH_SESSION_NOT_FOUND);
  }

  @Test
  @DisplayName("기기 로그아웃 - 다른 사람의 세션 번호로는 지울 수 없다")
  void deleteSession_otherUser() {
    AuthDto.TokenPair mine = login(newProviderId(), CHROME_MAC);
    AuthDto.TokenPair others = login(newProviderId(), CHROME_MAC);

    assertThatThrownBy(() -> authService.deleteSession(userIdOf(mine), sessionIdOf(others)))
        .isInstanceOf(ApiException.class)
        .extracting("apiStatus").isEqualTo(ApiStatus.AUTH_SESSION_NOT_FOUND);
    assertThat(authService.refresh(others.refreshToken()).accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("다른 기기 모두 로그아웃 - 이 기기만 남는다")
  void deleteOtherSessions() {
    String providerId = newProviderId();
    AuthDto.TokenPair laptop = login(providerId, CHROME_MAC);
    AuthDto.TokenPair phone = login(providerId, SAFARI_IPHONE);
    AuthDto.TokenPair tablet = login(providerId, SAFARI_IPHONE);

    authService.deleteOtherSessions(userIdOf(laptop), sessionIdOf(laptop));

    assertThat(authService.getSessionList(userIdOf(laptop), sessionIdOf(laptop)))
        .extracting(AuthDto.SessionResponse::id).containsExactly(sessionIdOf(laptop));
    assertThatThrownBy(() -> authService.refresh(phone.refreshToken()))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> authService.refresh(tablet.refreshToken()))
        .isInstanceOf(ApiException.class);
    assertThat(authService.refresh(laptop.refreshToken()).accessToken()).isNotBlank();
  }

  @Test
  @DisplayName("세션 최대 10개 - 넘으면 가장 오래 안 쓴 세션을 지운다")
  void maxSessions_evictsOldest() {
    String providerId = newProviderId();
    AuthDto.TokenPair oldest = login(providerId, CHROME_MAC);
    for (int i = 0; i < AuthSessionStore.MAX_SESSIONS; i++) {
      login(providerId, SAFARI_IPHONE);
    }

    assertThat(authSessionStore.getSessionList(userIdOf(oldest)))
        .hasSize(AuthSessionStore.MAX_SESSIONS);
    assertThatThrownBy(() -> authService.refresh(oldest.refreshToken()))
        .isInstanceOf(ApiException.class);
  }

  private Long userIdOf(AuthDto.TokenPair tokenPair) {
    return JwtTokenProvider.userIdOf(jwtTokenProvider.getValidClaims(tokenPair.accessToken()));
  }

  private String sessionIdOf(AuthDto.TokenPair tokenPair) {
    return JwtTokenProvider.sessionIdOf(jwtTokenProvider.getValidClaims(tokenPair.accessToken()));
  }
}
