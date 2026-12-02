package com.duri.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 시각 설정. 서비스는 {@code Instant.now()} 대신 이 Clock 을 써서 테스트에서 시각을 고정할 수 있게 한다.
 */
@Configuration
public class ClockConfig {

  /**
   * UTC 시스템 시계
   *
   * @return Clock
   */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
