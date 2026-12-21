import { Link } from 'react-router-dom';
import type { AnniversaryOccurrence } from '@/features/anniversary/types/anniversary';
import EventDot from '@/features/event/components/EventDot';
import { TONE_TINT } from '@/features/event/components/tone';
import type { CalendarEvent } from '@/features/event/types/event';
import { eventDayKeys, eventTone } from '@/features/event/utils/calendar';
import { eventPath } from '@/features/event/utils/repeat';
import { cn } from '@/shared/lib/utils';
import { dayKey } from '@/shared/utils/date';

interface AllDayRowProps {
  days: Date[];
  events: CalendarEvent[];
  anniversaries: AnniversaryOccurrence[];
  /** 날짜 키별 공휴일 이름 */
  holidays: Map<string, string>;
}

/** 시간표 위 "종일" 줄: 그 날의 공휴일·기념일과 종일 일정 칩. 하나도 없으면 그리지 않는다 */
const AllDayRow = ({ days, events, anniversaries, holidays }: AllDayRowProps) => {
  const allDay = events.filter((event) => event.allDay);
  const columns = days.map((day) => {
    const key = dayKey(day);
    return {
      key,
      holiday: holidays.get(key),
      anniversaries: anniversaries.filter((occurrence) => occurrence.date === key),
      events: allDay.filter((event) => eventDayKeys(event).includes(key)),
    };
  });
  if (columns.every((column) => !column.holiday && column.anniversaries.length + column.events.length === 0)) return null;

  return (
    <div aria-label="종일" className="flex border-b border-line py-1">
      <span className="w-10 shrink-0 pt-0.5 text-xs text-muted">종일</span>
      <div className="grid flex-1 gap-0.5" style={{ gridTemplateColumns: `repeat(${days.length}, minmax(0, 1fr))` }}>
        {columns.map((column) => (
          <div key={column.key} className="flex min-w-0 flex-col gap-0.5">
            {column.holiday && <span className="truncate px-1 text-xs leading-5 text-holiday">{column.holiday}</span>}
            {column.anniversaries.map((occurrence) => (
              <span
                key={`${occurrence.type}-${occurrence.id ?? occurrence.userId ?? occurrence.title}`}
                className="truncate rounded-[4px] border border-ink px-1 text-xs leading-5"
              >
                {occurrence.title}
              </span>
            ))}
            {column.events.map((event) => (
              <Link
                key={`${event.id}-${event.occurrence ?? ''}`}
                to={eventPath(event)}
                className={cn('flex items-center gap-1 truncate rounded-[4px] px-1 text-xs leading-5', TONE_TINT[eventTone(event)])}
              >
                <EventDot tone={eventTone(event)} />
                <span className="truncate">{event.busy ? '바쁨' : event.title}</span>
              </Link>
            ))}
          </div>
        ))}
      </div>
    </div>
  );
};

export default AllDayRow;
