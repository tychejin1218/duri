package com.duri.auth.controller;

import com.duri.auth.dto.AuthDto;
import com.duri.auth.service.AuthService;
import com.duri.auth.support.RefreshTokenCookie;
import com.duri.common.response.BaseResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 컨트롤러
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerDocs {

  private static final String BEARER_PREFIX = "Bearer ";

  private final AuthService authService;
  private final RefreshTokenCookie refreshTokenCookie;

  @Override
  @PostMapping("/refresh")
  public BaseResponse<AuthDto.AccessTokenResponse> refresh(
      @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
      HttpServletResponse response) {
    AuthDto.TokenPair tokenPair = authService.refresh(refreshToken);
    refreshTokenCookie.write(response, tokenPair.refreshToken());
    return BaseResponse.ok(AuthDto.AccessTokenResponse.from(tokenPair));
  }

  @Override
  @PostMapping("/logout")
  public BaseResponse<Void> logout(
      @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      HttpServletResponse response) {
    String accessToken = authorization != null && authorization.startsWith(BEARER_PREFIX)
        ? authorization.substring(BEARER_PREFIX.length()) : null;
    authService.logout(refreshToken, accessToken);
    refreshTokenCookie.clear(response);
    return BaseResponse.ok();
  }
}
