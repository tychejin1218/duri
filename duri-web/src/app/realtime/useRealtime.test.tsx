import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, waitFor } from '@testing-library/react';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { FakeStompClient } from '@/test/fakeStomp';
import { ok } from '@/test/handlers';
import { server } from '@/test/server';
import { REALTIME_DESTINATION } from './realtimeMessage';
import { useRealtime } from './useRealtime';

const Probe = () => {
  useRealtime();
  return null;
};

const renderProbe = () => {
  const queryClient = new QueryClient();
  const invalidate = vi.spyOn(queryClient, 'invalidateQueries');
  const view = render(
    <QueryClientProvider client={queryClient}>
      <Probe />
    </QueryClientProvider>,
  );
  return { invalidate, view };
};

describe('useRealtime', () => {
  beforeEach(() => {
    useAuthStore.getState().setAccessToken('token-1');
  });

  it('메모리 토큰으로 연결해 개인 큐를 구독하고, 메시지가 오면 해당 쿼리를 invalidate 한다', async () => {
    const { invalidate } = renderProbe();
    const client = FakeStompClient.latest();
    expect(client.active).toBe(true);

    await client.connect();
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer token-1' });
    expect(invalidate).not.toHaveBeenCalled();

    client.emit(REALTIME_DESTINATION, { type: 'COMMENT_CREATED', eventId: 7, commentId: 2, actorId: 4 });
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ['comments', 7] });

    client.emit(REALTIME_DESTINATION, { type: 'COUPLE_DISCONNECTED', actorId: 4 });
    expect(invalidate).toHaveBeenLastCalledWith();
  });

  it('다시 연결되면 놓친 변경에 대비해 전체를 다시 불러온다', async () => {
    const { invalidate } = renderProbe();
    const client = FakeStompClient.latest();

    await client.connect();
    await client.connect();

    expect(invalidate).toHaveBeenCalledTimes(1);
    expect(invalidate).toHaveBeenCalledWith();
  });

  it('서버가 거부하면 다음 연결 전에 토큰을 새로 받는다', async () => {
    server.use(http.post('/api/auth/refresh', () => ok({ accessToken: 'token-2' })));
    renderProbe();
    const client = FakeStompClient.latest();

    client.stompError();
    await client.connect();

    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer token-2' });
  });

  it('화면을 벗어나면 연결을 끊는다', async () => {
    const { view } = renderProbe();
    view.unmount();
    await waitFor(() => expect(FakeStompClient.latest().active).toBe(false));
  });
});
