import '@testing-library/jest-dom/vitest';
import { cleanup, configure } from '@testing-library/react';
import { useAuthStore } from '@/app/stores/useAuthStore';
import api from '@/shared/apis/instance';
import { FakeStompClient } from './fakeStomp';
import { server } from './server';

// 테스트에서는 WebSocket 을 열지 않는다. 실시간 동작은 FakeStompClient 로 흉내 낸다
vi.mock('@stomp/stompjs', async () => ({ Client: (await import('./fakeStomp')).FakeStompClient }));

// jsdom 에는 ResizeObserver 가 없다. Radix Switch 등이 크기를 잴 때 쓰므로 빈 구현을 둔다
class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}
globalThis.ResizeObserver ??= ResizeObserverStub;

// findBy·waitFor 가 기다리는 시간 (기본 1초). 컴퓨터가 바쁘면 응답을 그리는 데 1초를 넘길 수 있다
configure({ asyncUtilTimeout: 20_000 });
// 같은 이유로 API 요청 시간 제한(10초)도 테스트에서는 두지 않는다. 가짜 서버(msw)라 응답은 반드시 온다
api.defaults.timeout = 0;

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => {
  // 테스트마다 덮어쓴 핸들러와 로그인 상태를 초기화해 다음 테스트로 새지 않게 한다
  server.resetHandlers();
  useAuthStore.getState().clear();
  FakeStompClient.instances = [];
  cleanup();
});
afterAll(() => server.close());
