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
 * 위시리스트 항목 엔티티. 커플 두 사람이 함께 쓴다
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("deleted_at IS NULL")
@Table(name = "wish_item")
@Entity
public class WishItem extends BaseAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "couple_id", nullable = false)
  private Long coupleId;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "title", nullable = false, length = 100)
  private String title;

  @Column(name = "place", length = 100)
  private String place;

  @Column(name = "url", length = 500)
  private String url;

  @Column(name = "memo", length = 500)
  private String memo;

  /** "일정 잡기"로 만든 일정. 그 일정이 지워졌을 수 있다 */
  @Column(name = "event_id")
  private Long eventId;

  /** 다녀온 시각. 아직 안 갔으면 null */
  @Column(name = "done_at")
  private Instant doneAt;

  /**
   * 항목 생성
   *
   * @param coupleId  커플 번호
   * @param createdBy 만든 사람
   * @param content   내용
   * @return 저장 전 항목
   */
  public static WishItem create(Long coupleId, Long createdBy, Content content) {
    WishItem item = new WishItem();
    item.coupleId = coupleId;
    item.createdBy = createdBy;
    item.update(content);
    return item;
  }

  /**
   * 내용 수정
   *
   * @param content 내용
   */
  public void update(Content content) {
    this.title = content.title();
    this.place = content.place();
    this.url = content.url();
    this.memo = content.memo();
  }

  /**
   * 다녀옴 체크·해제
   *
   * @param at 다녀온 시각, 해제하면 null
   */
  public void markDone(Instant at) {
    this.doneAt = at;
  }

  /**
   * 일정 연결. 이전 연결은 새 일정으로 바뀐다
   *
   * @param eventId 일정 번호
   */
  public void linkEvent(Long eventId) {
    this.eventId = eventId;
  }

  /**
   * 다녀왔는지
   *
   * @return 다녀왔으면 true
   */
  public boolean isDone() {
    return doneAt != null;
  }

  /**
   * 항목 내용
   *
   * @param title 제목
   * @param place 장소 (없으면 null)
   * @param url   링크 (없으면 null)
   * @param memo  메모 (없으면 null)
   */
  public record Content(String title, String place, String url, String memo) {
  }
}
