package com.duri.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

/**
 * 일정 댓글
 *
 * <p>반복 일정은 회차마다 따로 단다. {@code occurrenceStartAt} 은 그 회차의 원래 시작이고 반복 아닌 일정은 null.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "event_comment")
@Entity
public class EventComment extends BaseAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "event_id", nullable = false)
  private Long eventId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "occurrence_start_at")
  private Instant occurrenceStartAt;

  @Column(name = "content", nullable = false, length = 1000)
  private String content;

  /**
   * 새 댓글
   *
   * @param eventId    일정 번호
   * @param userId     작성자
   * @param occurrence 반복 회차의 원래 시작 (반복 아니면 null)
   * @param content    내용
   * @return 댓글
   */
  public static EventComment of(Long eventId, Long userId, Instant occurrence, String content) {
    EventComment comment = new EventComment();
    comment.eventId = eventId;
    comment.userId = userId;
    comment.occurrenceStartAt = occurrence;
    comment.content = content;
    return comment;
  }

  /**
   * 내용 수정
   *
   * @param content 새 내용
   */
  public void edit(String content) {
    this.content = content;
  }

  /**
   * 다른 일정·회차로 옮기기 (반복 일정 수정 때 회차 키를 따라간다)
   *
   * @param eventId    일정 번호
   * @param occurrence 회차의 원래 시작 (반복 아니면 null)
   */
  public void moveTo(Long eventId, Instant occurrence) {
    this.eventId = eventId;
    this.occurrenceStartAt = occurrence;
  }

  /**
   * 작성자인지
   *
   * @param userId 사용자 번호
   * @return 작성자면 true
   */
  public boolean isWrittenBy(Long userId) {
    return this.userId.equals(userId);
  }

  /**
   * 만든 뒤 수정했는지
   *
   * @return 수정했으면 true
   */
  public boolean isEdited() {
    // 만들 때는 작성·수정 시각이 같은 값으로 들어간다
    return getUpdatedAt() != null && getCreatedAt() != null
        && getUpdatedAt().isAfter(getCreatedAt());
  }
}
