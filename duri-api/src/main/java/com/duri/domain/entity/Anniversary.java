package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 직접 추가한 기념일 엔티티 (CUSTOM)
 *
 * <p>자동 기념일과 생일은 저장하지 않고 {@code AnniversaryCalculator} 가 계산한다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "anniversary")
@Entity
public class Anniversary extends BaseAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "couple_id", nullable = false)
  private Long coupleId;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "title", nullable = false, length = 50)
  private String title;

  @Column(name = "date", nullable = false)
  private LocalDate date;

  /** 음력으로 챙기는지. date 는 음력이어도 처음 날의 양력 날짜 */
  @Column(name = "is_lunar", nullable = false)
  private boolean lunar;

  @Column(name = "repeat_yearly", nullable = false)
  private boolean repeatYearly;

  /**
   * 기념일 생성
   *
   * @param coupleId     커플 번호
   * @param createdBy    만든 사람
   * @param title        제목
   * @param date         날짜 (양력)
   * @param lunar        음력으로 챙기는지
   * @param repeatYearly 매년 반복
   * @return 저장 전 기념일
   */
  public static Anniversary create(Long coupleId, Long createdBy, String title, LocalDate date,
      boolean lunar, boolean repeatYearly) {
    Anniversary anniversary = new Anniversary();
    anniversary.coupleId = coupleId;
    anniversary.createdBy = createdBy;
    anniversary.update(title, date, lunar, repeatYearly);
    return anniversary;
  }

  /**
   * 기념일 수정
   *
   * @param title        제목
   * @param date         날짜 (양력)
   * @param lunar        음력으로 챙기는지
   * @param repeatYearly 매년 반복
   */
  public void update(String title, LocalDate date, boolean lunar, boolean repeatYearly) {
    this.title = title;
    this.date = date;
    this.lunar = lunar;
    this.repeatYearly = repeatYearly;
  }
}
