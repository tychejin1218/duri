package com.duri.anniversary.dto;

import com.duri.anniversary.service.AnniversaryCalculator;
import com.duri.domain.entity.Anniversary;
import com.duri.domain.entity.AnniversaryType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 기념일 DTO
 */
public class AnniversaryDto {

  /**
   * 직접 추가 기념일 생성·수정 요청
   *
   * @param title        제목
   * @param date         날짜 (음력이어도 처음 날의 양력 날짜)
   * @param lunar        음력으로 챙기는지
   * @param repeatYearly 매년 반복
   */
  @Schema(description = "기념일 생성·수정 요청")
  public record UpsertRequest(
      @Schema(description = "제목", example = "첫 여행") @NotBlank @Size(max = 50) String title,
      @Schema(description = "날짜", example = "2026-05-02") @NotNull LocalDate date,
      @Schema(description = "음력으로 챙기는지. date 는 음력이어도 양력 날짜") @NotNull Boolean lunar,
      @Schema(description = "매년 반복") @NotNull Boolean repeatYearly) {
  }

  /**
   * 직접 추가한 기념일
   *
   * @param id           기념일 번호
   * @param title        제목
   * @param date         날짜 (음력이어도 처음 날의 양력 날짜)
   * @param lunar        음력으로 챙기는지
   * @param repeatYearly 매년 반복
   */
  @Schema(description = "직접 추가한 기념일")
  public record AnniversaryResponse(
      @Schema(description = "기념일 번호") Long id,
      @Schema(description = "제목") String title,
      @Schema(description = "날짜 (양력)") LocalDate date,
      @Schema(description = "음력으로 챙기는지") boolean lunar,
      @Schema(description = "매년 반복") boolean repeatYearly) {

    /**
     * 엔티티를 응답으로
     *
     * @param anniversary 기념일
     * @return 응답
     */
    public static AnniversaryResponse from(Anniversary anniversary) {
      return new AnniversaryResponse(anniversary.getId(), anniversary.getTitle(),
          anniversary.getDate(), anniversary.isLunar(), anniversary.isRepeatYearly());
    }
  }

  /**
   * 기념일 회차
   *
   * @param type      종류
   * @param id        직접 추가한 기념일 번호 (CUSTOM 만)
   * @param userId    생일 주인 (BIRTHDAY 만)
   * @param title     제목
   * @param date      날짜
   * @param lunarDate 음력 월·일 (음력 기념일만)
   * @param daysLeft  오늘부터 남은 날 (0 = 오늘, 음수 = 지남)
   */
  @Schema(description = "기념일 회차")
  public record OccurrenceResponse(
      @Schema(description = "종류") AnniversaryType type,
      @Schema(description = "직접 추가한 기념일 번호 (CUSTOM 만)") Long id,
      @Schema(description = "생일 주인 (BIRTHDAY 만)") Long userId,
      @Schema(description = "제목", example = "100일") String title,
      @Schema(description = "날짜") LocalDate date,
      @Schema(description = "음력 월·일 (음력 기념일만)") LunarDto.MonthDayResponse lunarDate,
      @Schema(description = "오늘부터 남은 날. 0 = 오늘, 음수 = 지남", example = "11") long daysLeft) {

    /**
     * 회차를 응답으로
     *
     * @param occurrence 회차
     * @param today      요청자 기준 오늘
     * @return 응답
     */
    public static OccurrenceResponse of(AnniversaryCalculator.Occurrence occurrence,
        LocalDate today) {
      return new OccurrenceResponse(occurrence.type(), occurrence.id(), occurrence.userId(),
          occurrence.title(), occurrence.date(),
          LunarDto.MonthDayResponse.from(occurrence.lunarDate()),
          ChronoUnit.DAYS.between(today, occurrence.date()));
    }
  }
}
