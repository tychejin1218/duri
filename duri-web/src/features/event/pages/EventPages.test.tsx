import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { CalendarEvent } from '@/features/event/types/event';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const event = (overrides: Partial<CalendarEvent>): CalendarEvent => ({
  id: 5,
  ownerId: 1,
  visibility: 'SHARED',
  title: '저녁 데이트',
  description: null,
  location: '성수동',
  allDay: false,
  startAt: new Date('2026-12-24T19:00').toISOString(),
  endAt: new Date('2026-12-24T21:00').toISOString(),
  startDate: null,
  endDate: null,
  timezone: 'Asia/Seoul',
  version: 0,
  mine: true,
  editable: true,
  busy: false,
  occurrence: null,
  repeat: null,
  exception: false,
  ...overrides,
});

describe('일정 화면', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('월간 캘린더는 선택한 날의 일정을 보여주고 상대의 바쁨 일정은 제목을 가린다', async () => {
    let query = '';
    server.use(
      http.get('/api/events', ({ request }) => {
        query = new URL(request.url).search;
        return ok([event({}), event({ id: 6, ownerId: 2, visibility: 'BUSY', title: null, location: null, mine: false, editable: false, busy: true })]);
      }),
    );
    renderRoute('/calendar?date=2026-12-24');

    expect(await screen.findByText('저녁 데이트')).toBeInTheDocument();
    expect(screen.getByText('바쁨')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: '2026년 12월' })).toBeInTheDocument();
    expect(screen.getByRole('gridcell', { name: '12월 24일, 일정 2개' })).toHaveAttribute('aria-selected', 'true');
    expect(query).toContain('from=');
    expect(screen.getByRole('link', { name: '일정 추가' })).toHaveAttribute('href', '/events/new?date=2026-12-24');
  });

  it('일정 추가: 입력한 값을 보내고 그 날 캘린더로 돌아간다', async () => {
    let body: Record<string, unknown> = {};
    server.use(
      http.post('/api/events', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return ok(event({ visibility: 'PRIVATE', title: '병원' }));
      }),
      http.get('/api/events', () => ok([])),
    );
    const router = renderRoute('/events/new?date=2026-12-24');

    await userEvent.type(await screen.findByLabelText('제목'), ' 병원 ');
    await userEvent.click(screen.getByRole('radio', { name: '비공개' }));
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/calendar'));
    expect(router.state.location.search).toBe('?date=2026-12-24');
    expect(body).toMatchObject({
      visibility: 'PRIVATE',
      title: '병원',
      allDay: false,
      startAt: new Date('2026-12-24T10:00').toISOString(),
      endAt: new Date('2026-12-24T11:00').toISOString(),
      location: null,
    });
  });

  it('상대가 우리 일정을 고칠 때는 공개 범위를 바꿀 수 없다', async () => {
    server.use(http.get('/api/events/5', () => ok(event({ ownerId: 2, mine: false }))));
    renderRoute('/events/5/edit');

    expect(await screen.findByDisplayValue('저녁 데이트')).toBeInTheDocument();
    expect(screen.queryByRole('radiogroup', { name: '공개 범위' })).not.toBeInTheDocument();
  });

  it('상세에서 삭제는 확인 후 지우고 캘린더로 돌아간다', async () => {
    let deleted = false;
    server.use(
      http.get('/api/events/5', () => ok(event({}))),
      http.delete('/api/events/5', () => {
        deleted = true;
        return ok(null);
      }),
      http.get('/api/events', () => ok([])),
    );
    const router = renderRoute('/events/5');

    expect(await screen.findByRole('heading', { name: '저녁 데이트' })).toBeInTheDocument();
    expect(screen.getByText('우리 일정')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const dialog = screen.getByRole('alertdialog');
    expect(dialog).toHaveTextContent('두 사람 모두의 캘린더에서 사라져요');
    await userEvent.click(within(dialog).getByRole('button', { name: '삭제' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/calendar'));
    expect(deleted).toBe(true);
  });

  it('수정할 수 없는 일정은 수정·삭제 버튼이 없다', async () => {
    server.use(http.get('/api/events/5', () => ok(event({ visibility: 'PUBLIC', ownerId: 2, mine: false, editable: false }))));
    renderRoute('/events/5');

    expect(await screen.findByText('지은님의 일정')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '삭제' })).not.toBeInTheDocument();
  });
});
