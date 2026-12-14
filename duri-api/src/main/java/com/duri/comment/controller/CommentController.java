package com.duri.comment.controller;

import com.duri.comment.dto.CommentDto;
import com.duri.comment.service.CommentService;
import com.duri.common.response.BaseResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 일정 댓글 API
 */
@RestController
@RequiredArgsConstructor
public class CommentController implements CommentControllerDocs {

  private final CommentService commentService;

  @Override
  @GetMapping("/events/{eventId}/comments")
  public BaseResponse<List<CommentDto.CommentResponse>> getCommentList(
      @AuthenticationPrincipal Long userId, @PathVariable Long eventId,
      @RequestParam(required = false) Instant occurrence) {
    return BaseResponse.ok(commentService.getCommentList(userId, eventId, occurrence));
  }

  @Override
  @PostMapping("/events/{eventId}/comments")
  public BaseResponse<CommentDto.CommentResponse> insertComment(
      @AuthenticationPrincipal Long userId, @PathVariable Long eventId,
      @RequestParam(required = false) Instant occurrence,
      @RequestBody @Valid CommentDto.CommentRequest request) {
    return BaseResponse.ok(commentService.insertComment(userId, eventId, occurrence, request));
  }

  @Override
  @PatchMapping("/comments/{id}")
  public BaseResponse<CommentDto.CommentResponse> updateComment(
      @AuthenticationPrincipal Long userId, @PathVariable Long id,
      @RequestBody @Valid CommentDto.CommentRequest request) {
    return BaseResponse.ok(commentService.updateComment(userId, id, request));
  }

  @Override
  @DeleteMapping("/comments/{id}")
  public BaseResponse<Void> deleteComment(@AuthenticationPrincipal Long userId,
      @PathVariable Long id) {
    commentService.deleteComment(userId, id);
    return BaseResponse.ok();
  }
}
