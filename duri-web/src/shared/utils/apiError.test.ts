import { AxiosError } from 'axios';
import { DEFAULT_ERROR_MESSAGE, getErrorMessage, NETWORK_ERROR_MESSAGE } from './apiError';

describe('getErrorMessage', () => {
  it('4xx ApiError 는 BE 메시지를 쓴다', () => {
    expect(
      getErrorMessage({
        statusCode: 'VALIDATION_METHOD_ARGUMENT_INVALID',
        message: '제목을 입력해주세요.',
        method: 'GET',
        path: '/api/events',
        timestamp: '20261201120000',
        httpStatus: 400,
      }),
    ).toBe('제목을 입력해주세요.');
  });

  it('5xx ApiError 는 기본 문구를 쓴다', () => {
    expect(
      getErrorMessage({
        statusCode: 'SYSTEM_INTERNAL_ERROR',
        message: 'detail',
        method: 'GET',
        path: '/api/events',
        timestamp: '20261201120000',
        httpStatus: 500,
      }),
    ).toBe(DEFAULT_ERROR_MESSAGE);
  });

  it('응답 없는 axios 오류는 네트워크 안내를 쓴다', () => {
    expect(getErrorMessage(new AxiosError('Network Error', 'ERR_NETWORK'))).toBe(NETWORK_ERROR_MESSAGE);
  });

  it('알 수 없는 오류는 fallback 을 쓴다', () => {
    expect(getErrorMessage(new Error('boom'), '불러오지 못했어요.')).toBe('불러오지 못했어요.');
  });
});
