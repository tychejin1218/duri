import { create } from 'zustand';

interface AuthState {
  accessToken: string | null;
  setAccessToken: (token: string) => void;
  clear: () => void;
}

/**
 * 인증 상태 (클라이언트 상태)
 * 액세스 토큰은 메모리에만 둔다. 새로고침하면 사라지고, RouteGuard 가 httpOnly 쿠키의 리프레시 토큰으로 다시 받는다.
 * localStorage 에 두지 않는 이유: XSS 로 스크립트가 실행되면 저장소의 토큰을 그대로 읽어 갈 수 있다.
 */
export const useAuthStore = create<AuthState>()((set) => ({
  accessToken: null,
  setAccessToken: (accessToken) => set({ accessToken }),
  clear: () => set({ accessToken: null }),
}));
