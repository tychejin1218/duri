import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { REALTIME_DESTINATION } from '@/app/realtime/realtimeMessage';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { FakeStompClient } from '@/test/fakeStomp';
import { apiError, couple, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

describe('CoupleConnectPage', () => {
  let connected = false;

  beforeEach(() => {
    connected = false;
    useAuthStore.getState().setAccessToken('token');
    server.use(
      http.get('/api/couples/me', () => ok(connected ? couple : null)),
      http.post('/api/couples/invites', () => ok({ code: 'K7MQ2P', expiresAt: new Date(Date.now() + 3 * 3_600_000).toISOString() })),
    );
  });

  it('받은 코드를 입력하면 대문자로 바꿔 수락하고 홈으로 간다', async () => {
    let acceptedCode = '';
    server.use(
      http.post('/api/couples/invites/:code/accept', ({ params }) => {
        acceptedCode = String(params.code);
        connected = true;
        return ok(couple);
      }),
    );
    const router = renderRoute('/couple/connect');

    expect(await screen.findByText(/시간 .*분 남음/)).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('받은 코드 입력'), 'ab c2d3');
    expect(screen.getByLabelText('받은 코드 입력')).toHaveValue('ABC2D3');
    await userEvent.click(screen.getByRole('button', { name: '연결하기' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/'));
    expect(acceptedCode).toBe('ABC2D3');
  });

  it('상대가 내 코드를 입력하면 실시간 메시지로 알아채고 홈으로 간다', async () => {
    const router = renderRoute('/couple/connect');
    expect(await screen.findByText('K7MQ2P')).toBeInTheDocument();
    const client = FakeStompClient.latest();
    await client.connect();

    connected = true;
    client.emit(REALTIME_DESTINATION, { type: 'COUPLE_CONNECTED', actorId: 2 });

    await waitFor(() => expect(router.state.location.pathname).toBe('/'));
  });

  it('없는 코드면 서버 안내 문구를 보여준다', async () => {
    server.use(http.post('/api/couples/invites/:code/accept', () => apiError(404, 'COUPLE_INVITE_NOT_FOUND', '초대 코드를 찾을 수 없습니다.')));
    renderRoute('/couple/connect');

    await userEvent.type(await screen.findByLabelText('받은 코드 입력'), 'ZZZZZZ');
    await userEvent.click(screen.getByRole('button', { name: '연결하기' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('초대 코드를 찾을 수 없습니다.');
  });

  it('6자리가 아니면 연결하기를 누를 수 없다', async () => {
    renderRoute('/couple/connect');
    await userEvent.type(await screen.findByLabelText('받은 코드 입력'), 'ABC');
    expect(screen.getByRole('button', { name: '연결하기' })).toBeDisabled();
  });

  it('공유 링크(/couple/join?code=)로 들어오면 코드가 미리 채워진다', async () => {
    renderRoute('/couple/join?code=k7mq2p');
    expect(await screen.findByLabelText('받은 코드 입력')).toHaveValue('K7MQ2P');
  });
});
