import { Repeat } from 'lucide-react';
import { Link } from 'react-router-dom';
import EventDot from '@/features/event/components/EventDot';
import type { CalendarEvent } from '@/features/event/types/event';
import { eventTone, formatEventTime } from '@/features/event/utils/calendar';
import { eventPath } from '@/features/event/utils/repeat';

/** 일정 목록 한 줄: 색 점, 시간, 제목 (상대의 바쁨 일정은 "바쁨"), 반복이면 반복 아이콘 */
const EventListItem = ({ event }: { event: CalendarEvent }) => (
  <li>
    <Link to={eventPath(event)} className="flex min-h-14 items-center gap-3 rounded-card border border-line px-4 py-3 active:bg-subtle">
      <EventDot tone={eventTone(event)} className="size-2" />
      <div className="flex min-w-0 flex-1 flex-col">
        <span className={event.busy ? 'truncate text-base text-muted' : 'truncate text-base'}>{event.busy ? '바쁨' : event.title}</span>
        <span className="text-xs text-muted">
          {formatEventTime(event)}
          {event.location ? ` · ${event.location}` : ''}
        </span>
      </div>
      {event.repeat && <Repeat size={16} strokeWidth={1.7} className="shrink-0 text-muted" aria-label="반복 일정" />}
    </Link>
  </li>
);

export default EventListItem;
