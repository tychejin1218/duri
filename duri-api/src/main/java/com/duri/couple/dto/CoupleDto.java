package com.duri.couple.dto;

import com.duri.domain.entity.Couple;
import com.duri.domain.entity.CoupleInvite;
import com.duri.domain.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 커플 DTO
 */
public class CoupleDto {

  /**
   * 초대 코드 응답
   *
   * @param code      초대 코드
   * @param expiresAt 만료 시각 (UTC)
   */
  @Schema(description = "초대 코드 응답")
  public record InviteResponse(
      @Schema(description = "초대 코드", example = "K7MQ2P") String code,
      @Schema(description = "만료 시각 (UTC)") Instant expiresAt) {

    /**
     * 엔티티를 응답으로
     *
     * @param invite 초대
     * @return 초대 코드 응답
     */
    public static InviteResponse from(CoupleInvite invite) {
      return new InviteResponse(invite.getCode(), invite.getExpiresAt());
    }
  }

  /**
   * 상대 정보
   *
   * @param id              사용자 번호
   * @param nickname        닉네임
   * @param profileImageUrl 프로필 이미지
   * @param birthday        생일
   * @param color           일정 색 (없을 수 있음)
   */
  @Schema(description = "상대 정보")
  public record PartnerResponse(
      @Schema(description = "사용자 번호") Long id,
      @Schema(description = "닉네임") String nickname,
      @Schema(description = "프로필 이미지 URL") String profileImageUrl,
      @Schema(description = "생일") LocalDate birthday,
      @Schema(description = "일정 색 (없을 수 있음)", example = "#D9661F") String color) {

    /**
     * 사용자를 상대 정보로
     *
     * @param user 상대
     * @return 상대 정보
     */
    public static PartnerResponse from(User user) {
      return new PartnerResponse(user.getId(), user.getNickname(), user.getProfileImageUrl(),
          user.getBirthday(), user.getColor());
    }
  }

  /**
   * 커플 응답
   *
   * @param id          커플 번호
   * @param partner     상대
   * @param startedOn   사귄 날 (없을 수 있음)
   * @param dday        D-day (사귄 날이 1일, 사귄 날이 없으면 null)
   * @param connectedAt 연결 시각 (UTC)
   */
  @Schema(description = "커플 응답")
  public record CoupleResponse(
      @Schema(description = "커플 번호") Long id,
      @Schema(description = "상대") PartnerResponse partner,
      @Schema(description = "사귄 날", example = "2025-03-20") LocalDate startedOn,
      @Schema(description = "D-day. 사귄 날이 1일", example = "100") Integer dday,
      @Schema(description = "연결 시각 (UTC)") Instant connectedAt) {

    /**
     * 커플 응답 생성
     *
     * @param couple  커플
     * @param partner 상대
     * @param dday    D-day
     * @return 커플 응답
     */
    public static CoupleResponse of(Couple couple, User partner, Integer dday) {
      return new CoupleResponse(couple.getId(), PartnerResponse.from(partner),
          couple.getStartedOn(), dday, couple.getConnectedAt());
    }
  }

  /**
   * 사귄 날 수정 요청
   *
   * @param startedOn 사귄 날 (오늘 이전, 오늘 기준은 요청자 타임존)
   */
  @Schema(description = "사귄 날 수정 요청")
  public record UpdateRequest(
      @Schema(description = "사귄 날", example = "2025-03-20") @NotNull LocalDate startedOn) {
  }
}
