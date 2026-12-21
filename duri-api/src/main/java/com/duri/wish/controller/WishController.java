package com.duri.wish.controller;

import com.duri.common.response.BaseResponse;
import com.duri.event.dto.EventDto;
import com.duri.wish.dto.WishDto;
import com.duri.wish.service.WishService;
import jakarta.validation.Valid;
import java.util.List;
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
 * 위시리스트 컨트롤러
 */
@RestController
@RequestMapping("/wishes")
@RequiredArgsConstructor
public class WishController implements WishControllerDocs {

  private final WishService wishService;

  @Override
  @GetMapping
  public BaseResponse<List<WishDto.WishResponse>> getWishList(
      @AuthenticationPrincipal Long userId) {
    return BaseResponse.ok(wishService.getWishList(userId));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<WishDto.WishResponse> getWish(@AuthenticationPrincipal Long userId,
      @PathVariable Long id) {
    return BaseResponse.ok(wishService.getWish(userId, id));
  }

  @Override
  @PostMapping
  public BaseResponse<WishDto.WishResponse> insertWish(@AuthenticationPrincipal Long userId,
      @RequestBody @Valid WishDto.UpsertRequest request) {
    return BaseResponse.ok(wishService.insertWish(userId, request));
  }

  @Override
  @PatchMapping("/{id}")
  public BaseResponse<WishDto.WishResponse> updateWish(@AuthenticationPrincipal Long userId,
      @PathVariable Long id, @RequestBody @Valid WishDto.UpsertRequest request) {
    return BaseResponse.ok(wishService.updateWish(userId, id, request));
  }

  @Override
  @PatchMapping("/{id}/done")
  public BaseResponse<WishDto.WishResponse> updateWishDone(@AuthenticationPrincipal Long userId,
      @PathVariable Long id, @RequestBody @Valid WishDto.DoneRequest request) {
    return BaseResponse.ok(wishService.updateWishDone(userId, id, request.done()));
  }

  @Override
  @DeleteMapping("/{id}")
  public BaseResponse<Void> deleteWish(@AuthenticationPrincipal Long userId,
      @PathVariable Long id) {
    wishService.deleteWish(userId, id);
    return BaseResponse.ok();
  }

  @Override
  @PostMapping("/{id}/event")
  public BaseResponse<EventDto.EventResponse> insertWishEvent(
      @AuthenticationPrincipal Long userId, @PathVariable Long id,
      @RequestBody @Valid EventDto.CreateRequest request) {
    return BaseResponse.ok(wishService.insertWishEvent(userId, id, request));
  }
}
