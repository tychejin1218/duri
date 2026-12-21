package com.duri.realtime;

/**
 * 실시간 메시지 종류. FE 의 {@code shared/lib/realtime.ts} 와 이름을 맞춘다 (docs/spec.md "WebSocket 메시지")
 */
public enum RealtimeType {
  EVENT_CREATED,
  EVENT_UPDATED,
  EVENT_DELETED,
  COMMENT_CREATED,
  COMMENT_UPDATED,
  COMMENT_DELETED,
  ANNIVERSARY_CHANGED,
  WISH_CHANGED,
  COUPLE_CONNECTED,
  COUPLE_UPDATED,
  COUPLE_DISCONNECTED,
  PARTNER_UPDATED
}
