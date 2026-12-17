import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { AnniversaryOccurrence } from '@/features/anniversary/types/anniversary';
import { formatDaysLeft } from '@/features/anniversary/utils/anniversary';
import { apiError, couple, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const occurrence = (overrides: Partial<AnniversaryOccurrence>): AnniversaryOccurrence => ({
  type: 'AUTO',
  id: null,
  userId: null,
  title: '100일',
  date: '2026-12-24',
  lunarDate: null,
  daysLeft: 10,
  ...overrides,
});

describe('formatDaysLeft', () => {
  it('오늘, 남은 날, 지난 날', () => {
    expect(formatDaysLeft(0)).toBe('오늘');
    expect(formatDaysLeft(11)).toBe('D-11');
    expect(formatDaysLeft(-3)).toBe('D+3');
  });
});

describe('기념일 화면', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('기념일 탭은 다가오는 기념일을 D-day 와 함께 보여주고 직접 추가한 것만 수정 링크가 된다', async () => {
    server.use(
      http.get('/api/anniversaries', () =>
        ok([
          occurrence({}),
          occurrence({ type: 'BIRTHDAY', userId: 2, title: '지은 생일', date: '2026-12-25', daysLeft: 11 }),
          occurrence({ type: 'CUSTOM', id: 7, title: '첫 여행', date: '2027-05-02', daysLeft: 139 }),
        ]),
      ),
    );
    renderRoute('/anniversaries');

    const list = await screen.findByRole('list', { name: '다가오는 기념일' });
    expect(within(list).getByText('100일')).toBeInTheDocument();
    expect(within(list).getByText('D-10')).toBeInTheDocument();
    expect(within(list).getByText('12월 25일 (금)')).toBeInTheDocument();
    expect(within(list).getByRole('link', { name: /첫 여행/ })).toHaveAttribute('href', '/anniversaries/7/edit');
    expect(within(list).queryByRole('link', { name: /100일/ })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: '기념일 추가' })).toHaveAttribute('href', '/anniversaries/new');
  });

  it('사귄 날이 없으면 입력 안내를 보여준다', async () => {
    server.use(http.get('/api/couples/me', () => ok({ ...couple, startedOn: null, dday: null })));
    renderRoute('/anniversaries');

    expect(await screen.findByText(/사귄 날을 입력하면/)).toBeInTheDocument();
    expect(await screen.findByText('1년 안에 다가오는 기념일이 없어요.')).toBeInTheDocument();
  });

  it('기념일 추가: 입력한 값을 보내고 목록으로 돌아간다', async () => {
    let body: Record<string, unknown> = {};
    server.use(
      http.post('/api/anniversaries', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return ok({ id: 7, title: '첫 여행', date: '2027-05-02', lunar: false, repeatYearly: true });
      }),
    );
    const router = renderRoute('/anniversaries/new');

    await userEvent.type(await screen.findByLabelText('이름'), '  첫 여행 ');
    const date = screen.getByLabelText('날짜');
    await userEvent.clear(date);
    await userEvent.type(date, '2027-05-02');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/anniversaries'));
    expect(body).toEqual({ title: '첫 여행', date: '2027-05-02', lunar: false, repeatYearly: true });
  });

  it('음력으로 추가: 윤달을 고르고, 해를 바꾸면 평달로 맞추고, 양력 날짜와 lunar 를 보낸다', async () => {
    let body: Record<string, unknown> = {};
    server.use(
      http.post('/api/anniversaries', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return ok({ id: 8, ...body });
      }),
    );
    const router = renderRoute('/anniversaries/new');

    await userEvent.type(await screen.findByLabelText('이름'), '음력 기념일');
    const solar = screen.getByLabelText('날짜');
    await userEvent.clear(solar);
    await userEvent.type(solar, '2026-02-16');
    await userEvent.click(screen.getByRole('radio', { name: '음력' }));

    // 설날 전날은 지난 음력 해의 12월 29일
    await waitFor(() => expect(screen.getByLabelText('음력 일')).toHaveValue('29'));
    expect(screen.getByLabelText('음력 년')).toHaveValue('2025');
    expect(screen.getByLabelText('음력 월')).toHaveDisplayValue('12월');

    await userEvent.selectOptions(screen.getByLabelText('음력 월'), '윤6월');
    await userEvent.selectOptions(screen.getByLabelText('음력 일'), '10');
    expect(await screen.findByText('양력 2025년 8월 3일')).toBeInTheDocument();
    expect(screen.getByText(/평달 6월에 챙겨요/)).toBeInTheDocument();
    expect(screen.getByText('해마다 음력 같은 날 다시 알려줘요.')).toBeInTheDocument();

    await userEvent.selectOptions(screen.getByLabelText('음력 년'), '2026');
    expect(await screen.findByText('양력 2026년 7월 23일')).toBeInTheDocument();
    expect(screen.getByLabelText('음력 월')).toHaveDisplayValue('6월');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/anniversaries'));
    expect(body).toEqual({ title: '음력 기념일', date: '2026-07-23', lunar: true, repeatYearly: true });
  });

  it('음력 달력을 못 불러오면 알리고 저장을 막는다', async () => {
    server.use(http.get('/api/lunar/years/2025', () => apiError(500, 'SYSTEM_ERROR')));
    server.use(http.get('/api/anniversaries/7', () => ok({ id: 7, title: '대보름', date: '2026-03-03', lunar: true, repeatYearly: true })));
    renderRoute('/anniversaries/7/edit');

    await waitFor(() => expect(screen.getByLabelText('음력 일')).toHaveValue('15'));
    await userEvent.selectOptions(screen.getByLabelText('음력 년'), '2025');

    expect(await screen.findByText(/음력 달력을 불러오지 못했어요/, undefined, { timeout: 8000 })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '저장' })).toBeDisabled();
    // 양력으로 돌리면 날짜를 다시 고를 수 있다
    await userEvent.click(screen.getByRole('radio', { name: '양력' }));
    expect(screen.getByLabelText('날짜')).toHaveValue('');
  }, 15_000);

  it('음력 기념일은 목록에 음력 월·일을 함께 보여준다', async () => {
    server.use(
      http.get('/api/anniversaries', () =>
        ok([occurrence({ type: 'CUSTOM', id: 7, title: '대보름', date: '2027-02-21', lunarDate: { month: 1, day: 15, leap: false } })]),
      ),
    );
    renderRoute('/anniversaries');

    expect(await screen.findByText('2월 21일 (일) · 음력 1월 15일')).toBeInTheDocument();
  });

  it('기념일 수정 화면에서 삭제는 확인 후 지우고 목록으로 돌아간다', async () => {
    let deleted = false;
    server.use(
      http.get('/api/anniversaries/7', () => ok({ id: 7, title: '첫 여행', date: '2026-05-02', lunar: false, repeatYearly: false })),
      http.delete('/api/anniversaries/7', () => {
        deleted = true;
        return ok(null);
      }),
    );
    const router = renderRoute('/anniversaries/7/edit');

    expect(await screen.findByDisplayValue('첫 여행')).toBeInTheDocument();
    expect(screen.getByRole('switch')).not.toBeChecked();
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: '삭제' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/anniversaries'));
    expect(deleted).toBe(true);
  });

  it('홈은 다가오는 기념일 2개만 보여준다', async () => {
    server.use(
      http.get('/api/anniversaries', () =>
        ok([
          occurrence({}),
          occurrence({ type: 'BIRTHDAY', userId: 2, title: '지은 생일', date: '2026-12-25', daysLeft: 11 }),
          occurrence({ title: '1주년', date: '2027-01-01', daysLeft: 18 }),
        ]),
      ),
    );
    renderRoute('/');

    expect(await screen.findByText('지은 생일')).toBeInTheDocument();
    expect(screen.getByText('100일')).toBeInTheDocument();
    expect(screen.queryByText('1주년')).not.toBeInTheDocument();
  });

  it('캘린더는 기념일이 있는 날을 표시하고 선택한 날 목록 맨 위에 보여준다', async () => {
    server.use(http.get('/api/anniversaries', () => ok([occurrence({ title: '1주년', date: '2026-12-24' })])));
    renderRoute('/calendar?date=2026-12-24');

    expect(await screen.findByText('1주년')).toBeInTheDocument();
    expect(screen.getByRole('gridcell', { name: '12월 24일, 기념일' })).toHaveAttribute('aria-selected', 'true');
  });
});
