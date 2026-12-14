package com.duri.event.repository;

import static com.duri.domain.entity.QEvent.event;

import com.duri.domain.entity.Event;
import com.duri.domain.entity.EventVisibility;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 일정 QueryDSL Repository
 */
@Repository
@RequiredArgsConstructor
public class EventQueryRepository {

  private final JPAQueryFactory queryFactory;

  /**
   * 기간과 겹치는 커플 일정 (보는 사람에게 안 보이는 상대의 PRIVATE 일정은 제외)
   *
   * @param coupleId 커플 번호
   * @param viewerId 보는 사용자 번호
   * @param from     기간 시작 (포함)
   * @param to       기간 끝 (미포함)
   * @return 시작 시각 순 일정
   */
  public List<Event> selectEventList(Long coupleId, Long viewerId, Instant from, Instant to) {
    return queryFactory
        .selectFrom(event)
        .where(
            event.coupleId.eq(coupleId),
            event.startAt.lt(to),
            event.endAt.gt(from),
            event.ownerId.eq(viewerId).or(event.visibility.ne(EventVisibility.PRIVATE)))
        .orderBy(event.allDay.desc(), event.startAt.asc(), event.id.asc())
        .fetch();
  }
}
