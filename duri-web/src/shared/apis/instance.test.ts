import { http, HttpResponse } from 'msw';
import { useAuthStore } from '@/app/stores/useAuthStore';
import api from '@/shared/apis/instance';
import { registerSessionExpiredHandler } from '@/shared/utils/sessionExpired';
import { server } from '@/test/server';

const unauthorized = () =>
  HttpResponse.json({ statusCode: 'AUTH_UNAUTHORIZED', message: '만료', method: 'GET', path: '/api/users/me', timestamp: '' }, { status: 401 });

describe('api instance', () => {
  it('401 이면 토큰을 갱신하고 원래 요청을 다시 보낸다. 동시에 두 건이 401 이어도 갱신은 한 번', async () => {
    useAuthStore.getState().setAccessToken('expired');
    let refreshCalls = 0;
    server.use(
      http.get('/api/users/me', ({ request }) =>
        request.headers.get('Authorization') === 'Bearer fresh' ? HttpResponse.json({ statusCode: 'OK', message: '성공', data: { id: 1 } }) : unauthorized(),
      ),
      http.post('/api/auth/refresh', () => {
        refreshCalls += 1;
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: 'fresh' } });
      }),
    );

    const [first, second] = await Promise.all([api.get('/users/me'), api.get('/users/me')]);

    expect(first.data.data.id).toBe(1);
    expect(second.data.data.id).toBe(1);
    expect(refreshCalls).toBe(1);
    expect(useAuthStore.getState().accessToken).toBe('fresh');
  });

  it('갱신도 실패하면 토큰을 지우고 세션 만료 처리를 부른다', async () => {
    useAuthStore.getState().setAccessToken('expired');
    const onExpired = vi.fn();
    registerSessionExpiredHandler(onExpired);
    server.use(
      http.get('/api/users/me', unauthorized),
      http.post('/api/auth/refresh', () =>
        HttpResponse.json(
          { statusCode: 'AUTH_REFRESH_TOKEN_INVALID', message: '만료', method: 'POST', path: '/api/auth/refresh', timestamp: '' },
          { status: 401 },
        ),
      ),
    );

    await expect(api.get('/users/me')).rejects.toMatchObject({ statusCode: 'AUTH_UNAUTHORIZED', httpStatus: 401 });
    expect(useAuthStore.getState().accessToken).toBeNull();
    expect(onExpired).toHaveBeenCalled();
  });

  it('인증 API(/auth/*) 의 401 은 갱신을 시도하지 않는다', async () => {
    let refreshCalls = 0;
    server.use(
      http.post('/api/auth/dev-login', unauthorized),
      http.post('/api/auth/refresh', () => {
        refreshCalls += 1;
        return HttpResponse.json({ statusCode: 'OK', message: '성공', data: { accessToken: 'x' } });
      }),
    );

    await expect(api.post('/auth/dev-login', { account: 'A' })).rejects.toMatchObject({ httpStatus: 401 });
    expect(refreshCalls).toBe(0);
  });
});
