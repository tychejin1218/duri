package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 커플 엔티티
 *
 * <p>두 사용자 번호를 {@code firstUserId < secondUserId} 로 정규화해 저장한다 (컬럼 user_a_id, user_b_id). 같은 두 사람의 커플을 다시 찾을 때
 * 순서를 신경 쓰지 않아도 된다. ACTIVE 1개 보장용 생성 컬럼(active_user_*_id)은 DB 만 쓰므로 매핑하지 않는다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "couple")
@Entity
public class Couple extends BaseAudit {

  /** 해제 후 재연결로 되살릴 수 있는 기간 */
  public static final Duration RECONNECT_GRACE_PERIOD = Duration.ofDays(30);

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_a_id", nullable = false)
  private Long firstUserId;

  @Column(name = "user_b_id", nullable = false)
  private Long secondUserId;

  @Column(name = "started_on")
  private LocalDate startedOn;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private CoupleStatus status;

  @Column(name = "connected_at", nullable = false)
  private Instant connectedAt;

  @Column(name = "disconnected_at")
  private Instant disconnectedAt;

  /**
   * 두 사용자를 새 커플로 연결
   *
   * @param userId1 사용자 번호
   * @param userId2 다른 사용자 번호
   * @param now     연결 시각
   * @return 저장 전 커플
   */
  public static Couple connect(Long userId1, Long userId2, Instant now) {
    Couple couple = new Couple();
    couple.firstUserId = Math.min(userId1, userId2);
    couple.secondUserId = Math.max(userId1, userId2);
    couple.status = CoupleStatus.ACTIVE;
    couple.connectedAt = now;
    return couple;
  }

  /**
   * 해제했던 커플을 다시 연결 (사귄 날 등 공유 데이터는 그대로 복구)
   */
  // 해제 시각은 ACTIVE 동안 값이 없어야 하는 컬럼이라 null 로 되돌린다
  @SuppressWarnings("PMD.NullAssignment")
  public void reconnect() {
    this.status = CoupleStatus.ACTIVE;
    this.disconnectedAt = null;
  }

  /**
   * 연결 해제
   *
   * @param now 해제 시각
   */
  public void disconnect(Instant now) {
    this.status = CoupleStatus.DISCONNECTED;
    this.disconnectedAt = now;
  }

  /**
   * 해제 후 유예 기간 안이라 되살릴 수 있는지
   *
   * @param now 현재 시각
   * @return 되살릴 수 있으면 true
   */
  public boolean isReconnectable(Instant now) {
    return status == CoupleStatus.DISCONNECTED
        && disconnectedAt != null
        && disconnectedAt.plus(RECONNECT_GRACE_PERIOD).isAfter(now);
  }

  /**
   * 사귄 날 변경
   *
   * @param startedOn 사귄 날
   */
  public void changeStartedOn(LocalDate startedOn) {
    this.startedOn = startedOn;
  }

  /**
   * 상대 사용자 번호
   *
   * @param userId 내 사용자 번호
   * @return 상대 사용자 번호
   */
  public Long partnerIdOf(Long userId) {
    return firstUserId.equals(userId) ? secondUserId : firstUserId;
  }
}
