import { format, isToday } from 'date-fns';
import { useEffect, useMemo, useRef, useState, type MouseEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import EventDot from '@/features/event/components/EventDot';
import { TONE_TINT } from '@/features/event/components/tone';
import type { CalendarEvent } from '@/features/event/types/event';
import { eventTone, formatEventTime } from '@/features/event/utils/calendar';
import { eventPath } from '@/features/event/utils/repeat';
import { DAY_MINUTES, layoutDay } from '@/features/event/utils/timeline';
import { cn } from '@/shared/lib/utils';
import { dayKey } from '@/shared/utils/date';

/** 1시간 높이 (px) */
export const HOUR_HEIGHT = 48;
const PX_PER_MINUTE = HOUR_HEIGHT / 60;
/** 처음 보이는 시각 */
const SCROLL_HOUR = 8;
const HOURS = Array.from({ length: 24 }, (_, hour) => hour);

/** 1분마다 바뀌는 현재 시각 (현재 시각선용) */
const useNow = () => {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 60_000);
    return () => window.clearInterval(timer);
  }, []);
  return now;
};

interface TimeGridProps {
  days: Date[];
  events: CalendarEvent[];
  /** 일 뷰: 블록에 시간·장소까지 */
  detailed?: boolean;
}

/** 시간표 (주 7열·일 1열 공용): 0–24시 눈금, 일정 블록, 현재 시각선. 빈 칸을 누르면 그 시각으로 일정 추가 */
const TimeGrid = ({ days, events, detailed = false }: TimeGridProps) => {
  const scrollRef = useRef<HTMLDivElement>(null);
  const navigate = useNavigate();
  const now = useNow();
  const columns = useMemo(() => days.map((day) => ({ day, key: dayKey(day), blocks: layoutDay(events, day) })), [days, events]);

  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = SCROLL_HOUR * HOUR_HEIGHT;
  }, []);

  const addAt = (key: string) => (event: MouseEvent<HTMLDivElement>) => {
    const y = event.clientY - event.currentTarget.getBoundingClientRect().top;
    const hour = Math.min(23, Math.max(0, Math.floor(y / HOUR_HEIGHT)));
    void navigate(`/events/new?date=${key}&time=${String(hour).padStart(2, '0')}:00`);
  };

  return (
    <div
      ref={scrollRef}
      // 주 뷰는 머리줄(약 57px)만큼 짧게, 탭바 위까지 채운다
      className={cn('min-h-72 overflow-y-auto', detailed ? 'h-[calc(100dvh-233px)]' : 'h-[calc(100dvh-290px)]')}
    >
      <div className="relative flex" style={{ height: 24 * HOUR_HEIGHT }}>
        <div aria-hidden className="w-10 shrink-0">
          {HOURS.map((hour) => (
            <span key={hour} className="block -translate-y-2 text-xs text-muted" style={{ height: HOUR_HEIGHT }}>
              {hour === 0 ? '' : `${hour}시`}
            </span>
          ))}
        </div>
        <div className="grid flex-1" style={{ gridTemplateColumns: `repeat(${days.length}, minmax(0, 1fr))` }}>
          {columns.map(({ day, key, blocks }) => (
            <div
              key={key}
              data-testid={`timeline-${key}`}
              aria-label={`${format(day, 'M월 d일')} 시간표`}
              onClick={addAt(key)}
              className="relative border-l border-line"
              style={{
                backgroundImage: `repeating-linear-gradient(to bottom, var(--color-line) 0 1px, transparent 1px ${HOUR_HEIGHT}px)`,
              }}
            >
              {blocks.map((block) => {
                const tone = eventTone(block.event);
                const title = block.event.busy ? '바쁨' : (block.event.title ?? '');
                const time = formatEventTime(block.event);
                return (
                  <Link
                    key={`${block.event.id}-${block.event.occurrence ?? ''}`}
                    to={eventPath(block.event)}
                    aria-label={`${title}, ${time}`}
                    onClick={(event) => event.stopPropagation()}
                    className={cn('absolute overflow-hidden rounded-[4px] border border-bg px-0.5 py-0.5 text-xs leading-4', TONE_TINT[tone])}
                    style={{
                      top: block.top * PX_PER_MINUTE,
                      height: (block.bottom - block.top) * PX_PER_MINUTE,
                      left: `${(block.column / block.columns) * 100}%`,
                      width: `${100 / block.columns}%`,
                    }}
                  >
                    <span className="flex items-center gap-1">
                      {/* 주 뷰에서 나란히 놓인 좁은 블록은 제목 자리를 위해 점을 뺀다 (배경 색으로 구분) */}
                      {(detailed || block.columns === 1) && <EventDot tone={tone} />}
                      <span className="truncate font-medium">{title}</span>
                    </span>
                    {detailed && (
                      <span className="block truncate text-muted">
                        {time}
                        {block.event.location ? ` · ${block.event.location}` : ''}
                      </span>
                    )}
                  </Link>
                );
              })}
              {isToday(day) && (
                <span
                  aria-hidden
                  data-testid="now-line"
                  className="pointer-events-none absolute inset-x-0 h-0.5 bg-partner"
                  style={{ top: Math.min(DAY_MINUTES - 1, now.getHours() * 60 + now.getMinutes()) * PX_PER_MINUTE }}
                />
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default TimeGrid;
