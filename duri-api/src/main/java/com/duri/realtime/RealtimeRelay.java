package com.duri.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Redis 채널에서 받은 메시지를 이 서버에 붙은 받는 사람의 WebSocket 세션으로 보낸다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RealtimeRelay implements MessageListener {

  /** 사용자 개인 큐. 클라이언트는 {@code /user/queue/changes} 를 구독한다 */
  public static final String USER_QUEUE = "/queue/changes";

  private final SimpMessagingTemplate simpMessagingTemplate;
  private final ObjectMapper objectMapper;

  @Override
  public void onMessage(Message message, byte[] pattern) {
    RealtimeEvent event;
    try {
      event = objectMapper.readValue(message.getBody(), RealtimeEvent.class);
    } catch (JacksonException e) {
      log.warn("[Realtime] 메시지 해석 실패: {}", e.getMessage());
      return;
    }
    event.recipients().forEach(userId -> simpMessagingTemplate.convertAndSendToUser(
        String.valueOf(userId), USER_QUEUE, event.message()));
  }
}
