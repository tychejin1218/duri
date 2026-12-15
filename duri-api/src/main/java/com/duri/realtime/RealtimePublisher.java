package com.duri.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * 커밋된 변경을 Redis 채널로 보낸다. 모든 서버의 {@link RealtimeRelay} 가 받아 WebSocket 으로 전달한다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RealtimePublisher {

  /** 서버 사이 실시간 메시지 채널 */
  public static final String CHANNEL = "duri:realtime";

  private final StringRedisTemplate stringRedisTemplate;
  private final ObjectMapper objectMapper;

  /**
   * 커밋 후 Redis 로 발행. 실패해도 요청은 이미 커밋됐으므로 로그만 남긴다
   *
   * @param event 받는 사람과 메시지
   */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void publish(RealtimeEvent event) {
    try {
      stringRedisTemplate.convertAndSend(CHANNEL, objectMapper.writeValueAsString(event));
    } catch (JacksonException | DataAccessException e) {
      log.warn("[Realtime] 발행 실패 type={}: {}", event.message().type(), e.getMessage());
    }
  }
}
