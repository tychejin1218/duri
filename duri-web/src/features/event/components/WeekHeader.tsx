import { format, isToday } from 'date-fns';
import { weekdayLabel } from '@/features/event/utils/calendar';
import { cn } from '@/shared/lib/utils';
import { dayKey } from '@/shared/utils/date';

interface WeekHeaderProps {
  days: Date[];
  selectedKey: string;
  /** 날짜 키별 공휴일 이름 */
  holidays: Map<string, string>;
  onSelectDay: (key: string) => void;
}

/** 주 뷰 머리줄: 요일과 날짜. 누르면 그 날 일 뷰 */
const WeekHeader = ({ days, selectedKey, holidays, onSelectDay }: WeekHeaderProps) => (
  <div className="flex border-b border-line pb-1">
    <span className="w-10 shrink-0" />
    <div className="grid flex-1 grid-cols-7">
      {days.map((day) => {
        const key = dayKey(day);
        const holiday = holidays.get(key);
        const isHoliday = !!holiday || day.getDay() === 0;
        return (
          <button
            key={key}
            type="button"
            aria-label={`${format(day, 'M월 d일')} (${weekdayLabel(day)})${holiday ? ` ${holiday}` : ''} 일 보기`}
            onClick={() => onSelectDay(key)}
            className="flex h-14 flex-col items-center justify-center gap-0.5"
          >
            <span className={cn('text-xs', isHoliday ? 'text-holiday' : 'text-muted')}>{weekdayLabel(day)}</span>
            <span
              className={cn(
                'flex size-8 items-center justify-center rounded-full text-sm',
                isHoliday && 'text-holiday',
                isToday(day) && 'bg-ink font-medium text-bg',
                !isToday(day) && key === selectedKey && 'border border-ink font-medium',
              )}
            >
              {day.getDate()}
            </span>
          </button>
        );
      })}
    </div>
  </div>
);

export default WeekHeader;
