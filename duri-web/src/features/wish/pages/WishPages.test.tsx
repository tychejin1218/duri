import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { Wish } from '@/features/wish/types/wish';
import { isValidWishUrl, wishEventDescription, wishUrlLabel } from '@/features/wish/utils/wish';
import { apiError, ok } from '@/test/handlers';
import { renderRoute } from '@/test/renderWithProviders';
import { server } from '@/test/server';

const wish = (overrides: Partial<Wish>): Wish => ({
  id: 1,
  title: '제주 오름',
  place: null,
  url: null,
  memo: null,
  done: false,
  doneAt: null,
  createdBy: 1,
  event: null,
  ...overrides,
});

describe('위시 도우미', () => {
  it('링크는 비었거나 http(s) 주소여야 한다', () => {
    expect(isValidWishUrl('')).toBe(true);
    expect(isValidWishUrl(' https://example.com/a ')).toBe(true);
    expect(isValidWishUrl('example.com')).toBe(false);
    expect(isValidWishUrl('javascript:alert(1)')).toBe(false);
  });

  it('링크는 호스트만 보여주고, 일정 메모는 메모 다음 줄에 링크를 붙인다', () => {
    expect(wishUrlLabel('https://www.example.com/place/1?x=1')).toBe('example.com');
    expect(wishEventDescription({ memo: '봄에', url: 'https://example.com/a' })).toBe('봄에\nhttps://example.com/a');
    expect(wishEventDescription({ memo: null, url: null })).toBe('');
  });
});

describe('위시 화면', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('가고 싶은 곳과 접힌 다녀온 곳을 나눠 보여준다', async () => {
    server.use(
      http.get('/api/wishes', () =>
        ok([
          wish({ id: 1, place: '구좌읍', memo: '봄에', url: 'https://www.example.com/oreum' }),
          wish({ id: 2, title: '사진전', event: { id: 30, allDay: true, startAt: '2027-03-05T15:00:00Z', startDate: '2027-03-06' } }),
          wish({ id: 3, title: '한강 자전거', done: true, doneAt: '2026-12-01T03:00:00Z' }),
        ]),
      ),
    );
    renderRoute('/wishes');

    const todo = await screen.findByRole('list', { name: '가고 싶은 곳' });
    expect(screen.getByRole('heading', { name: '가고 싶은 곳 2' })).toBeInTheDocument();
    expect(within(todo).getByText('구좌읍 · 봄에')).toBeInTheDocument();
    expect(within(todo).getByRole('link', { name: /^제주 오름\s*구좌읍/ })).toHaveAttribute('href', '/wishes/1/edit');
    const external = within(todo).getByRole('link', { name: 'example.com' });
    expect(external).toHaveAttribute('href', 'https://www.example.com/oreum');
    expect(external).toHaveAttribute('target', '_blank');
    expect(external).toHaveAttribute('rel', 'noopener noreferrer');
    expect(within(todo).getByRole('link', { name: '제주 오름 일정 잡기' })).toHaveAttribute('href', '/events/new?wish=1');
    // 일정이 연결된 항목은 "일정 잡기" 대신 날짜가 일정 상세로 간다
    expect(within(todo).getByRole('link', { name: '사진전 일정 3월 6일 (토)' })).toHaveAttribute('href', '/events/30');
    expect(within(todo).queryByRole('link', { name: '사진전 일정 잡기' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: '위시 추가' })).toHaveAttribute('href', '/wishes/new');

    // 다녀온 곳은 접혀 있다가 누르면 펼쳐진다
    expect(screen.queryByText('한강 자전거')).not.toBeInTheDocument();
    const toggle = screen.getByRole('button', { name: '다녀온 곳 1' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    await userEvent.click(toggle);
    const done = screen.getByRole('list', { name: '다녀온 곳' });
    expect(within(done).getByRole('checkbox', { name: '한강 자전거 다녀옴' })).toBeChecked();
    expect(within(done).queryByRole('link', { name: '한강 자전거 일정 잡기' })).not.toBeInTheDocument();
  });

  it('항목이 없으면 안내를 보여준다', async () => {
    renderRoute('/wishes');

    expect(await screen.findByText('가고 싶은 곳을 추가해 보세요.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /다녀온 곳/ })).not.toBeInTheDocument();
  });

  it('조회에 실패하면 다시 시도 버튼을 보여준다', async () => {
    server.use(http.get('/api/wishes', () => apiError(500, 'SYSTEM_INTERNAL_ERROR')));
    renderRoute('/wishes');

    expect(await screen.findByText('위시리스트를 불러오지 못했어요.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '다시 시도' })).toBeInTheDocument();
  });

  it('다녀옴을 체크하면 요청을 보내고 목록을 다시 불러온다', async () => {
    let items = [wish({ id: 1 })];
    let body: unknown = null;
    server.use(
      http.get('/api/wishes', () => ok(items)),
      http.patch('/api/wishes/1/done', async ({ request }) => {
        body = await request.json();
        items = [wish({ id: 1, done: true, doneAt: '2026-12-21T03:00:00Z' })];
        return ok(items[0]);
      }),
    );
    renderRoute('/wishes');

    await userEvent.click(await screen.findByRole('checkbox', { name: '제주 오름 다녀옴' }));

    expect(await screen.findByRole('button', { name: '다녀온 곳 1' })).toBeInTheDocument();
    expect(body).toEqual({ done: true });
    expect(screen.getByText('모두 다녀왔어요. 새로 가고 싶은 곳을 추가해 보세요.')).toBeInTheDocument();
  });

  it('위시 추가: 입력한 값을 보내고 목록으로 돌아간다', async () => {
    let body: unknown = null;
    server.use(
      http.post('/api/wishes', async ({ request }) => {
        body = await request.json();
        return ok(wish({ id: 5 }));
      }),
    );
    const router = renderRoute('/wishes/new');

    const save = await screen.findByRole('button', { name: '저장' });
    expect(save).toBeDisabled();
    await userEvent.type(screen.getByLabelText('제목'), '  제주 오름 ');
    await userEvent.type(screen.getByLabelText('장소'), '구좌읍');
    await userEvent.type(screen.getByLabelText('링크'), 'example.com');
    // 링크 형식이 틀리면 저장할 수 없다
    expect(screen.getByText('링크는 http:// 또는 https:// 로 시작해야 해요.')).toBeInTheDocument();
    expect(save).toBeDisabled();
    await userEvent.clear(screen.getByLabelText('링크'));
    await userEvent.type(screen.getByLabelText('링크'), 'https://example.com/oreum');
    await userEvent.type(screen.getByLabelText('메모'), '봄에');
    await userEvent.click(save);

    await waitFor(() => expect(router.state.location.pathname).toBe('/wishes'));
    expect(body).toEqual({ title: '제주 오름', place: '구좌읍', url: 'https://example.com/oreum', memo: '봄에' });
  });

  it('위시 수정: 기존 값을 채우고 바꾼 값을 보낸다', async () => {
    let body: unknown = null;
    server.use(
      http.get('/api/wishes/1', () => ok(wish({ id: 1, place: '구좌읍', memo: '봄에' }))),
      http.patch('/api/wishes/1', async ({ request }) => {
        body = await request.json();
        return ok(wish({ id: 1, title: '다랑쉬오름' }));
      }),
    );
    const router = renderRoute('/wishes/1/edit');

    const title = await screen.findByLabelText('제목');
    expect(title).toHaveValue('제주 오름');
    expect(screen.getByLabelText('장소')).toHaveValue('구좌읍');
    await userEvent.clear(title);
    await userEvent.type(title, '다랑쉬오름');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/wishes'));
    expect(body).toEqual({ title: '다랑쉬오름', place: '구좌읍', url: '', memo: '봄에' });
  });

  it('위시 삭제: 확인한 뒤 지우고 목록으로 돌아간다', async () => {
    let deleted = false;
    server.use(
      http.get('/api/wishes/1', () => ok(wish({ id: 1 }))),
      http.delete('/api/wishes/1', () => {
        deleted = true;
        return ok(null);
      }),
    );
    const router = renderRoute('/wishes/1/edit');

    await userEvent.click(await screen.findByRole('button', { name: '삭제' }));
    await userEvent.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: '삭제' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/wishes'));
    expect(deleted).toBe(true);
  });

  it('없는 항목을 수정하려 하면 오류 문구를 보여준다', async () => {
    server.use(http.get('/api/wishes/9', () => apiError(404, 'WISH_NOT_FOUND', '위시 항목을 찾을 수 없습니다.')));
    renderRoute('/wishes/9/edit');

    expect(await screen.findByText('위시 항목을 찾을 수 없습니다.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '저장' })).not.toBeInTheDocument();
  });

  it('일정 잡기: 위시 내용이 채워진 작성 화면에서 저장하면 항목에 연결하고 위시 탭으로 돌아간다', async () => {
    let body: Record<string, unknown> = {};
    let plainPosted = false;
    server.use(
      http.get('/api/wishes/1', () => ok(wish({ id: 1, place: '구좌읍', memo: '봄에', url: 'https://example.com/oreum' }))),
      http.post('/api/events', () => {
        plainPosted = true;
        return ok({});
      }),
      http.post('/api/wishes/1/event', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return ok({ id: 30, startDate: null, startAt: '2027-03-06T01:00:00Z' });
      }),
    );
    const router = renderRoute('/events/new?wish=1&date=2027-03-06');

    expect(await screen.findByRole('heading', { name: '일정 잡기' })).toBeInTheDocument();
    expect(await screen.findByLabelText('제목')).toHaveValue('제주 오름');
    expect(screen.getByLabelText('장소')).toHaveValue('구좌읍');
    expect(screen.getByLabelText('메모')).toHaveValue('봄에\nhttps://example.com/oreum');
    expect(screen.getByRole('link', { name: '뒤로' })).toHaveAttribute('href', '/wishes');
    await userEvent.click(screen.getByRole('button', { name: '저장' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/wishes'));
    expect(body).toMatchObject({ title: '제주 오름', location: '구좌읍', description: '봄에\nhttps://example.com/oreum', visibility: 'SHARED' });
    expect(plainPosted).toBe(false);
  });

  it('일정 잡기: 위시 항목을 찾지 못하면 폼 대신 오류 문구를 보여준다', async () => {
    server.use(http.get('/api/wishes/9', () => apiError(404, 'WISH_NOT_FOUND', '위시 항목을 찾을 수 없습니다.')));
    renderRoute('/events/new?wish=9');

    expect(await screen.findByText('위시 항목을 찾을 수 없습니다.')).toBeInTheDocument();
    expect(screen.queryByLabelText('제목')).not.toBeInTheDocument();
  });
});
