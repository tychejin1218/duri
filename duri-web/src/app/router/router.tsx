import { createBrowserRouter, type RouteObject } from 'react-router-dom';
import AppLayout from '@/app/layout/AppLayout';
import NotFoundPage from '@/app/pages/NotFoundPage';
import RealtimeOutlet from '@/app/realtime/RealtimeOutlet';
import { AnniversaryCreatePage, AnniversaryEditPage } from '@/features/anniversary/pages/AnniversaryFormPage';
import AnniversaryPage from '@/features/anniversary/pages/AnniversaryPage';
import RouteGuard from '@/features/auth/components/RouteGuard';
import AuthCallbackPage from '@/features/auth/pages/AuthCallbackPage';
import LoginPage from '@/features/auth/pages/LoginPage';
import CoupleGuard from '@/features/couple/components/CoupleGuard';
import CoupleConnectPage from '@/features/couple/pages/CoupleConnectPage';
import CoupleJoinPage from '@/features/couple/pages/CoupleJoinPage';
import CalendarPage from '@/features/event/pages/CalendarPage';
import EventDetailPage from '@/features/event/pages/EventDetailPage';
import EventCreatePage from '@/features/event/pages/EventCreatePage';
import EventEditPage from '@/features/event/pages/EventEditPage';
import HomePage from '@/features/home/pages/HomePage';
import { WishCreatePage, WishEditPage } from '@/features/wish/pages/WishFormPage';
import WishPage from '@/features/wish/pages/WishPage';
import DevicesPage from '@/features/user/pages/DevicesPage';
import MyPage from '@/features/user/pages/MyPage';
import ProfileEditPage from '@/features/user/pages/ProfileEditPage';
import SettingsPage from '@/features/user/pages/SettingsPage';
import { registerSessionExpiredHandler } from '@/shared/utils/sessionExpired';

export const routes: RouteObject[] = [
  // 공개
  { path: '/login', element: <LoginPage /> },
  { path: '/auth/callback', element: <AuthCallbackPage /> },
  { path: '/couple/join', element: <CoupleJoinPage /> },
  // 로그인 필요
  {
    element: <RouteGuard />,
    children: [
      {
        element: <RealtimeOutlet />,
        children: [
          { path: '/couple/connect', element: <CoupleConnectPage /> },
          // 커플 연결 필요
          {
            element: <CoupleGuard />,
            children: [
              {
                element: <AppLayout />,
                children: [
                  { path: '/', element: <HomePage /> },
                  { path: '/calendar', element: <CalendarPage /> },
                  { path: '/events/new', element: <EventCreatePage /> },
                  { path: '/events/:id', element: <EventDetailPage /> },
                  { path: '/events/:id/edit', element: <EventEditPage /> },
                  { path: '/anniversaries', element: <AnniversaryPage /> },
                  { path: '/anniversaries/new', element: <AnniversaryCreatePage /> },
                  { path: '/anniversaries/:id/edit', element: <AnniversaryEditPage /> },
                  { path: '/wishes', element: <WishPage /> },
                  { path: '/wishes/new', element: <WishCreatePage /> },
                  { path: '/wishes/:id/edit', element: <WishEditPage /> },
                  { path: '/my', element: <MyPage /> },
                  { path: '/my/profile', element: <ProfileEditPage /> },
                  { path: '/my/settings', element: <SettingsPage /> },
                  { path: '/my/devices', element: <DevicesPage /> },
                ],
              },
            ],
          },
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
