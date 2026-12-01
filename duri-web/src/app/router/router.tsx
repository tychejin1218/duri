import { createBrowserRouter, type RouteObject } from 'react-router-dom';
import AppLayout from '@/app/layout/AppLayout';
import NotFoundPage from '@/app/pages/NotFoundPage';
import AnniversaryPage from '@/features/anniversary/pages/AnniversaryPage';
import RouteGuard from '@/features/auth/components/RouteGuard';
import AuthCallbackPage from '@/features/auth/pages/AuthCallbackPage';
import LoginPage from '@/features/auth/pages/LoginPage';
import CalendarPage from '@/features/event/pages/CalendarPage';
import HomePage from '@/features/home/pages/HomePage';
import MyPage from '@/features/user/pages/MyPage';
import { registerSessionExpiredHandler } from '@/shared/utils/sessionExpired';

export const routes: RouteObject[] = [
  // 공개
  { path: '/login', element: <LoginPage /> },
  { path: '/auth/callback', element: <AuthCallbackPage /> },
  // 로그인 필요
  {
    element: <RouteGuard />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { path: '/', element: <HomePage /> },
          { path: '/calendar', element: <CalendarPage /> },
          { path: '/anniversaries', element: <AnniversaryPage /> },
          { path: '/my', element: <MyPage /> },
        ],
      },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
];

const router = createBrowserRouter(routes);

// 세션이 끝나면 instance.ts(컴포넌트 밖)에서도 새로고침 없이 로그인 화면으로 보낸다
registerSessionExpiredHandler(() => void router.navigate('/login', { replace: true }));

export default router;
