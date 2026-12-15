package com.duri.realtime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * 실시간 메시지 Redis 구독 설정
 */
@Configuration
public class RealtimeConfig {

  /**
   * {@link RealtimePublisher#CHANNEL} 구독 컨테이너
   *
   * @param connectionFactory Redis 연결
   * @param relay             받은 메시지를 WebSocket 으로 보내는 리스너
   * @return 리스너 컨테이너
   */
  @Bean
  public RedisMessageListenerContainer realtimeListenerContainer(
      RedisConnectionFactory connectionFactory, RealtimeRelay relay) {
    RedisMessageListenerContainer container = new RedisMessageListenerContainer();
    container.setConnectionFactory(connectionFactory);
    container.addMessageListener(relay, new ChannelTopic(RealtimePublisher.CHANNEL));
    return container;
  }
}
