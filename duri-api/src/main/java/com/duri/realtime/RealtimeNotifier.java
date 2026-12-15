package com.duri.realtime;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * 서비스에서 실시간 메시지를 발행한다. 실제 전송은 커밋 후 {@link RealtimePublisher} 가 한다
 */
@Component
@RequiredArgsConstructor
public class RealtimeNotifier {

  private final ApplicationEventPublisher applicationEventPublisher;

  /**
   * 메시지 발행. null 인 받는 사람은 뺀다
   *
   * @param message    메시지
   * @param recipients 받는 사용자 번호
   */
  public void notify(RealtimeMessage message, Long... recipients) {
    Set<Long> targets = new LinkedHashSet<>();
    Arrays.stream(recipients).filter(Objects::nonNull).forEach(targets::add);
    if (!targets.isEmpty()) {
      applicationEventPublisher.publishEvent(new RealtimeEvent(Set.copyOf(targets), message));
    }
  }
}
