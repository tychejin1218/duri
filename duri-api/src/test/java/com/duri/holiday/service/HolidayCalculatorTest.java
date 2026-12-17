package com.duri.holiday.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.holiday.service.HolidayCalculator.Holiday;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("공휴일 계산 테스트")
class HolidayCalculatorTest {

  private final HolidayCalculator calculator = new HolidayCalculator(List.of());

  private List<String> substitutes(int year) {
    return calculator.holidays(year).stream()
        .filter(holiday -> holiday.name().startsWith("대체공휴일"))
        .map(holiday -> holiday.date().toString().substring(5))
        .toList();
  }

  @ParameterizedTest(name = "{0}년: {1}")
  @CsvSource(nullValues = "-", value = {
      "2014, 09-10",
      "2015, 09-29",
      "2016, 02-10",
      "2017, 01-30 10-06",
      "2018, 05-07 09-26",
      "2019, 05-06",
      "2020, 01-27",
      "2021, 08-16 10-04 10-11",
      "2022, 09-12 10-10",
      "2023, 01-24 05-29",
      "2024, 02-12 05-06",
      "2025, 03-03 05-06 10-08",
      "2026, 03-02 05-25 08-17 10-05",
      "2027, 02-09 05-03 07-19 08-16 10-04 10-11 12-27",
  })
  @DisplayName("실제로 시행되었거나 발표된 대체공휴일과 같다")
  void substitutesMatchOfficialCalendar(int year, String expected) {
    assertThat(substitutes(year)).containsExactly(expected.split(" "));
  }

  @Test
  @DisplayName("2027년 공휴일 전체 (우주항공청 2027년 월력요항)")
  void holidaysOf2027() {
    assertThat(calculator.holidays(2027))
        .extracting(holiday -> holiday.date().toString().substring(5) + " " + holiday.name())
        .containsExactly(
            "01-01 새해",
            "02-06 설날 연휴", "02-07 설날", "02-08 설날 연휴", "02-09 대체공휴일(설날)",
            "03-01 삼일절",
            "05-01 노동절", "05-03 대체공휴일(노동절)", "05-05 어린이날", "05-13 부처님오신날",
            "06-06 현충일",
            "07-17 제헌절", "07-19 대체공휴일(제헌절)",
            "08-15 광복절", "08-16 대체공휴일(광복절)",
            "09-14 추석 연휴", "09-15 추석", "09-16 추석 연휴",
            "10-03 개천절", "10-04 대체공휴일(개천절)", "10-09 한글날", "10-11 대체공휴일(한글날)",
            "12-25 성탄절", "12-27 대체공휴일(성탄절)");
  }

  @Test
  @DisplayName("노동절과 제헌절은 2026년부터 공휴일")
  void laborAndConstitutionDay() {
    assertThat(calculator.holidays(2025)).extracting(Holiday::name)
        .doesNotContain("노동절", "제헌절");
    assertThat(calculator.holidays(2026)).extracting(Holiday::name).contains("노동절", "제헌절");
  }

  @Test
  @DisplayName("평일에 공휴일끼리 겹치면 둘 다 보여주고 대체공휴일은 하루")
  void overlapOnWeekday() {
    // 2028년 추석은 개천절
    assertThat(calculator.holidays(2028)).contains(
        new Holiday(LocalDate.of(2028, 10, 3), "추석"),
        new Holiday(LocalDate.of(2028, 10, 3), "개천절"),
        new Holiday(LocalDate.of(2028, 10, 5), "대체공휴일(추석)"));
    assertThat(substitutes(2028)).containsExactly("10-05");
  }

  @Test
  @DisplayName("목록에 적은 공휴일을 넣고, 대체공휴일은 그 날을 피한다")
  void extraHolidays() {
    HolidayCalculator withExtra = new HolidayCalculator(List.of(
        new Holiday(LocalDate.of(2027, 2, 9), "임시공휴일"),
        new Holiday(LocalDate.of(2028, 4, 12), "국회의원 선거일")));

    assertThat(withExtra.holidays(2027)).contains(
        new Holiday(LocalDate.of(2027, 2, 9), "임시공휴일"),
        new Holiday(LocalDate.of(2027, 2, 10), "대체공휴일(설날)"));
    assertThat(withExtra.holidays(2027)).extracting(Holiday::name)
        .doesNotContain("국회의원 선거일");
  }

  @Test
  @DisplayName("모든 해에 대체공휴일은 주말이 아니고 다른 공휴일과 겹치지 않는다. 범위 밖은 빈 목록")
  void allYears() {
    IntStream.rangeClosed(HolidayCalculator.MIN_YEAR, HolidayCalculator.MAX_YEAR).forEach(year -> {
      List<Holiday> holidays = calculator.holidays(year);
      assertThat(holidays).isSortedAccordingTo((a, b) -> a.date().compareTo(b.date()))
          .allMatch(holiday -> holiday.date().getYear() == year);
      holidays.stream().filter(holiday -> holiday.name().startsWith("대체")).forEach(substitute -> {
        assertThat(substitute.date().getDayOfWeek())
            .isNotIn(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
        assertThat(holidays).filteredOn(h -> h.date().equals(substitute.date())).hasSize(1);
      });
    });
    assertThat(calculator.holidays(2013)).isEmpty();
    assertThat(calculator.holidays(2101)).isEmpty();
  }
}
