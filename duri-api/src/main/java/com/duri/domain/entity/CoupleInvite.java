package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 커플 초대 코드
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "couple_invite")
@Entity
public class CoupleInvite extends BaseAudit {

  /** 초대 코드 유효 기간 */
  public static final Duration VALIDITY = Duration.ofHours(24);

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "inviter_id", nullable = false)
  private Long inviterId;

  @Column(name = "code", nullable = false, length = 6)
  private String code;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private Instant usedAt;

  /**
   * 초대 코드 생성
   *
   * @param inviterId 초대한 사용자 번호
   * @param code      초대 코드
   * @param now       발급 시각
   * @return 저장 전 초대
   */
  public static CoupleInvite issue(Long inviterId, String code, Instant now) {
    CoupleInvite invite = new CoupleInvite();
    invite.inviterId = inviterId;
    invite.code = code;
    invite.expiresAt = now.plus(VALIDITY);
    return invite;
  }

  /**
   * 아직 쓸 수 있는지 (사용 전이고 만료 전)
   *
   * @param now 현재 시각
   * @return 쓸 수 있으면 true
   */
  public boolean isUsable(Instant now) {
    return usedAt == null && expiresAt.isAfter(now);
  }

  /**
   * 사용 처리
   *
   * @param now 사용 시각
   */
  public void use(Instant now) {
    if (usedAt == null) {
      this.usedAt = now;
    }
  }
}
