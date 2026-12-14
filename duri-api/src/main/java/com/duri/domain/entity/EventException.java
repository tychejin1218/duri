package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 반복 일정의 회차 예외 ("이 일정만" 수정·삭제)
 *
 * <p>{@code originalStartAt} 은 그 회차의 원래 시작이다. 공개 범위와 반복 규칙은 시리즈 값을 따른다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "event_exception")
@Entity
public class EventException extends BaseAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "event_id", nullable = false)
  private Long eventId;

  @Column(name = "original_start_at", nullable = false)
  private Instant originalStartAt;

  @Column(name = "cancelled", nullable = false)
  private boolean cancelled;

  @Column(name = "title", length = 100)
  private String title;

  @Column(name = "description", length = 2000)
  private String description;

  @Column(name = "location", length = 100)
  private String location;

  @Column(name = "all_day")
  private Boolean allDay;

  @Column(name = "start_at")
  private Instant startAt;

  @Column(name = "end_at")
  private Instant endAt;

  @Column(name = "start_date")
  private LocalDate startDate;

  @Column(name = "end_date")
  private LocalDate endDate;

  /**
   * 빈 예외 (값은 {@link #override} 또는 {@link #cancel} 로 채운다)
   *
   * @param eventId         시리즈 일정 번호
   * @param originalStartAt 회차의 원래 시작
   * @return 저장 전 예외
   */
  public static EventException of(Long eventId, Instant originalStartAt) {
    EventException exception = new EventException();
    exception.eventId = eventId;
    exception.originalStartAt = originalStartAt;
    return exception;
  }

  /**
   * 이 회차 값을 바꾼다
   *
   * @param content 내용 (공개 범위는 쓰지 않는다)
   * @param times   시간
   */
  public void override(Event.Content content, Event.Times times) {
    this.cancelled = false;
    this.title = content.title();
    this.description = content.description();
    this.location = content.location();
    this.allDay = times.allDay();
    this.startAt = times.startAt();
    this.endAt = times.endAt();
    this.startDate = times.startDate();
    this.endDate = times.endDate();
  }

  /**
   * 이 회차를 지운다
   */
  public void cancel() {
    this.cancelled = true;
  }

  /**
   * 바뀐 시간
   *
   * @param timezone 시리즈 타임존
   * @return 시간
   */
  public Event.Times times(String timezone) {
    return new Event.Times(Boolean.TRUE.equals(allDay), startAt, endAt, startDate, endDate,
        timezone);
  }
}
