package com.duri.auth.support;

import com.duri.common.component.RedisComponent;
import com.duri.common.type.RedisKeys;
import com.duri.config.jwt.JwtTokenProvider;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * 로그인 세션(기기) 저장소. 로그인 한 번이 세션 하나다 (docs/spec.md "인증")
 *
 * <p>Redis 키 세 개를 같은 TTL(미활동 만료)로 묶어 관리한다.
 * <ul>
 *   <li>{@code REFRESH_TOKEN:{사용자}:{세션}} 현재 리프레시 토큰. 갱신마다 compare-and-set 으로 교체
 *   <li>{@code SESSION:{사용자}:{세션}} 기기 이름, 로그인 시각, 마지막 사용 시각 (JSON)
 *   <li>{@code SESSIONS:{사용자}} 세션 번호 집합. 목록을 볼 때 만료된 번호를 정리한다
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthSessionStore {

  /** 한 사용자가 동시에 유지할 수 있는 세션 수. 넘으면 마지막 사용이 가장 오래된 세션을 지운다 */
  public static final int MAX_SESSIONS = 10;

  private static final Comparator<Session> OLDEST_FIRST =
      Comparator.comparing(Session::lastUsedAt).thenComparing(Session::createdAt);

  private final RedisComponent redisComponent;
  private final JwtTokenProvider jwtTokenProvider;
  private final ObjectMapper objectMapper;
  private final Clock clock;

  /**
   * 새 세션 번호
   *
   * @return 세션 번호 (UUID)
   */
  public static String newSessionId() {
    return UUID.randomUUID().toString();
  }

  /**
   * 세션 저장 (로그인). 최대 개수를 넘으면 가장 오래 안 쓴 세션을 지운다
   *
   * @param userId       사용자 번호
   * @param sessionId    세션 번호
   * @param userAgent    로그인한 브라우저의 User-Agent
   * @param refreshToken 첫 리프레시 토큰
   */
  public void save(Long userId, String sessionId, String userAgent, String refreshToken) {
    Instant now = clock.instant();
    Session session = new Session(sessionId, DeviceNames.of(userAgent),
        DeviceNames.isMobile(userAgent), now, now);
    long ttl = jwtTokenProvider.getSessionIdleTimeoutMs();
    redisComponent.setStringValue(refreshKey(userId, sessionId), refreshToken, ttl,
        TimeUnit.MILLISECONDS);
    writeSession(userId, session);
    redisComponent.addToSet(RedisKeys.SESSIONS.key(userId), sessionId, ttl, TimeUnit.MILLISECONDS);
    evictOverflow(userId);
  }

  /**
   * 저장된 리프레시 토큰
   *
   * @param userId    사용자 번호
   * @param sessionId 세션 번호
   * @return 리프레시 토큰, 세션이 없으면 null
   */
  public String getRefreshToken(Long userId, String sessionId) {
    return redisComponent.getStringValue(refreshKey(userId, sessionId));
  }

  /**
   * 세션이 살아 있는지 (요청마다 확인한다)
   *
   * @param userId    사용자 번호
   * @param sessionId 세션 번호
   * @return 있으면 true
   */
  public boolean exists(Long userId, String sessionId) {
    return sessionId != null && getRefreshToken(userId, sessionId) != null;
  }

  /**
   * 리프레시 토큰 교체 (갱신). 성공하면 마지막 사용 시각과 TTL 을 갱신한다
   *
   * @param userId          사용자 번호
   * @param sessionId       세션 번호
   * @param oldRefreshToken 지금 저장돼 있어야 하는 토큰
   * @param newRefreshToken 새 토큰
   * @return 교체했으면 true (동시에 다른 요청이 먼저 바꿨거나 만료됐으면 false)
   */
  public boolean rotate(Long userId, String sessionId, String oldRefreshToken,
      String newRefreshToken) {
    long ttl = jwtTokenProvider.getSessionIdleTimeoutMs();
    boolean replaced = redisComponent.compareAndSet(refreshKey(userId, sessionId),
        oldRefreshToken, newRefreshToken, ttl, TimeUnit.MILLISECONDS);
    if (replaced) {
      Instant now = clock.instant();
      Session session = readSession(userId, sessionId);
      writeSession(userId, session == null
          ? new Session(sessionId, DeviceNames.UNKNOWN, false, now, now)
          : session.usedAt(now));
      redisComponent.addToSet(RedisKeys.SESSIONS.key(userId), sessionId, ttl,
          TimeUnit.MILLISECONDS);
    }
    return replaced;
  }

  /**
   * 세션 삭제 (로그아웃, 재사용 감지, 다른 기기에서 로그아웃)
   *
   * @param userId    사용자 번호
   * @param sessionId 세션 번호
   */
  public void delete(Long userId, String sessionId) {
    redisComponent.deleteKey(refreshKey(userId, sessionId));
    redisComponent.deleteKey(RedisKeys.SESSION.key(userId, sessionId));
    redisComponent.removeFromSet(RedisKeys.SESSIONS.key(userId), sessionId);
  }

  /**
   * 살아 있는 세션 목록. 만료된 세션 번호는 집합에서 지운다
   *
   * @param userId 사용자 번호
   * @return 세션들 (순서 없음)
   */
  public List<Session> getSessionList(Long userId) {
    List<Session> sessions = new ArrayList<>();
    for (String sessionId : redisComponent.getSetMembers(RedisKeys.SESSIONS.key(userId))) {
      Session session = exists(userId, sessionId) ? readSession(userId, sessionId) : null;
      if (session == null) {
        delete(userId, sessionId);
      } else {
        sessions.add(session);
      }
    }
    return sessions;
  }

  private void evictOverflow(Long userId) {
    List<Session> sessions = getSessionList(userId);
    if (sessions.size() <= MAX_SESSIONS) {
      return;
    }
    sessions.stream()
        .sorted(OLDEST_FIRST)
        .limit(sessions.size() - MAX_SESSIONS)
        .forEach(oldest -> delete(userId, oldest.id()));
  }

  private Session readSession(Long userId, String sessionId) {
    String json = redisComponent.getStringValue(RedisKeys.SESSION.key(userId, sessionId));
    if (json == null) {
      return null;
    }
    try {
      return objectMapper.readValue(json, Session.class);
    } catch (JacksonException e) {
      log.warn("[Session] 기기 정보 해석 실패 user={}: {}", userId, e.getMessage());
      return null;
    }
  }

  private void writeSession(Long userId, Session session) {
    try {
      redisComponent.setStringValue(RedisKeys.SESSION.key(userId, session.id()),
          objectMapper.writeValueAsString(session), jwtTokenProvider.getSessionIdleTimeoutMs(),
          TimeUnit.MILLISECONDS);
    } catch (JacksonException e) {
      log.warn("[Session] 기기 정보 저장 실패 user={}: {}", userId, e.getMessage());
    }
  }

  private static String refreshKey(Long userId, String sessionId) {
    return RedisKeys.REFRESH_TOKEN.key(userId, sessionId);
  }

  /**
   * 세션(로그인한 기기)
   *
   * @param id         세션 번호
   * @param device     기기 이름 (예: "Chrome · macOS")
   * @param mobile     휴대폰·태블릿 여부
   * @param createdAt  로그인 시각
   * @param lastUsedAt 마지막으로 토큰을 갱신한 시각
   */
  public record Session(String id, String device, boolean mobile, Instant createdAt,
      Instant lastUsedAt) {

    /**
     * 마지막 사용 시각만 바꾼 세션
     *
     * @param time 사용 시각
     * @return 새 세션 값
     */
    public Session usedAt(Instant time) {
      return new Session(id, device, mobile, createdAt, time);
    }
  }
}
