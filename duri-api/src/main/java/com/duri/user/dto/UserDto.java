package com.duri.user.dto;

import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 사용자 DTO
 */
public class UserDto {

  /**
   * 사용자 응답
   *
   * @param id              사용자 번호
   * @param nickname        닉네임
   * @param email           이메일 (없을 수 있음)
   * @param profileImageUrl 프로필 이미지 (없을 수 있음)
   * @param provider        로그인 제공자
   * @param birthday        생일 (양력 날짜, 없을 수 있음)
   * @param birthdayLunar   생일을 음력으로 챙기는지
   * @param timezone        타임존
   * @param color           일정 색 (없을 수 있음)
   */
  @Schema(description = "사용자 응답")
  public record UserResponse(
      @Schema(description = "사용자 번호", example = "1") Long id,
      @Schema(description = "닉네임", example = "두리") String nickname,
      @Schema(description = "이메일") String email,
      @Schema(description = "프로필 이미지 URL") String profileImageUrl,
      @Schema(description = "로그인 제공자", example = "KAKAO") AuthProvider provider,
      @Schema(description = "생일 (양력 날짜)", example = "1995-03-20") LocalDate birthday,
      @Schema(description = "생일을 음력으로 챙기는지") boolean birthdayLunar,
      @Schema(description = "타임존", example = "Asia/Seoul") String timezone,
      @Schema(description = "일정 색", example = "#2F5BD3") String color) {

    /**
     * 엔티티를 응답으로
     *
     * @param user 사용자
     * @return 사용자 응답
     */
    public static UserResponse from(User user) {
      return new UserResponse(user.getId(), user.getNickname(), user.getEmail(),
          user.getProfileImageUrl(), user.getProvider(), user.getBirthday(),
          user.isBirthdayLunar(), user.getTimezone(), user.getColor());
    }
  }

  /**
   * 내 정보 부분 수정 요청. 보낸 값만 바꾼다 (null 은 그대로)
   *
   * @param nickname 닉네임 (1~20자, 공백만은 안 됨)
   * @param birthday 생일 (양력 날짜, 오늘 이전, 오늘 기준은 내 타임존)
   * @param birthdayLunar 생일을 음력으로 챙기는지
   * @param color    일정 색 (#RRGGBB)
   * @param timezone 타임존 (예: Asia/Seoul)
   */
  @Schema(description = "내 정보 부분 수정 요청")
  public record UpdateRequest(
      @Schema(description = "닉네임", example = "두리")
      @Size(min = 1, max = 20) @Pattern(regexp = ".*\\S.*", message = "공백만 입력할 수 없습니다")
      String nickname,
      @Schema(description = "생일 (양력 날짜)", example = "1995-03-20") LocalDate birthday,
      @Schema(description = "생일을 음력으로 챙기는지") Boolean birthdayLunar,
      @Schema(description = "일정 색", example = "#2F5BD3")
      @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "#RRGGBB 형식이어야 합니다")
      String color,
      @Schema(description = "타임존", example = "Asia/Seoul") @Size(max = 50) String timezone) {
  }
}
