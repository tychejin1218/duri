package com.duri.couple.controller;

import com.duri.common.response.BaseResponse;
import com.duri.couple.dto.CoupleDto;
import com.duri.couple.service.CoupleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 커플 컨트롤러
 */
@RestController
@RequestMapping("/couples")
@RequiredArgsConstructor
public class CoupleController implements CoupleControllerDocs {

  private final CoupleService coupleService;

  @Override
  @PostMapping("/invites")
  public BaseResponse<CoupleDto.InviteResponse> issueInvite(
      @AuthenticationPrincipal Long userId) {
    return BaseResponse.ok(coupleService.issueInvite(userId));
  }

  @Override
  @PostMapping("/invites/{code}/accept")
  public BaseResponse<CoupleDto.CoupleResponse> acceptInvite(
      @AuthenticationPrincipal Long userId, @PathVariable String code) {
    return BaseResponse.ok(coupleService.acceptInvite(userId, code));
  }

  @Override
  @GetMapping("/me")
  public BaseResponse<CoupleDto.CoupleResponse> getMyCouple(@AuthenticationPrincipal Long userId) {
    return BaseResponse.ok(coupleService.getMyCouple(userId));
  }

  @Override
  @PatchMapping("/me")
  public BaseResponse<CoupleDto.CoupleResponse> updateMyCouple(
      @AuthenticationPrincipal Long userId, @RequestBody @Valid CoupleDto.UpdateRequest request) {
    return BaseResponse.ok(coupleService.updateStartedOn(userId, request.startedOn()));
  }

  @Override
  @DeleteMapping("/me")
  public BaseResponse<Void> disconnect(@AuthenticationPrincipal Long userId) {
    coupleService.disconnect(userId);
    return BaseResponse.ok();
  }
}
