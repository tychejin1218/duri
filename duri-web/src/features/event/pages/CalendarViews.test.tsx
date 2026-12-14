import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { useCalendarViewStore } from '@/app/stores/useCalendarViewStore';
import type { CalendarEvent } from '@/features/event/types/event';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const OCCURRENCE = new Date('2026-12-17T19:00').toISOString();

const event = (overrides: Partial<CalendarEvent>): CalendarEvent => ({
  id: 9,
  ownerId: 1,
  visibility: 'SHARED',
  title: '요가',
  description: null,
  location: '동네 스튜디오',
  allDay: false,
  startAt: OCCURRENCE,
  endAt: new Date('2026-12-17T20:00').toISOString(),
  startDate: null,
  endDate: null,
  timezone: 'Asia/Seoul',
  version: 0,
  mine: true,
  editable: true,
  busy: false,
  occurrence: OCCURRENCE,
  repeat: { frequency: 'WEEKLY', until: null },
  exception: false,
  ...overrides,
});

const WEEK_EVENTS = [
  event({}),
  event({
    id: 3,
    ownerId: 2,
    mine: false,
    visibility: 'BUSY',
    title: null,
    busy: true,
    occurrence: null,
    repeat: null,
    startAt: new Date('2026-12-15T10:00').toISOString(),
    endAt: new Date('2026-12-15T11:00').toISOString(),
  }),
  event({
    id: 4,
    title: '여행',
    allDay: true,
    occurrence: null,
    repeat: null,
    startDate: '2026-12-18',
    endDate: '2026-12-19',
    startAt: new Date('2026-12-18T00:00').toISOString(),
    endAt: new Date('2026-12-20T00:00').toISOString(),
  }),
];

describe('캘린더 주·일 보기', () => {
  let range = '';
  beforeEach(() => {
    useAuthStore.getState().setAccessToken('token');
    useCalendarViewStore.getState().setView('month');
    server.use(
      http.get('/api/events', ({ request }) => {
        const url = new URL(request.url);
        range = `${url.searchParams.get('from')}~${url.searchParams.get('to')}`;
        return ok(WEEK_EVENTS);
      }),
      http.get('/api/anniversaries', () => ok([{ type: 'BIRTHDAY', id: null, userId: 2, title: '지민 생일', date: '2026-12-19', daysLeft: 5 }])),
    );
  });

  it('세그먼트로 주 보기로 바꾸면 주소와 조회 기간이 바뀌고 블록·종일 줄을 그린다', async () => {
    const router = renderRoute('/calendar?date=2026-12-17');

    await userEvent.click(await screen.findByRole('tab', { name: '주' }));

    expect(router.state.location.search).toBe('?view=week&date=2026-12-17');
    expect(screen.getByRole('heading', { name: '12월 13일 – 19일' })).toBeInTheDocument();
    await waitFor(() => expect(range).toBe(`${new Date('2026-12-13T00:00').toISOString()}~${new Date('2026-12-20T00:00').toISOString()}`));
    const yoga = await screen.findByRole('link', { name: '요가, 19:00 – 20:00' });
    expect(yoga).toHaveAttribute('href', `/events/9?occurrence=${encodeURIComponent(OCCURRENCE)}`);
    expect(yoga.style.top).toBe(`${19 * 48}px`);
    expect(screen.getByRole('link', { name: '바쁨, 10:00 – 11:00' })).toBeInTheDocument();
    const allDay = screen.getByLabelText('종일');
    expect(within(allDay).getAllByText('여행')).toHaveLength(2);
    expect(within(allDay).getByText('지민 생일')).toBeInTheDocument();
  });

  it('머리줄 날짜를 누르면 그 날 일 보기, 일 보기는 장소까지 보이고 이전·다음은 하루씩', async () => {
    const router = renderRoute('/calendar?view=week&date=2026-12-17');

    await userEvent.click(await screen.findByRole('button', { name: '12월 17일 (목) 일 보기' }));

    expect(router.state.location.search).toBe('?view=day&date=2026-12-17');
    expect(screen.getByRole('heading', { name: '12월 17일 (목)' })).toBeInTheDocument();
    expect(await screen.findByText('19:00 – 20:00 · 동네 스튜디오')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: '다음 날' }));
    expect(router.state.location.search).toBe('?view=day&date=2026-12-18');
  });

  it('보던 보기는 view 없이 돌아와도 유지된다', async () => {
    useCalendarViewStore.getState().setView('week');
    renderRoute('/calendar?date=2026-12-17');

    expect(await screen.findByRole('tab', { name: '주' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('heading', { name: '12월 13일 – 19일' })).toBeInTheDocument();
  });

  it('주소로 바로 연 보기도 기억해 상세에서 ?date= 로 돌아와도 유지한다', async () => {
    renderRoute('/calendar?view=day&date=2026-12-17');
    expect(await screen.findByRole('heading', { name: '12월 17일 (목)' })).toBeInTheDocument();
    expect(useCalendarViewStore.getState().view).toBe('day');
  });

  it('시간표 빈 칸을 누르면 그 날 그 시각으로 일정 추가', async () => {
    const router = renderRoute('/calendar?view=day&date=2026-12-17');

    const column = await screen.findByTestId('timeline-2026-12-17');
    fireEvent.click(column, { clientY: 14 * 48 + 10 });

    await waitFor(() => expect(router.state.location.pathname).toBe('/events/new'));
    expect(router.state.location.search).toBe('?date=2026-12-17&time=14:00');
    expect(await screen.findByLabelText('시작 시각')).toHaveValue('14:00');
    expect(screen.getByLabelText('끝 시각')).toHaveValue('15:00');
  });
});
