package com.duri.event.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.duri.domain.entity.Event;
import com.duri.domain.entity.RepeatFrequency;
import com.duri.domain.entity.RepeatRule;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("반복 회차 계산 테스트")
class EventRecurrenceTest {

  private static final String SEOUL = "Asia/Seoul";

  private static Event.Times timed(String zone, String localStart, int hours) {
    Instant start = ZonedDateTime.of(LocalDateTime.parse(localStart), ZoneId.of(zone))
        .toInstant();
    return new Event.Times(false, start, start.plusSeconds(hours * 3600L), null, null, zone);
  }

  private static Event.Times allDay(String startDate, String endDate) {
    LocalDate start = LocalDate.parse(startDate);
    LocalDate end = LocalDate.parse(endDate);
    ZoneId zone = ZoneId.of(SEOUL);
    return new Event.Times(true, start.atStartOfDay(zone).toInstant(),
        end.plusDays(1).atStartOfDay(zone).toInstant(), start, end, SEOUL);
  }

  private static Instant seoul(String localDateTime) {
    return ZonedDateTime.of(LocalDateTime.parse(localDateTime), ZoneId.of(SEOUL))
        .toInstant();
  }

  private static List<LocalDate> dates(List<Event.Times> times) {
    return times.stream().map(EventRecurrence::localStartDate).toList();
  }

  @Test
  @DisplayName("매주 - 기간 안 회차만, 기간 시작에 걸친 회차 포함")
  void weekly_range() {
    Event.Times base = timed(SEOUL, "2026-12-03T19:00", 2);
    RepeatRule rule = new RepeatRule(RepeatFrequency.WEEKLY, null);

    List<Event.Times> result = EventRecurrence.between(base, rule,
        seoul("2026-12-10T20:00"), seoul("2026-12-31T19:00"));

    assertThat(dates(result)).containsExactly(LocalDate.of(2026, 12, 10),
        LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 24));
    assertThat(result.get(0).startAt()).isEqualTo(seoul("2026-12-10T19:00"));
    assertThat(result.get(0).endAt()).isEqualTo(seoul("2026-12-10T21:00"));
  }

  @Test
  @DisplayName("매일 - 종료 날짜 그 날까지 포함")
  void daily_until() {
    Event.Times base = timed(SEOUL, "2026-12-01T07:00", 1);
    RepeatRule rule = new RepeatRule(RepeatFrequency.DAILY, LocalDate.of(2026, 12, 3));

    List<Event.Times> result = EventRecurrence.between(base, rule,
        seoul("2026-11-01T00:00"), seoul("2027-01-01T00:00"));

    assertThat(dates(result)).containsExactly(LocalDate.of(2026, 12, 1),
        LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 3));
    assertThat(EventRecurrence.endAt(base, rule)).isEqualTo(seoul("2026-12-03T08:00"));
  }

  @Test
  @DisplayName("매월 31일 - 31일이 없는 달은 건너뛴다")
  void monthly_skipsMissingDays() {
    Event.Times base = timed(SEOUL, "2027-01-31T12:00", 1);
    RepeatRule rule = new RepeatRule(RepeatFrequency.MONTHLY, null);

    List<Event.Times> result = EventRecurrence.between(base, rule,
        seoul("2027-01-01T00:00"), seoul("2027-06-01T00:00"));

    assertThat(dates(result)).containsExactly(LocalDate.of(2027, 1, 31),
        LocalDate.of(2027, 3, 31), LocalDate.of(2027, 5, 31));
  }

  @Test
  @DisplayName("매년 2월 29일 - 윤년에만, 종료 날짜로 끝 시각 계산")
  void yearly_leapDay() {
    Event.Times base = allDay("2028-02-29", "2028-02-29");
    RepeatRule rule = new RepeatRule(RepeatFrequency.YEARLY, LocalDate.of(2035, 1, 1));

    List<Event.Times> result = EventRecurrence.between(base, rule,
        seoul("2028-01-01T00:00"), seoul("2033-03-01T00:00"));

    assertThat(dates(result)).containsExactly(LocalDate.of(2028, 2, 29),
        LocalDate.of(2032, 2, 29));
    assertThat(EventRecurrence.endAt(base, rule)).isEqualTo(seoul("2032-03-01T00:00"));
  }

  @Test
  @DisplayName("종일 여러 날 - 길이를 유지하고 끝 날짜 포함")
  void allDay_span() {
    Event.Times base = allDay("2026-12-24", "2026-12-25");
    RepeatRule rule = new RepeatRule(RepeatFrequency.YEARLY, null);

    List<Event.Times> result = EventRecurrence.between(base, rule,
        seoul("2027-12-25T00:00"), seoul("2027-12-26T00:00"));

    assertThat(result).hasSize(1);
    assertThat(result.get(0).startDate()).isEqualTo(LocalDate.of(2027, 12, 24));
    assertThat(result.get(0).endDate()).isEqualTo(LocalDate.of(2027, 12, 25));
  }

  @Test
  @DisplayName("서머타임 - 벽시계 시각을 유지한다")
  void daylightSaving_keepsWallClock() {
    String newYork = "America/New_York";
    Event.Times base = timed(newYork, "2027-03-13T09:00", 1);
    RepeatRule rule = new RepeatRule(RepeatFrequency.DAILY, null);

    List<Event.Times> result = EventRecurrence.between(base, rule,
        base.startAt(), base.startAt().plusSeconds(70 * 3600L));

    assertThat(result).extracting(t -> t.startAt().atZone(ZoneId.of(newYork)).getHour())
        .containsExactly(9, 9, 9);
    assertThat(result.get(0).startAt()).isEqualTo(Instant.parse("2027-03-13T14:00:00Z"));
    assertThat(result.get(2).startAt()).isEqualTo(Instant.parse("2027-03-15T13:00:00Z"));
  }

  @Test
  @DisplayName("회차 찾기 - 원래 시작이 맞아야 한다")
  void find() {
    Event.Times base = timed(SEOUL, "2026-12-03T19:00", 2);
    RepeatRule rule = new RepeatRule(RepeatFrequency.WEEKLY, null);

    assertThat(EventRecurrence.find(base, rule, seoul("2027-02-04T19:00"))).isPresent();
    assertThat(EventRecurrence.find(base, rule, seoul("2027-02-04T20:00"))).isEmpty();
    assertThat(EventRecurrence.find(base, rule, seoul("2026-11-26T19:00"))).isEmpty();
    assertThat(EventRecurrence.endAt(base, rule)).isNull();
  }

  @Test
  @DisplayName("규칙 문자열 변환")
  void rrule() {
    RepeatRule rule = new RepeatRule(RepeatFrequency.MONTHLY, LocalDate.of(2027, 3, 1));

    assertThat(rule.toRrule()).isEqualTo("FREQ=MONTHLY;UNTIL=20270301");
    assertThat(RepeatRule.parse("FREQ=MONTHLY;UNTIL=20270301")).isEqualTo(rule);
    assertThat(RepeatRule.parse("FREQ=DAILY"))
        .isEqualTo(new RepeatRule(RepeatFrequency.DAILY, null));
    assertThat(RepeatRule.parse(null)).isNull();
  }
}
