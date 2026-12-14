import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { EventComment } from '@/features/comment/types/comment';
import type { CalendarEvent } from '@/features/event/types/event';
import { ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const OCCURRENCE = new Date('2026-12-19T11:00').toISOString();

const event = (overrides: Partial<CalendarEvent> = {}): CalendarEvent => ({
  id: 7,
  ownerId: 1,
  visibility: 'SHARED',
  title: '주말 장보기',
  description: null,
  location: null,
  allDay: false,
  startAt: OCCURRENCE,
  endAt: new Date('2026-12-19T12:00').toISOString(),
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

const comment = (overrides: Partial<EventComment>): EventComment => ({
  id: 1,
  authorId: 1,
  mine: true,
  content: '우유 사자',
  createdAt: new Date('2026-12-14T09:30').toISOString(),
  edited: false,
  ...overrides,
});

describe('일정 댓글', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('회차 댓글을 오래된 순으로 보이고, 작성하면 그 회차로 보낸 뒤 다시 불러온다', async () => {
    let comments = [comment({}), comment({ id: 2, authorId: 2, mine: false, content: '계란도', edited: true })];
    let requested = '';
    let posted: { content?: string; occurrence?: string | null } = {};
    server.use(
      http.get('/api/events/7', () => ok(event())),
      http.get('/api/events/7/comments', ({ request }) => {
        requested = new URL(request.url).searchParams.get('occurrence') ?? '';
        return ok(comments);
      }),
      http.post('/api/events/7/comments', async ({ request }) => {
        posted = { ...((await request.json()) as { content: string }), occurrence: new URL(request.url).searchParams.get('occurrence') };
        comments = [...comments, comment({ id: 3, content: posted.content })];
        return ok(comments[2]);
      }),
    );
    renderRoute(`/events/7?occurrence=${encodeURIComponent(OCCURRENCE)}`);

    const section = await screen.findByRole('region', { name: '댓글' });
    expect(await within(section).findByText('계란도')).toBeInTheDocument();
    expect(requested).toBe(OCCURRENCE);
    const items = within(section).getAllByRole('listitem');
    expect(items[0]).toHaveTextContent('나');
    expect(items[1]).toHaveTextContent('지은');
    expect(items[1]).toHaveTextContent('수정됨');
    expect(within(items[1]).queryByRole('button', { name: '수정' })).not.toBeInTheDocument();

    const send = within(section).getByRole('button', { name: '보내기' });
    expect(send).toBeDisabled();
    await userEvent.type(within(section).getByLabelText('댓글 입력'), '  빵도  ');
    await userEvent.click(send);

    await waitFor(() => expect(posted).toEqual({ content: '빵도', occurrence: OCCURRENCE }));
    expect(await within(section).findByText('빵도')).toBeInTheDocument();
    expect(within(section).getByLabelText('댓글 입력')).toHaveValue('');
  });

  it('내 댓글은 제자리에서 고치고, 확인 후 지운다', async () => {
    let patched = '';
    let deleted = false;
    server.use(
      http.get('/api/events/7', () => ok(event({ occurrence: null, repeat: null }))),
      http.get('/api/events/7/comments', () => ok(deleted ? [] : [comment({ content: patched || '우유 사자' })])),
      http.patch('/api/comments/1', async ({ request }) => {
        patched = ((await request.json()) as { content: string }).content;
        return ok(comment({ content: patched, edited: true }));
      }),
      http.delete('/api/comments/1', () => {
        deleted = true;
        return ok(null);
      }),
    );
    renderRoute('/events/7');

    const section = await screen.findByRole('region', { name: '댓글' });
    await userEvent.click(await within(section).findByRole('button', { name: '수정' }));
    const box = within(section).getByLabelText('댓글 수정');
    await userEvent.clear(box);
    await userEvent.type(box, '두유 사자');
    await userEvent.click(within(section).getByRole('button', { name: '저장' }));
    await waitFor(() => expect(patched).toBe('두유 사자'));
    expect(await within(section).findByText('두유 사자')).toBeInTheDocument();

    await userEvent.click(within(section).getByRole('button', { name: '삭제' }));
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: '삭제' }));
    expect(await within(section).findByText('첫 댓글을 남겨 보세요.')).toBeInTheDocument();
  });

  it('상대의 바쁨 일정에는 댓글 영역이 없다', async () => {
    server.use(http.get('/api/events/7', () => ok(event({ ownerId: 2, mine: false, visibility: 'BUSY', title: null, busy: true, editable: false }))));
    renderRoute('/events/7');

    expect(await screen.findByRole('heading', { name: '바쁨' })).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: '댓글' })).not.toBeInTheDocument();
  });

  it('내 비공개 일정은 댓글이 나만 보인다고 안내한다', async () => {
    server.use(http.get('/api/events/7', () => ok(event({ visibility: 'PRIVATE', occurrence: null, repeat: null }))));
    renderRoute('/events/7');
    expect(await screen.findByText('나만 보는 일정이라 댓글도 나만 볼 수 있어요.')).toBeInTheDocument();
  });
});
