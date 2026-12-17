import { format, isToday } from 'date-fns';
import EventDot from '@/features/event/components/EventDot';
import type { CalendarEvent } from '@/features/event/types/event';
import { dayKey, dayTones, isInMonth, monthGrid } from '@/features/event/utils/calendar';
import { cn } from '@/shared/lib/utils';

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'];

interface MonthGridProps {
  month: Date;
  selectedKey: string;
  eventsByDay: Map<string, CalendarEvent[]>;
  /** 기념일이 있는 날짜 키 */
  anniversaryDays?: Set<string>;
  /** 날짜 키별 공휴일 이름 */
  holidays: Map<string, string>;
  onSelect: (key: string) => void;
}

/** 월간 그리드: 날짜와 그 날 기념일(속 빈 점)·일정의 색 점(우리·나·상대) */
const MonthGrid = ({ month, selectedKey, eventsByDay, anniversaryDays, holidays, onSelect }: MonthGridProps) => (
  <div className="flex flex-col gap-1">
    <div className="grid grid-cols-7 text-center text-xs text-muted" aria-hidden>
      {WEEKDAYS.map((weekday, index) => (
        <span key={weekday} className={cn('py-1', index === 0 && 'text-holiday')}>
          {weekday}
        </span>
      ))}
    </div>
    <div role="grid" aria-label={format(month, 'yyyy년 M월')} className="grid grid-cols-7">
      {monthGrid(month).map((date) => {
        const key = dayKey(date);
        const selected = key === selectedKey;
        const events = eventsByDay.get(key);
        const tones = dayTones(events);
        const holiday = holidays.get(key);
        const hasAnniversary = anniversaryDays?.has(key) ?? false;
        return (
          <button
            key={key}
            type="button"
            role="gridcell"
            aria-selected={selected}
            aria-label={`${format(date, 'M월 d일')}${holiday ? `, ${holiday}` : ''}${hasAnniversary ? ', 기념일' : ''}${events?.length ? `, 일정 ${events.length}개` : ''}`}
            onClick={() => onSelect(key)}
            className={cn('flex h-14 flex-col items-center gap-1 pt-1', !isInMonth(date, month) && 'opacity-30')}
          >
            <span
              className={cn(
                'flex size-8 items-center justify-center rounded-full text-sm',
                (holiday || date.getDay() === 0) && 'text-holiday',
                selected && 'bg-ink font-medium text-bg',
                !selected && isToday(date) && 'border border-ink font-medium',
              )}
            >
              {date.getDate()}
            </span>
            <span className="flex h-1.5 gap-1">
              {hasAnniversary && <span aria-hidden className="inline-block size-1.5 shrink-0 rounded-full border border-ink" />}
              {tones.map((tone) => (
                <EventDot key={tone} tone={tone} />
              ))}
            </span>
          </button>
        );
      })}
    </div>
  </div>
);

export default MonthGrid;
