package com.duri.config.websocket;

import com.duri.auth.support.AuthSessionStore;
import com.duri.common.component.RedisComponent;
import com.duri.common.type.RedisKeys;
import com.duri.config.jwt.JwtTokenProvider;
import com.duri.realtime.RealtimeRelay;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * STOMP 인증과 구독 제한
 *
 * <p>CONNECT 프레임의 {@code Authorization: Bearer} 헤더를 검증해 사용자를 정한다. 구독은 개인 큐
 * {@code /user/queue/changes} 만, 클라이언트 SEND 는 받지 않는다. 예외를 던지면 클라이언트에 ERROR 프레임이 간다.
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

  /** 클라이언트가 구독할 수 있는 유일한 목적지 */
  public static final String CHANGES_DESTINATION = "/user" + RealtimeRelay.USER_QUEUE;

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenProvider jwtTokenProvider;
  private final RedisComponent redisComponent;
  private final AuthSessionStore authSessionStore;

  @Override
  public Message<?> preSend(Message<?> message, MessageChannel channel) {
    StompHeaderAccessor accessor =
        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
    if (accessor == null || accessor.getCommand() == null) {
      return message;
    }
    switch (accessor.getCommand()) {
      case CONNECT -> accessor.setUser(new StompPrincipal(String.valueOf(authenticate(accessor))));
      case SUBSCRIBE -> checkSubscription(accessor);
      case SEND -> throw new MessageDeliveryException("메시지를 보낼 수 없습니다.");
      default -> {
        // 그 밖의 프레임(DISCONNECT, UNSUBSCRIBE 등)은 그대로 통과
      }
    }
    return message;
  }

  private static void checkSubscription(StompHeaderAccessor accessor) {
    if (accessor.getUser() == null || !CHANGES_DESTINATION.equals(accessor.getDestination())) {
      throw new MessageDeliveryException("구독할 수 없는 목적지입니다.");
    }
  }

  private Long authenticate(StompHeaderAccessor accessor) {
    String header = accessor.getFirstNativeHeader("Authorization");
    String token = header != null && header.startsWith(BEARER_PREFIX)
        ? header.substring(BEARER_PREFIX.length()) : null;
    Claims claims = StringUtils.isNotBlank(token) ? jwtTokenProvider.getValidClaims(token) : null;
    Long userId = claims == null ? null : JwtTokenProvider.userIdOf(claims);
    if (userId == null || isDenied(claims)
        || !authSessionStore.exists(userId, JwtTokenProvider.sessionIdOf(claims))) {
      throw new MessageDeliveryException("인증이 필요합니다.");
    }
    return userId;
  }

  private boolean isDenied(Claims claims) {
    String jti = claims.getId();
    return jti != null
        && redisComponent.getStringValue(RedisKeys.ACCESS_TOKEN_DENY.key(jti)) != null;
  }
}
