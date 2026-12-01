package com.duri.auth.service;

import com.duri.auth.dto.AuthDto;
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
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증 서비스 (소셜 로그인, 토큰 갱신, 로그아웃)
 *
 * <p>리프레시 토큰은 사용자당 하나를 Redis({@code DURI:AUTH:REFRESH_TOKEN:{사용자 번호}})에 둔다.
 * 그래서 다른 기기에서 새로 로그인하면 이전 기기의 세션은 다음 갱신 때 끝난다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final JwtTokenProvider jwtTokenProvider;
  private final RedisComponent redisComponent;

  /**
   * 소셜 로그인 — 처음이면 가입, 아니면 프로필을 최신 값으로 반영한 뒤 토큰 발급
   *
   * @param userInfo 제공자 사용자 정보
   * @return 토큰 쌍
   */
  @Transactional
  public AuthDto.TokenPair loginWithOauth(OauthUserInfo userInfo) {
    User user = userRepository
        .findByProviderAndProviderId(userInfo.provider(), userInfo.providerId())
        .map(found -> {
          found.updateProviderProfile(userInfo.email(), userInfo.profileImageUrl());
          return found;
        })
        .orElseGet(() -> userRepository.save(User.create(
            userInfo.provider(), userInfo.providerId(), userInfo.email(),
            userInfo.nickname(), userInfo.profileImageUrl())));
    return issueTokenPair(user.getId());
  }

  /**
   * 개발 계정 로그인 (local 프로파일의 DevAuthController 에서만 부른다)
   *
   * @param account 개발 계정
   * @return 토큰 쌍
   */
  @Transactional
  public AuthDto.TokenPair loginDev(AuthDto.DevAccount account) {
    String providerId = "dev-" + account.name().toLowerCase(Locale.ROOT);
    User user = userRepository.findByProviderAndProviderId(AuthProvider.DEV, providerId)
        .orElseGet(() -> userRepository.save(User.create(
            AuthProvider.DEV, providerId, null, "개발 계정 " + account.name(), null)));
    return issueTokenPair(user.getId());
  }

  /**
   * 토큰 재발급 (Refresh Token Rotation)
   *
   * <ol>
   *   <li>서명·만료 검증 — 절대 만료가 지났으면 실패
   *   <li>Redis 저장값 확인 — 없으면 미활동 만료 또는 로그아웃, 다르면 이미 쓴 토큰의 재사용(탈취 의심)이라
   *       그 사용자의 세션을 끊는다
   *   <li>새 리프레시 토큰으로 compare-and-set 교체하면서 Redis TTL 을 미활동 만료만큼 연장
   * </ol>
   *
   * @param refreshToken 쿠키로 받은 리프레시 토큰
   * @return 새 토큰 쌍
   * @throws ApiException {@link ApiStatus#AUTH_REFRESH_TOKEN_INVALID}
   */
  @Transactional(readOnly = true)
  public AuthDto.TokenPair refresh(String refreshToken) {
    Claims claims = parseRefreshClaims(refreshToken);
    Long userId = JwtTokenProvider.userIdOf(claims);
    Instant authTime = jwtTokenProvider.getAuthTime(refreshToken);
    if (userId == null || authTime == null) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }

    String redisKey = RedisKeys.REFRESH_TOKEN.key(userId);
    verifyStoredRefreshToken(redisKey, refreshToken);

    if (!userRepository.existsById(userId)) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }

    String newAccessToken = jwtTokenProvider.createAccessToken(userId);
    String newRefreshToken = jwtTokenProvider.createRefreshToken(userId, authTime);
    boolean replaced = redisComponent.compareAndSet(redisKey, refreshToken, newRefreshToken,
        jwtTokenProvider.getSessionIdleTimeoutMs(), TimeUnit.MILLISECONDS);
    if (!replaced) {
      // 같은 토큰으로 동시에 들어온 다른 요청이 먼저 교체했거나, 그 사이 만료됨
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    return AuthDto.TokenPair.of(newAccessToken, newRefreshToken);
  }

  /**
   * 로그아웃
   *
   * <p>Redis 의 리프레시 토큰을 지우고, 현재 액세스 토큰은 남은 유효 시간 동안 차단 목록에 올린다.
   * 토큰이 이미 만료됐거나 없어도 실패로 응답하지 않는다 (로그아웃은 항상 성공해야 한다).
   *
   * @param refreshToken 쿠키의 리프레시 토큰 (없으면 null)
   * @param accessToken  Authorization 헤더의 액세스 토큰 (없으면 null)
   */
  public void logout(String refreshToken, String accessToken) {
    Claims refreshClaims = StringUtils.isBlank(refreshToken)
        ? null : jwtTokenProvider.getValidClaims(refreshToken);
    Long userId = refreshClaims == null ? null : JwtTokenProvider.userIdOf(refreshClaims);
    if (userId != null) {
      redisComponent.deleteKey(RedisKeys.REFRESH_TOKEN.key(userId));
    }
    denyAccessToken(accessToken);
  }

  private Claims parseRefreshClaims(String refreshToken) {
    Claims claims = StringUtils.isBlank(refreshToken)
        ? null : jwtTokenProvider.getValidClaims(refreshToken);
    if (claims == null) {
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    return claims;
  }

  private void verifyStoredRefreshToken(String redisKey, String refreshToken) {
    String storedToken = redisComponent.getStringValue(redisKey);
    if (StringUtils.isBlank(storedToken)) {
      // 미활동 만료(Redis TTL) 또는 로그아웃
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
    if (!storedToken.equals(refreshToken)) {
      // 리프레시 토큰 재사용 감지 — 탈취 가능성이 있어 세션을 끊는다
      log.warn("리프레시 토큰 재사용 감지: 세션 무효화");
      redisComponent.deleteKey(redisKey);
      throw new ApiException(ApiStatus.AUTH_REFRESH_TOKEN_INVALID);
    }
  }

  private AuthDto.TokenPair issueTokenPair(Long userId) {
    String accessToken = jwtTokenProvider.createAccessToken(userId);
    // 로그인 시점이 최초 로그인 시각(authTime)이 된다
    String refreshToken = jwtTokenProvider.createRefreshToken(userId, Instant.now());
    redisComponent.setStringValue(RedisKeys.REFRESH_TOKEN.key(userId), refreshToken,
        jwtTokenProvider.getSessionIdleTimeoutMs(), TimeUnit.MILLISECONDS);
    return AuthDto.TokenPair.of(accessToken, refreshToken);
  }

  private void denyAccessToken(String accessToken) {
    if (StringUtils.isBlank(accessToken)) {
      return;
    }
    Claims claims = jwtTokenProvider.getValidClaims(accessToken);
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
