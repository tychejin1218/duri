package com.duri.realtime;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 클라이언트에 보내는 실시간 메시지. 바뀐 것만 알리고 데이터는 담지 않는다
 *
 * @param type      종류
 * @param eventId   일정 번호 (일정·댓글 메시지만)
 * @param commentId 댓글 번호 (댓글 메시지만)
 * @param actorId   바꾼 사용자 번호
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RealtimeMessage(RealtimeType type, Long eventId, Long commentId, Long actorId) {

  /**
   * 일정·댓글과 관계없는 메시지
   *
   * @param type    종류
   * @param actorId 바꾼 사용자 번호
   * @return 메시지
   */
  public static RealtimeMessage of(RealtimeType type, Long actorId) {
    return new RealtimeMessage(type, null, null, actorId);
  }

  /**
   * 일정 메시지
   *
   * @param type    종류
   * @param eventId 일정 번호
   * @param actorId 바꾼 사용자 번호
   * @return 메시지
   */
  public static RealtimeMessage ofEvent(RealtimeType type, Long eventId, Long actorId) {
    return new RealtimeMessage(type, eventId, null, actorId);
  }

  /**
   * 댓글 메시지
   *
   * @param type      종류
   * @param eventId   일정 번호
   * @param commentId 댓글 번호
   * @param actorId   바꾼 사용자 번호
   * @return 메시지
   */
  public static RealtimeMessage ofComment(RealtimeType type, Long eventId, Long commentId,
      Long actorId) {
    return new RealtimeMessage(type, eventId, commentId, actorId);
  }
}
