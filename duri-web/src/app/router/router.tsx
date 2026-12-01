import { createBrowserRouter } from 'react-router-dom';
import AppLayout from '@/app/layout/AppLayout';
import NotFoundPage from '@/app/pages/NotFoundPage';
import AnniversaryPage from '@/features/anniversary/pages/AnniversaryPage';
import CalendarPage from '@/features/event/pages/CalendarPage';
import HomePage from '@/features/home/pages/HomePage';
import MyPage from '@/features/user/pages/MyPage';

export const routes = [
  {
    element: <AppLayout />,
    children: [
      { path: '/', element: <HomePage /> },
      { path: '/calendar', element: <CalendarPage /> },
      { path: '/anniversaries', element: <AnniversaryPage /> },
      { path: '/my', element: <MyPage /> },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
];

const router = createBrowserRouter(routes);

export default router;
