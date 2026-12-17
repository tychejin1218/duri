import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { apiError, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const HOLIDAYS = [
  { date: '2027-02-06', name: '설날 연휴' },
  { date: '2027-02-07', name: '설날' },
  { date: '2027-02-08', name: '설날 연휴' },
  { date: '2027-02-09', name: '대체공휴일(설날)' },
];

const dayNumber = (cell: HTMLElement) => within(cell).getByText(/^\d+$/);

describe('캘린더 공휴일', () => {
  beforeEach(() => {
    useAuthStore.getState().setAccessToken('token');
    server.use(http.get('/api/holidays', () => ok(HOLIDAYS)));
  });

  it('월: 공휴일·일요일은 빨간 글자, 고른 날 제목 옆에 이름. 일정 수에는 넣지 않는다', async () => {
    let range = '';
    server.use(
      http.get('/api/holidays', ({ request }) => {
        range = new URL(request.url).search;
        return ok(HOLIDAYS);
      }),
    );
    renderRoute('/calendar?view=month&date=2027-02-08');

    // 칸 42개를 이름으로 찾는 건 느려서, 고른 날의 이름이 나올 때까지 먼저 기다린다
    expect(await screen.findByText('설날 연휴')).toBeInTheDocument();
    const substitute = screen.getByRole('gridcell', { name: '2월 9일, 대체공휴일(설날)' });
    expect(range).toBe('?from=2027-01-31&to=2027-03-13');
    expect(dayNumber(substitute)).toHaveClass('text-holiday');
    expect(dayNumber(screen.getByRole('gridcell', { name: '2월 14일' }))).toHaveClass('text-holiday');
    expect(dayNumber(screen.getByRole('gridcell', { name: '2월 13일' }))).not.toHaveClass('text-holiday');
    expect(screen.queryByText('대체공휴일(설날)')).not.toBeInTheDocument();

    await userEvent.click(substitute);
    expect(await screen.findByText('대체공휴일(설날)')).toBeInTheDocument();
    expect(screen.getByText('일정이 없어요.')).toBeInTheDocument();
    // 고른 날은 검정 원 안의 흰 글자
    const selected = dayNumber(screen.getByRole('gridcell', { name: '2월 9일, 대체공휴일(설날)' }));
    expect(selected).toHaveClass('text-bg');
    expect(selected).not.toHaveClass('text-holiday');
  });

  it('주·일: 머리줄은 빨간 글자, 종일 줄에 이름', async () => {
    renderRoute('/calendar?view=week&date=2027-02-10');

    expect(await screen.findByText('대체공휴일(설날)')).toBeInTheDocument();
    const header = screen.getByRole('button', { name: '2월 8일 (월) 설날 연휴 일 보기' });
    expect(dayNumber(header)).toHaveClass('text-holiday');
    expect(dayNumber(screen.getByRole('button', { name: '2월 10일 (수) 일 보기' }))).not.toHaveClass('text-holiday');
    expect(within(screen.getByLabelText('종일')).getByText('대체공휴일(설날)')).toHaveClass('text-holiday');

    await userEvent.click(header);
    expect(within(await screen.findByLabelText('종일')).getByText('설날 연휴')).toBeInTheDocument();
  });

  it('같은 날 공휴일이 둘이면 이름을 함께 보여준다', async () => {
    server.use(
      http.get('/api/holidays', () =>
        ok([
          { date: '2028-10-03', name: '추석' },
          { date: '2028-10-03', name: '개천절' },
        ]),
      ),
    );
    renderRoute('/calendar?view=month&date=2028-10-03');

    expect(await screen.findByText('추석 · 개천절')).toBeInTheDocument();
  });

  it('공휴일을 못 불러와도 캘린더는 그대로 쓴다', async () => {
    server.use(http.get('/api/holidays', () => apiError(500, 'SYSTEM_ERROR')));
    renderRoute('/calendar?view=month&date=2027-02-09');

    expect(await screen.findByText('일정이 없어요.')).toBeInTheDocument();
    expect(screen.getByRole('gridcell', { name: '2월 9일' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.queryByText('일정을 불러오지 못했어요.')).not.toBeInTheDocument();
  });
});
