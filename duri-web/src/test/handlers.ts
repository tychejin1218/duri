import { http, HttpResponse } from 'msw';
import type { Couple } from '@/features/couple/types/couple';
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

/** 테스트 기본 응답: 로그인한 사용자가 커플로 연결된 상태. 테스트마다 server.use(...) 로 덮어쓴다 */
export const defaultHandlers = [
  http.get('/api/users/me', () => ok(me)),
  http.get('/api/couples/me', () => ok(couple)),
  http.get('/api/events', () => ok([])),
  http.get('/api/anniversaries', () => ok([])),
  http.get('/api/events/:id/comments', () => ok([])),
  http.get('/api/auth/sessions', () => ok([])),
];
