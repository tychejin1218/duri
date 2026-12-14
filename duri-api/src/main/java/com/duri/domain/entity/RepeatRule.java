package com.duri.domain.entity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 반복 규칙. {@code event.rrule} 에 RFC 5545 부분 집합({@code FREQ=WEEKLY;UNTIL=20270301})으로 저장한다
 *
 * @param frequency 빈도
 * @param until     이 날(일정 타임존) 시작하는 회차까지 포함. 없으면 끝없이
 */
public record RepeatRule(RepeatFrequency frequency, LocalDate until) {

  private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;

  /**
   * 저장한 문자열을 규칙으로
   *
   * @param rrule {@code FREQ=...[;UNTIL=yyyyMMdd]}, null 이면 반복 아님
   * @return 규칙 (반복 아니면 null)
   */
  public static RepeatRule parse(String rrule) {
    if (rrule == null) {
      return null;
    }
    RepeatFrequency frequency = null;
    LocalDate until = null;
    for (String part : rrule.split(";")) {
      String[] pair = part.split("=", 2);
      if ("FREQ".equals(pair[0])) {
        frequency = RepeatFrequency.valueOf(pair[1]);
      } else if ("UNTIL".equals(pair[0])) {
        until = LocalDate.parse(pair[1], BASIC_DATE);
      }
    }
    return new RepeatRule(frequency, until);
  }

  /**
   * 저장할 문자열
   *
   * @return {@code FREQ=...[;UNTIL=yyyyMMdd]}
   */
  public String toRrule() {
    return until == null
        ? "FREQ=" + frequency
        : "FREQ=" + frequency + ";UNTIL=" + until.format(BASIC_DATE);
  }
}
