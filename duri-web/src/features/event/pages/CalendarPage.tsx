import { addDays, format, isValid, startOfMonth } from 'date-fns';
import { ChevronLeft, ChevronRight, Plus } from 'lucide-react';
import { useEffect, useMemo } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useCalendarViewStore } from '@/app/stores/useCalendarViewStore';
import AnniversaryListItem from '@/features/anniversary/components/AnniversaryListItem';
import { useAnniversaries } from '@/features/anniversary/hooks/useAnniversaries';
import EventListItem from '@/features/event/components/EventListItem';
import AllDayRow from '@/features/event/components/AllDayRow';
import MonthGrid from '@/features/event/components/MonthGrid';
import TimeGrid from '@/features/event/components/TimeGrid';
import ViewSwitcher from '@/features/event/components/ViewSwitcher';
import WeekHeader from '@/features/event/components/WeekHeader';
import { useHolidays } from '@/features/event/hooks/useHolidays';
import { useEvents } from '@/features/event/hooks/useEvents';
import {
  dayKey,
  groupByDay,
  isCalendarView,
  parseDayKey,
  shiftDate,
  viewRange,
  viewTitle,
  weekDays,
  weekdayLabel,
  type CalendarView,
} from '@/features/event/utils/calendar';
import EmptyState from '@/shared/components/EmptyState';
import { Button } from '@/shared/components/ui/button';

const PERIOD_LABEL: Record<CalendarView, string> = { month: '달', week: '주', day: '날' };

/**
 * 보기와 선택한 날짜는 ?view=month|week|day&date=YYYY-MM-DD 로 둔다 (상세에서 돌아와도 같은 화면).
 * view 가 없으면 마지막으로 본 보기
 */
const useCalendarLocation = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const { view: lastView, setView } = useCalendarViewStore();
  const rawView = searchParams.get('view');
  const view = isCalendarView(rawView) ? rawView : lastView;
  // 주소로 바로 들어와도 (새로고침·공유 링크) 그 보기를 기억해 상세에서 ?date= 로 돌아올 때 유지한다
  useEffect(() => {
    if (isCalendarView(rawView)) setView(rawView);
  }, [rawView, setView]);
  const raw = searchParams.get('date');
  const parsed = raw ? parseDayKey(raw) : null;
  const selected = parsed && isValid(parsed) ? parsed : new Date();
  const go = (nextView: CalendarView, date: Date) => {
    setView(nextView);
    setSearchParams({ view: nextView, date: dayKey(date) }, { replace: true });
  };
  return { view, selected, go };
};

/** 캘린더: 월(날짜별 색 점 + 선택한 날 목록), 주(7열 시간표), 일(1열 시간표) */
const CalendarPage = () => {
  const { view, selected, go } = useCalendarLocation();
  const select = (date: Date) => go(view, date);
  const month = startOfMonth(selected);
  const range = viewRange(view, selected);
  const { data: events, isError, refetch } = useEvents(range.from, range.to);
  const eventsByDay = useMemo(() => groupByDay(events ?? []), [events]);
  const selectedKey = dayKey(selected);
  const days = useMemo(() => (view === 'week' ? weekDays(selected) : [parseDayKey(selectedKey)]), [view, selected, selectedKey]);
  const dayEvents = eventsByDay.get(selectedKey) ?? [];
  const lastKey = dayKey(addDays(range.to, -1));
  const { data: anniversaries } = useAnniversaries(dayKey(range.from), lastKey);
  const holidays = useHolidays(dayKey(range.from), lastKey);
  const selectedHoliday = holidays.get(selectedKey);
  const anniversaryDays = useMemo(() => new Set((anniversaries ?? []).map((occurrence) => occurrence.date)), [anniversaries]);
  const dayAnniversaries = (anniversaries ?? []).filter((occurrence) => occurrence.date === selectedKey);

  return (
    <div className="flex flex-col gap-4">
      <header className="flex h-14 items-center justify-between">
        <div className="flex items-center">
          <Button variant="ghost" size="icon" aria-label={`이전 ${PERIOD_LABEL[view]}`} className="-ml-3" onClick={() => select(shiftDate(view, selected, -1))}>
            <ChevronLeft size={22} strokeWidth={1.7} aria-hidden />
          </Button>
          <h1 className="text-xl font-bold">{viewTitle(view, selected)}</h1>
          <Button variant="ghost" size="icon" aria-label={`다음 ${PERIOD_LABEL[view]}`} onClick={() => select(shiftDate(view, selected, 1))}>
            <ChevronRight size={22} strokeWidth={1.7} aria-hidden />
          </Button>
        </div>
        <Button variant="secondary" size="sm" onClick={() => select(new Date())}>
          오늘
        </Button>
      </header>

      <ViewSwitcher value={view} onChange={(next) => go(next, selected)} />

      {view !== 'month' && isError && (
        <div className="flex items-center justify-between gap-2">
          <p className="text-sm text-muted">일정을 불러오지 못했어요.</p>
          <Button variant="outline" size="sm" onClick={() => void refetch()}>
            다시 시도
          </Button>
        </div>
      )}

      {view !== 'month' && (
        <div className="flex flex-col">
          {view === 'week' && <WeekHeader days={days} selectedKey={selectedKey} holidays={holidays} onSelectDay={(key) => go('day', parseDayKey(key))} />}
          <AllDayRow days={days} events={events ?? []} anniversaries={anniversaries ?? []} holidays={holidays} />
          <TimeGrid days={days} events={events ?? []} detailed={view === 'day'} />
        </div>
      )}

      {view === 'month' && (
        <>
          <MonthGrid
            month={month}
            selectedKey={selectedKey}
            eventsByDay={eventsByDay}
            anniversaryDays={anniversaryDays}
            holidays={holidays}
            onSelect={(key) => select(parseDayKey(key))}
          />

          <section aria-label="선택한 날 일정" className="flex flex-col gap-3 border-t border-line pt-4">
            <div className="flex items-baseline gap-2">
              <h2 className="shrink-0 text-md font-bold">
                {format(selected, 'M월 d일')} ({weekdayLabel(selected)})
              </h2>
              {selectedHoliday && <p className="text-sm text-holiday">{selectedHoliday}</p>}
            </div>
            {isError ? (
              <div className="flex flex-col items-start gap-2">
                <p className="text-sm text-muted">일정을 불러오지 못했어요.</p>
                <Button variant="outline" size="sm" onClick={() => void refetch()}>
                  다시 시도
                </Button>
              </div>
            ) : dayEvents.length + dayAnniversaries.length > 0 ? (
              <ul className="flex flex-col gap-2">
                {dayAnniversaries.map((occurrence) => (
                  <AnniversaryListItem
                    key={`${occurrence.type}-${occurrence.id ?? occurrence.userId ?? occurrence.title}-${occurrence.date}`}
                    occurrence={occurrence}
                    showDate={false}
                  />
                ))}
                {dayEvents.map((event) => (
                  <EventListItem key={event.id} event={event} />
                ))}
              </ul>
            ) : (
              <EmptyState message="일정이 없어요." />
            )}
          </section>
        </>
      )}

      <div className="pointer-events-none fixed inset-x-0 bottom-[calc(56px+env(safe-area-inset-bottom)+16px)] z-10 mx-auto flex max-w-[480px] justify-end px-6">
        <Button asChild size="icon" className="pointer-events-auto size-14 rounded-full">
          <Link to={`/events/new?date=${selectedKey}`} aria-label="일정 추가">
            <Plus size={24} strokeWidth={1.8} aria-hidden />
          </Link>
        </Button>
      </div>
    </div>
  );
};

export default CalendarPage;
