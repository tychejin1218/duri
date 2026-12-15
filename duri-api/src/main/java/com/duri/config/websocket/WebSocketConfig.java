package com.duri.config.websocket;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP over WebSocket 설정 (docs/spec.md "실시간")
 *
 * <p>엔드포인트는 context-path 뒤 {@code /ws} (즉 {@code /api/ws}), SockJS 없이 순수 WebSocket 이다.
 * 메시지는 서버 메모리 브로커가 이 서버에 붙은 세션에 전달하고, 서버 사이는 Redis 채널이 잇는다.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  private static final long HEARTBEAT_MS = 10_000;

  private final StompAuthInterceptor stompAuthInterceptor;
  private final TaskScheduler messageBrokerTaskScheduler;
  private final String[] allowedOriginPatterns;

  /**
   * 생성자
   *
   * @param stompAuthInterceptor        STOMP 인증 인터셉터
   * @param messageBrokerTaskScheduler 하트비트 스케줄러 (브로커 설정이 만드는 빈이라 지연 주입)
   * @param corsAllowedOrigins          허용 오리진 패턴 (쉼표 구분, HTTP CORS 와 같은 값)
   */
  public WebSocketConfig(StompAuthInterceptor stompAuthInterceptor,
      @Lazy TaskScheduler messageBrokerTaskScheduler,
      @Value("${cors.allowed-origins}") String corsAllowedOrigins) {
    this.stompAuthInterceptor = stompAuthInterceptor;
    this.messageBrokerTaskScheduler = messageBrokerTaskScheduler;
    this.allowedOriginPatterns = Arrays.stream(corsAllowedOrigins.split(","))
        .map(String::trim)
        .filter(origin -> !origin.isEmpty())
        .toArray(String[]::new);
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
    registry.addEndpoint("/ws").setAllowedOriginPatterns(allowedOriginPatterns);
  }

  @Override
  public void configureMessageBroker(MessageBrokerRegistry registry) {
    registry.enableSimpleBroker("/queue")
        .setHeartbeatValue(new long[] {HEARTBEAT_MS, HEARTBEAT_MS})
        .setTaskScheduler(messageBrokerTaskScheduler);
    registry.setUserDestinationPrefix("/user");
  }

  @Override
  public void configureClientInboundChannel(ChannelRegistration registration) {
    registration.interceptors(stompAuthInterceptor);
  }
}
