package com.duri.event.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventComment;
import com.duri.domain.entity.EventException;
import com.duri.domain.entity.RepeatRule;
import com.duri.domain.repository.EventCommentRepository;
import com.duri.domain.repository.EventExceptionRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.event.dto.EventDto;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 일정 저장·수정·삭제의 범위별 처리 (이 일정만 / 이후 일정 모두 / 전체)
 *
 * <p>권한·버전 검사는 {@link EventService} 가 끝낸 뒤 호출한다. 규칙은 docs/spec.md "반복 일정".
 */
@Component
@RequiredArgsConstructor
class EventEditor {

  private final EventRepository eventRepository;
  private final EventExceptionRepository eventExceptionRepository;
  private final EventCommentRepository eventCommentRepository;

  /**
   * 새 일정 (반복 규칙 포함) 저장
   *
   * @param coupleId 커플 번호
   * @param ownerId  만든 사람
   * @param values   내용·시간·반복
   * @return 저장한 일정
   */
  Event insert(Long coupleId, Long ownerId, EventDto.CreateRequest values) {
    Event.Times times = EventTimes.of(values);
    RepeatRule rule = ruleOf(values);
    validateRule(times, rule);
    Event event = Event.create(coupleId, ownerId, contentOf(values), times);
    event.changeRepeat(rule, EventRecurrence.endAt(times, rule));
    return eventRepository.saveAndFlush(event);
  }

  /**
   * 이 회차만 수정 (예외 기록). 반복 규칙·공개 범위는 바꿀 수 없다
   *
   * @param event      시리즈
   * @param occurrence 고칠 회차
   * @param values     새 값
   * @return 바뀐 회차
   */
  EventRecurrence.Occurrence updateThis(Event event, EventRecurrence.Occurrence occurrence,
      EventDto.CreateRequest values) {
    if (!Objects.equals(ruleOf(values), event.getRepeat())
        || values.visibility() != event.getVisibility()) {
      throw new ApiException(ApiStatus.EVENT_SCOPE_INVALID);
    }
    EventException exception = exceptionOf(event, occurrence.original());
    exception.override(contentOf(values), EventTimes.of(values));
    eventExceptionRepository.save(exception);
    event.touchExceptions();
    eventRepository.saveAndFlush(event);
    return EventRecurrence.Occurrence.of(event, exception);
  }

  /**
   * 이 회차와 이후 수정: 기존 시리즈를 전날까지로 자르고 새 시리즈를 만든다
   *
   * @param event      시리즈
   * @param occurrence 고칠 회차 (첫 회차가 아니어야 한다)
   * @param values     새 값
   * @return 새로 만든 일정
   */
  Event updateFollowing(Event event, EventRecurrence.Occurrence occurrence,
      EventDto.CreateRequest values) {
    Event.Times times = EventTimes.of(values);
    RepeatRule rule = ruleOf(values);
    validateRule(times, rule);
    truncateBefore(event, occurrence.original());
    Event next = Event.create(event.getCoupleId(), event.getOwnerId(), contentOf(values), times);
    next.changeRepeat(rule, EventRecurrence.endAt(times, rule));
    Event saved = eventRepository.saveAndFlush(next);
    // 자른 회차 이후 댓글은 새 시리즈의 같은 순번 회차로 (시작이 바뀐 만큼 민다)
    carryComments(eventCommentRepository.findAllByEventIdAndOccurrenceStartAtGreaterThanEqual(
            event.getId(), occurrence.original()), saved,
        Duration.between(occurrence.original(), times.startAt()), occurrence.original());
    return saved;
  }

  /**
   * 전체 수정: 편집한 회차의 날짜 변화만큼 시리즈 시작을 옮긴다. 시각·규칙이 바뀌면 예외를 지운다
   *
   * @param event      시리즈 (반복 아닌 일정도 가능)
   * @param occurrence 편집한 회차
   * @param values     새 값
   * @return 수정한 일정
   */
  Event updateAll(Event event, EventRecurrence.Occurrence occurrence,
      EventDto.CreateRequest values) {
    Event.Times edited = EventTimes.of(values);
    RepeatRule rule = ruleOf(values);
    Event.Times times = rule == null ? edited : seriesTimes(event, occurrence.times(), edited);
    validateRule(times, rule);
    Event.Times oldTimes = event.times();
    RepeatRule oldRule = event.getRepeat();
    event.update(contentOf(values), times);
    event.changeRepeat(rule, EventRecurrence.endAt(times, rule));
    if (oldRule != null && (!oldTimes.equals(times) || !Objects.equals(oldRule, rule))) {
      eventExceptionRepository.deleteAllByEventId(event.getId());
    }
    if (oldRule != null || rule != null) {
      // 반복이던 일정은 시작이 옮겨진 만큼 회차 키를 밀고, 반복으로 바꾼 일정의 댓글은 첫 회차로 간다
      Instant from = oldRule == null ? times.startAt() : oldTimes.startAt();
      Duration shift = oldRule == null ? Duration.ZERO : Duration.between(from, times.startAt());
      carryComments(eventCommentRepository.findAllByEventId(event.getId()), event, shift,
          occurrence.original());
    }
    return eventRepository.saveAndFlush(event);
  }

  /**
   * 이 회차만 삭제 (취소 예외)
   *
   * @param event      시리즈
   * @param occurrence 지울 회차
   */
  void deleteThis(Event event, EventRecurrence.Occurrence occurrence) {
    EventException exception = exceptionOf(event, occurrence.original());
    exception.cancel();
    eventExceptionRepository.save(exception);
    event.touchExceptions();
    eventRepository.saveAndFlush(event);
  }

  /**
   * 이 회차와 이후 삭제 (첫 회차면 전체 삭제)
   *
   * @param event      시리즈
   * @param occurrence 지울 첫 회차
   */
  void deleteFollowing(Event event, EventRecurrence.Occurrence occurrence) {
    if (occurrence.original().equals(event.getStartAt())) {
      event.softDelete();
      return;
    }
    truncateBefore(event, occurrence.original());
    eventRepository.saveAndFlush(event);
  }

  private void truncateBefore(Event event, Instant original) {
    LocalDate until = original.atZone(ZoneId.of(event.getTimezone())).toLocalDate().minusDays(1);
    RepeatRule cut = new RepeatRule(event.getRepeat().frequency(), until);
    event.changeRepeat(cut, EventRecurrence.endAt(event.times(), cut));
    eventExceptionRepository.deleteFrom(event.getId(), original);
  }

  /**
   * 댓글의 회차 키를 따라 옮긴다. 대상이 반복 아닌 일정이면 편집한 회차 댓글만 남긴다
   *
   * @param comments 옮길 댓글
   * @param target   옮겨 갈 일정
   * @param shift    회차 키를 밀 길이
   * @param edited   편집한 회차의 원래 시작
   */
  private static void carryComments(List<EventComment> comments, Event target, Duration shift,
      Instant edited) {
    for (EventComment comment : comments) {
      Instant key = comment.getOccurrenceStartAt();
      if (target.isRecurring()) {
        comment.moveTo(target.getId(), key == null ? target.getStartAt() : key.plus(shift));
      } else if (key == null || key.equals(edited)) {
        comment.moveTo(target.getId(), null);
      } else {
        comment.softDelete();
      }
    }
  }

  private EventException exceptionOf(Event event, Instant original) {
    return eventExceptionRepository.findByEventIdAndOriginalStartAt(event.getId(), original)
        .orElseGet(() -> EventException.of(event.getId(), original));
  }

  private static Event.Times seriesTimes(Event event, Event.Times before, Event.Times after) {
    long dayShift = ChronoUnit.DAYS.between(EventRecurrence.localStartDate(before),
        EventRecurrence.localStartDate(after));
    LocalDate seriesDate = EventRecurrence.localStartDate(event.times()).plusDays(dayShift);
    return EventRecurrence.moveTo(after, seriesDate);
  }

  private static void validateRule(Event.Times times, RepeatRule rule) {
    if (rule != null && rule.until() != null
        && rule.until().isBefore(EventRecurrence.localStartDate(times))) {
      throw new ApiException(ApiStatus.EVENT_REPEAT_INVALID);
    }
  }

  private static RepeatRule ruleOf(EventDto.CreateRequest values) {
    return values.repeat() == null ? null : values.repeat().toRule();
  }

  /**
   * 요청의 내용 값 정리 (앞뒤 공백 제거, 빈 문자열은 null)
   *
   * @param request 요청
   * @return 내용
   */
  static Event.Content contentOf(EventDto.CreateRequest request) {
    return new Event.Content(request.visibility(), request.title().strip(),
        blankToNull(request.description()), blankToNull(request.location()));
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
