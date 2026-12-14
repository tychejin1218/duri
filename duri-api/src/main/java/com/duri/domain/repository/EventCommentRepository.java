package com.duri.domain.repository;

import com.duri.domain.entity.EventComment;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 일정 댓글 Repository
 */
public interface EventCommentRepository extends JpaRepository<EventComment, Long> {

  /**
   * 반복 아닌 일정의 댓글 (오래된 순)
   *
   * @param eventId 일정 번호
   * @return 댓글 목록
   */
  List<EventComment> findAllByEventIdAndOccurrenceStartAtIsNullOrderByIdAsc(Long eventId);

  /**
   * 반복 일정 한 회차의 댓글 (오래된 순)
   *
   * @param eventId    일정 번호
   * @param occurrence 회차의 원래 시작
   * @return 댓글 목록
   */
  List<EventComment> findAllByEventIdAndOccurrenceStartAtOrderByIdAsc(Long eventId,
      Instant occurrence);

  /**
   * 일정의 모든 댓글
   *
   * @param eventId 일정 번호
   * @return 댓글 목록
   */
  List<EventComment> findAllByEventId(Long eventId);

  /**
   * 회차가 이 시각 이후인 댓글 ("이후 일정 모두" 수정 때 새 시리즈로 옮긴다)
   *
   * @param eventId 일정 번호
   * @param from    기준 회차의 원래 시작 (포함)
   * @return 댓글 목록
   */
  List<EventComment> findAllByEventIdAndOccurrenceStartAtGreaterThanEqual(Long eventId,
      Instant from);

  /**
   * 커플들의 일정 댓글 물리 삭제 (해제 유예가 끝난 데이터 정리)
   *
   * @param coupleIds 커플 번호들
   * @return 삭제한 행 수
   */
  @Modifying
  @Query(value = "DELETE c FROM event_comment c JOIN event e ON e.id = c.event_id"
      + " WHERE e.couple_id IN (:coupleIds)", nativeQuery = true)
  int deleteAllByCoupleIdIn(@Param("coupleIds") Collection<Long> coupleIds);
}
