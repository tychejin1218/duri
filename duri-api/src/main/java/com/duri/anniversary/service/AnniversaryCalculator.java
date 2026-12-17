package com.duri.anniversary.service;

import com.duri.common.util.LunarCalendars;
import com.duri.domain.entity.Anniversary;
import com.duri.domain.entity.AnniversaryType;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 기간 안의 기념일 회차 계산 (자동 100일 단위·주년, 생일, 직접 추가)
 *
 * <p>규칙은 docs/spec.md "기념일". 2월 29일은 평년에 2월 28일로 옮긴다({@link LocalDate#withYear}).
 * 음력은 처음 날짜 다음 음력 해부터 같은 월·일이며, 윤달은 평달로, 없는 30일은 29일로 챙긴다.
 */
public final class AnniversaryCalculator {

  /** 자동 기념일 날수 간격 */
  static final int DAY_STEP = 100;

  private static final Comparator<Occurrence> ORDER = Comparator
      .comparing(Occurrence::date)
      .thenComparing(Occurrence::type)
      .thenComparing(Occurrence::title);

  private AnniversaryCalculator() {
  }

  /**
   * 기간 안의 회차 목록 (날짜순, 같은 날은 AUTO → BIRTHDAY → CUSTOM)
   *
   * @param startedOn 사귄 날 (없으면 자동 기념일 없음)
   * @param people    생일을 볼 두 사람
   * @param customs   직접 추가한 기념일
   * @param from      기간 시작 (포함)
   * @param to        기간 끝 (포함)
   * @return 회차 목록
   */
  public static List<Occurrence> occurrences(LocalDate startedOn, List<Person> people,
      List<Anniversary> customs, LocalDate from, LocalDate to) {
    List<Occurrence> result = new ArrayList<>();
    if (startedOn != null) {
      addDayCounts(result, startedOn, from, to);
      addYearCounts(result, startedOn, from, to);
    }
    for (Person person : people) {
      if (person.birthday() != null) {
        dates(person.birthday(), person.birthdayLunar(), true, from, to)
            .forEach(date -> result.add(new Occurrence(AnniversaryType.BIRTHDAY, null,
                person.userId(), person.nickname() + " 생일", date,
                lunarOf(date, person.birthdayLunar()))));
      }
    }
    for (Anniversary custom : customs) {
      dates(custom.getDate(), custom.isLunar(), custom.isRepeatYearly(), from, to)
          .forEach(date -> result.add(new Occurrence(AnniversaryType.CUSTOM, custom.getId(), null,
              custom.getTitle(), date, lunarOf(date, custom.isLunar()))));
    }
    result.sort(ORDER);
    return result;
  }

  private static void addDayCounts(List<Occurrence> result, LocalDate startedOn, LocalDate from,
      LocalDate to) {
    // N일 = 사귄 날 + (N-1)일. from 이후 첫 100의 배수부터 센다
    long daysToFrom = ChronoUnit.DAYS.between(startedOn, from) + 1;
    long first = Math.max(DAY_STEP, (daysToFrom + DAY_STEP - 1) / DAY_STEP * DAY_STEP);
    for (long n = first; ; n += DAY_STEP) {
      LocalDate date = startedOn.plusDays(n - 1);
      if (date.isAfter(to)) {
        return;
      }
      result.add(new Occurrence(AnniversaryType.AUTO, null, null, n + "일", date, null));
    }
  }

  private static void addYearCounts(List<Occurrence> result, LocalDate startedOn, LocalDate from,
      LocalDate to) {
    for (int year = from.getYear(); year <= to.getYear(); year++) {
      int count = year - startedOn.getYear();
      LocalDate date = startedOn.plusYears(count);
      if (count >= 1 && inRange(date, from, to)) {
        result.add(new Occurrence(AnniversaryType.AUTO, null, null, count + "주년", date,
            null));
      }
    }
  }

  private static List<LocalDate> dates(LocalDate origin, boolean lunar, boolean repeatYearly,
      LocalDate from, LocalDate to) {
    if (!repeatYearly) {
      return inRange(origin, from, to) ? List.of(origin) : List.of();
    }
    return lunar ? yearlyLunarDates(origin, from, to) : yearlyDates(origin, from, to);
  }

  private static LunarCalendars.LunarDate lunarOf(LocalDate date, boolean lunar) {
    return lunar ? LunarCalendars.toLunar(date) : null;
  }

  /**
   * 음력으로 매년. 음력 11·12월은 다음 양력 해로 넘어가므로 from 전해의 음력 해부터 본다
   */
  private static List<LocalDate> yearlyLunarDates(LocalDate origin, LocalDate from,
      LocalDate to) {
    List<LocalDate> dates = new ArrayList<>();
    if (inRange(origin, from, to)) {
      dates.add(origin);
    }
    LunarCalendars.LunarDate lunar = LunarCalendars.toLunar(origin);
    int lastYear = Math.min(to.getYear(), LunarCalendars.MAX_YEAR);
    for (int year = Math.max(from.getYear() - 1, lunar.year() + 1); year <= lastYear; year++) {
      LocalDate date = LunarCalendars.toSolar(year, lunar.month(), lunar.day());
      if (inRange(date, from, to)) {
        dates.add(date);
      }
    }
    return dates;
  }

  private static List<LocalDate> yearlyDates(LocalDate origin, LocalDate from, LocalDate to) {
    List<LocalDate> dates = new ArrayList<>();
    for (int year = Math.max(from.getYear(), origin.getYear()); year <= to.getYear(); year++) {
      LocalDate date = origin.withYear(year);
      if (inRange(date, from, to)) {
        dates.add(date);
      }
    }
    return dates;
  }

  private static boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
    return !date.isBefore(from) && !date.isAfter(to);
  }

  /**
   * 생일을 볼 사람
   *
   * @param userId   사용자 번호
   * @param nickname 닉네임
   * @param birthday 생일 (양력 날짜, 없을 수 있음)
   * @param birthdayLunar 생일을 음력으로 챙기는지
   */
  public record Person(Long userId, String nickname, LocalDate birthday, boolean birthdayLunar) {
  }

  /**
   * 기념일 회차
   *
   * @param type   종류
   * @param id     직접 추가한 기념일 번호 (CUSTOM 만)
   * @param userId 생일 주인 (BIRTHDAY 만)
   * @param title  제목
   * @param date   날짜
   * @param lunarDate 음력 날짜 (음력으로 챙길 때만)
   */
  public record Occurrence(AnniversaryType type, Long id, Long userId, String title,
      LocalDate date, LunarCalendars.LunarDate lunarDate) {
  }
}
