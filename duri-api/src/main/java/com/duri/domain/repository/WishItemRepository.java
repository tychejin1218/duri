package com.duri.domain.repository;

import com.duri.domain.entity.WishItem;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 위시리스트 항목 JPA Repository
 */
public interface WishItemRepository extends JpaRepository<WishItem, Long> {

  /**
   * 커플의 위시 항목
   *
   * @param coupleId 커플 번호
   * @return 항목 목록
   */
  List<WishItem> findAllByCoupleId(Long coupleId);

  /**
   * 커플들의 위시 항목을 물리 삭제 (논리 삭제된 행 포함)
   *
   * @param coupleIds 커플 번호 목록
   * @return 삭제한 행 수
   */
  @Modifying
  @Query(value = "DELETE FROM wish_item WHERE couple_id IN (:coupleIds)", nativeQuery = true)
  int deleteAllByCoupleIdIn(@Param("coupleIds") Collection<Long> coupleIds);
}
