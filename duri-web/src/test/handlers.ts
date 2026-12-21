import { http, HttpResponse } from 'msw';
import type { Couple } from '@/features/couple/types/couple';
import type { LunarMonth } from '@/features/anniversary/types/anniversary';
import type { User } from '@/features/user/types/user';

export const ok = <T>(data: T) => HttpResponse.json({ statusCode: 'OK', message: '성공', data });

export const apiError = (status: number, statusCode: string, message = '오류') =>
  HttpResponse.json({ statusCode, message, method: 'GET', path: '', timestamp: '' }, { status });

export const me: User = {
  id: 1,
  nickname: '민수',
  email: null,
  profileImageUrl: null,
  provider: 'DEV',
  birthday: null,
  birthdayLunar: false,
  timezone: 'Asia/Seoul',
  color: null,
};

export const couple: Couple = {
  id: 10,
  partner: { id: 2, nickname: '지은', profileImageUrl: null, birthday: null, color: null },
  startedOn: '2026-01-01',
  dday: 100,
  connectedAt: '2026-01-01T00:00:00Z',
};

/** 음력 해의 달: [월, 윤달, 1일의 양력 날짜]. 마지막은 다음 해 설날 */
const LUNAR_STARTS: Record<string, [number, boolean, string][]> = {
  2025: [
    [1, false, '2025-01-29'],
    [2, false, '2025-02-28'],
    [3, false, '2025-03-29'],
    [4, false, '2025-04-28'],
    [5, false, '2025-05-27'],
    [6, false, '2025-06-25'],
    [6, true, '2025-07-25'],
    [7, false, '2025-08-23'],
    [8, false, '2025-09-22'],
    [9, false, '2025-10-21'],
    [10, false, '2025-11-20'],
    [11, false, '2025-12-20'],
    [12, false, '2026-01-19'],
    [0, false, '2026-02-17'],
  ],
  2026: [
    [1, false, '2026-02-17'],
    [2, false, '2026-03-19'],
    [3, false, '2026-04-17'],
    [4, false, '2026-05-17'],
    [5, false, '2026-06-15'],
    [6, false, '2026-07-14'],
    [7, false, '2026-08-13'],
    [8, false, '2026-09-11'],
    [9, false, '2026-10-11'],
    [10, false, '2026-11-09'],
    [11, false, '2026-12-09'],
    [12, false, '2027-01-08'],
    [0, false, '2027-02-07'],
  ],
};

/** GET /lunar/years/{year} 응답 (2025년은 윤6월이 있다) */
export const lunarYear = (year: number): LunarMonth[] => {
  const starts = LUNAR_STARTS[year];
  return starts.slice(0, -1).map(([month, leap, startDate], i) => ({
    month,
    leap,
    startDate,
    days: Math.round((Date.parse(starts[i + 1][2]) - Date.parse(startDate)) / 86_400_000),
  }));
};

/** 테스트 기본 응답: 로그인한 사용자가 커플로 연결된 상태. 테스트마다 server.use(...) 로 덮어쓴다 */
export const defaultHandlers = [
  http.get('/api/users/me', () => ok(me)),
  http.get('/api/couples/me', () => ok(couple)),
  http.get('/api/events', () => ok([])),
  http.get('/api/anniversaries', () => ok([])),
  http.get('/api/events/:id/comments', () => ok([])),
  http.get('/api/holidays', () => ok([])),
  http.get('/api/wishes', () => ok([])),
  http.get('/api/auth/sessions', () => ok([])),
  http.get('/api/lunar/years/:year', ({ params }) => ok(lunarYear(Number(params.year)))),
];
