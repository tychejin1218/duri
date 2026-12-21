import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

describe('RouteGuard', () => {
  it('토큰이 있으면 refresh 없이 화면을 보여준다', async () => {
    useAuthStore.getState().setAccessToken('token');
    renderRoute('/');
    expect(await screen.findByText('오늘 일정')).toBeInTheDocument();
  });

  it('토큰이 없으면 쿠키로 세션을 복구한다 (요청은 한 번)', async () => {
    let refreshCalls = 0;
    server.use(
      http.post('/api/auth/refresh', () => {
        refreshCalls += 1;
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: 'restored' } });
      }),
    );

    renderRoute('/');

    expect(await screen.findByText('오늘 일정')).toBeInTheDocument();
    expect(useAuthStore.getState().accessToken).toBe('restored');
    expect(refreshCalls).toBe(1);
  });

  it('복구에 실패하면 로그인 화면으로 보낸다', async () => {
    server.use(
      http.post('/api/auth/refresh', () =>
        HttpResponse.json(
          { statusCode: 'AUTH_REFRESH_TOKEN_INVALID', message: '만료', method: 'POST', path: '/api/auth/refresh', timestamp: '' },
          { status: 401 },
        ),
      ),
    );

    const router = renderRoute('/my');

    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(await screen.findByText('카카오로 시작하기')).toBeInTheDocument();
  });
});
