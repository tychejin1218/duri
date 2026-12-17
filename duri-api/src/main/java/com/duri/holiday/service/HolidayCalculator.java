package com.duri.holiday.service;

import com.duri.common.util.LunarCalendars;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 한국 공휴일과 대체공휴일 계산 (관공서의 공휴일에 관한 규정, docs/spec.md "공휴일")
 */
public class HolidayCalculator {

  /** 지원하는 해 (포함). 2014년은 대체공휴일이 처음 적용된 해 */
  public static final int MIN_YEAR = 2014;
  public static final int MAX_YEAR = LunarCalendars.MAX_YEAR;

  /** 대체공휴일이 국경일로 넓어진 해 */
  private static final int NATIONAL_DAY_SUBSTITUTE_YEAR = 2021;
  /** 부처님오신날·성탄절로 넓어진 해 */
  private static final int RELIGIOUS_DAY_SUBSTITUTE_YEAR = 2023;
  /** 노동절·제헌절이 공휴일이 된 해 */
  private static final int LABOR_AND_CONSTITUTION_YEAR = 2026;

  private final List<Holiday> extra;

  /**
   * 생성자
   *
   * @param extra 규칙으로 계산할 수 없는 공휴일 (선거일·임시공휴일)
   */
  public HolidayCalculator(List<Holiday> extra) {
    this.extra = List.copyOf(extra);
  }

  /**
   * 한 해의 공휴일
   *
   * @param year 양력 해
   * @return 날짜순 공휴일. 같은 날 둘이면 둘 다. 지원하지 않는 해면 빈 목록
   */
  public List<Holiday> holidays(int year) {
    if (year < MIN_YEAR || year > MAX_YEAR) {
      return List.of();
    }
    List<Rule> rules = rules(year);
    return Stream.concat(
            rules.stream().map(rule -> new Holiday(rule.date(), rule.name())),
            substitutes(rules).stream())
        .sorted(Comparator.comparing(Holiday::date))
        .toList();
  }

  private List<Rule> rules(int year) {
    List<Rule> rules = new ArrayList<>();
    final Substitute national = since(year, NATIONAL_DAY_SUBSTITUTE_YEAR);
    final Substitute religious = since(year, RELIGIOUS_DAY_SUBSTITUTE_YEAR);

    rules.add(new Rule(LocalDate.of(year, 1, 1), "새해", Substitute.NONE));
    addLunarFestival(rules, LunarCalendars.toSolar(year, 1, 1), "설날");
    rules.add(new Rule(LocalDate.of(year, 3, 1), "삼일절", national));
    rules.add(new Rule(LocalDate.of(year, 5, 5), "어린이날", Substitute.WEEKEND));
    rules.add(new Rule(LunarCalendars.toSolar(year, 4, 8), "부처님오신날", religious));
    rules.add(new Rule(LocalDate.of(year, 6, 6), "현충일", Substitute.NONE));
    rules.add(new Rule(LocalDate.of(year, 8, 15), "광복절", national));
    addLunarFestival(rules, LunarCalendars.toSolar(year, 8, 15), "추석");
    rules.add(new Rule(LocalDate.of(year, 10, 3), "개천절", national));
    rules.add(new Rule(LocalDate.of(year, 10, 9), "한글날", national));
    rules.add(new Rule(LocalDate.of(year, 12, 25), "성탄절", religious));
    if (year >= LABOR_AND_CONSTITUTION_YEAR) {
      rules.add(new Rule(LocalDate.of(year, 5, 1), "노동절", Substitute.WEEKEND));
      rules.add(new Rule(LocalDate.of(year, 7, 17), "제헌절", Substitute.WEEKEND));
    }
    extra.stream()
        .filter(holiday -> holiday.date().getYear() == year)
        .forEach(holiday ->
            rules.add(new Rule(holiday.date(), holiday.name(), Substitute.NONE)));
    return rules;
  }

  private static void addLunarFestival(List<Rule> rules, LocalDate day, String name) {
    String eve = name + " 연휴";
    rules.add(new Rule(day.minusDays(1), eve, name, Substitute.SUNDAY));
    rules.add(new Rule(day, name, Substitute.SUNDAY));
    rules.add(new Rule(day.plusDays(1), eve, name, Substitute.SUNDAY));
  }

  private static Substitute since(int year, int firstYear) {
    return year >= firstYear ? Substitute.WEEKEND : Substitute.NONE;
  }

  /** 겹친 날마다 그 뒤 첫 번째 "주말도 공휴일도 아닌 날"을 대체공휴일로 */
  private static List<Holiday> substitutes(List<Rule> rules) {
    Map<LocalDate, List<Rule>> byDate = rules.stream()
        .collect(Collectors.groupingBy(Rule::date, TreeMap::new, Collectors.toList()));
    Set<LocalDate> taken = new HashSet<>(byDate.keySet());
    List<Holiday> substitutes = new ArrayList<>();
    byDate.forEach((date, sameDay) -> lost(date, sameDay).forEach(rule -> {
      LocalDate next = date.plusDays(1);
      while (isWeekend(next) || taken.contains(next)) {
        next = next.plusDays(1);
      }
      taken.add(next);
      substitutes.add(new Holiday(next, "대체공휴일(" + rule.family() + ")"));
    }));
    return substitutes;
  }

  /** 그 날 겹쳐서 대체공휴일이 필요한 공휴일. 평일에 공휴일끼리 겹치면 하루만 */
  private static List<Rule> lost(LocalDate date, List<Rule> sameDay) {
    if (isWeekend(date)) {
      return sameDay.stream().filter(rule -> rule.substitute().covers(date)).toList();
    }
    if (sameDay.size() == 1) {
      return List.of();
    }
    return sameDay.stream().filter(rule -> rule.substitute() != Substitute.NONE).limit(1).toList();
  }

  private static boolean isWeekend(LocalDate date) {
    return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
  }

  /** 주말과 겹칠 때 대체공휴일을 주는 범위 */
  private enum Substitute {
    NONE, SUNDAY, WEEKEND;

    private boolean covers(LocalDate weekend) {
      return this == WEEKEND || this == SUNDAY && weekend.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
  }

  /** family 는 대체공휴일 이름에 쓰는 공휴일 이름 (설날 연휴 → 설날) */
  private record Rule(LocalDate date, String name, String family, Substitute substitute) {

    private Rule(LocalDate date, String name, Substitute substitute) {
      this(date, name, name, substitute);
    }
  }

  /**
   * 공휴일
   *
   * @param date 날짜
   * @param name 이름
   */
  public record Holiday(LocalDate date, String name) {
  }
}
