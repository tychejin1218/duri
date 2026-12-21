package com.duri.wish.service;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.entity.WishItem;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.domain.repository.WishItemRepository;
import com.duri.event.dto.EventDto;
import com.duri.event.service.EventService;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import com.duri.wish.dto.WishDto;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 위시리스트 서비스
 *
 * <p>항목은 커플 두 사람 모두 고칠 수 있다. 다른 커플의 항목은 404 로 숨긴다. 연결된 일정은 요청자가 제목까지 볼 수 있을 때만 응답에
 * 담는다.
 */
@Service
@RequiredArgsConstructor
public class WishService {

  /** 가고 싶은 곳(최근에 추가한 순) 다음에 다녀온 곳(최근에 다녀온 순) */
  private static final Comparator<WishItem> LIST_ORDER = Comparator
      .comparing(WishItem::isDone)
      .thenComparing(WishItem::getDoneAt, Comparator.nullsFirst(Comparator.reverseOrder()))
      .thenComparing(WishItem::getId, Comparator.reverseOrder());

  private final WishItemRepository wishItemRepository;
  private final CoupleRepository coupleRepository;
  private final EventRepository eventRepository;
  private final EventService eventService;
  private final Clock clock;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 위시 목록
   *
   * @param userId 사용자 번호
   * @return 가고 싶은 곳, 다녀온 곳 순
   */
  @Transactional(readOnly = true)
  public List<WishDto.WishResponse> getWishList(Long userId) {
    Couple couple = findActiveCouple(userId);
    List<WishItem> items = wishItemRepository.findAllByCoupleId(couple.getId()).stream()
        .sorted(LIST_ORDER)
        .toList();
    List<Long> eventIds = items.stream().map(WishItem::getEventId).filter(Objects::nonNull)
        .distinct().toList();
    Map<Long, Event> events = eventRepository.findAllById(eventIds).stream()
        .filter(event -> isVisible(event, userId))
        .collect(Collectors.toMap(Event::getId, Function.identity()));
    return items.stream()
        .map(item -> WishDto.WishResponse.of(item, events.get(item.getEventId())))
        .toList();
  }

  /**
   * 위시 항목 조회
   *
   * @param userId 사용자 번호
   * @param wishId 항목 번호
   * @return 항목
   */
  @Transactional(readOnly = true)
  public WishDto.WishResponse getWish(Long userId, Long wishId) {
    return toResponse(findCoupleWish(findActiveCouple(userId), wishId), userId);
  }

  /**
   * 위시 항목 추가
   *
   * @param userId  사용자 번호
   * @param request 제목·장소·링크·메모
   * @return 추가한 항목
   */
  @Transactional
  public WishDto.WishResponse insertWish(Long userId, WishDto.UpsertRequest request) {
    Couple couple = findActiveCouple(userId);
    WishItem item = wishItemRepository.save(
        WishItem.create(couple.getId(), userId, request.toContent()));
    notifyChanged(couple, userId);
    return WishDto.WishResponse.of(item, null);
  }

  /**
   * 위시 항목 수정
   *
   * @param userId  사용자 번호
   * @param wishId  항목 번호
   * @param request 제목·장소·링크·메모
   * @return 수정한 항목
   */
  @Transactional
  public WishDto.WishResponse updateWish(Long userId, Long wishId,
      WishDto.UpsertRequest request) {
    Couple couple = findActiveCouple(userId);
    WishItem item = findCoupleWish(couple, wishId);
    item.update(request.toContent());
    notifyChanged(couple, userId);
    return toResponse(item, userId);
  }

  /**
   * 다녀옴 체크·해제
   *
   * @param userId 사용자 번호
   * @param wishId 항목 번호
   * @param done   다녀왔는지
   * @return 바뀐 항목
   */
  @Transactional
  public WishDto.WishResponse updateWishDone(Long userId, Long wishId, boolean done) {
    Couple couple = findActiveCouple(userId);
    WishItem item = findCoupleWish(couple, wishId);
    if (item.isDone() != done) {
      final Instant doneAt = done ? clock.instant() : null;
      item.markDone(doneAt);
      notifyChanged(couple, userId);
    }
    return toResponse(item, userId);
  }

  /**
   * 위시 항목 삭제 (논리 삭제). 연결된 일정은 그대로 둔다
   *
   * @param userId 사용자 번호
   * @param wishId 항목 번호
   */
  @Transactional
  public void deleteWish(Long userId, Long wishId) {
    Couple couple = findActiveCouple(userId);
    findCoupleWish(couple, wishId).softDelete();
    notifyChanged(couple, userId);
  }

  /**
   * 일정을 만들고 항목에 연결. 이전에 연결한 일정이 있으면 새 일정으로 바뀐다
   *
   * @param userId  사용자 번호
   * @param wishId  항목 번호
   * @param request 일정 내용·시간·반복
   * @return 만든 일정
   */
  @Transactional
  public EventDto.EventResponse insertWishEvent(Long userId, Long wishId,
      EventDto.CreateRequest request) {
    Couple couple = findActiveCouple(userId);
    WishItem item = findCoupleWish(couple, wishId);
    EventDto.EventResponse event = eventService.insertEvent(userId, request);
    item.linkEvent(event.id());
    notifyChanged(couple, userId);
    return event;
  }

  /** 요청자가 제목까지 볼 수 있는 일정인지 (내 일정이거나 우리 일정·전체 공개) */
  private static boolean isVisible(Event event, Long userId) {
    return event.getOwnerId().equals(userId)
        || event.getVisibility() == EventVisibility.SHARED
        || event.getVisibility() == EventVisibility.PUBLIC;
  }

  private WishDto.WishResponse toResponse(WishItem item, Long userId) {
    Event event = item.getEventId() == null ? null
        : eventRepository.findById(item.getEventId())
            .filter(linked -> isVisible(linked, userId))
            .orElse(null);
    return WishDto.WishResponse.of(item, event);
  }

  private void notifyChanged(Couple couple, Long actorId) {
    realtimeNotifier.notify(RealtimeMessage.of(RealtimeType.WISH_CHANGED, actorId),
        couple.getFirstUserId(), couple.getSecondUserId());
  }

  private WishItem findCoupleWish(Couple couple, Long wishId) {
    return wishItemRepository.findById(wishId)
        .filter(item -> item.getCoupleId().equals(couple.getId()))
        .orElseThrow(() -> new ApiException(ApiStatus.WISH_NOT_FOUND));
  }

  private Couple findActiveCouple(Long userId) {
    return coupleRepository.findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }
}
