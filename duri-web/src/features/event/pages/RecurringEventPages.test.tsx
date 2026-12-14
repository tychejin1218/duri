import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { CalendarEvent } from '@/features/event/types/event';
import { describeRepeat, sameRepeat } from '@/features/event/utils/repeat';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const OCCURRENCE = new Date('2026-12-10T19:00').toISOString();

/** 매주 목요일 19:00 요가의 12/10 회차 */
const occurrence = (overrides: Partial<CalendarEvent> = {}): CalendarEvent => ({
  id: 9,
  ownerId: 1,
  visibility: 'SHARED',
  title: '요가',
  description: null,
  location: null,
  allDay: false,
  startAt: OCCURRENCE,
  endAt: new Date('2026-12-10T20:00').toISOString(),
  startDate: null,
  endDate: null,
  timezone: 'Asia/Seoul',
  version: 3,
  mine: true,
  editable: true,
  busy: false,
  occurrence: OCCURRENCE,
  repeat: { frequency: 'WEEKLY', until: null },
  exception: false,
  ...overrides,
});

describe('반복 문구', () => {
  it('빈도별 문구와 종료 날짜', () => {
    expect(describeRepeat({ frequency: 'WEEKLY', until: null }, '2026-12-10')).toBe('매주 목요일');
    expect(describeRepeat({ frequency: 'MONTHLY', until: '2027-03-01' }, '2026-12-10')).toBe('매월 10일 · 2027년 3월 1일까지');
    expect(describeRepeat({ frequency: 'YEARLY', until: null }, '2026-12-10')).toBe('매년 12월 10일');
    expect(sameRepeat(null, null)).toBe(true);
    expect(sameRepeat({ frequency: 'DAILY', until: null }, { frequency: 'WEEKLY', until: null })).toBe(false);
  });
});

describe('반복 일정 화면', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('일정 추가에서 반복과 종료 날짜를 고르면 반복 규칙을 보낸다', async () => {
    let body: Record<string, unknown> = {};
    server.use(
      http.post('/api/events', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return ok(occurrence());
      }),
    );
    renderRoute('/events/new?date=2026-12-10');

    await userEvent.type(await screen.findByLabelText('제목'), '요가');
    await userEvent.click(screen.getByRole('radio', { name: '매주' }));
    const until = screen.getByLabelText('종료 날짜 (비우면 계속)');
    await userEvent.type(until, '2027-03-01');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(body.repeat).toEqual({ frequency: 'WEEKLY', until: '2027-03-01' }));
  });

  it('캘린더 목록은 반복 아이콘을 보이고 회차 상세로 연결한다', async () => {
    server.use(http.get('/api/events', () => ok([occurrence()])));
    renderRoute('/calendar?date=2026-12-10');

    const link = await screen.findByRole('link', { name: /요가/ }, { timeout: 3000 });
    expect(link).toHaveAttribute('href', `/events/9?occurrence=${encodeURIComponent(OCCURRENCE)}`);
    expect(within(link).getByLabelText('반복 일정')).toBeInTheDocument();
  });

  it('상세는 반복 문구를 보이고, 삭제는 범위를 골라 그 회차 기준으로 보낸다', async () => {
    let query = '';
    let requested = '';
    server.use(
      http.get('/api/events/9', ({ request }) => {
        requested = new URL(request.url).searchParams.get('occurrence') ?? '';
        return ok(occurrence());
      }),
      http.delete('/api/events/9', ({ request }) => {
        query = new URL(request.url).search;
        return ok(null);
      }),
    );
    const router = renderRoute(`/events/9?occurrence=${encodeURIComponent(OCCURRENCE)}`);

    expect(await screen.findByText('매주 목요일')).toBeInTheDocument();
    expect(requested).toBe(OCCURRENCE);
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const dialog = screen.getByRole('alertdialog');
    expect(within(dialog).getAllByRole('radio')).toHaveLength(3);
    await userEvent.click(within(dialog).getByRole('radio', { name: '이 일정과 이후 일정 모두' }));
    await userEvent.click(within(dialog).getByRole('button', { name: '삭제' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/calendar'));
    const params = new URLSearchParams(query);
    expect(params.get('scope')).toBe('FOLLOWING');
    expect(params.get('occurrence')).toBe(OCCURRENCE);
  });

  it('수정에서 제목만 바꾸면 이 일정만을 고를 수 있고, 반복을 바꾸면 고를 수 없다', async () => {
    let query = '';
    let body: Record<string, unknown> = {};
    server.use(
      http.get('/api/events/9', () => ok(occurrence())),
      http.patch('/api/events/9', async ({ request }) => {
        query = new URL(request.url).search;
        body = (await request.json()) as Record<string, unknown>;
        return ok(occurrence({ title: '요가 (늦게)', exception: true }));
      }),
    );
    const router = renderRoute(`/events/9/edit?occurrence=${encodeURIComponent(OCCURRENCE)}`);

    const title = await screen.findByDisplayValue('요가');
    await userEvent.click(screen.getByRole('radio', { name: '매일' }));
    await userEvent.click(screen.getByRole('button', { name: '저장' }));
    let dialog = screen.getByRole('alertdialog');
    expect(within(dialog).queryByRole('radio', { name: '이 일정만' })).not.toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole('button', { name: '취소' }));

    await userEvent.click(screen.getByRole('radio', { name: '매주' }));
    await userEvent.clear(title);
    await userEvent.type(title, '요가 (늦게)');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));
    dialog = screen.getByRole('alertdialog');
    expect(within(dialog).getByRole('radio', { name: '이 일정만' })).toHaveAttribute('aria-checked', 'true');
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/events/9'));
    const params = new URLSearchParams(query);
    expect(params.get('scope')).toBe('THIS');
    expect(params.get('occurrence')).toBe(OCCURRENCE);
    expect(body).toMatchObject({ version: 3, title: '요가 (늦게)', repeat: { frequency: 'WEEKLY', until: null } });
  });
});
