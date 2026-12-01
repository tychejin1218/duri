import axios from 'axios';
import type { ApiError, ErrorResponse } from '@/shared/types/api';

export const DEFAULT_ERROR_MESSAGE = '요청을 처리하지 못했어요. 잠시 후 다시 시도해주세요.';
export const NETWORK_ERROR_MESSAGE = '네트워크 연결을 확인해주세요.';

/** BE ErrorResponse 본문인지 (statusCode, message 문자열이 있으면 서버가 만든 응답으로 본다) */
export const isErrorResponseBody = (data: unknown): data is ErrorResponse =>
  typeof data === 'object' &&
  data !== null &&
  typeof (data as { statusCode?: unknown }).statusCode === 'string' &&
  typeof (data as { message?: unknown }).message === 'string';

/** instance.ts 가 만든 ApiError 인지 */
export const isApiError = (error: unknown): error is ApiError =>
  isErrorResponseBody(error) && typeof (error as { httpStatus?: unknown }).httpStatus === 'number';

/**
 * 오류를 사용자 문구로 바꾼다.
 * - BE ErrorResponse: 4xx 는 BE 메시지, 5xx 는 기본 문구
 * - 응답 없는 axios 오류: 네트워크 안내
 * - 그 외: fallback 또는 기본 문구 (영문 개발자 메시지는 노출하지 않는다)
 */
export const getErrorMessage = (error: unknown, fallback = DEFAULT_ERROR_MESSAGE): string => {
  if (isApiError(error)) {
    return error.httpStatus >= 500 ? DEFAULT_ERROR_MESSAGE : error.message;
  }
  if (axios.isAxiosError(error) && !error.response) {
    return NETWORK_ERROR_MESSAGE;
  }
  return fallback;
};
