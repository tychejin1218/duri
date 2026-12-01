package com.duri.config.security.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duri.domain.entity.AuthProvider;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("소셜 사용자 정보 변환 테스트")
class OauthUserInfoTest {

  @Test
  @DisplayName("카카오 - id, kakao_account.profile 에서 읽는다")
  void of_kakao() {
    Map<String, Object> attributes = Map.of(
        "id", 12345L,
        "kakao_account", Map.of(
            "email", "kakao@example.com",
            "profile", Map.of("nickname", "카카오", "profile_image_url", "https://k/img.png")));

    OauthUserInfo info = OauthUserInfo.of("kakao", attributes);

    assertThat(info).isEqualTo(new OauthUserInfo(
        AuthProvider.KAKAO, "12345", "kakao@example.com", "카카오", "https://k/img.png"));
  }

  @Test
  @DisplayName("카카오 - 이메일·프로필 동의가 없어도 식별자만으로 만든다")
  void of_kakaoWithoutConsent() {
    OauthUserInfo info = OauthUserInfo.of("kakao", Map.of("id", 1L));

    assertThat(info.providerId()).isEqualTo("1");
    assertThat(info.email()).isNull();
    assertThat(info.nickname()).isNull();
  }

  @Test
  @DisplayName("구글 - OIDC 클레임 sub, email, name, picture")
  void of_google() {
    OauthUserInfo info = OauthUserInfo.of("google", Map.of(
        "sub", "g-1", "email", "g@example.com", "name", "구글", "picture", "https://g/p.png"));

    assertThat(info).isEqualTo(new OauthUserInfo(
        AuthProvider.GOOGLE, "g-1", "g@example.com", "구글", "https://g/p.png"));
  }

  @Test
  @DisplayName("지원하지 않는 제공자 - 예외")
  void of_unsupported() {
    assertThatThrownBy(() -> OauthUserInfo.of("dev", Map.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
