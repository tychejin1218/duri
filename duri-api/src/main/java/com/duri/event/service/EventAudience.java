package com.duri.event.service;

import com.duri.domain.entity.Couple;
import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventScope;
import com.duri.domain.entity.EventVisibility;
import com.duri.domain.repository.CoupleRepository;
import com.duri.domain.repository.EventRepository;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일정·댓글 변경을 누구에게 알릴지 정한다 (docs/spec.md "WebSocket 메시지")
 */
@Component
@RequiredArgsConstructor
public class EventAudience {

  private final EventRepository eventRepository;
  private final CoupleRepository coupleRepository;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 일정 변경 알림. 만든 사람과, 변경 전이나 후에 그 일정을 볼 수 있었던 상대 (BUSY 도 시간은 보인다)
   *
   * @param type    종류
   * @param couple  커플
   * @param event   바뀐 일정 (이후 모두면 새 시리즈)
   * @param before  변경 전 공개 범위
   * @param actorId 바꾼 사용자 번호
   */
  public void notifyEvent(RealtimeType type, Couple couple, Event event,
      EventVisibility before, Long actorId) {
    Long ownerId = event.getOwnerId();
    boolean partnerSees = before != EventVisibility.PRIVATE
        || event.getVisibility() != EventVisibility.PRIVATE;
    realtimeNotifier.notify(RealtimeMessage.ofEvent(type, event.getId(), actorId), ownerId,
        partnerSees ? couple.partnerIdOf(ownerId) : null);
  }

  /**
   * 일정 삭제 알림. 시리즈 전체를 지우면 삭제, 일부 회차만 지우면 수정으로 알린다
   *
   * @param scope   적용된 삭제 범위
   * @param couple  커플
   * @param event   지운 일정
   * @param actorId 지운 사용자 번호
   */
  public void notifyDeleted(EventScope scope, Couple couple, Event event, Long actorId) {
    notifyEvent(scope == EventScope.ALL ? RealtimeType.EVENT_DELETED : RealtimeType.EVENT_UPDATED,
        couple, event, event.getVisibility(), actorId);
  }

  /**
   * 댓글 변경을 받을 사람. 내용이 보이는 사람만 (만든 사람, SHARED·PUBLIC 이면 상대도)
   *
   * @param eventId 일정 번호
   * @return 받는 사용자 번호 (일정이나 커플이 없으면 빈 목록)
   */
  @Transactional(readOnly = true)
  public List<Long> getCommentAudience(Long eventId) {
    return eventRepository.findById(eventId)
        .flatMap(event -> coupleRepository.findById(event.getCoupleId())
            .map(couple -> {
              Long partnerId = couple.partnerIdOf(event.getOwnerId());
              return event.isBusyFor(partnerId) || !event.isVisibleTo(partnerId)
                  ? List.of(event.getOwnerId())
                  : List.of(event.getOwnerId(), partnerId);
            }))
        .orElseGet(List::of);
  }
}
