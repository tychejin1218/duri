import { Client } from '@stomp/stompjs';
import { useQueryClient } from '@tanstack/react-query';
import { useEffect } from 'react';
import { env } from '@/app/config/env';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { refreshAccessToken } from '@/shared/apis/instance';
import { invalidationKeysOf, REALTIME_DESTINATION, realtimeUrl, type RealtimeMessage } from './realtimeMessage';

const RECONNECT_DELAY_MS = 5_000;
const HEARTBEAT_MS = 10_000;

/**
 * 로그인한 동안 STOMP 로 상대 변경을 받아 TanStack Query 캐시를 invalidate 한다.
 * 끊기면 5초 뒤 다시 연결하고, 다시 연결되면 놓친 변경에 대비해 전체를 다시 불러온다.
 * 서버가 ERROR 프레임을 보내면(토큰 만료 등) 다음 연결 전에 토큰을 새로 받는다.
 */
export const useRealtime = () => {
  const queryClient = useQueryClient();

  useEffect(() => {
    let connectedBefore = false;
    let tokenRejected = false;

    const client = new Client({
      brokerURL: realtimeUrl(env.VITE_API_BASE_URL),
      reconnectDelay: RECONNECT_DELAY_MS,
      heartbeatIncoming: HEARTBEAT_MS,
      heartbeatOutgoing: HEARTBEAT_MS,
      beforeConnect: async (stomp) => {
        let token = useAuthStore.getState().accessToken;
        if (!token || tokenRejected) {
          token = await refreshAccessToken().catch(() => null);
        }
        tokenRejected = false;
        stomp.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
      },
      onConnect: () => {
        if (connectedBefore) void queryClient.invalidateQueries();
        connectedBefore = true;
        client.subscribe(REALTIME_DESTINATION, (frame) => {
          const keys = invalidationKeysOf(JSON.parse(frame.body) as RealtimeMessage);
          if (keys === null) {
            void queryClient.invalidateQueries();
            return;
          }
          keys.forEach((queryKey) => void queryClient.invalidateQueries({ queryKey }));
        });
      },
      onStompError: () => {
        tokenRejected = true;
      },
    });
    client.activate();

    return () => {
      void client.deactivate();
    };
  }, [queryClient]);
};
