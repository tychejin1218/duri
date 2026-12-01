import axios from 'axios';
import { env } from '@/app/config/env';
// 예외: 인증 헤더 주입(공통 관심사)을 위해 app 레이어 스토어를 참조한다
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { ApiError } from '@/shared/types/api';
import { isErrorResponseBody } from '@/shared/utils/apiError';

/**
 * 공통 axios 인스턴스.
 * baseURL 은 상대 경로(/api)라서 개발 중에는 Vite 프록시가, 배포에서는 같은 도메인의 API 가 받는다.
 */
const api = axios.create({
  baseURL: env.VITE_API_BASE_URL,
  timeout: 10_000,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const { accessToken } = useAuthStore.getState();
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

/** BE 에러 본문이면 HTTP 상태를 붙인 ApiError 로, 아니면 axios 오류 그대로 reject 한다 */
api.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response && isErrorResponseBody(error.response.data)) {
      const apiError: ApiError = { ...error.response.data, httpStatus: error.response.status };
      if (apiError.httpStatus === 401) {
        // 토큰 갱신(/auth/refresh)은 auth 기능에서 붙인다. 지금은 만료된 토큰만 지운다
        useAuthStore.getState().clear();
      }
      return Promise.reject(apiError);
    }
    return Promise.reject(error);
  },
);

export default api;
