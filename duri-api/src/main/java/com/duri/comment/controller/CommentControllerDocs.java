package com.duri.comment.controller;

import com.duri.comment.dto.CommentDto;
import com.duri.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;

/**
 * 일정 댓글 API 문서
 */
@Tag(name = "댓글", description = "일정 댓글. 내용이 보이는 사람만, 반복 일정은 회차마다")
public interface CommentControllerDocs {

  /**
   * 일정(회차)의 댓글 목록
   *
   * @param userId     로그인 사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 회차의 원래 시작
   * @return 댓글 목록
   */
  @Operation(summary = "댓글 목록", description = "오래된 순. 상대의 바쁨 일정은 403, 비공개는 404.")
  BaseResponse<List<CommentDto.CommentResponse>> getCommentList(
      @Parameter(hidden = true) Long userId, @Parameter(description = "일정 번호") Long eventId,
      @Parameter(description = "반복 회차의 원래 시작 (UTC). 없으면 첫 회차",
          example = "2026-12-19T02:00:00Z") Instant occurrence);

  /**
   * 댓글 작성
   *
   * @param userId     로그인 사용자 번호
   * @param eventId    일정 번호
   * @param occurrence 반복 회차의 원래 시작
   * @param request    내용
   * @return 만든 댓글
   */
  @Operation(summary = "댓글 작성", description = "내용 1~1000자. 앞뒤 공백은 지운다.")
  BaseResponse<CommentDto.CommentResponse> insertComment(@Parameter(hidden = true) Long userId,
      @Parameter(description = "일정 번호") Long eventId,
      @Parameter(description = "반복 회차의 원래 시작 (UTC). 없으면 첫 회차") Instant occurrence,
      CommentDto.CommentRequest request);

  /**
   * 댓글 수정
   *
   * @param userId  로그인 사용자 번호
   * @param id      댓글 번호
   * @param request 새 내용
   * @return 수정한 댓글
   */
  @Operation(summary = "댓글 수정", description = "작성자만. 아니면 403 COMMENT_FORBIDDEN.")
  BaseResponse<CommentDto.CommentResponse> updateComment(@Parameter(hidden = true) Long userId,
      @Parameter(description = "댓글 번호") Long id, CommentDto.CommentRequest request);

  /**
   * 댓글 삭제
   *
   * @param userId 로그인 사용자 번호
   * @param id     댓글 번호
   * @return 빈 응답
   */
  @Operation(summary = "댓글 삭제", description = "작성자만.")
  BaseResponse<Void> deleteComment(@Parameter(hidden = true) Long userId,
      @Parameter(description = "댓글 번호") Long id);
}
