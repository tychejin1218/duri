package com.duri.domain.repository;

import com.duri.domain.entity.CoupleInvite;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 커플 초대 JPA Repository
 */
public interface CoupleInviteRepository extends JpaRepository<CoupleInvite, Long> {

  /**
   * 코드로 초대 조회
   *
   * @param code 초대 코드
   * @return 초대
   */
  Optional<CoupleInvite> findByCode(String code);

  /**
   * 코드가 이미 있는지
   *
   * @param code 초대 코드
   * @return 있으면 true
   */
  boolean existsByCode(String code);

  /**
   * 사용자가 발급한 아직 사용하지 않은 초대 (만료 포함, 최근 발급 순)
   *
   * @param inviterId 초대한 사용자 번호
   * @return 초대 목록
   */
  List<CoupleInvite> findByInviterIdAndUsedAtIsNullOrderByIdDesc(Long inviterId);
}
