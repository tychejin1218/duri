import { screen } from '@testing-library/react';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { renderRoute } from '@/test/renderWithProviders';

describe('BottomTabBar', () => {
  beforeEach(() => useAuthStore.getState().setAccessToken('token'));

  it('탭 4개(홈, 캘린더, 기념일, 마이)를 보여준다', async () => {
    renderRoute('/');
    const nav = await screen.findByRole('navigation', { name: '주 메뉴' });
    expect(nav).toHaveTextContent('홈');
    expect(nav).toHaveTextContent('캘린더');
    expect(nav).toHaveTextContent('기념일');
    expect(nav).toHaveTextContent('마이');
  });

  it('현재 경로의 탭을 활성화한다', async () => {
    renderRoute('/calendar');
    expect(await screen.findByRole('link', { name: '캘린더' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('link', { name: '홈' })).not.toHaveAttribute('aria-current');
  });
});
