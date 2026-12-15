package com.duri.realtime;

import java.util.Set;

/**
 * 받는 사람과 메시지. 서비스가 발행하고, 커밋 후 Redis 를 거쳐 모든 서버에 전달된다
 *
 * @param recipients 받는 사용자 번호
 * @param message    메시지
 */
public record RealtimeEvent(Set<Long> recipients, RealtimeMessage message) {
}
