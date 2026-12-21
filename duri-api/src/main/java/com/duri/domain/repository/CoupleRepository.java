package com.duri.domain.repository;

import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.Couple;
import com.duri.domain.entity.CoupleStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 커플 JPA Repository
 */
public interface CoupleRepository extends JpaRepository<Couple, Long> {

  /**
   * 사용자의 ACTIVE 커플
   *
   * @param userId 사용자 번호
   * @return ACTIVE 커플
   */
  @Query("select c from Couple c where c.status = com.duri.domain.entity.CoupleStatus.ACTIVE"
      + " and (c.firstUserId = :userId or c.secondUserId = :userId)")
  Optional<Couple> findActiveByUserId(@Param("userId") Long userId);

  /**
   * 사용자가 속한 ACTIVE 커플. 커플이 있어야 쓸 수 있는 기능에서 쓴다
   *
   * @param userId 사용자 번호
   * @return 커플
   * @throws ApiException 연결된 커플이 없으면 {@link ApiStatus#COUPLE_NOT_FOUND}
   */
  default Couple getActiveByUserId(Long userId) {
    return findActiveByUserId(userId)
        .orElseThrow(() -> new ApiException(ApiStatus.COUPLE_NOT_FOUND));
  }

  /**
   * 같은 두 사람의 가장 최근 커플 (상태별)
   *
   * @param firstUserId  작은 사용자 번호
   * @param secondUserId 큰 사용자 번호
   * @param status  상태
   * @return 커플
   */
  Optional<Couple> findFirstByFirstUserIdAndSecondUserIdAndStatusOrderByDisconnectedAtDesc(
      Long firstUserId, Long secondUserId, CoupleStatus status);

  /**
   * 해제한 지 기준 시각보다 오래된 커플 번호 (재연결 유예가 끝나 공유 데이터를 지울 대상)
   *
   * @param cutoff 이 시각보다 먼저 해제된 커플
   * @return 커플 번호 목록
   */
  @Query("select c.id from Couple c where c.status = com.duri.domain.entity.CoupleStatus.DISCONNECTED"
      + " and c.disconnectedAt < :cutoff")
  List<Long> findIdsDisconnectedBefore(@Param("cutoff") Instant cutoff);
}
