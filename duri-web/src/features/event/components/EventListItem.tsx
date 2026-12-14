import { Link } from 'react-router-dom';
import EventDot from '@/features/event/components/EventDot';
import type { CalendarEvent } from '@/features/event/types/event';
import { eventTone, formatEventTime } from '@/features/event/utils/calendar';

/** 일정 목록 한 줄: 색 점, 시간, 제목 (상대의 바쁨 일정은 "바쁨") */
const EventListItem = ({ event }: { event: CalendarEvent }) => (
  <li>
    <Link to={`/events/${event.id}`} className="flex min-h-14 items-center gap-3 rounded-card border border-line px-4 py-3 active:bg-subtle">
      <EventDot tone={eventTone(event)} className="size-2" />
      <div className="flex min-w-0 flex-col">
        <span className={event.busy ? 'truncate text-base text-muted' : 'truncate text-base'}>{event.busy ? '바쁨' : event.title}</span>
        <span className="text-xs text-muted">
          {formatEventTime(event)}
          {event.location ? ` · ${event.location}` : ''}
        </span>
      </div>
    </Link>
  </li>
);

export default EventListItem;
