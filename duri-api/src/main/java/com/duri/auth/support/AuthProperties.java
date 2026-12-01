package com.duri.auth.support;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 인증 관련 설정 ({@code duri.auth.*})
 *
 * @param frontendUrl  소셜 로그인 후 돌아갈 프론트 주소 (예: http://localhost:5173)
 * @param cookieSecure 리프레시 토큰 쿠키에 Secure 를 붙일지 (HTTPS 환경에서 true)
 */
@ConfigurationProperties(prefix = "duri.auth")
public record AuthProperties(String frontendUrl, boolean cookieSecure) {
}
