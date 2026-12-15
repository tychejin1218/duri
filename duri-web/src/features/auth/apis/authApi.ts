import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

export type DevAccount = 'A' | 'B';

interface AccessTokenResponse {
  accessToken: string;
}

/** 소셜 로그인 시작 주소. 페이지 전체를 이동해야 해서 axios 가 아니라 링크로 쓴다 */
export const getOauthAuthorizationUrl = (provider: 'kakao' | 'google') => `${api.defaults.baseURL}/oauth2/authorization/${provider}`;

/** 개발 계정 로그인 (local 백엔드 전용). 리프레시 토큰은 쿠키로 온다 */
export const postDevLogin = (account: DevAccount): Promise<string> =>
  api.post<ApiResponse<AccessTokenResponse>>('/auth/dev-login', { account }).then((res) => res.data.data.accessToken);

/** 로그아웃. 실패해도 화면은 로그아웃 처리한다 */
export const postLogout = (): Promise<void> => api.post('/auth/logout').then(() => undefined);

/** 로그인된 기기 (세션) */
export interface AuthSession {
  id: string;
  /** 예: "Chrome · macOS" */
  device: string;
  mobile: boolean;
  createdAt: string;
  lastUsedAt: string;
  /** 지금 이 기기인지 */
  current: boolean;
}

/** 로그인된 기기 목록 (이 기기 먼저, 나머지는 마지막 사용 최신순) */
export const getSessionList = (): Promise<AuthSession[]> => api.get<ApiResponse<AuthSession[]>>('/auth/sessions').then((res) => res.data.data);

/** 그 기기 로그아웃 */
export const deleteSession = (id: string): Promise<void> => api.delete(`/auth/sessions/${encodeURIComponent(id)}`).then(() => undefined);

/** 이 기기를 빼고 모두 로그아웃 */
export const deleteOtherSessions = (): Promise<void> => api.delete('/auth/sessions').then(() => undefined);
