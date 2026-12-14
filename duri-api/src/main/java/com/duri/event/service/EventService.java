package com.duri.event.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.Event;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.event.dto.EventDto;
import com.duri.event.repository.EventQueryRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일정 서비스
 *
 * <p>공개 범위는 항상 여기서 적용한다 (docs/spec.md "공개 범위"). 다른 커플의 일정과 상대의 PRIVATE 일정은
 * 존재 자체를 숨기려고 404 로 응답한다.
 */
@Service
@RequiredArgsConstructor
public class EventService {

  /** 기간 조회 최대 길이 (월간 화면 6주 + 여유) */
  static final Duration MAX_RANGE = Duration.ofDays(62);

  private final EventRepository eventRepository;
  private final EventQueryRepository eventQueryRepository;
  private final CoupleRepository coupleRepository;

  /**
   * 기간과 겹치는 일정 목록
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
    return eventQueryRepository.selectEventList(couple.getId(), userId, from, to).stream()
        .map(event -> EventDto.EventResponse.from(event, userId))
        .toList();
  }

  /**
   * 일정 상세
   *
   * @param userId  사용자 번호
   * @param eventId 일정 번호
   * @return 일정
   */
  @Transactional(readOnly = true)
  public EventDto.EventResponse getEvent(Long userId, Long eventId) {
    return EventDto.EventResponse.from(findVisibleEvent(userId, eventId), userId);
  }

  /**
   * 일정 생성
   *
   * @param userId  사용자 번호
   * @param request 내용·시간
   * @return 만든 일정
   */
  @Transactional
  public EventDto.EventResponse insertEvent(Long userId, EventDto.CreateRequest request) {
    Couple couple = findActiveCouple(userId);
    Event event = Event.create(couple.getId(), userId, contentOf(request), EventTimes.of(request));
    return EventDto.EventResponse.from(eventRepository.saveAndFlush(event), userId);
  }

  /**
   * 일정 수정
   *
   * @param userId  사용자 번호
   * @param eventId 일정 번호
   * @param request 전체 값과 읽어 온 버전
   * @return 수정된 일정
   * @throws ApiException 수정 권한이 없거나 상대가 공개 범위를 바꾸면 {@link ApiStatus#EVENT_FORBIDDEN},
   *                      버전이 다르면 {@link ApiStatus#RESOURCE_CONFLICT}
   */
  @Transactional
  public EventDto.EventResponse updateEvent(Long userId, Long eventId,
      EventDto.UpdateRequest request) {
    Event event = findVisibleEvent(userId, eventId);
    if (!event.isEditableBy(userId)
        || !event.isOwnedBy(userId) && request.visibility() != event.getVisibility()) {
      throw new ApiException(ApiStatus.EVENT_FORBIDDEN);
    }
    if (!event.getVersion().equals(request.version())) {
      throw new ApiException(ApiStatus.RESOURCE_CONFLICT);
    }
    EventDto.CreateRequest values = request.toCreateRequest();
    event.update(contentOf(values), EventTimes.of(values));
    return EventDto.EventResponse.from(eventRepository.saveAndFlush(event), userId);
  }

  /**
   * 일정 삭제 (논리 삭제)
   *
   * @param userId  사용자 번호
   * @param eventId 일정 번호
   */
  @Transactional
  public void deleteEvent(Long userId, Long eventId) {
    Event event = findVisibleEvent(userId, eventId);
    if (!event.isEditableBy(userId)) {
      throw new ApiException(ApiStatus.EVENT_FORBIDDEN);
    }
    event.softDelete();
  }

  private Couple findActiveCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }

  private Event findVisibleEvent(Long userId, Long eventId) {
    Couple couple = findActiveCouple(userId);
    return eventRepository.findById(eventId)
        .filter(event -> event.getCoupleId().equals(couple.getId()))
        .filter(event -> event.isVisibleTo(userId))
        .orElseThrow(() -> new ApiException(ApiStatus.EVENT_NOT_FOUND));
  }

  private static Event.Content contentOf(EventDto.CreateRequest request) {
    return new Event.Content(request.visibility(), request.title().strip(),
        blankToNull(request.description()), blankToNull(request.location()));
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
