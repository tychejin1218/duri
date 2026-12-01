package com.duri.config.security.oauth;

import com.duri.common.component.RedisComponent;
import com.duri.common.type.RedisKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.stereotype.Component;

/**
 * 소셜 로그인 인가 요청을 서버 세션 대신 Redis 에 저장
 *
 * <p>로그인 시작 때 만든 인가 요청을 state 값을 키로 {@value RedisKeys#NAMESPACE} Redis 에 10분 두고,
 * 제공자가 돌려보낸 콜백의 state 로 꺼내 지운다. 세션을 쓰지 않아 서버를 여러 대로 늘려도 동작한다.
 *
 * <p>값은 Spring Security 의 직렬화 형식으로 저장하고, 읽을 때는 Spring Security·JDK 클래스만 허용해
 * 다른 클래스가 역직렬화되지 않게 막는다. 저장소는 서버만 쓰는 Redis 라 외부 입력이 아니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisOauthAuthorizationRequestRepository
    implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

  private static final ObjectInputFilter ALLOWED_CLASSES = ObjectInputFilter.Config.createFilter(
      "org.springframework.security.**;java.**;!*");

  private final RedisComponent redisComponent;

  @Override
  public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
    String state = request.getParameter(OAuth2ParameterNames.STATE);
    if (StringUtils.isBlank(state)) {
      return null;
    }
    return deserialize(redisComponent.getStringValue(RedisKeys.OAUTH_AUTH_REQUEST.key(state)));
  }

  @Override
  public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
      HttpServletRequest request, HttpServletResponse response) {
    if (authorizationRequest == null) {
      return;
    }
    redisComponent.setStringValue(
        RedisKeys.OAUTH_AUTH_REQUEST.key(authorizationRequest.getState()),
        serialize(authorizationRequest),
        RedisKeys.OAUTH_AUTH_REQUEST.getTtl(),
        TimeUnit.SECONDS);
  }

  @Override
  public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
      HttpServletResponse response) {
    OAuth2AuthorizationRequest authorizationRequest = loadAuthorizationRequest(request);
    if (authorizationRequest != null) {
      redisComponent.deleteKey(RedisKeys.OAUTH_AUTH_REQUEST.key(authorizationRequest.getState()));
    }
    return authorizationRequest;
  }

  private String serialize(OAuth2AuthorizationRequest authorizationRequest) {
    try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(authorizationRequest);
      out.flush();
      return Base64.getEncoder().encodeToString(bytes.toByteArray());
    } catch (IOException e) {
      throw new IllegalStateException("인가 요청 직렬화 실패", e);
    }
  }

  private OAuth2AuthorizationRequest deserialize(String value) {
    if (value == null) {
      return null;
    }
    try (ObjectInputStream in = new ObjectInputStream(
        new ByteArrayInputStream(Base64.getDecoder().decode(value)))) {
      in.setObjectInputFilter(ALLOWED_CLASSES);
      return (OAuth2AuthorizationRequest) in.readObject();
    } catch (IOException | ClassNotFoundException | ClassCastException
        | IllegalArgumentException e) {
      log.warn("인가 요청 역직렬화 실패: {}", e.getMessage());
      return null;
    }
  }
}
