import { invalidationKeysOf, realtimeUrl } from './realtimeMessage';

describe('invalidationKeysOf', () => {
  it('일정 메시지는 일정 목록·상세를 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'EVENT_CREATED', eventId: 3, actorId: 1 })).toEqual([['events']]);
  });

  it('일정 수정·삭제는 위시 목록(연결된 일정 날짜)도 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'EVENT_UPDATED', eventId: 3, actorId: 1 })).toEqual([['events'], ['wishes']]);
    expect(invalidationKeysOf({ type: 'EVENT_DELETED', eventId: 3, actorId: 1 })).toEqual([['events'], ['wishes']]);
  });

  it('위시 메시지는 위시 목록을 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'WISH_CHANGED', actorId: 1 })).toEqual([['wishes']]);
  });

  it('댓글 메시지는 그 일정의 댓글만 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'COMMENT_CREATED', eventId: 3, commentId: 9, actorId: 1 })).toEqual([['comments', 3]]);
  });

  it('사귄 날·상대 프로필이 바뀌면 커플과 기념일을 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'PARTNER_UPDATED', actorId: 1 })).toEqual([['couples', 'me'], ['anniversaries']]);
  });

  it('커플 연결·해제는 전체를 다시 불러온다', () => {
    expect(invalidationKeysOf({ type: 'COUPLE_CONNECTED', actorId: 1 })).toBeNull();
    expect(invalidationKeysOf({ type: 'COUPLE_DISCONNECTED', actorId: 1 })).toBeNull();
  });
});

describe('realtimeUrl', () => {
  it('페이지와 같은 호스트의 ws 주소를 만든다', () => {
    expect(realtimeUrl('/api', new URL('http://192.168.0.5:5173/calendar') as unknown as Location)).toBe('ws://192.168.0.5:5173/api/ws');
    expect(realtimeUrl('/api/', new URL('https://duri.app/') as unknown as Location)).toBe('wss://duri.app/api/ws');
  });
});
