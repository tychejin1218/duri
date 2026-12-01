import { CalendarDays, Gift, House, User, type LucideIcon } from 'lucide-react';
import { NavLink } from 'react-router-dom';
import { cn } from '@/shared/lib/utils';

interface TabItem {
  to: string;
  label: string;
  icon: LucideIcon;
}

const TAB_ITEMS: TabItem[] = [
  { to: '/', label: '홈', icon: House },
  { to: '/calendar', label: '캘린더', icon: CalendarDays },
  { to: '/anniversaries', label: '기념일', icon: Gift },
  { to: '/my', label: '마이', icon: User },
];

/** 하단 탭바 (홈 / 캘린더 / 기념일 / 마이) */
const BottomTabBar = () => (
  <nav aria-label="주 메뉴" className="fixed inset-x-0 bottom-0 z-10 border-t border-line bg-bg pb-[env(safe-area-inset-bottom)]">
    <ul className="mx-auto flex max-w-[480px]">
      {TAB_ITEMS.map(({ to, label, icon: Icon }) => (
        <li key={to} className="flex-1">
          <NavLink
            to={to}
            end={to === '/'}
            className={({ isActive }) => cn('flex h-14 flex-col items-center justify-center gap-1 text-xs', isActive ? 'font-medium text-ink' : 'text-muted')}
          >
            <Icon size={22} strokeWidth={1.7} aria-hidden />
            {label}
          </NavLink>
        </li>
      ))}
    </ul>
  </nav>
);

export default BottomTabBar;
