package com.duri.comment.dto;

import com.duri.domain.entity.EventComment;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * 일정 댓글 DTO
 */
public final class CommentDto {

  /** 내용 최대 길이 */
  public static final int CONTENT_MAX = 1000;

  private CommentDto() {
  }

  /**
   * 작성·수정 요청
   *
   * @param content 내용 (앞뒤 공백은 지운다)
   */
  public record CommentRequest(
      @Schema(description = "내용", example = "7시 말고 7시 반 어때?")
      @NotBlank @Size(max = CONTENT_MAX) String content) {

    /**
     * 요청 생성
     *
     * @param content 내용
     * @return 요청
     */
    public static CommentRequest of(String content) {
      return new CommentRequest(content);
    }
  }

  /**
   * 댓글 응답
   *
   * @param id        댓글 번호
   * @param authorId  작성자 번호
   * @param mine      내가 쓴 댓글인지
   * @param content   내용
   * @param createdAt 작성 시각
   * @param edited    수정했는지
   */
  public record CommentResponse(Long id, Long authorId, boolean mine, String content,
      Instant createdAt, boolean edited) {

    /**
     * 엔티티에서 응답 생성
     *
     * @param comment 댓글
     * @param viewer  보는 사용자 번호
     * @return 응답
     */
    public static CommentResponse from(EventComment comment, Long viewer) {
      return new CommentResponse(comment.getId(), comment.getUserId(),
          comment.isWrittenBy(viewer), comment.getContent(), comment.getCreatedAt(),
          comment.isEdited());
    }
  }
}
