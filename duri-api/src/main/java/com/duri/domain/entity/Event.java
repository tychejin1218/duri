package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 일정 엔티티
 *
 * <p>모든 일정은 커플에 속하고 {@code ownerId} 는 만든 사람이다. 공개 범위 규칙은 docs/spec.md "공개 범위".
 * 종일 일정은 {@code startDate}·{@code endDate}(끝 포함)가 기준이고 {@code startAt}·{@code endAt} 은 조회용 경계다.
 * 반복 일정은 첫 회차 값을 저장하고 {@code rrule} 로 회차를 계산한다 (docs/spec.md "반복 일정").
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "event")
@Entity
public class Event extends BaseAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "couple_id", nullable = false)
  private Long coupleId;

  @Column(name = "owner_id", nullable = false)
  private Long ownerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "visibility", nullable = false, length = 20)
  private EventVisibility visibility;

  @Column(name = "title", nullable = false, length = 100)
  private String title;

  @Column(name = "description", length = 2000)
  private String description;

  @Column(name = "location", length = 100)
  private String location;

  @Column(name = "all_day", nullable = false)
  private boolean allDay;

  @Column(name = "start_at", nullable = false)
  private Instant startAt;

  @Column(name = "end_at", nullable = false)
  private Instant endAt;

  @Column(name = "start_date")
  private LocalDate startDate;

  @Column(name = "end_date")
  private LocalDate endDate;

  @Column(name = "timezone", nullable = false, length = 50)
  private String timezone;

  @Column(name = "rrule", length = 100)
  private String rrule;

  @Column(name = "recurrence_end_at")
  private Instant recurrenceEndAt;

  @Column(name = "exception_revision", nullable = false)
  private int exceptionRevision;

  @Version
  @Column(name = "version", nullable = false)
  private Long version;

  /**
   * 일정 생성
   *
   * @param coupleId 커플 번호
   * @param ownerId  만든 사람
   * @param content  내용
   * @param times    시간
   * @return 저장 전 일정
   */
  public static Event create(Long coupleId, Long ownerId, Content content, Times times) {
    Event event = new Event();
    event.coupleId = coupleId;
    event.ownerId = ownerId;
    event.apply(content, times);
    return event;
  }

  /**
   * 내용·시간 수정
   *
   * @param content 내용
   * @param times   시간
   */
  public void update(Content content, Times times) {
    apply(content, times);
  }

  /**
   * 반복 규칙 변경
   *
   * @param rule            규칙 (null 이면 반복 안 함)
   * @param recurrenceEndAt 마지막 회차가 끝나는 시각 (종료 없음이면 null)
   */
  public void changeRepeat(RepeatRule rule, Instant recurrenceEndAt) {
    Optional<RepeatRule> repeat = Optional.ofNullable(rule);
    this.rrule = repeat.map(RepeatRule::toRrule).orElse(null);
    this.recurrenceEndAt = repeat.map(r -> recurrenceEndAt).orElse(null);
  }

  /**
   * "이 일정만" 수정·삭제를 기록해 시리즈 version 을 올린다
   */
  public void touchExceptions() {
    this.exceptionRevision++;
  }

  /**
   * 반복 일정인지
   *
   * @return 반복이면 true
   */
  public boolean isRecurring() {
    return rrule != null;
  }

  /**
   * 반복 규칙
   *
   * @return 규칙 (반복 아니면 null)
   */
  public RepeatRule getRepeat() {
    return RepeatRule.parse(rrule);
  }

  /**
   * 저장된 시간 (반복이면 첫 회차)
   *
   * @return 시간
   */
  public Times times() {
    return new Times(allDay, startAt, endAt, startDate, endDate, timezone);
  }

  private void apply(Content content, Times times) {
    this.visibility = content.visibility();
    this.title = content.title();
    this.description = content.description();
    this.location = content.location();
    this.allDay = times.allDay();
    this.startAt = times.startAt();
    this.endAt = times.endAt();
    this.startDate = times.startDate();
    this.endDate = times.endDate();
    this.timezone = times.timezone();
  }

  /**
   * 만든 사람인지
   *
   * @param userId 사용자 번호
   * @return 만든 사람이면 true
   */
  public boolean isOwnedBy(Long userId) {
    return ownerId.equals(userId);
  }

  /**
   * 이 사용자에게 보이는지 (같은 커플 구성원 기준)
   *
   * @param userId 사용자 번호
   * @return 보이면 true
   */
  public boolean isVisibleTo(Long userId) {
    return isOwnedBy(userId) || visibility != EventVisibility.PRIVATE;
  }

  /**
   * 이 사용자가 고치거나 지울 수 있는지 (같은 커플 구성원 기준)
   *
   * @param userId 사용자 번호
   * @return 가능하면 true
   */
  public boolean isEditableBy(Long userId) {
    return isOwnedBy(userId) || visibility == EventVisibility.SHARED;
  }

  /**
   * 상대에게 시간만 보여야 하는지
   *
   * @param userId 보는 사용자 번호
   * @return 제목·장소·메모를 가려야 하면 true
   */
  public boolean isBusyFor(Long userId) {
    return !isOwnedBy(userId) && visibility == EventVisibility.BUSY;
  }

  /**
   * 일정 내용
   *
   * @param visibility  공개 범위
   * @param title       제목
   * @param description 메모
   * @param location    장소
   */
  public record Content(EventVisibility visibility, String title, String description,
      String location) {
  }

  /**
   * 일정 시간 (정규화된 값)
   *
   * @param allDay    종일 여부
   * @param startAt   시작 (UTC)
   * @param endAt     끝 (UTC, 종일은 끝 다음날 0시)
   * @param startDate 종일 시작일
   * @param endDate   종일 끝 날짜 (포함)
   * @param timezone  일정 타임존
   */
  public record Times(boolean allDay, Instant startAt, Instant endAt, LocalDate startDate,
      LocalDate endDate, String timezone) {
  }
}
