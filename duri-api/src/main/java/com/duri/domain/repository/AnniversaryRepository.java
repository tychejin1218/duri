package com.duri.domain.repository;

import com.duri.domain.entity.Anniversary;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 기념일 JPA Repository
 */
public interface AnniversaryRepository extends JpaRepository<Anniversary, Long> {

  /**
   * 커플의 직접 추가 기념일
   *
   * @param coupleId 커플 번호
   * @return 기념일 목록
   */
  List<Anniversary> findAllByCoupleId(Long coupleId);

  /**
   * 커플들의 기념일을 물리 삭제 (논리 삭제된 행 포함)
   *
   * @param coupleIds 커플 번호 목록
   * @return 삭제한 행 수
   */
  @Modifying
  @Query(value = "DELETE FROM anniversary WHERE couple_id IN (:coupleIds)", nativeQuery = true)
  int deleteAllByCoupleIdIn(@Param("coupleIds") Collection<Long> coupleIds);
}
