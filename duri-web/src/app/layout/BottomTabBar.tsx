import { Bookmark, CalendarDays, Gift, House, User, type LucideIcon } from 'lucide-react';
import { NavLink, useLocation } from 'react-router-dom';
import { cn } from '@/shared/lib/utils';

interface TabItem {
  to: string;
  label: string;
  icon: LucideIcon;
  /** 이 탭의 하위 화면 경로 (일정 상세·작성은 캘린더 탭, 기념일 추가·수정은 기념일 탭). 위시 추가·수정은 NavLink 가 알아서 맞춘다 */
  also?: string;
}

const TAB_ITEMS: TabItem[] = [
  { to: '/', label: '홈', icon: House },
  { to: '/calendar', label: '캘린더', icon: CalendarDays, also: '/events' },
  { to: '/anniversaries', label: '기념일', icon: Gift, also: '/anniversaries/' },
  { to: '/wishes', label: '위시', icon: Bookmark },
  { to: '/my', label: '마이', icon: User },
];

/** 하단 탭바 (홈 / 캘린더 / 기념일 / 위시 / 마이) */
const BottomTabBar = () => {
  const { pathname } = useLocation();
  return (
    <nav aria-label="주 메뉴" className="fixed inset-x-0 bottom-0 z-10 border-t border-line bg-bg pb-[env(safe-area-inset-bottom)]">
      <ul className="mx-auto flex max-w-[480px]">
        {TAB_ITEMS.map(({ to, label, icon: Icon, also }) => (
          <li key={to} className="flex-1">
            <NavLink
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                cn(
                  'flex h-14 flex-col items-center justify-center gap-1 text-xs',
                  isActive || (also && pathname.startsWith(also)) ? 'font-medium text-ink' : 'text-muted',
                )
              }
            >
              <Icon size={22} strokeWidth={1.7} aria-hidden />
              {label}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
};

export default BottomTabBar;
