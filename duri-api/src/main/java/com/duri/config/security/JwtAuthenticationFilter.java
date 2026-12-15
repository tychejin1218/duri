package com.duri.config.security;

import com.duri.auth.support.AuthSessionStore;
import com.duri.common.component.RedisComponent;
import com.duri.common.type.RedisKeys;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.config.web.TraceIdFilter;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * JWT 인증 필터
 *
 * <p>Authorization 헤더의 Bearer 토큰을 검증해 SecurityContext 에 사용자 번호(Long)를 principal 로 넣는다.
 * 컨트롤러에서는 {@code @AuthenticationPrincipal Long userId} 로 받는다.
 * 로그아웃으로 차단 목록(Redis)에 오른 토큰은 인증하지 않는다.
 *
 * <p>인증에 성공하면 사용자 번호를 MDC 에 넣어 로그 줄에 남긴다. MDC 정리는 가장 바깥 필터인
 * {@link TraceIdFilter} 가 맡는다.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  /** 인증된 요청의 세션 번호를 담는 요청 속성 이름 (컨트롤러는 {@code @RequestAttribute} 로 읽는다) */
  public static final String SESSION_ID_ATTRIBUTE = "duri.sessionId";

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenProvider jwtTokenProvider;
  private final RedisComponent redisComponent;
  private final AuthSessionStore authSessionStore;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    String token = resolveToken(request);
    Claims claims = StringUtils.isNotBlank(token) ? jwtTokenProvider.getValidClaims(token) : null;
    Long userId = claims == null ? null : JwtTokenProvider.userIdOf(claims);
    String sessionId = claims == null ? null : JwtTokenProvider.sessionIdOf(claims);
    // 세션이 지워졌으면(로그아웃, 다른 기기에서 로그아웃시킴) 액세스 토큰이 아직 유효해도 거부한다
    if (userId != null && !isDenied(claims) && authSessionStore.exists(userId, sessionId)) {
      UsernamePasswordAuthenticationToken authentication =
          new UsernamePasswordAuthenticationToken(userId, null, List.of());
      SecurityContextHolder.getContext().setAuthentication(authentication);
      MDC.put(TraceIdFilter.MEMBER_MDC_KEY, String.valueOf(userId));
      request.setAttribute(SESSION_ID_ATTRIBUTE, sessionId);
    }

    filterChain.doFilter(request, response);
  }

  /**
   * 로그아웃으로 차단 목록에 오른 토큰인지 확인
   *
   * <p>Redis 장애 시에는 조회 결과가 null 이라 차단하지 않는다 (가용성 우선).
   */
  private boolean isDenied(Claims claims) {
    String jti = claims.getId();
    return jti != null
        && redisComponent.getStringValue(RedisKeys.ACCESS_TOKEN_DENY.key(jti)) != null;
  }

  private String resolveToken(HttpServletRequest request) {
    String bearerToken = request.getHeader("Authorization");
    if (StringUtils.isNotBlank(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
      return bearerToken.substring(BEARER_PREFIX.length());
    }
    return null;
  }
}
