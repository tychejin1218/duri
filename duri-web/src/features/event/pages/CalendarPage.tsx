import { addDays, addMonths, format, isValid, startOfMonth } from 'date-fns';
import { ChevronLeft, ChevronRight, Plus } from 'lucide-react';
import { useMemo } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import AnniversaryListItem from '@/features/anniversary/components/AnniversaryListItem';
import { useAnniversaries } from '@/features/anniversary/hooks/useAnniversaries';
import EventListItem from '@/features/event/components/EventListItem';
import MonthGrid from '@/features/event/components/MonthGrid';
import { useEvents } from '@/features/event/hooks/useEvents';
import { dayKey, gridRange, groupByDay, parseDayKey } from '@/features/event/utils/calendar';
import EmptyState from '@/shared/components/EmptyState';
import { Button } from '@/shared/components/ui/button';

const WEEKDAY_LABEL = ['일', '월', '화', '수', '목', '금', '토'];

/** 선택한 날짜는 ?date=YYYY-MM-DD 로 둔다 (상세에서 돌아와도 같은 날이 보인다) */
const useSelectedDate = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const raw = searchParams.get('date');
  const parsed = raw ? parseDayKey(raw) : null;
  const selected = parsed && isValid(parsed) ? parsed : new Date();
  const select = (date: Date) => setSearchParams({ date: dayKey(date) }, { replace: true });
  return [selected, select] as const;
};

/** 월간 캘린더: 날짜별 색 점(우리·나·상대)과 선택한 날 일정 목록 */
const CalendarPage = () => {
  const [selected, select] = useSelectedDate();
  const month = startOfMonth(selected);
  const range = gridRange(month);
  const { data: events, isError, refetch } = useEvents(range.from, range.to);
  const eventsByDay = useMemo(() => groupByDay(events ?? []), [events]);
  const selectedKey = dayKey(selected);
  const dayEvents = eventsByDay.get(selectedKey) ?? [];
  const { data: anniversaries } = useAnniversaries(dayKey(range.from), dayKey(addDays(range.to, -1)));
  const anniversaryDays = useMemo(() => new Set((anniversaries ?? []).map((occurrence) => occurrence.date)), [anniversaries]);
  const dayAnniversaries = (anniversaries ?? []).filter((occurrence) => occurrence.date === selectedKey);

  return (
    <div className="flex flex-col gap-4">
      <header className="flex h-14 items-center justify-between">
        <div className="flex items-center">
          <Button variant="ghost" size="icon" aria-label="이전 달" className="-ml-3" onClick={() => select(addMonths(month, -1))}>
            <ChevronLeft size={22} strokeWidth={1.7} aria-hidden />
          </Button>
          <h1 className="text-xl font-bold">{format(month, 'yyyy년 M월')}</h1>
          <Button variant="ghost" size="icon" aria-label="다음 달" onClick={() => select(addMonths(month, 1))}>
            <ChevronRight size={22} strokeWidth={1.7} aria-hidden />
          </Button>
        </div>
        <Button variant="secondary" size="sm" onClick={() => select(new Date())}>
          오늘
        </Button>
      </header>

      <MonthGrid
        month={month}
        selectedKey={selectedKey}
        eventsByDay={eventsByDay}
        anniversaryDays={anniversaryDays}
        onSelect={(key) => select(parseDayKey(key))}
      />

      <section aria-label="선택한 날 일정" className="flex flex-col gap-3 border-t border-line pt-4">
        <h2 className="text-md font-bold">
          {format(selected, 'M월 d일')} ({WEEKDAY_LABEL[selected.getDay()]})
        </h2>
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
