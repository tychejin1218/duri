package com.duri.anniversary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.duri.common.util.LunarCalendars;
import com.duri.domain.entity.Anniversary;
import com.duri.domain.entity.AnniversaryType;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("기념일 계산 테스트")
class AnniversaryCalculatorTest {

  private static final List<AnniversaryCalculator.Person> NOBODY = List.of();

  private static List<AnniversaryCalculator.Occurrence> calc(LocalDate startedOn,
      List<AnniversaryCalculator.Person> people, List<Anniversary> customs, String from,
      String to) {
    return AnniversaryCalculator.occurrences(startedOn, people, customs, LocalDate.parse(from),
        LocalDate.parse(to));
  }

  @Test
  @DisplayName("100일 단위 - 사귄 날이 1일이라 100일은 사귄 날 + 99일")
  void dayCounts() {
    List<AnniversaryCalculator.Occurrence> result =
        calc(LocalDate.of(2026, 1, 1), NOBODY, List.of(), "2026-01-01", "2026-07-31");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::title,
            AnniversaryCalculator.Occurrence::date)
        .containsExactly(
            tuple("100일", LocalDate.of(2026, 4, 10)),
            tuple("200일", LocalDate.of(2026, 7, 19)));
  }

  @Test
  @DisplayName("기간 중간부터 - from 이후 첫 100의 배수부터, from·to 는 포함")
  void dayCounts_rangeBoundary() {
    List<AnniversaryCalculator.Occurrence> result =
        calc(LocalDate.of(2026, 1, 1), NOBODY, List.of(), "2026-07-19", "2026-10-27");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::title)
        .containsExactly("200일", "300일");
  }

  @Test
  @DisplayName("주년 - 사귄 날 + N년, 2월 29일은 평년에 2월 28일")
  void yearCounts_leapDay() {
    List<AnniversaryCalculator.Occurrence> result =
        calc(LocalDate.of(2024, 2, 29), NOBODY, List.of(), "2025-02-01", "2028-03-01");

    assertThat(result).filteredOn(o -> o.title().endsWith("주년"))
        .extracting(AnniversaryCalculator.Occurrence::title,
            AnniversaryCalculator.Occurrence::date)
        .containsExactly(
            tuple("1주년", LocalDate.of(2025, 2, 28)),
            tuple("2주년", LocalDate.of(2026, 2, 28)),
            tuple("3주년", LocalDate.of(2027, 2, 28)),
            tuple("4주년", LocalDate.of(2028, 2, 29)));
  }

  @Test
  @DisplayName("사귄 날이 없으면 자동 기념일은 없고 생일만")
  void birthdays_withoutStartedOn() {
    List<AnniversaryCalculator.Person> people = List.of(
        new AnniversaryCalculator.Person(1L, "민수", LocalDate.of(1995, 3, 20), false),
        new AnniversaryCalculator.Person(2L, "지은", LocalDate.of(1996, 12, 25), false),
        new AnniversaryCalculator.Person(3L, "없음", null, false));

    List<AnniversaryCalculator.Occurrence> result =
        calc(null, people, List.of(), "2026-01-01", "2026-12-31");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::type,
            AnniversaryCalculator.Occurrence::title, AnniversaryCalculator.Occurrence::userId,
            AnniversaryCalculator.Occurrence::date)
        .containsExactly(
            tuple(AnniversaryType.BIRTHDAY, "민수 생일", 1L, LocalDate.of(2026, 3, 20)),
            tuple(AnniversaryType.BIRTHDAY, "지은 생일", 2L, LocalDate.of(2026, 12, 25)));
  }

  @Test
  @DisplayName("직접 추가 - 반복은 매년, 단발은 그 날만, 원래 날짜 이전 해는 없음")
  void customs() {
    Anniversary yearly = Anniversary.create(1L, 1L, "첫 여행", LocalDate.of(2026, 5, 2), false, true);
    Anniversary once = Anniversary.create(1L, 1L, "콘서트", LocalDate.of(2027, 1, 10), false, false);

    List<AnniversaryCalculator.Occurrence> result =
        calc(null, NOBODY, List.of(yearly, once), "2025-01-01", "2027-12-31");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::title,
            AnniversaryCalculator.Occurrence::date)
        .containsExactly(
            tuple("첫 여행", LocalDate.of(2026, 5, 2)),
            tuple("콘서트", LocalDate.of(2027, 1, 10)),
            tuple("첫 여행", LocalDate.of(2027, 5, 2)));
  }

  @Test
  @DisplayName("같은 날은 AUTO → BIRTHDAY → CUSTOM 순")
  void sameDayOrder() {
    LocalDate startedOn = LocalDate.of(2025, 6, 1);
    List<AnniversaryCalculator.Person> people = List.of(
        new AnniversaryCalculator.Person(1L, "민수", LocalDate.of(1995, 6, 1), false));
    Anniversary custom =
        Anniversary.create(1L, 1L, "사진 찍은 날", LocalDate.of(2026, 6, 1), false, false);

    List<AnniversaryCalculator.Occurrence> result =
        calc(startedOn, people, List.of(custom), "2026-06-01", "2026-06-01");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::type)
        .containsExactly(AnniversaryType.AUTO, AnniversaryType.BIRTHDAY, AnniversaryType.CUSTOM);
  }

  private static List<LocalDate> lunarDates(String origin, boolean repeat, String from,
      String to) {
    Anniversary custom =
        Anniversary.create(1L, 1L, "음력", LocalDate.parse(origin), true, repeat);
    return calc(null, NOBODY, List.of(custom), from, to).stream()
        .map(AnniversaryCalculator.Occurrence::date).toList();
  }

  @Test
  @DisplayName("음력 - 정월대보름은 해마다 양력 날짜가 다르다")
  void lunar_yearly() {
    assertThat(lunarDates("2026-03-03", true, "2025-01-01", "2028-12-31"))
        .containsExactly(LocalDate.of(2026, 3, 3), LocalDate.of(2027, 2, 21),
            LocalDate.of(2028, 2, 10));
  }

  @Test
  @DisplayName("음력 윤달 - 처음 날짜는 그대로, 다음 해부터 평달")
  void lunar_leapMonth() {
    // 2020년 윤4월 8일 → 2021년부터 음력 4월 8일(부처님오신날)
    assertThat(lunarDates("2020-05-30", true, "2020-01-01", "2023-12-31"))
        .containsExactly(LocalDate.of(2020, 5, 30), LocalDate.of(2021, 5, 19),
            LocalDate.of(2022, 5, 8), LocalDate.of(2023, 5, 27));
  }

  @Test
  @DisplayName("음력 12월 30일 - 다음 양력 해로 넘어가고, 30일이 없으면 29일")
  void lunar_lastDayOfYear() {
    assertThat(lunarDates("2024-02-09", true, "2024-01-01", "2027-12-31"))
        .containsExactly(LocalDate.of(2024, 2, 9), LocalDate.of(2025, 1, 28),
            LocalDate.of(2026, 2, 16), LocalDate.of(2027, 2, 6));
    // 연말을 건너 시작하는 기간에서도 지난 음력 해의 날을 찾는다
    assertThat(lunarDates("2024-02-09", true, "2025-01-01", "2025-02-01"))
        .containsExactly(LocalDate.of(2025, 1, 28));
  }

  @Test
  @DisplayName("음력 단발 - 처음 날짜 하루만")
  void lunar_once() {
    assertThat(lunarDates("2026-03-03", false, "2026-01-01", "2027-12-31"))
        .containsExactly(LocalDate.of(2026, 3, 3));
  }

  @Test
  @DisplayName("음력 생일 - 음력 월·일을 함께 주고, 양력 생일은 음력 날짜가 없다")
  void lunar_birthday() {
    List<AnniversaryCalculator.Person> people = List.of(
        // 1995년 추석(음력 8월 15일)
        new AnniversaryCalculator.Person(1L, "민수", LocalDate.of(1995, 9, 9), true),
        new AnniversaryCalculator.Person(2L, "지은", LocalDate.of(1996, 12, 25), false));

    List<AnniversaryCalculator.Occurrence> result =
        calc(null, people, List.of(), "2026-01-01", "2026-12-31");

    assertThat(result).extracting(AnniversaryCalculator.Occurrence::title,
            AnniversaryCalculator.Occurrence::date, AnniversaryCalculator.Occurrence::lunarDate)
        .containsExactly(
            tuple("민수 생일", LocalDate.of(2026, 9, 25),
                new LunarCalendars.LunarDate(2026, 8, 15, false)),
            tuple("지은 생일", LocalDate.of(2026, 12, 25), null));
  }
}
