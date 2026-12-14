package com.duri.event.service;

import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventException;
import com.duri.domain.entity.RepeatFrequency;
import com.duri.domain.entity.RepeatRule;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 반복 일정의 회차 계산 (매일·매주·매월·매년, 종료 날짜)
 *
 * <p>규칙은 docs/spec.md "반복 일정". 일정 타임존의 시작 날짜·시각을 기준으로 n 번째 회차를 만든다.
 * 그 달에 없는 날(31일, 2월 29일)은 건너뛰고, 시간 일정은 벽시계 시각을 유지한다.
 */
public final class EventRecurrence {

  /** 한 번 계산에서 돌 수 있는 최대 회차 (기간 조회가 62일이라 넉넉하다) */
  private static final int MAX_STEPS = 5000;

  private EventRecurrence() {
  }

  /**
   * 기간과 겹치는 회차 시간 (시작순)
   *
   * @param base 첫 회차 시간
   * @param rule 반복 규칙
   * @param from 기간 시작 (포함, 이 시각에 시작하는 회차 포함)
   * @param to   기간 끝 (미포함)
   * @return 회차 시간 목록
   */
  public static List<Event.Times> between(Event.Times base, RepeatRule rule, Instant from,
      Instant to) {
    ZoneId zone = ZoneId.of(base.timezone());
    LocalDate baseDate = localStartDate(base);
    long lookBackDays = Duration.between(base.startAt(), base.endAt()).toDays() + 2;
    LocalDate searchFrom = from.atZone(zone).toLocalDate().minusDays(lookBackDays);
    long step = Math.max(0, unitsBetween(rule.frequency(), baseDate, searchFrom));
    List<Event.Times> result = new ArrayList<>();
    for (int i = 0; i < MAX_STEPS; i++, step++) {
      Optional<LocalDate> date = shift(baseDate, rule.frequency(), step);
      if (date.isEmpty()) {
        continue;
      }
      if (rule.until() != null && date.get().isAfter(rule.until())) {
        break;
      }
      Event.Times times = moveTo(base, date.get());
      if (!times.startAt().isBefore(to)) {
        break;
      }
      if (times.endAt().isAfter(from) || times.startAt().equals(from)) {
        result.add(times);
      }
    }
    return result;
  }

  /**
   * 원래 시작이 이 시각인 회차
   *
   * @param base     첫 회차 시간
   * @param rule     반복 규칙
   * @param original 회차의 원래 시작
   * @return 회차 시간 (없으면 empty)
   */
  public static Optional<Event.Times> find(Event.Times base, RepeatRule rule, Instant original) {
    return between(base, rule, original, original.plusMillis(1)).stream()
        .filter(times -> times.startAt().equals(original))
        .findFirst();
  }

  /**
   * 마지막 회차가 끝나는 시각 ({@code event.recurrence_end_at})
   *
   * @param base 첫 회차 시간
   * @param rule 반복 규칙 (null 이면 반복 아님)
   * @return 끝 시각 (반복 아님이거나 종료 없음이면 null)
   */
  public static Instant endAt(Event.Times base, RepeatRule rule) {
    if (rule == null || rule.until() == null) {
      return null;
    }
    LocalDate baseDate = localStartDate(base);
    for (long step = unitsBetween(rule.frequency(), baseDate, rule.until()); step >= 0; step--) {
      Optional<LocalDate> date = shift(baseDate, rule.frequency(), step);
      if (date.isPresent() && !date.get().isAfter(rule.until())) {
        return moveTo(base, date.get()).endAt();
      }
    }
    return base.endAt();
  }

  /**
   * 같은 시각·길이로 날짜만 옮긴 시간
   *
   * @param base 기준 시간
   * @param date 새 시작 날짜 (기준 타임존)
   * @return 옮긴 시간
   */
  public static Event.Times moveTo(Event.Times base, LocalDate date) {
    ZoneId zone = ZoneId.of(base.timezone());
    if (base.allDay()) {
      LocalDate end = date.plusDays(ChronoUnit.DAYS.between(base.startDate(), base.endDate()));
      return new Event.Times(true, date.atStartOfDay(zone).toInstant(),
          end.plusDays(1).atStartOfDay(zone).toInstant(), date, end, base.timezone());
    }
    LocalTime time = base.startAt().atZone(zone).toLocalTime();
    Instant start = ZonedDateTime.of(date, time, zone).toInstant();
    return new Event.Times(false, start,
        start.plus(Duration.between(base.startAt(), base.endAt())), null, null, base.timezone());
  }

  /**
   * 시작 날짜 (일정 타임존)
   *
   * @param times 시간
   * @return 시작 날짜
   */
  public static LocalDate localStartDate(Event.Times times) {
    return times.allDay()
        ? times.startDate()
        : times.startAt().atZone(ZoneId.of(times.timezone())).toLocalDate();
  }

  private static Optional<LocalDate> shift(LocalDate base, RepeatFrequency frequency, long step) {
    return switch (frequency) {
      case DAILY -> Optional.of(base.plusDays(step));
      case WEEKLY -> Optional.of(base.plusWeeks(step));
      case MONTHLY -> sameDay(YearMonth.from(base).plusMonths(step), base.getDayOfMonth());
      case YEARLY -> sameDay(YearMonth.from(base).plusYears(step), base.getDayOfMonth());
    };
  }

  private static Optional<LocalDate> sameDay(YearMonth month, int day) {
    return month.isValidDay(day) ? Optional.of(month.atDay(day)) : Optional.empty();
  }

  private static long unitsBetween(RepeatFrequency frequency, LocalDate from, LocalDate to) {
    ChronoUnit unit = switch (frequency) {
      case DAILY -> ChronoUnit.DAYS;
      case WEEKLY -> ChronoUnit.WEEKS;
      case MONTHLY -> ChronoUnit.MONTHS;
      case YEARLY -> ChronoUnit.YEARS;
    };
    return unit.between(from, to);
  }

  /**
   * 응답 하나가 될 회차 (반복 아닌 일정도 같은 모양)
   *
   * @param original    회차의 원래 시작 (반복 아니면 null)
   * @param times       이 회차 시간
   * @param title       제목
   * @param description 메모
   * @param location    장소
   * @param exception   "이 일정만" 바뀐 회차인지
   */
  public record Occurrence(Instant original, Event.Times times, String title, String description,
      String location, boolean exception) {

    /**
     * 반복 아닌 일정
     *
     * @param event 일정
     * @return 회차
     */
    public static Occurrence single(Event event) {
      return new Occurrence(null, event.times(), event.getTitle(), event.getDescription(),
          event.getLocation(), false);
    }

    /**
     * 규칙으로 계산한 회차
     *
     * @param event 시리즈 일정
     * @param times 회차 시간
     * @return 회차
     */
    public static Occurrence of(Event event, Event.Times times) {
      return new Occurrence(times.startAt(), times, event.getTitle(), event.getDescription(),
          event.getLocation(), false);
    }

    /**
     * 값이 바뀐 회차
     *
     * @param event     시리즈 일정
     * @param exception 예외
     * @return 회차
     */
    public static Occurrence of(Event event, EventException exception) {
      return new Occurrence(exception.getOriginalStartAt(), exception.times(event.getTimezone()),
          exception.getTitle(), exception.getDescription(), exception.getLocation(), true);
    }
  }
}
