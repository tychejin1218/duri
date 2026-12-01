import axios, { type InternalAxiosRequestConfig } from 'axios';
import { env } from '@/app/config/env';
// 예외: 인증 헤더 주입(공통 관심사)을 위해 app 레이어 스토어를 참조한다
import { useAuthStore } from '@/app/stores/useAuthStore';
import type { ApiError, ApiResponse } from '@/shared/types/api';
import { isErrorResponseBody } from '@/shared/utils/apiError';
import { handleSessionExpired } from '@/shared/utils/sessionExpired';

/**
 * 공통 axios 인스턴스.
 * baseURL 은 상대 경로(/api)라서 개발 중에는 Vite 프록시가, 배포에서는 같은 도메인의 API 가 받는다.
 * 리프레시 토큰은 httpOnly 쿠키(Path=/api/auth)라 같은 오리진 요청이면 브라우저가 알아서 싣는다.
 */
const api = axios.create({
  baseURL: env.VITE_API_BASE_URL,
  timeout: 10_000,
  headers: { 'Content-Type': 'application/json' },
});

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

/**
 * 진행 중인 토큰 갱신 요청 (single-flight).
 * 동시에 여러 요청이 401 을 받아도 /auth/refresh 는 한 번만 부르고 나머지는 결과를 기다린다.
 * 서버는 갱신 때마다 리프레시 토큰을 바꾸고 이전 토큰이 다시 오면 세션을 끊으므로, 두 번 부르면 로그아웃된다.
 */
let refreshPromise: Promise<string> | null = null;

export const refreshAccessToken = (): Promise<string> => {
  if (!refreshPromise) {
    refreshPromise = axios
      .post<ApiResponse<{ accessToken: string }>>(`${env.VITE_API_BASE_URL}/auth/refresh`, null, { timeout: 10_000 })
      .then((response) => {
        const { accessToken } = response.data.data;
        useAuthStore.getState().setAccessToken(accessToken);
        return accessToken;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
};

/** BE 에러 본문이면 HTTP 상태를 붙인 ApiError 로, 아니면 axios 오류 그대로 */
const toRejectedError = (error: unknown): unknown => {
  if (axios.isAxiosError(error) && error.response && isErrorResponseBody(error.response.data)) {
    return { ...error.response.data, httpStatus: error.response.status } satisfies ApiError;
  }
  return error;
};

/** 401 이어도 토큰 갱신을 시도하지 않는 요청 (인증 API 자체, 이미 한 번 재시도한 요청) */
const isRefreshExempt = (config: RetryableRequestConfig) => Boolean(config.url?.startsWith('/auth/')) || Boolean(config._retry);

api.interceptors.request.use((config) => {
  const { accessToken } = useAuthStore.getState();
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error: unknown) => {
    const rejected = toRejectedError(error);
    if (!axios.isAxiosError(error) || error.response?.status !== 401 || !error.config) {
      return Promise.reject(rejected);
    }

    const originalRequest = error.config as RetryableRequestConfig;
    if (isRefreshExempt(originalRequest)) {
      return Promise.reject(rejected);
    }

    try {
      const accessToken = await refreshAccessToken();
      originalRequest._retry = true;
      originalRequest.headers.Authorization = `Bearer ${accessToken}`;
      return api(originalRequest);
    } catch {
      // 동시에 기다리던 요청이 모두 여기로 오지만 같은 처리라 여러 번 불려도 결과가 같다
      useAuthStore.getState().clear();
      handleSessionExpired();
      return Promise.reject(rejected);
    }
  },
);

export default api;
