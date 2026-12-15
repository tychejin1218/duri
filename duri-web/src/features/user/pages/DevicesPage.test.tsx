import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { AuthSession } from '@/features/auth/apis/authApi';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const hoursAgo = (hours: number) => new Date(Date.now() - hours * 3_600_000).toISOString();

const laptop: AuthSession = { id: 's-laptop', device: 'Chrome · macOS', mobile: false, createdAt: hoursAgo(48), lastUsedAt: hoursAgo(0), current: true };
const phone: AuthSession = { id: 's-phone', device: 'Safari · iOS', mobile: true, createdAt: hoursAgo(72), lastUsedAt: hoursAgo(3), current: false };
const tablet: AuthSession = { id: 's-tablet', device: 'Chrome · Android', mobile: true, createdAt: hoursAgo(72), lastUsedAt: hoursAgo(30), current: false };

/** 서버의 세션 목록을 흉내 낸다. 지우면 목록에서도 빠진다 */
const mockSessions = (initial: AuthSession[]) => {
  let sessions = [...initial];
  const deleted: string[] = [];
  server.use(
    http.get('/api/auth/sessions', () => ok(sessions)),
    http.delete('/api/auth/sessions/:id', ({ params }) => {
      deleted.push(String(params.id));
      sessions = sessions.filter((session) => session.id !== params.id);
      return ok(null);
    }),
    http.delete('/api/auth/sessions', () => {
      deleted.push('others');
      sessions = sessions.filter((session) => session.current);
      return ok(null);
    }),
  );
  return deleted;
};

describe('DevicesPage', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('이 기기를 먼저 보여주고, 다른 기기는 마지막 사용 시각과 로그아웃 버튼이 있다', async () => {
    mockSessions([laptop, phone]);
    renderRoute('/my/devices');

    const rows = within(await screen.findByRole('list', { name: '로그인된 기기' })).getAllByRole('listitem');
    expect(rows).toHaveLength(2);
    expect(within(rows[0]).getByText('Chrome · macOS')).toBeInTheDocument();
    expect(within(rows[0]).getByText('이 기기')).toBeInTheDocument();
    expect(within(rows[0]).queryByRole('button')).not.toBeInTheDocument();
    expect(within(rows[1]).getByText(/3시간 전 사용/)).toBeInTheDocument();
    expect(within(rows[1]).getByRole('button', { name: 'Safari · iOS 로그아웃' })).toBeInTheDocument();
  });

  it('다른 기기를 확인 후 로그아웃하면 목록에서 빠진다', async () => {
    const deleted = mockSessions([laptop, phone]);
    renderRoute('/my/devices');

    await userEvent.click(await screen.findByRole('button', { name: 'Safari · iOS 로그아웃' }));
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: '로그아웃' }));

    await waitFor(() => expect(screen.queryByText('Safari · iOS')).not.toBeInTheDocument());
    expect(deleted).toEqual(['s-phone']);
    expect(screen.queryByRole('button', { name: '다른 기기 모두 로그아웃' })).not.toBeInTheDocument();
  });

  it('다른 기기 모두 로그아웃하면 이 기기만 남는다', async () => {
    const deleted = mockSessions([laptop, phone, tablet]);
    renderRoute('/my/devices');

    await userEvent.click(await screen.findByRole('button', { name: '다른 기기 모두 로그아웃' }));
    expect(screen.getByText('다른 기기 2대를 로그아웃할까요?')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: '모두 로그아웃' }));

    await waitFor(() => expect(within(screen.getByRole('list', { name: '로그인된 기기' })).getAllByRole('listitem')).toHaveLength(1));
    expect(deleted).toEqual(['others']);
  });

  it('이 기기만 있으면 모두 로그아웃 버튼이 없다', async () => {
    mockSessions([laptop]);
    renderRoute('/my/devices');

    expect(await screen.findByText('Chrome · macOS')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '다른 기기 모두 로그아웃' })).not.toBeInTheDocument();
  });

  it('이미 없어진 기기를 지우면 오류를 보여준다', async () => {
    mockSessions([laptop, phone]);
    server.use(
      http.delete('/api/auth/sessions/:id', () =>
        HttpResponse.json(
          {
            statusCode: 'AUTH_SESSION_NOT_FOUND',
            message: '로그인된 기기를 찾을 수 없습니다.',
            method: 'DELETE',
            path: '/api/auth/sessions/s-phone',
            timestamp: '20261215000000',
          },
          { status: 404 },
        ),
      ),
    );
    renderRoute('/my/devices');

    await userEvent.click(await screen.findByRole('button', { name: 'Safari · iOS 로그아웃' }));
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: '로그아웃' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('로그인된 기기를 찾을 수 없습니다.');
  });
});
