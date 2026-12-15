import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { REALTIME_DESTINATION } from '@/app/realtime/realtimeMessage';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { CalendarEvent } from '@/features/event/types/event';
import { FakeStompClient } from '@/test/fakeStomp';
import { apiError, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const OCCURRENCE = new Date('2026-12-10T19:00').toISOString();

const event = (overrides: Partial<CalendarEvent> = {}): CalendarEvent => ({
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

interface PatchCall {
  version: number;
  title: string;
  location: string | null;
  scope: string | null;
}

/** 상세 GET 은 current 를 돌려주고, PATCH 는 responses 를 차례로 돌려준다 */
const mockEvent = (initial: CalendarEvent, responses: Array<'conflict' | 'ok'>) => {
  const state = { current: initial, calls: [] as PatchCall[] };
  server.use(
    http.get('/api/events/:id', () => (state.current ? ok(state.current) : apiError(404, 'EVENT_NOT_FOUND', '일정을 찾을 수 없습니다.'))),
    http.get('/api/events', () => ok([])),
    http.patch('/api/events/:id', async ({ request }) => {
      const body = (await request.json()) as PatchCall;
      state.calls.push({ version: body.version, title: body.title, location: body.location, scope: new URL(request.url).searchParams.get('scope') });
      return responses[state.calls.length - 1] === 'conflict'
        ? apiError(409, 'RESOURCE_CONFLICT', '다른 사람이 먼저 수정했습니다.')
        : ok({ ...state.current, title: body.title, version: body.version + 1 });
    }),
  );
  return state;
};

const typeTitle = async (title: string) => {
  const input = await screen.findByLabelText('제목');
  await userEvent.clear(input);
  await userEvent.type(input, title);
};

/** 상대가 저장한 것처럼 서버 값을 바꾸고 실시간 메시지를 보낸다 */
const partnerSaves = async (state: { current: CalendarEvent }, next: CalendarEvent) => {
  state.current = next;
  const client = FakeStompClient.latest();
  await client.connect();
  client.emit(REALTIME_DESTINATION, { type: 'EVENT_UPDATED', eventId: next.id, actorId: 2 });
};

describe('동시 수정 충돌', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('편집 중 상대가 저장하면 바뀐 항목을 알리고, 입력은 유지하고, 최신 내용을 불러올 수 있다', async () => {
    const state = mockEvent(event(), ['ok']);
    renderRoute('/events/5/edit');
    await typeTitle('크리스마스 저녁');

    await partnerSaves(state, event({ version: 1, location: '을지로' }));

    const notice = await screen.findByRole('status', { name: '상대 변경 안내' });
    expect(notice).toHaveTextContent('상대가 방금 이 일정을 바꿨어요');
    expect(notice).toHaveTextContent('장소을지로');
    expect(screen.getByLabelText('제목')).toHaveValue('크리스마스 저녁');

    await userEvent.click(within(notice).getByRole('button', { name: '최신 내용 불러오기' }));
    expect(screen.getByLabelText('장소')).toHaveValue('을지로');
    expect(screen.getByLabelText('제목')).toHaveValue('저녁 데이트');
    expect(screen.queryByRole('status', { name: '상대 변경 안내' })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(state.calls).toHaveLength(1));
    expect(state.calls[0]).toMatchObject({ version: 1, location: '을지로' });
  });

  it('캐시가 바뀌어도 연 순간의 버전으로 저장하고, 409 면 내 내용으로 덮어쓸 수 있다', async () => {
    const state = mockEvent(event(), ['conflict', 'ok']);
    const router = renderRoute('/events/5/edit');
    await typeTitle('크리스마스 저녁');
    await partnerSaves(state, event({ version: 1, location: '을지로' }));
    await screen.findByRole('status', { name: '상대 변경 안내' });

    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    const dialog = await screen.findByRole('alertdialog');
    expect(state.calls[0].version).toBe(0);
    expect(dialog).toHaveTextContent('상대가 먼저 저장했어요');
    expect(dialog).toHaveTextContent('장소을지로');
    await userEvent.click(within(dialog).getByRole('button', { name: '내 내용으로 저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/events/5'));
    expect(state.calls[1]).toMatchObject({ version: 1, title: '크리스마스 저녁' });
  });

  it('409 에서 최신 내용 불러오기를 고르면 폼을 다시 채우고 저장하지 않는다', async () => {
    const state = mockEvent(event(), ['conflict']);
    renderRoute('/events/5/edit');
    await typeTitle('크리스마스 저녁');
    state.current = event({ version: 2, title: '이브 저녁' });

    await userEvent.click(screen.getByRole('button', { name: '저장' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(dialog).toHaveTextContent('제목이브 저녁');
    await userEvent.click(within(dialog).getByRole('button', { name: '최신 내용 불러오기' }));

    await waitFor(() => expect(screen.getByLabelText('제목')).toHaveValue('이브 저녁'));
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    expect(state.calls).toHaveLength(1);
  });

  it('409 뒤 다시 조회했더니 없으면 없어진 일정 안내와 캘린더로 가는 버튼', async () => {
    const state = mockEvent(event(), ['conflict']);
    const router = renderRoute('/events/5/edit');
    await typeTitle('크리스마스 저녁');
    (state as { current: CalendarEvent | null }).current = null;

    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('이 일정을 더는 찾을 수 없어요');
    await userEvent.click(screen.getByRole('button', { name: '캘린더로' }));
    await waitFor(() => expect(router.state.location.pathname).toBe('/calendar'));
    expect(router.state.location.search).toBe('?date=2026-12-24');
  });

  it('반복 일정은 다른 회차만 바뀌었다고 알리고, 덮어쓸 때 고른 범위를 유지한다', async () => {
    const recurring = event({
      id: 9,
      title: '요가',
      location: null,
      startAt: OCCURRENCE,
      endAt: new Date('2026-12-10T20:00').toISOString(),
      version: 3,
      occurrence: OCCURRENCE,
      repeat: { frequency: 'WEEKLY', until: null },
    });
    const state = mockEvent(recurring, ['conflict', 'ok']);
    renderRoute(`/events/9/edit?occurrence=${encodeURIComponent(OCCURRENCE)}`);
    await typeTitle('아침 요가');
    state.current = { ...recurring, version: 4 };

    await userEvent.click(screen.getByRole('button', { name: '저장' }));
    const scopeDialog = await screen.findByRole('alertdialog');
    await userEvent.click(within(scopeDialog).getByRole('radio', { name: '이 일정만' }));
    await userEvent.click(within(scopeDialog).getByRole('button', { name: '저장' }));

    const dialog = await screen.findByRole('alertdialog', { name: '상대가 먼저 저장했어요' });
    expect(dialog).toHaveTextContent('다른 회차를 바꿨어요');
    await userEvent.click(within(dialog).getByRole('button', { name: '내 내용으로 저장' }));

    await waitFor(() => expect(state.calls).toHaveLength(2));
    expect(state.calls[1]).toMatchObject({ version: 4, title: '아침 요가', scope: 'THIS' });
  });
});
