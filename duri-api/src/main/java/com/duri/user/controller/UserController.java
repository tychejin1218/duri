package com.duri.user.controller;

import com.duri.common.response.BaseResponse;
import com.duri.user.dto.UserDto;
import com.duri.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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
}
