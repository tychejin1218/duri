package com.duri.couple.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("D-day 계산 테스트")
class DdayTest {

  @Test
  @DisplayName("사귄 날 당일이 D+1")
  void ddayOf_firstDay() {
    LocalDate day = LocalDate.of(2026, 12, 3);
    assertThat(CoupleService.ddayOf(day, day)).isEqualTo(1);
  }

  @Test
  @DisplayName("사귄 날로부터 99일 뒤가 D+100")
  void ddayOf_hundredth() {
    LocalDate startedOn = LocalDate.of(2026, 1, 1);
    assertThat(CoupleService.ddayOf(startedOn, startedOn.plusDays(99))).isEqualTo(100);
  }

  @Test
  @DisplayName("사귄 날이 없으면 null")
  void ddayOf_noStartedOn() {
    assertThat(CoupleService.ddayOf(null, LocalDate.of(2026, 12, 3))).isNull();
  }
}
