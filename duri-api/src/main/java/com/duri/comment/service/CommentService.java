package com.duri.comment.service;

import com.duri.comment.dto.CommentDto;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.domain.entity.EventComment;
import com.duri.domain.repository.EventCommentRepository;
import com.duri.event.service.EventAudience;
import com.duri.event.service.EventService;
import com.duri.realtime.RealtimeMessage;
import com.duri.realtime.RealtimeNotifier;
import com.duri.realtime.RealtimeType;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일정 댓글 서비스
 *
 * <p>일정 내용이 보이는 사람만 보고 쓴다. 반복 일정은 회차마다 따로 단다 (docs/spec.md "댓글").
 */
@Service
@RequiredArgsConstructor
public class CommentService {

  private final EventService eventService;
  private final EventAudience eventAudience;
  private final EventCommentRepository eventCommentRepository;
  private final RealtimeNotifier realtimeNotifier;

  /**
   * 일정(회차)의 댓글 목록 (오래된 순)
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 일정 회차의 원래 시작 (없으면 첫 회차)
   * @return 댓글 목록
   */
  @Transactional(readOnly = true)
  public List<CommentDto.CommentResponse> getCommentList(Long userId, Long eventId,
      Instant occurrence) {
    Instant key = eventService.getCommentKey(userId, eventId, occurrence);
    List<EventComment> comments = key == null
        ? eventCommentRepository.findAllByEventIdAndOccurrenceStartAtIsNullOrderByIdAsc(eventId)
        : eventCommentRepository.findAllByEventIdAndOccurrenceStartAtOrderByIdAsc(eventId, key);
    return comments.stream()
        .map(comment -> CommentDto.CommentResponse.from(comment, userId))
        .toList();
  }

  /**
   * 댓글 작성
   *
   * @param userId     사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 일정 회차의 원래 시작 (없으면 첫 회차)
   * @param request    내용
   * @return 만든 댓글
   */
  @Transactional
  public CommentDto.CommentResponse insertComment(Long userId, Long eventId, Instant occurrence,
      CommentDto.CommentRequest request) {
    Instant key = eventService.getCommentKey(userId, eventId, occurrence);
    EventComment comment = eventCommentRepository.saveAndFlush(
        EventComment.of(eventId, userId, key, request.content().strip()));
    notifyComment(RealtimeType.COMMENT_CREATED, comment, userId);
    return CommentDto.CommentResponse.from(comment, userId);
  }

  /**
   * 댓글 수정 (작성자만)
   *
   * @param userId    사용자 번호
   * @param commentId 댓글 번호
   * @param request   새 내용
   * @return 수정한 댓글
   */
  @Transactional
  public CommentDto.CommentResponse updateComment(Long userId, Long commentId,
      CommentDto.CommentRequest request) {
    EventComment comment = findWritableComment(userId, commentId);
    comment.edit(request.content().strip());
    EventComment saved = eventCommentRepository.saveAndFlush(comment);
    notifyComment(RealtimeType.COMMENT_UPDATED, saved, userId);
    return CommentDto.CommentResponse.from(saved, userId);
  }

  /**
   * 댓글 삭제 (작성자만, 논리 삭제)
   *
   * @param userId    사용자 번호
   * @param commentId 댓글 번호
   */
  @Transactional
  public void deleteComment(Long userId, Long commentId) {
    EventComment comment = findWritableComment(userId, commentId);
    comment.softDelete();
    notifyComment(RealtimeType.COMMENT_DELETED, comment, userId);
  }

  private void notifyComment(RealtimeType type, EventComment comment, Long actorId) {
    realtimeNotifier.notify(
        RealtimeMessage.ofComment(type, comment.getEventId(), comment.getId(), actorId),
        eventAudience.getCommentAudience(comment.getEventId()).toArray(Long[]::new));
  }

  private EventComment findWritableComment(Long userId, Long commentId) {
    EventComment comment = eventCommentRepository.findById(commentId)
        .filter(found -> canSee(userId, found))
        .orElseThrow(() -> new ApiException(ApiStatus.COMMENT_NOT_FOUND));
    if (!comment.isWrittenBy(userId)) {
      throw new ApiException(ApiStatus.COMMENT_FORBIDDEN);
    }
    return comment;
  }

  /** 댓글이 달린 일정(회차)을 지금도 볼 수 있는지 */
  private boolean canSee(Long userId, EventComment comment) {
    try {
      Instant key = eventService.getCommentKey(userId, comment.getEventId(),
          comment.getOccurrenceStartAt());
      return Objects.equals(key, comment.getOccurrenceStartAt());
    } catch (ApiException e) {
      return false;
    }
  }
}
