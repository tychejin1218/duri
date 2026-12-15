package com.duri.common.type;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Redis 키 및 TTL 정의
 *
 * <p>키 형식: {@code {NAMESPACE}:{도메인}:{용도}:{식별자...}} (예: {@code DURI:AUTH:REFRESH_TOKEN:3}).
 * 구분자는 {@value #DELIMITER} 하나만 쓰고, 키는 반드시 {@link #key(Object...)} 로 만든다.
 *
 * <ul>
 *   <li>식별자 안의 {@value #DELIMITER} 는 {@value #ESCAPED_DELIMITER} 로 바꾼다.
 *   <li>식별자에는 이메일 같은 개인정보 대신 사용자 번호를 쓴다. 키는 모니터링 화면과 로그에 그대로 보인다.
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum RedisKeys {

  // TTL 0 은 코드에서 계산한다는 뜻이다
  REFRESH_TOKEN("AUTH:REFRESH_TOKEN", 0),  // {사용자 번호}:{세션 번호}, TTL = jwt.session-idle-timeout-ms
  SESSION("AUTH:SESSION", 0),  // {사용자 번호}:{세션 번호}, 기기 정보 JSON, TTL = 리프레시 토큰과 같음
  SESSIONS("AUTH:SESSIONS", 0),  // {사용자 번호}, 세션 번호 집합, TTL = 마지막으로 연장한 세션과 같음
  ACCESS_TOKEN_DENY("AUTH:ACCESS_TOKEN_DENY", 0),  // {jti}, TTL = Access 토큰 남은 유효 시간
  OAUTH_AUTH_REQUEST("AUTH:OAUTH_AUTH_REQUEST", 600),  // {state}, 소셜 로그인 인가 요청 10분 (사람이 로그인하는 시간)
  COUPLE_INVITE_FAIL("COUPLE:INVITE_FAIL", 3600);  // {사용자 번호}, 초대 코드 입력 실패 횟수 1시간

  /** 서비스 이름 접두사 */
  public static final String NAMESPACE = "DURI";

  /** 키 조각 구분자 */
  public static final String DELIMITER = ":";

  /** 식별자 안의 구분자를 바꿀 문자 */
  public static final String ESCAPED_DELIMITER = "_";

  private final String path;
  private final long ttl;

  /**
   * Redis 키 생성
   *
   * @param ids 식별자 (여러 개면 순서대로 구분자로 잇는다. null 은 빈 문자열)
   * @return {@code DURI:{path}:{id1}:{id2}...}
   */
  public String key(Object... ids) {
    String prefix = NAMESPACE + DELIMITER + path;
    if (ids.length == 0) {
      return prefix;
    }
    return prefix + DELIMITER + Arrays.stream(ids)
        .map(id -> Objects.toString(id, "").replace(DELIMITER, ESCAPED_DELIMITER))
        .collect(Collectors.joining(DELIMITER));
  }
}
