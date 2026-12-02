package com.duri.user.controller;

import com.duri.common.response.BaseResponse;
import com.duri.user.dto.UserDto;
import com.duri.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 컨트롤러
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController implements UserControllerDocs {

  private final UserService userService;

  @Override
  @GetMapping("/me")
  public BaseResponse<UserDto.UserResponse> getMe(@AuthenticationPrincipal Long userId) {
    return BaseResponse.ok(userService.getMe(userId));
  }

  @Override
  @PatchMapping("/me")
  public BaseResponse<UserDto.UserResponse> updateMe(
      @AuthenticationPrincipal Long userId, @RequestBody @Valid UserDto.UpdateRequest request) {
    return BaseResponse.ok(userService.updateMe(userId, request));
  }
}
