package com.duri.auth.service;

import com.duri.auth.dto.AuthDto;
import com.duri.auth.support.AuthSessionStore;
import com.duri.common.component.RedisComponent;
import com.duri.common.exception.ApiException;
import com.duri.common.type.ApiStatus;
import com.duri.common.type.RedisKeys;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.config.security.oauth.OauthUserInfo;
import com.duri.domain.entity.AuthProvider;
import com.duri.domain.entity.User;
import com.duri.domain.repository.UserRepository;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증 서비스 (소셜 로그인, 토큰 갱신, 로그아웃, 로그인된 기기)
 *
 * <p>로그인 한 번이 세션(기기) 하나다. 세션마다 리프레시 토큰을 따로 두므로 여러 기기에서 동시에 로그인할 수 있다
 * ({@link AuthSessionStore}). 액세스·리프레시 토큰은 모두 세션 번호({@code sid})를 담는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final JwtTokenProvider jwtTokenProvider;
  private final RedisComponent redisComponent;
  private final AuthSessionStore authSessionStore;

  /**
   * 소셜 로그인 — 처음이면 가입, 아니면 프로필을 최신 값으로 반영한 뒤 새 세션으로 토큰 발급
   *
   * @param userInfo  제공자가 준 사용자 정보
   * @param userAgent 로그인한 브라우저의 User-Agent (기기 이름용)
   * @return 토큰 쌍
   */
  @Transactional
  public AuthDto.TokenPair loginWithOauth(OauthUserInfo userInfo, String userAgent) {
    User user = userRepository
        .findByProviderAndProviderId(userInfo.provider(), userInfo.providerId())
        .map(found -> {
          found.updateProviderProfile(userInfo.email(), userInfo.profileImageUrl());
          return found;
        })
        .orElseGet(() -> userRepository.save(User.create(
            userInfo.provider(), userInfo.providerId(), userInfo.email(),
            userInfo.nickname(), userInfo.profileImageUrl())));
    return startSession(user.getId(), userAgent);
  }

  /**
   * 개발 계정 로그인 (local 전용). 계정이 없으면 만든다
   *
   * @param account   개발 계정
   * @param userAgent User-Agent
   * @return 토큰 쌍
   */
  @Transactional
  public AuthDto.TokenPair loginDev(AuthDto.DevAccount account, String userAgent) {
    String providerId = "dev-" + account.name().toLowerCase(Locale.ROOT);
    User user = userRepository.findByProviderAndProviderId(AuthProvider.DEV, providerId)
        .orElseGet(() -> userRepository.save(User.create(
            AuthProvider.DEV, providerId, null, "개발 계정 " + account.name(), null)));
    return startSession(user.getId(), userAgent);
  }

  /**
   * 토큰 갱신. 그 세션의 리프레시 토큰을 새것으로 바꾼다 (Rotation)
   *
   * <p>저장된 토큰과 다른(이미 쓴) 토큰이 오면 탈취 가능성이 있어 그 세션만 끊는다. 다른 기기는 그대로다.
   *
   * @param refreshToken 쿠키의 리프레시 토큰
   * @return 새 토큰 쌍
   */
  @Transactional(readOnly = true)
  public AuthDto.TokenPair refresh(String refreshToken) {
    Claims claims = parseRefreshClaims(refreshToken);
    Long userId = JwtTokenProvider.userIdOf(claims);
    String sessionId = JwtTokenProvider.sessionIdOf(claims);
    Instant authTime = jwtTokenProvider.getAuthTime(refreshToken);
    if (userId == null || sessionId == null || authTime == null) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    verifyStoredRefreshToken(userId, sessionId, refreshToken);
    if (!userRepository.existsById(userId)) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }

    String newAccessToken = jwtTokenProvider.createAccessToken(userId, sessionId);
    String newRefreshToken = jwtTokenProvider.createRefreshToken(userId, sessionId, authTime);
    if (!authSessionStore.rotate(userId, sessionId, refreshToken, newRefreshToken)) {
      // 같은 토큰으로 동시에 들어온 다른 요청이 먼저 교체했거나, 그 사이 만료됨
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    return AuthDto.TokenPair.of(newAccessToken, newRefreshToken);
  }

  /**
   * 로그아웃. 이 기기 세션만 끝내고 액세스 토큰을 남은 유효 시간 동안 차단한다
   *
   * @param refreshToken 쿠키의 리프레시 토큰 (없을 수 있다)
   * @param accessToken  Authorization 헤더의 액세스 토큰 (없을 수 있다)
   */
  public void logout(String refreshToken, String accessToken) {
    Claims claims = validClaimsOrNull(refreshToken);
    if (claims == null) {
      claims = validClaimsOrNull(accessToken);
    }
    Long userId = claims == null ? null : JwtTokenProvider.userIdOf(claims);
    String sessionId = claims == null ? null : JwtTokenProvider.sessionIdOf(claims);
    if (userId != null && sessionId != null) {
      authSessionStore.delete(userId, sessionId);
    }
    denyAccessToken(accessToken);
  }

  /**
   * 로그인된 기기 목록. 이 기기 먼저, 나머지는 마지막 사용 최신순
   *
   * @param userId           사용자 번호
   * @param currentSessionId 요청한 기기의 세션 번호
   * @return 세션 목록
   */
  public List<AuthDto.SessionResponse> getSessionList(Long userId, String currentSessionId) {
    return authSessionStore.getSessionList(userId).stream()
        .map(session -> AuthDto.SessionResponse.from(session, currentSessionId))
        .sorted(Comparator.comparing(AuthDto.SessionResponse::current).reversed()
            .thenComparing(AuthDto.SessionResponse::lastUsedAt, Comparator.reverseOrder()))
        .toList();
  }

  /**
   * 그 기기 로그아웃
   *
   * @param userId    사용자 번호
   * @param sessionId 끝낼 세션 번호
   */
  public void deleteSession(Long userId, String sessionId) {
    if (!authSessionStore.exists(userId, sessionId)) {
      throw new ApiException(ApiStatus.AUTH_SESSION_NOT_FOUND);
    }
    authSessionStore.delete(userId, sessionId);
  }

  /**
   * 이 기기를 빼고 모두 로그아웃
   *
   * @param userId           사용자 번호
   * @param currentSessionId 남길 세션 번호
   */
  public void deleteOtherSessions(Long userId, String currentSessionId) {
    authSessionStore.getSessionList(userId).stream()
        .filter(session -> !session.id().equals(currentSessionId))
        .forEach(session -> authSessionStore.delete(userId, session.id()));
  }

  private AuthDto.TokenPair startSession(Long userId, String userAgent) {
    String sessionId = AuthSessionStore.newSessionId();
    String accessToken = jwtTokenProvider.createAccessToken(userId, sessionId);
    // 로그인 시점이 최초 로그인 시각(authTime)이 된다
    String refreshToken = jwtTokenProvider.createRefreshToken(userId, sessionId, Instant.now());
    authSessionStore.save(userId, sessionId, userAgent, refreshToken);
    return AuthDto.TokenPair.of(accessToken, refreshToken);
  }

  private Claims parseRefreshClaims(String refreshToken) {
    Claims claims = validClaimsOrNull(refreshToken);
    if (claims == null) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    return claims;
  }

  private Claims validClaimsOrNull(String token) {
    return StringUtils.isBlank(token) ? null : jwtTokenProvider.getValidClaims(token);
  }

  private void verifyStoredRefreshToken(Long userId, String sessionId, String refreshToken) {
    String storedToken = authSessionStore.getRefreshToken(userId, sessionId);
    if (StringUtils.isBlank(storedToken)) {
      // 미활동 만료(Redis TTL), 로그아웃, 다른 기기에서 로그아웃시킴
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    if (!storedToken.equals(refreshToken)) {
      // 리프레시 토큰 재사용 감지 — 탈취 가능성이 있어 이 세션만 끊는다
      log.warn("리프레시 토큰 재사용 감지: 세션 무효화 user={}", userId);
      authSessionStore.delete(userId, sessionId);
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
  }

  private void denyAccessToken(String accessToken) {
    Claims claims = validClaimsOrNull(accessToken);
    if (claims == null || claims.getId() == null) {
      return;
    }
    long remainingMs = claims.getExpiration().getTime() - System.currentTimeMillis();
    if (remainingMs > 0) {
      redisComponent.setStringValue(RedisKeys.ACCESS_TOKEN_DENY.key(claims.getId()), "1",
          remainingMs, TimeUnit.MILLISECONDS);
    }
  }
}
