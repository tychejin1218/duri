import { screen, waitFor } from '@testing-library/react';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

describe('CoupleGuard', () => {
  beforeEach(() => {
    useAuthStore.getState().setAccessToken('token');
    server.use(http.post('/api/couples/invites', () => ok({ code: 'K7MQ2P', expiresAt: new Date(Date.now() + 86_400_000).toISOString() })));
  });

  it('커플이 있으면 홈에서 두 사람과 D-day 를 보여준다', async () => {
    renderRoute('/');
    expect(await screen.findByText('D+100')).toBeInTheDocument();
    expect(screen.getByText('지은')).toBeInTheDocument();
  });

  it('커플이 없으면 연결 화면으로 보낸다', async () => {
    server.use(http.get('/api/couples/me', () => ok(null)));
    const router = renderRoute('/calendar');

    await waitFor(() => expect(router.state.location.pathname).toBe('/couple/connect'));
    expect(await screen.findByTestId('invite-code')).toHaveTextContent('K7MQ2P');
  });

  it('사귄 날이 없으면 홈에서 입력을 받는다', async () => {
    server.use(
      http.get('/api/couples/me', () =>
        ok({ id: 10, partner: { id: 2, nickname: '지은', profileImageUrl: null, birthday: null, color: null }, startedOn: null, dday: null, connectedAt: '' }),
      ),
    );
    renderRoute('/');
    expect(await screen.findByText('사귄 날을 입력해 주세요')).toBeInTheDocument();
  });
});
