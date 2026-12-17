package com.duri.holiday.dto;

import com.duri.holiday.service.HolidayCalculator.Holiday;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * 공휴일 DTO
 */
public class HolidayDto {

  /**
   * 공휴일 응답
   *
   * @param date 날짜
   * @param name 이름
   */
  @Schema(name = "HolidayResponse", description = "공휴일")
  public record HolidayResponse(
      @Schema(description = "날짜", example = "2027-02-09") LocalDate date,
      @Schema(description = "이름", example = "대체공휴일(설날)") String name) {

    /**
     * 계산한 공휴일을 응답으로
     *
     * @param holiday 공휴일
     * @return 응답
     */
    public static HolidayResponse from(Holiday holiday) {
      return new HolidayResponse(holiday.date(), holiday.name());
    }
  }
}
