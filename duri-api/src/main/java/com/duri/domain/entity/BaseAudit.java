package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * 감사(Audit) 정보 공통 베이스 클래스
 *
 * <p>시각은 UTC {@link Instant} 로 다루고 MySQL {@code DATETIME(6)} 컬럼에 저장한다
 * (JDBC {@code time_zone=UTC}).
 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public class BaseAudit {

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  protected BaseAudit() {
  }

  /**
   * 논리 삭제 처리 (deleted_at 설정)
   */
  public void softDelete() {
    this.deletedAt = Instant.now();
  }
}
