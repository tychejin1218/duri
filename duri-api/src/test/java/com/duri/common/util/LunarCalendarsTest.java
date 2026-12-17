package com.duri.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.common.util.LunarCalendars.LunarDate;
import com.duri.common.util.LunarCalendars.LunarMonth;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("한국 음력 변환 테스트")
class LunarCalendarsTest {

  @ParameterizedTest(name = "{0} = 음력 {1}-{2}-{3} 윤달 {4}")
  @CsvSource({
      // 설날 (2028년은 중국 음력과 하루 다르다)
      "2024-02-10, 2024, 1, 1, false",
      "2025-01-29, 2025, 1, 1, false",
      "2026-02-17, 2026, 1, 1, false",
      "2027-02-07, 2027, 1, 1, false",
      "2028-01-27, 2028, 1, 1, false",
      // 추석
      "2025-10-06, 2025, 8, 15, false",
      "2026-09-25, 2026, 8, 15, false",
      "2027-09-15, 2027, 8, 15, false",
      "2028-10-03, 2028, 8, 15, false",
      // 윤달 1일
      "2020-05-23, 2020, 4, 1, true",
      "2023-03-22, 2023, 2, 1, true",
      "2025-07-25, 2025, 6, 1, true",
      // 섣달그믐은 양력으로 해가 바뀌어도 지난 음력 해
      "2024-02-09, 2023, 12, 30, false",
      "2025-01-28, 2024, 12, 29, false"})
  void toLunar(LocalDate solar, int year, int month, int day, boolean leap) {
    assertThat(LunarCalendars.toLunar(solar)).isEqualTo(new LunarDate(year, month, day, leap));
  }

  @Test
  @DisplayName("달 목록 - 2025년은 윤6월까지 13달, 2026년은 12달")
  void months() {
    List<LunarMonth> months = LunarCalendars.months(2025);

    assertThat(months).hasSize(13);
    assertThat(months.get(0).startDate()).isEqualTo("2025-01-29");
    assertThat(months.get(6)).isEqualTo(
        new LunarMonth(6, true, 29, LocalDate.of(2025, 7, 25)));
    assertThat(months).filteredOn(LunarMonth::leap).hasSize(1);
    assertThat(LunarCalendars.months(2026)).hasSize(12);
  }

  @Test
  @DisplayName("모든 지원 해 - 달이 빈틈없이 이어지고 다시 음력으로 바꿔도 같다")
  void months_everyYear() {
    LocalDate expected = LunarCalendars.months(LunarCalendars.MIN_YEAR).get(0).startDate();
    for (int year = LunarCalendars.MIN_YEAR; year <= LunarCalendars.MAX_YEAR; year++) {
      List<LunarMonth> months = LunarCalendars.months(year);
      assertThat(months).hasSizeBetween(12, 13);
      for (LunarMonth month : months) {
        assertThat(month.startDate()).isEqualTo(expected);
        assertThat(LunarCalendars.toLunar(expected.plusDays(month.days() - 1L))).isEqualTo(
            new LunarDate(year, month.month(), month.days(), month.leap()));
        expected = expected.plusDays(month.days());
      }
      assertThat(months).filteredOn(m -> !m.leap()).extracting(LunarMonth::month)
          .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
    }
  }

  @Test
  @DisplayName("지원 범위 - 음력 1900년 설날부터 음력 2100년 섣달그믐까지")
  void isSupported() {
    LocalDate first = LunarCalendars.months(LunarCalendars.MIN_YEAR).get(0).startDate();
    LunarMonth last = LunarCalendars.months(LunarCalendars.MAX_YEAR).getLast();
    LocalDate end = last.startDate().plusDays(last.days() - 1L);

    assertThat(LunarCalendars.isSupported(first)).isTrue();
    assertThat(LunarCalendars.isSupported(first.minusDays(1))).isFalse();
    assertThat(LunarCalendars.isSupported(end)).isTrue();
    assertThat(LunarCalendars.isSupported(end.plusDays(1))).isFalse();
  }
}
