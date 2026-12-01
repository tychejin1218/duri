package com.duri.config.security.oauth;

import com.duri.domain.entity.AuthProvider;
import java.util.Locale;
import java.util.Map;

/**
 * 제공자마다 다른 사용자 속성을 공통 형태로 바꾼 값
 *
 * @param provider        제공자
 * @param providerId      제공자 쪽 식별자
 * @param email           이메일 (없을 수 있음)
 * @param nickname        닉네임 (없을 수 있음)
 * @param profileImageUrl 프로필 이미지 (없을 수 있음)
 */
public record OauthUserInfo(
    AuthProvider provider,
    String providerId,
    String email,
    String nickname,
    String profileImageUrl) {

  /**
   * 등록 ID(kakao, google)와 사용자 속성으로 만든다
   *
   * @param registrationId Spring Security 클라이언트 등록 ID
   * @param attributes     제공자 사용자 속성
   * @return 공통 사용자 정보
   * @throws IllegalArgumentException 지원하지 않는 제공자
   */
  public static OauthUserInfo of(String registrationId, Map<String, Object> attributes) {
    AuthProvider provider = AuthProvider.valueOf(registrationId.toUpperCase(Locale.ROOT));
    return switch (provider) {
      case KAKAO -> ofKakao(attributes);
      case GOOGLE -> ofGoogle(attributes);
      default -> throw new IllegalArgumentException("지원하지 않는 제공자: " + registrationId);
    };
  }

  /**
   * 카카오 사용자 정보 ({@code /v2/user/me})
   *
   * <p>{@code { id, kakao_account: { email, profile: { nickname, profile_image_url } } }}
   */
  private static OauthUserInfo ofKakao(Map<String, Object> attributes) {
    Map<String, Object> account = asMap(attributes.get("kakao_account"));
    Map<String, Object> profile = asMap(account.get("profile"));
    return new OauthUserInfo(
        AuthProvider.KAKAO,
        String.valueOf(attributes.get("id")),
        asString(account.get("email")),
        asString(profile.get("nickname")),
        asString(profile.get("profile_image_url")));
  }

  /**
   * 구글 사용자 정보 (OIDC 클레임 sub, email, name, picture)
   */
  private static OauthUserInfo ofGoogle(Map<String, Object> attributes) {
    return new OauthUserInfo(
        AuthProvider.GOOGLE,
        asString(attributes.get("sub")),
        asString(attributes.get("email")),
        asString(attributes.get("name")),
        asString(attributes.get("picture")));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(Object value) {
    return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
  }

  private static String asString(Object value) {
    return value == null ? null : value.toString();
  }
}
