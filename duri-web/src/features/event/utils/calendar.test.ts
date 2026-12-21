import type { CalendarEvent } from '@/features/event/types/event';
import { dayTones, eventDayKeys, gridRange, monthGrid } from '@/features/event/utils/calendar';
import { dayKey } from '@/shared/utils/date';

const base: CalendarEvent = {
  id: 1,
  ownerId: 1,
  visibility: 'SHARED',
  title: '일정',
  description: null,
  location: null,
  allDay: false,
  startAt: '',
  endAt: '',
  startDate: null,
  endDate: null,
  timezone: 'Asia/Seoul',
  version: 0,
  mine: true,
  editable: true,
  busy: false,
  occurrence: null,
  repeat: null,
  exception: false,
};

const local = (iso: string) => new Date(iso).toISOString();

describe('calendar utils', () => {
  it('월간 그리드는 일요일부터 6주(42일)이고 조회 기간이 그리드를 덮는다', () => {
    const days = monthGrid(new Date(2026, 11, 1));
    expect(days).toHaveLength(42);
    expect(days[0].getDay()).toBe(0);
    expect(dayKey(days[0])).toBe('2026-11-29');
    const { from, to } = gridRange(new Date(2026, 11, 1));
    expect(dayKey(from)).toBe('2026-11-29');
    expect(dayKey(to)).toBe('2027-01-10');
  });

  it('종일 일정은 시작일부터 끝 날짜까지 모든 날에 걸친다', () => {
    const event = { ...base, allDay: true, startDate: '2026-12-30', endDate: '2027-01-01' };
    expect(eventDayKeys(event)).toEqual(['2026-12-30', '2026-12-31', '2027-01-01']);
  });

  it('자정에 끝나는 시간 일정은 다음 날에 걸치지 않는다', () => {
    const event = { ...base, startAt: local('2026-12-24T22:00'), endAt: local('2026-12-25T00:00') };
    expect(eventDayKeys(event)).toEqual(['2026-12-24']);
    const overnight = { ...base, startAt: local('2026-12-24T22:00'), endAt: local('2026-12-25T01:00') };
    expect(eventDayKeys(overnight)).toEqual(['2026-12-24', '2026-12-25']);
  });

  it('색 점은 우리·나·상대 순으로 종류별 하나씩', () => {
    const partner = { ...base, visibility: 'PUBLIC' as const, mine: false };
    const mine = { ...base, visibility: 'PRIVATE' as const };
    expect(dayTones([partner, base, mine, partner])).toEqual(['shared', 'me', 'partner']);
    expect(dayTones()).toEqual([]);
  });
});
