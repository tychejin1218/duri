import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { server } from './server';

// jsdom 에는 ResizeObserver 가 없다. Radix Switch 등이 크기를 잴 때 쓰므로 빈 구현을 둔다
class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}
globalThis.ResizeObserver ??= ResizeObserverStub;

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => {
  // 테스트마다 덮어쓴 핸들러와 로그인 상태를 초기화해 다음 테스트로 새지 않게 한다
  server.resetHandlers();
  useAuthStore.getState().clear();
  cleanup();
});
afterAll(() => server.close());
