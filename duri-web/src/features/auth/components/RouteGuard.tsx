import { useEffect, useState } from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { refreshAccessToken } from '@/shared/apis/instance';
import FullScreenLoader from '@/shared/components/FullScreenLoader';

/**
 * 로그인한 사용자만 통과
 * 액세스 토큰은 메모리에만 있어 새로고침하면 없어진다. 그때는 리프레시 토큰 쿠키로 한 번 복구를 시도하고,
 * 실패하면 로그인 화면으로 보낸다. refreshAccessToken 이 single-flight 라 StrictMode 에서 두 번 불려도 요청은 한 번이다.
 */
const RouteGuard = () => {
  const accessToken = useAuthStore((state) => state.accessToken);
  const [restoreFailed, setRestoreFailed] = useState(false);

  useEffect(() => {
    if (accessToken) return;
    refreshAccessToken().catch(() => setRestoreFailed(true));
  }, [accessToken]);

  if (accessToken) return <Outlet />;
  if (restoreFailed) return <Navigate to="/login" replace />;
  return <FullScreenLoader label="로그인 확인 중" />;
};

export default RouteGuard;
