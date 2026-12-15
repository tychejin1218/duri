package com.duri.event.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventException;
import com.duri.domain.entity.EventScope;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventExceptionRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.event.dto.EventDto;
import com.duri.event.repository.EventQueryRepository;
import com.duri.realtime.RealtimeType;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일정 서비스
 *
 * <p>공개 범위는 항상 여기서 적용한다 (docs/spec.md "공개 범위"). 다른 커플의 일정과 상대의 PRIVATE 일정은
 * 존재 자체를 숨기려고 404 로 응답한다. 반복 일정은 조회 기간 안의 회차로 펼친다 (docs/spec.md "반복 일정").
 */
@Service
@RequiredArgsConstructor
public class EventService {

  /** 기간 조회 최대 길이 (월간 화면 6주 + 여유) */
  static final Duration MAX_RANGE = Duration.ofDays(62);

  private static final Comparator<EventDto.EventResponse> ORDER = Comparator
      .comparing(EventDto.EventResponse::allDay).reversed()
      .thenComparing(EventDto.EventResponse::startAt)
      .thenComparing(EventDto.EventResponse::id);

  private final EventRepository eventRepository;
  private final EventExceptionRepository eventExceptionRepository;
  private final EventQueryRepository eventQueryRepository;
  private final CoupleRepository coupleRepository;
  private final EventEditor eventEditor;
  private final EventAudience eventAudience;

  /**
   * 기간과 겹치는 일정 목록 (반복 일정은 회차마다 하나씩)
   *
   * @param userId 사용자 번호
   * @param from   기간 시작 (포함)
   * @param to     기간 끝 (미포함)
   * @return 일정 목록 (공개 범위 적용)
   */
  @Transactional(readOnly = true)
  public List<EventDto.EventResponse> getEventList(Long userId, Instant from, Instant to) {
    if (!to.isAfter(from) || Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
      throw new ApiException(ApiStatus.EVENT_RANGE_INVALID);
    }
    Couple couple = findActiveCouple(userId);
    List<Event> events = eventQueryRepository.selectEventList(couple.getId(), userId, from, to);
    List<Long> recurringIds = events.stream().filter(Event::isRecurring).map(Event::getId).toList();
    Map<Long, List<EventException>> exceptions = recurringIds.isEmpty()
        ? Map.of()
        : eventExceptionRepository.findAllByEventIdIn(recurringIds).stream()
            .collect(Collectors.groupingBy(EventException::getEventId));
    List<EventDto.EventResponse> result = new ArrayList<>();
    for (Event event : events) {
      List<EventRecurrence.Occurrence> occurrences = event.isRecurring()
          ? expand(event, exceptions.getOrDefault(event.getId(), List.of()), from, to)
          : List.of(EventRecurrence.Occurrence.single(event));
      occurrences.forEach(o -> result.add(EventDto.EventResponse.of(event, o, userId)));
    }
    result.sort(ORDER);
    return result;
  }

  /**
   * 일정 상세
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 일정 회차의 원래 시작 (없으면 첫 회차, 반복 아니면 무시)
   * @return 일정
   */
  @Transactional(readOnly = true)
  public EventDto.EventResponse getEvent(Long userId, Long eventId, Instant occurrence) {
    Event event = findVisibleEvent(findActiveCouple(userId), userId, eventId);
    return EventDto.EventResponse.of(event, occurrenceOf(event, occurrence), userId);
  }

  /**
   * 일정 생성
   *
   * @param userId  사용자 번호
   * @param request 내용·시간·반복
   * @return 만든 일정 (반복이면 첫 회차)
   */
  @Transactional
  public EventDto.EventResponse insertEvent(Long userId, EventDto.CreateRequest request) {
    Couple couple = findActiveCouple(userId);
    Event event = eventEditor.insert(couple.getId(), userId, request);
    eventAudience.notifyEvent(RealtimeType.EVENT_CREATED, couple, event, event.getVisibility(), userId);
    return EventDto.EventResponse.of(event, firstOccurrence(event), userId);
  }

  /**
   * 일정 수정
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param scope      반복 일정 수정 범위 (없으면 전체, 반복 아니면 무시)
   * @param occurrence 반복 일정에서 편집한 회차의 원래 시작
   * @param request    전체 값과 읽어 온 버전
   * @return 수정된 일정 (이 일정만이면 그 회차, 아니면 시리즈 첫 회차)
   * @throws ApiException 수정 권한이 없거나 상대가 공개 범위를 바꾸면 {@link ApiStatus#EVENT_FORBIDDEN},
   *                      버전이 다르면 {@link ApiStatus#RESOURCE_CONFLICT}
   */
  @Transactional
  public EventDto.EventResponse updateEvent(Long userId, Long eventId, EventScope scope,
      Instant occurrence, EventDto.UpdateRequest request) {
    Couple couple = findActiveCouple(userId);
    Event event = findVisibleEvent(couple, userId, eventId);
    if (!event.isEditableBy(userId)
        || !event.isOwnedBy(userId) && request.visibility() != event.getVisibility()) {
      throw new ApiException(ApiStatus.EVENT_FORBIDDEN);
    }
    if (!event.getVersion().equals(request.version())) {
      throw new ApiException(ApiStatus.RESOURCE_CONFLICT);
    }
    EventDto.CreateRequest values = request.toCreateRequest();
    EventRecurrence.Occurrence target = occurrenceOf(event, occurrence);
    EventScope effective = scopeOf(event, scope, target);
    EventVisibility before = event.getVisibility();
    if (effective == EventScope.THIS) {
      EventDto.EventResponse response = EventDto.EventResponse.of(event,
          eventEditor.updateThis(event, target, values), userId);
      eventAudience.notifyEvent(RealtimeType.EVENT_UPDATED, couple, event, before, userId);
      return response;
    }
    Event saved = effective == EventScope.FOLLOWING
        ? eventEditor.updateFollowing(event, target, values)
        : eventEditor.updateAll(event, target, values);
    eventAudience.notifyEvent(RealtimeType.EVENT_UPDATED, couple, saved, before, userId);
    return EventDto.EventResponse.of(saved, firstOccurrence(saved), userId);
  }

  /**
   * 일정 삭제 (시리즈 전체는 논리 삭제)
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param scope      반복 일정 삭제 범위 (없으면 전체, 반복 아니면 무시)
   * @param occurrence 반복 일정에서 지울 회차의 원래 시작
   */
  @Transactional
  public void deleteEvent(Long userId, Long eventId, EventScope scope, Instant occurrence) {
    Couple couple = findActiveCouple(userId);
    Event event = findVisibleEvent(couple, userId, eventId);
    if (!event.isEditableBy(userId)) {
      throw new ApiException(ApiStatus.EVENT_FORBIDDEN);
    }
    EventRecurrence.Occurrence target = occurrenceOf(event, occurrence);
    EventScope effective = scopeOf(event, scope, target);
    if (effective == EventScope.THIS) {
      eventEditor.deleteThis(event, target);
    } else if (effective == EventScope.FOLLOWING) {
      eventEditor.deleteFollowing(event, target);
    } else {
      event.softDelete();
    }
    eventAudience.notifyDeleted(effective, couple, event, userId);
  }

  /**
   * 댓글을 볼·쓸 회차 확인. 내용이 보이는 사람만 (docs/spec.md "댓글")
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 일정 회차의 원래 시작 (없으면 첫 회차, 반복 아니면 무시)
   * @return 댓글의 회차 키 (반복 아니면 null)
   * @throws ApiException 상대의 바쁨 일정이면 {@link ApiStatus#COMMENT_FORBIDDEN}, 못 보는 일정이면
   *                      {@link ApiStatus#EVENT_NOT_FOUND}, 없는 회차면
   *                      {@link ApiStatus#EVENT_OCCURRENCE_NOT_FOUND}
   */
  @Transactional(readOnly = true)
  public Instant getCommentKey(Long userId, Long eventId, Instant occurrence) {
    Event event = findVisibleEvent(findActiveCouple(userId), userId, eventId);
    if (event.isBusyFor(userId)) {
      throw new ApiException(ApiStatus.COMMENT_FORBIDDEN);
    }
    return event.isRecurring() ? occurrenceOf(event, occurrence).original() : null;
  }

  private static EventScope scopeOf(Event event, EventScope scope,
      EventRecurrence.Occurrence target) {
    if (!event.isRecurring() || scope == null) {
      return EventScope.ALL;
    }
    if (scope == EventScope.FOLLOWING && target.original().equals(event.getStartAt())) {
      return EventScope.ALL;
    }
    return scope;
  }

  private List<EventRecurrence.Occurrence> expand(Event event, List<EventException> exceptions,
      Instant from, Instant to) {
    Map<Instant, EventException> byOriginal = exceptions.stream()
        .collect(Collectors.toMap(EventException::getOriginalStartAt, Function.identity()));
    List<EventRecurrence.Occurrence> result = new ArrayList<>();
    for (Event.Times times : EventRecurrence.between(event.times(), event.getRepeat(), from, to)) {
      if (!byOriginal.containsKey(times.startAt())) {
        result.add(EventRecurrence.Occurrence.of(event, times));
      }
    }
    for (EventException exception : exceptions) {
      if (!exception.isCancelled() && exception.getStartAt().isBefore(to)
          && exception.getEndAt().isAfter(from)) {
        result.add(EventRecurrence.Occurrence.of(event, exception));
      }
    }
    return result;
  }

  private EventRecurrence.Occurrence occurrenceOf(Event event, Instant occurrence) {
    if (!event.isRecurring()) {
      return EventRecurrence.Occurrence.single(event);
    }
    Instant original = occurrence == null ? event.getStartAt() : occurrence;
    return eventExceptionRepository.findByEventIdAndOriginalStartAt(event.getId(), original)
        .map(exception -> {
          if (exception.isCancelled()) {
            throw new ApiException(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND);
          }
          return EventRecurrence.Occurrence.of(event, exception);
        })
        .or(() -> EventRecurrence.find(event.times(), event.getRepeat(), original)
            .map(times -> EventRecurrence.Occurrence.of(event, times)))
        .orElseThrow(() -> new ApiException(ApiStatus.EVENT_OCCURRENCE_NOT_FOUND));
  }

  private static EventRecurrence.Occurrence firstOccurrence(Event event) {
    return event.isRecurring()
        ? EventRecurrence.Occurrence.of(event, event.times())
        : EventRecurrence.Occurrence.single(event);
  }

  private Couple findActiveCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }

  private Event findVisibleEvent(Couple couple, Long userId, Long eventId) {
    return eventRepository.findById(eventId)
        .filter(event -> event.getCoupleId().equals(couple.getId()))
        .filter(event -> event.isVisibleTo(userId))
        .orElseThrow(() -> new ApiException(ApiStatus.EVENT_NOT_FOUND));
  }
}
