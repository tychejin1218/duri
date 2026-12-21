import type { QueryKey } from '@tanstack/react-query';
import { anniversariesQueryKey } from '@/features/anniversary/hooks/useAnniversaries';
import { commentsQueryKey } from '@/features/comment/hooks/useComments';
import { myCoupleQueryKey } from '@/features/couple/hooks/useMyCouple';
import { eventsQueryKey } from '@/features/event/hooks/useEvents';
import { wishesQueryKey } from '@/features/wish/hooks/useWishes';

/** 서버 RealtimeType 과 이름을 맞춘다 (docs/spec.md "WebSocket 메시지") */
export type RealtimeType =
  | 'EVENT_CREATED'
  | 'EVENT_UPDATED'
  | 'EVENT_DELETED'
  | 'COMMENT_CREATED'
  | 'COMMENT_UPDATED'
  | 'COMMENT_DELETED'
  | 'ANNIVERSARY_CHANGED'
  | 'WISH_CHANGED'
  | 'COUPLE_CONNECTED'
  | 'COUPLE_UPDATED'
  | 'COUPLE_DISCONNECTED'
  | 'PARTNER_UPDATED';

export interface RealtimeMessage {
  type: RealtimeType;
  eventId?: number;
  commentId?: number;
  actorId: number;
}

/** 개인 큐. 서버가 받는 사람마다 공개 범위를 적용해 보낸다 */
export const REALTIME_DESTINATION = '/user/queue/changes';

/**
 * 메시지에 따라 다시 불러올 쿼리 키. null 이면 전체를 다시 불러온다.
 * 메시지에는 데이터가 없고 무엇이 바뀌었는지만 있다.
 */
export const invalidationKeysOf = (message: RealtimeMessage): QueryKey[] | null => {
  switch (message.type) {
    case 'EVENT_CREATED':
      return [eventsQueryKey];
    case 'EVENT_UPDATED':
    case 'EVENT_DELETED':
      // 위시 항목에 연결된 일정의 날짜·공개 범위가 바뀌거나 지워졌을 수 있다
      return [eventsQueryKey, wishesQueryKey];
    case 'COMMENT_CREATED':
    case 'COMMENT_UPDATED':
    case 'COMMENT_DELETED':
      return [message.eventId == null ? commentsQueryKey : [...commentsQueryKey, message.eventId]];
    case 'ANNIVERSARY_CHANGED':
      return [anniversariesQueryKey];
    case 'WISH_CHANGED':
      return [wishesQueryKey];
    case 'COUPLE_UPDATED':
    case 'PARTNER_UPDATED':
      return [myCoupleQueryKey, anniversariesQueryKey];
    case 'COUPLE_CONNECTED':
    case 'COUPLE_DISCONNECTED':
      return null;
    default:
      return [];
  }
};

/** 현재 페이지와 같은 호스트의 STOMP 주소 (개발 중에는 Vite 프록시가 백엔드로 넘긴다) */
export const realtimeUrl = (apiBaseUrl: string, location: Location = window.location): string => {
  const url = new URL(`${apiBaseUrl.replace(/\/$/, '')}/ws`, location.href);
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:';
  return url.toString();
};
