import StartedOnForm from '@/features/couple/components/StartedOnForm';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { useMe } from '@/features/user/hooks/useMe';
import { addDays, startOfDay } from 'date-fns';
import AnniversaryListItem from '@/features/anniversary/components/AnniversaryListItem';
import { useUpcomingAnniversaries } from '@/features/anniversary/hooks/useAnniversaries';
import EventListItem from '@/features/event/components/EventListItem';
import { useEvents } from '@/features/event/hooks/useEvents';
import { groupByDay } from '@/features/event/utils/calendar';
import EmptyState from '@/shared/components/EmptyState';
import { dayKey } from '@/shared/utils/date';

/** 오늘(브라우저 타임존) 걸친 일정 */
const useTodayEvents = () => {
  const from = startOfDay(new Date());
  const { data } = useEvents(from, addDays(from, 1));
  return groupByDay(data ?? []).get(dayKey(from)) ?? [];
};

/** 홈: 두 사람, D+N, 다가오는 기념일 2개, 오늘 일정 */
const HomePage = () => {
  const { data: couple } = useMyCouple();
  const { data: me } = useMe();
  const todayEvents = useTodayEvents();
  const { data: anniversaries } = useUpcomingAnniversaries();
  const upcoming = (anniversaries ?? []).slice(0, 2);

  return (
    <div className="flex flex-col gap-8">
      <header className="flex h-14 items-center">
        <span className="text-md font-bold">Duri</span>
      </header>

      {couple && (
        <section aria-label="D-day" className="flex flex-col items-center gap-2 py-4 text-center">
          <p className="text-sm text-muted">
            <span className="text-me">{me?.nickname ?? '나'}</span>
            <span> · </span>
            <span className="text-partner">{couple.partner.nickname}</span>
          </p>
          {couple.dday !== null ? (
            <>
              <p className="text-sm text-muted">우리 함께한 지</p>
              <p className="text-dday leading-none font-bold">D+{couple.dday}</p>
            </>
          ) : (
            <div className="mt-2 w-full rounded-card border border-line p-4 text-left">
              <p className="mb-3 text-base font-medium">사귄 날을 입력해 주세요</p>
              <StartedOnForm />
            </div>
          )}
        </section>
      )}

      <section className="flex flex-col gap-3">
        <h2 className="text-md font-bold">다가오는 기념일</h2>
        {upcoming.length > 0 ? (
          <ul className="flex flex-col gap-2">
            {upcoming.map((occurrence) => (
              <AnniversaryListItem
                key={`${occurrence.type}-${occurrence.id ?? occurrence.userId ?? occurrence.title}-${occurrence.date}`}
                occurrence={occurrence}
              />
            ))}
          </ul>
        ) : (
          <EmptyState message="다가오는 기념일이 없어요." />
        )}
      </section>

      <section className="flex flex-col gap-3">
        <h2 className="text-md font-bold">오늘 일정</h2>
        {todayEvents.length > 0 ? (
          <ul className="flex flex-col gap-2">
            {todayEvents.map((event) => (
              <EventListItem key={event.id} event={event} />
            ))}
          </ul>
        ) : (
          <EmptyState message="오늘은 일정이 없어요." />
        )}
      </section>
    </div>
  );
};

export default HomePage;
