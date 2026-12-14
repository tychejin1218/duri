import { CALENDAR_VIEWS, type CalendarView } from '@/features/event/utils/calendar';
import { cn } from '@/shared/lib/utils';

const VIEW_LABEL: Record<CalendarView, string> = { month: '월', week: '주', day: '일' };

interface ViewSwitcherProps {
  value: CalendarView;
  onChange: (view: CalendarView) => void;
}

/** 월 · 주 · 일 보기 전환 세그먼트 */
const ViewSwitcher = ({ value, onChange }: ViewSwitcherProps) => (
  <div role="tablist" aria-label="보기" className="grid grid-cols-3 gap-1 rounded-control bg-subtle p-1">
    {CALENDAR_VIEWS.map((view) => (
      <button
        key={view}
        type="button"
        role="tab"
        aria-selected={value === view}
        onClick={() => onChange(view)}
        className={cn('h-9 rounded-[9px] text-sm transition-colors', value === view ? 'bg-bg font-medium text-ink' : 'text-muted')}
      >
        {VIEW_LABEL[view]}
      </button>
    ))}
  </div>
);

export default ViewSwitcher;
