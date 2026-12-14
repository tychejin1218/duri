package com.duri.domain.repository;

import com.duri.domain.entity.Event;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 일정 JPA Repository
 */
public interface EventRepository extends JpaRepository<Event, Long> {

  /**
   * 커플들의 일정을 물리 삭제 (논리 삭제된 행 포함)
   *
   * @param coupleIds 커플 번호 목록
   * @return 삭제한 행 수
   */
  @Modifying
  @Query(value = "DELETE FROM event WHERE couple_id IN (:coupleIds)", nativeQuery = true)
  int deleteAllByCoupleIdIn(@Param("coupleIds") Collection<Long> coupleIds);
}
