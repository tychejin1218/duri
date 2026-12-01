import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { routes } from '@/app/router/router';

const renderAt = (path: string) => render(<RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />);

describe('BottomTabBar', () => {
  it('탭 4개(홈, 캘린더, 기념일, 마이)를 보여준다', () => {
    renderAt('/');
    const nav = screen.getByRole('navigation', { name: '주 메뉴' });
    expect(nav).toHaveTextContent('홈');
    expect(nav).toHaveTextContent('캘린더');
    expect(nav).toHaveTextContent('기념일');
    expect(nav).toHaveTextContent('마이');
  });

  it('현재 경로의 탭을 활성화한다', () => {
    renderAt('/calendar');
    expect(screen.getByRole('link', { name: '캘린더' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('link', { name: '홈' })).not.toHaveAttribute('aria-current');
  });
});
