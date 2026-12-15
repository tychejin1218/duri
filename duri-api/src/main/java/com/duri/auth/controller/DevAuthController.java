package com.duri.auth.controller;

import com.duri.auth.dto.AuthDto;
import com.duri.auth.service.AuthService;
import com.duri.auth.support.RefreshTokenCookie;
import com.duri.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 개발 로그인 컨트롤러 (local 전용)
 *
 * <p>소셜 로그인 없이 개발 계정 A/B 로 로그인한다. 휴대폰(LAN 주소) 확인과 커플 기능처럼 계정 두 개가
 * 필요한 테스트에 쓴다. 아무나 로그인할 수 있으므로 local 외 프로파일에서는 빈이 만들어지지 않는다.
 */
@Tag(name = "개발 로그인", description = "local 프로파일 전용")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Profile("local")
public class DevAuthController {

  private final AuthService authService;
  private final RefreshTokenCookie refreshTokenCookie;

  /**
   * 개발 계정 로그인
   *
   * @param request  개발 계정 (A 또는 B)
   * @param response HTTP 응답 (리프레시 토큰 쿠키)
   * @return 액세스 토큰
   */
  @Operation(summary = "개발 계정 로그인", description = "개발 계정이 없으면 만들고 로그인한다.")
  @PostMapping("/dev-login")
  public BaseResponse<AuthDto.AccessTokenResponse> devLogin(
      @RequestBody @Valid AuthDto.DevLoginRequest request,
      @RequestHeader(name = HttpHeaders.USER_AGENT, required = false) String userAgent,
      HttpServletResponse response) {
    AuthDto.TokenPair tokenPair = authService.loginDev(request.account(), userAgent);
    refreshTokenCookie.write(response, tokenPair.refreshToken());
    return BaseResponse.ok(AuthDto.AccessTokenResponse.from(tokenPair));
  }
}
