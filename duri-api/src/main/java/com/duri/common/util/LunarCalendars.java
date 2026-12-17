package com.duri.common.util;

import com.ibm.icu.util.Calendar;
import com.ibm.icu.util.ChineseCalendar;
import com.ibm.icu.util.TimeZone;
import com.ibm.icu.util.ULocale;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 한국 음력 변환 (ICU4J dangi 달력)
 *
 * <p>중국 음력과 하루 다른 해가 있으므로(예: 2028년 설날) 중국 달력을 쓰지 않는다. ICU {@link Calendar} 는
 * 스레드 안전하지 않아 변환할 때마다 새로 만든다.
 */
public final class LunarCalendars {

  /** 지원하는 음력 해 (포함) */
  public static final int MIN_YEAR = 1900;
  public static final int MAX_YEAR = 2100;

  private static final ULocale KOREAN_LUNAR = new ULocale("ko_KR@calendar=dangi");
  private static final int SHORT_MONTH_DAYS = 29;
  private static final int LONG_MONTH_DAYS = 30;
  /** 이 달부터는 다음 양력 해로 넘어갈 수 있다 */
  private static final int FIRST_CARRY_MONTH = 11;

  private LunarCalendars() {
  }

  /**
   * 양력 → 음력
   *
   * @param date 양력 날짜
   * @return 음력 날짜
   */
  public static LunarDate toLunar(LocalDate date) {
    Calendar calendar = Calendar.getInstance(TimeZone.GMT_ZONE, KOREAN_LUNAR);
    calendar.setTimeInMillis(TimeUnit.DAYS.toMillis(date.toEpochDay()));
    int month = calendar.get(Calendar.MONTH) + 1;
    // 음력 11·12월이 양력 1~2월이면 아직 지난 음력 해다
    boolean lastLunarYear = month >= FIRST_CARRY_MONTH && date.getMonthValue() <= 2;
    return new LunarDate(lastLunarYear ? date.getYear() - 1 : date.getYear(), month,
        calendar.get(Calendar.DAY_OF_MONTH), calendar.get(ChineseCalendar.IS_LEAP_MONTH) == 1);
  }

  /**
   * 음력 해의 달 목록 (윤달은 같은 달 바로 뒤)
   *
   * @param year 음력 해
   * @return 12개 또는 13개 달
   */
  public static List<LunarMonth> months(int year) {
    List<LunarMonth> months = new ArrayList<>();
    LocalDate start = newYear(year);
    LunarDate lunar = toLunar(start);
    while (lunar.year() == year) {
      int days = toLunar(start.plusDays(SHORT_MONTH_DAYS)).day() == 1
          ? SHORT_MONTH_DAYS : LONG_MONTH_DAYS;
      months.add(new LunarMonth(lunar.month(), lunar.leapMonth(), days, start));
      start = start.plusDays(days);
      lunar = toLunar(start);
    }
    return months;
  }

  /**
   * 그 음력 해 평달의 월·일이 양력으로 언제인지. 30일이 없는 달이면 29일
   *
   * @param year  음력 해
   * @param month 음력 월 (평달)
   * @param day   음력 일
   * @return 양력 날짜
   */
  public static LocalDate toSolar(int year, int month, int day) {
    LunarMonth found = months(year).stream()
        .filter(m -> m.month() == month && !m.leap())
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("음력 월이 올바르지 않습니다: " + month));
    return found.startDate().plusDays(Math.min(day, found.days()) - 1L);
  }

  /**
   * 지원하는 음력 해인지
   *
   * @param year 음력 해
   * @return 지원 여부
   */
  public static boolean isSupportedYear(int year) {
    return year >= MIN_YEAR && year <= MAX_YEAR;
  }

  /**
   * 음력으로 바꿀 수 있는 양력 날짜인지
   *
   * @param date 양력 날짜
   * @return 지원 여부
   */
  public static boolean isSupported(LocalDate date) {
    return date.getYear() >= MIN_YEAR && date.getYear() <= MAX_YEAR + 1
        && isSupportedYear(toLunar(date).year());
  }

  private static LocalDate newYear(int year) {
    // 설날은 양력 1월 20일 ~ 2월 21일 사이
    LocalDate date = LocalDate.of(year, 1, 19);
    LunarDate lunar = toLunar(date);
    while (lunar.month() != 1 || lunar.day() != 1) {
      date = date.plusDays(1);
      lunar = toLunar(date);
    }
    return date;
  }

  /**
   * 음력 날짜
   *
   * @param year      음력 해
   * @param month     음력 월 (1~12)
   * @param day       음력 일 (1~30)
   * @param leapMonth 윤달인지
   */
  public record LunarDate(int year, int month, int day, boolean leapMonth) {
  }

  /**
   * 음력 달
   *
   * @param month     음력 월 (1~12)
   * @param leap      윤달인지
   * @param days      일수 (29 또는 30)
   * @param startDate 1일의 양력 날짜
   */
  public record LunarMonth(int month, boolean leap, int days, LocalDate startDate) {
  }
}
