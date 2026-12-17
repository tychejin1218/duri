package com.duri.holiday.support;

import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 규칙으로 계산할 수 없는 공휴일 ({@code config/holiday/extra-holidays.yml})
 *
 * @param extra 선거일·임시공휴일 목록
 */
@ConfigurationProperties(prefix = "duri.holiday")
public record HolidayProperties(List<Extra> extra) {

  /**
   * 직접 적은 공휴일
   *
   * @param date 날짜
   * @param name 이름
   */
  public record Extra(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, String name) {
  }
}
