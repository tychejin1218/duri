import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { me, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

describe('MyPage', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('로그인된 기기 수를 보여주고 누르면 기기 화면으로 간다', async () => {
    const session = { device: 'Chrome · macOS', mobile: false, createdAt: new Date().toISOString(), lastUsedAt: new Date().toISOString() };
    server.use(
      http.get('/api/auth/sessions', () =>
        ok([
          { ...session, id: 'a', current: true },
          { ...session, id: 'b', current: false },
        ]),
      ),
    );
    const router = renderRoute('/my');

    expect(await screen.findByText('2대')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('link', { name: /로그인된 기기/ }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/my/devices'));
  });

  it('연결 해제는 확인 후 해제하고 연결 화면으로 보낸다', async () => {
    let deleted = false;
    server.use(
      http.delete('/api/couples/me', () => {
        deleted = true;
        return ok(null);
      }),
      http.post('/api/couples/invites', () => ok({ code: 'K7MQ2P', expiresAt: new Date(Date.now() + 86_400_000).toISOString() })),
    );
    const router = renderRoute('/my');

    await userEvent.click(await screen.findByRole('button', { name: '연결 해제' }));
    expect(screen.getByRole('alertdialog')).toHaveTextContent('30일 안에 지은님과 다시 연결하면');
    server.use(http.get('/api/couples/me', () => ok(null)));
    await userEvent.click(screen.getByRole('button', { name: '해제' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/couple/connect'));
    expect(deleted).toBe(true);
  });

  it('프로필 수정에서 닉네임·생일을 저장하면 마이로 돌아온다', async () => {
    let body: Record<string, unknown> = {};
    server.use(
      http.patch('/api/users/me', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        const updated = { ...me, nickname: '민수짱', birthday: '1995-03-20' };
        // 저장 뒤 마이 화면이 다시 조회해도 바뀐 값이 오게 한다
        server.use(http.get('/api/users/me', () => ok(updated)));
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: updated });
      }),
    );
    const router = renderRoute('/my/profile');

    const nickname = await screen.findByLabelText('닉네임');
    await userEvent.clear(nickname);
    await userEvent.type(nickname, ' 민수짱 ');
    await userEvent.type(screen.getByLabelText('생일'), '1995-03-20');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/my'));
    expect(body).toEqual({ nickname: '민수짱', birthday: '1995-03-20', birthdayLunar: false });
    expect(await screen.findByText('민수짱')).toBeInTheDocument();
  });

  it('음력 생일: 저장한 음력으로 채우고, 앞으로의 날짜면 저장할 수 없다', async () => {
    server.use(http.get('/api/users/me', () => ok({ ...me, birthday: '2025-08-03', birthdayLunar: true })));
    renderRoute('/my/profile');

    // 2025년 윤6월 10일
    await waitFor(() => expect(screen.getByLabelText('음력 일')).toHaveValue('10'));
    expect(screen.getByLabelText('음력 년')).toHaveValue('2025');
    expect(screen.getByLabelText('음력 월')).toHaveDisplayValue('윤6월');
    expect(screen.getByText('양력 2025년 8월 3일')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '저장' })).toBeEnabled();

    const thisYear = new Date().getFullYear();
    server.use(http.get('/api/lunar/years/:year', () => ok([{ month: 6, leap: false, days: 30, startDate: `${thisYear + 1}-01-20` }])));
    await userEvent.selectOptions(screen.getByLabelText('음력 년'), String(thisYear));
    expect(await screen.findByText('오늘까지의 날짜만 고를 수 있어요.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '저장' })).toBeDisabled();
  });
});
