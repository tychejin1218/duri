import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

describe('LoginPage', () => {
  it('카카오·구글 로그인은 서버의 소셜 로그인 시작 주소로 간다', () => {
    renderRoute('/login');
    expect(screen.getByRole('link', { name: '카카오로 시작하기' })).toHaveAttribute('href', '/api/oauth2/authorization/kakao');
    expect(screen.getByRole('link', { name: 'Google로 시작하기' })).toHaveAttribute('href', '/api/oauth2/authorization/google');
  });

  it('소셜 로그인 실패로 돌아오면 안내한다', () => {
    renderRoute('/login?error=oauth');
    expect(screen.getByRole('alert')).toHaveTextContent('로그인하지 못했어요');
  });

  it('개발 계정으로 로그인하면 토큰을 저장하고 홈으로 간다', async () => {
    server.use(
      http.post('/api/auth/dev-login', async ({ request }) => {
        const body = (await request.json()) as { account: string };
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: `dev-${body.account}` } });
      }),
    );
    const router = renderRoute('/login');

    await userEvent.click(screen.getByRole('button', { name: '개발 계정 B' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/'));
    expect(useAuthStore.getState().accessToken).toBe('dev-B');
  });
});
