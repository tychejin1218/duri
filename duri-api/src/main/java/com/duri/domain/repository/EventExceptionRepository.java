package com.duri.domain.repository;

import com.duri.domain.entity.EventException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 반복 일정 회차 예외 JPA Repository
 */
public interface EventExceptionRepository extends JpaRepository<EventException, Long> {

  /**
   * 일정들의 예외
   *
   * @param eventIds 시리즈 일정 번호
   * @return 예외 목록
   */
  List<EventException> findAllByEventIdIn(Collection<Long> eventIds);

  /**
   * 한 회차의 예외
   *
   * @param eventId         시리즈 일정 번호
   * @param originalStartAt 회차의 원래 시작
   * @return 예외
   */
  Optional<EventException> findByEventIdAndOriginalStartAt(Long eventId, Instant originalStartAt);

  /**
   * 이 회차와 이후 회차의 예외 삭제 ("이후 일정 모두")
   *
   * @param eventId 시리즈 일정 번호
   * @param from    이 원래 시작 이후 (포함)
   * @return 삭제한 행 수
   */
  @Modifying(flushAutomatically = true)
  @Query("DELETE FROM EventException x WHERE x.eventId = :eventId AND x.originalStartAt >= :from")
  int deleteFrom(@Param("eventId") Long eventId, @Param("from") Instant from);

  /**
   * 시리즈의 예외 모두 삭제
   *
   * @param eventId 시리즈 일정 번호
   * @return 삭제한 행 수
   */
  @Modifying(flushAutomatically = true)
  @Query("DELETE FROM EventException x WHERE x.eventId = :eventId")
  int deleteAllByEventId(@Param("eventId") Long eventId);

  /**
   * 커플들의 일정 예외 물리 삭제
   *
   * @param coupleIds 커플 번호 목록
   * @return 삭제한 행 수
   */
  @Modifying
  @Query(value = "DELETE x FROM event_exception x JOIN event e ON e.id = x.event_id"
      + " WHERE e.couple_id IN (:coupleIds)", nativeQuery = true)
  int deleteAllByCoupleIdIn(@Param("coupleIds") Collection<Long> coupleIds);
}
