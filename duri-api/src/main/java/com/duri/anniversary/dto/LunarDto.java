package com.duri.anniversary.dto;

import com.duri.common.util.LunarCalendars;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * 음력 DTO
 */
public class LunarDto {

  /**
   * 음력 해의 한 달
   *
   * @param month     음력 월
   * @param leap      윤달인지
   * @param days      일수
   * @param startDate 1일의 양력 날짜
   */
  @Schema(description = "음력 해의 한 달")
  public record MonthResponse(
      @Schema(description = "음력 월", example = "6") int month,
      @Schema(description = "윤달인지") boolean leap,
      @Schema(description = "일수 (29 또는 30)", example = "29") int days,
      @Schema(description = "1일의 양력 날짜", example = "2025-07-25") LocalDate startDate) {

    /**
     * 음력 달을 응답으로
     *
     * @param month 음력 달
     * @return 응답
     */
    public static MonthResponse from(LunarCalendars.LunarMonth month) {
      return new MonthResponse(month.month(), month.leap(), month.days(), month.startDate());
    }
  }

  /**
   * 기념일 회차의 음력 월·일
   *
   * @param month 음력 월
   * @param day   음력 일
   * @param leap  윤달인지 (윤달에 시작한 처음 회차만)
   */
  @Schema(description = "음력 월·일")
  public record MonthDayResponse(
      @Schema(description = "음력 월", example = "1") int month,
      @Schema(description = "음력 일", example = "15") int day,
      @Schema(description = "윤달인지") boolean leap) {

    /**
     * 음력 날짜를 응답으로
     *
     * @param date 음력 날짜 (양력 기념일이면 null)
     * @return 응답 (양력 기념일이면 null)
     */
    public static MonthDayResponse from(LunarCalendars.LunarDate date) {
      return date == null ? null
          : new MonthDayResponse(date.month(), date.day(), date.leapMonth());
    }
  }
}
