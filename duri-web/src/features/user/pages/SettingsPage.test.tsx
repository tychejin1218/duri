import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { couple, me, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';
import { deviceTimezone } from '@/shared/utils/timezone';

const GREEN = '#1F8A5B';
const PURPLE = '#7A4FD3';

/** 기기와 다른 시간대 하나 */
const otherZone = () => (deviceTimezone() === 'Pacific/Auckland' ? 'Asia/Seoul' : 'Pacific/Auckland');

const capturePatch = (respond: (body: Record<string, unknown>) => Response | Promise<Response>) => {
  const bodies: Record<string, unknown>[] = [];
  server.use(
    http.patch('/api/users/me', async ({ request }) => {
      const body = (await request.json()) as Record<string, unknown>;
      bodies.push(body);
      return respond(body);
    }),
  );
  return bodies;
};

describe('SettingsPage', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('상대가 쓰는 색은 고를 수 없고, 고른 색만 보내고 마이로 돌아온다', async () => {
    server.use(
      http.get('/api/users/me', () => ok({ ...me, timezone: deviceTimezone() })),
      http.get('/api/couples/me', () => ok({ ...couple, partner: { ...couple.partner, color: GREEN } })),
    );
    const bodies = capturePatch((body) => ok({ ...me, timezone: deviceTimezone(), color: body.color }));
    const router = renderRoute('/my/settings');

    expect(await screen.findByRole('radio', { name: '초록 (상대 색)' })).toBeDisabled();
    expect(screen.getByRole('radio', { name: '파랑' })).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByText(/초록은 상대가 쓰고 있어요/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '저장' })).toBeDisabled();

    await userEvent.click(screen.getByRole('radio', { name: '보라' }));
    expect(screen.getByRole('radio', { name: '보라' })).toHaveAttribute('aria-checked', 'true');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/my'));
    expect(bodies).toEqual([{ color: PURPLE }]);
  });

  it('기기와 다른 시간대면 안내하고, 이 기기 시간대로 맞춰 저장한다', async () => {
    const saved = otherZone();
    server.use(http.get('/api/users/me', () => ok({ ...me, timezone: saved })));
    const bodies = capturePatch((body) => ok({ ...me, timezone: body.timezone }));
    const router = renderRoute('/my/settings');

    expect(await screen.findByText(`이 기기 시간대(${deviceTimezone()})와 달라요`, { exact: false })).toBeInTheDocument();
    expect(screen.getByLabelText('시간대')).toHaveValue(saved);

    await userEvent.click(screen.getByRole('button', { name: '이 기기 시간대로' }));
    expect(screen.getByLabelText('시간대')).toHaveValue(deviceTimezone());
    expect(screen.queryByRole('button', { name: '이 기기 시간대로' })).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/my'));
    expect(bodies).toEqual([{ timezone: deviceTimezone() }]);
  });

  it('그사이 상대가 같은 색을 고르면 오류를 보여주고 그 색을 막는다', async () => {
    server.use(http.get('/api/users/me', () => ok({ ...me, timezone: deviceTimezone() })));
    capturePatch(() => {
      server.use(http.get('/api/couples/me', () => ok({ ...couple, partner: { ...couple.partner, color: GREEN } })));
      return HttpResponse.json(
        { statusCode: 'USER_COLOR_TAKEN', message: '상대가 쓰는 색은 고를 수 없습니다.', method: 'PATCH', path: '/users/me', timestamp: '' },
        { status: 409 },
      );
    });
    renderRoute('/my/settings');

    await userEvent.click(await screen.findByRole('radio', { name: '초록' }));
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('상대가 쓰는 색은 고를 수 없습니다.');
    expect(await screen.findByRole('radio', { name: '초록 (상대 색)' })).toBeDisabled();
  });

  it('고른 색이 앱 전체의 나·상대 색(CSS 변수)으로 들어간다', async () => {
    server.use(
      http.get('/api/users/me', () => ok({ ...me, color: PURPLE })),
      http.get('/api/couples/me', () => ok({ ...couple, partner: { ...couple.partner, color: GREEN } })),
    );
    renderRoute('/my');

    await waitFor(() => expect(document.documentElement.style.getPropertyValue('--color-me')).toBe(PURPLE));
    expect(document.documentElement.style.getPropertyValue('--color-partner')).toBe(GREEN);
  });

  it('마이의 설정 행은 기기와 다른 시간대를 알려준다', async () => {
    server.use(http.get('/api/users/me', () => ok({ ...me, timezone: otherZone() })));
    renderRoute('/my');

    const row = await screen.findByRole('link', { name: /설정/ });
    expect(row).toHaveTextContent(otherZone());
    expect(row).toHaveTextContent('기기와 달라요');
  });
});
