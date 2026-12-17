package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 사용자 엔티티 (소셜 로그인 계정)
 *
 * <p>제공자({@link AuthProvider}) + 제공자 쪽 식별자(providerId)가 한 사용자를 가리킨다.
 */
@Getter
@Builder(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "users")
@Entity
public class User extends BaseAudit {

  private static final String DEFAULT_TIMEZONE = "Asia/Seoul";
  private static final int NICKNAME_MAX_LENGTH = 50;
  private static final String DEFAULT_NICKNAME = "두리";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "email")
  private String email;

  @Column(name = "nickname", nullable = false, length = NICKNAME_MAX_LENGTH)
  private String nickname;

  @Column(name = "profile_image_url", length = 500)
  private String profileImageUrl;

  @Column(name = "birthday")
  private LocalDate birthday;

  /** 생일을 음력으로 챙기는지. birthday 는 음력이어도 태어난 날의 양력 날짜 */
  @Column(name = "birthday_lunar", nullable = false)
  private boolean birthdayLunar;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 20)
  private AuthProvider provider;

  @Column(name = "provider_id", nullable = false, length = 100)
  private String providerId;

  @Column(name = "timezone", nullable = false, length = 50)
  private String timezone;

  @Column(name = "color", length = 7)
  private String color;

  /**
   * 소셜 로그인 첫 가입 사용자 생성
   *
   * @param provider        제공자
   * @param providerId      제공자 쪽 식별자
   * @param email           이메일 (없을 수 있음)
   * @param nickname        제공자 닉네임 (없으면 기본값)
   * @param profileImageUrl 프로필 이미지 (없을 수 있음)
   * @return 저장 전 사용자
   */
  public static User create(AuthProvider provider, String providerId, String email,
      String nickname, String profileImageUrl) {
    return User.builder()
        .provider(provider)
        .providerId(providerId)
        .email(email)
        .nickname(normalizeNickname(nickname))
        .profileImageUrl(profileImageUrl)
        .timezone(DEFAULT_TIMEZONE)
        .build();
  }

  /**
   * 재로그인 시 제공자 프로필 반영
   *
   * <p>닉네임은 사용자가 앱에서 바꿀 수 있으므로 덮어쓰지 않고, 이메일과 프로필 이미지만 최신 값으로 둔다.
   *
   * @param email           이메일 (없으면 기존 값 유지)
   * @param profileImageUrl 프로필 이미지 (없으면 기존 값 유지)
   */
  public void updateProviderProfile(String email, String profileImageUrl) {
    if (email != null) {
      this.email = email;
    }
    if (profileImageUrl != null) {
      this.profileImageUrl = profileImageUrl;
    }
  }

  /**
   * 내 정보 부분 수정 (null 인 값은 그대로 둔다)
   *
   * @param nickname 닉네임
   * @param birthday      생일 (양력 날짜)
   * @param birthdayLunar 생일을 음력으로 챙기는지
   * @param color         일정 색 (#RRGGBB)
   * @param timezone      타임존 (유효성은 서비스에서 확인)
   */
  public void updateProfile(String nickname, LocalDate birthday, Boolean birthdayLunar,
      String color, String timezone) {
    if (nickname != null) {
      this.nickname = normalizeNickname(nickname);
    }
    if (birthday != null) {
      this.birthday = birthday;
    }
    if (birthdayLunar != null) {
      this.birthdayLunar = birthdayLunar;
    }
    if (color != null) {
      this.color = color.toUpperCase(Locale.ROOT);
    }
    if (timezone != null) {
      this.timezone = timezone;
    }
  }

  private static String normalizeNickname(String nickname) {
    if (nickname == null || nickname.isBlank()) {
      return DEFAULT_NICKNAME;
    }
    String trimmed = nickname.strip();
    return trimmed.length() > NICKNAME_MAX_LENGTH ? trimmed.substring(0, NICKNAME_MAX_LENGTH) : trimmed;
  }
}
