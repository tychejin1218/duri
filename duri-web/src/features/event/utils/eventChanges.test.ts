import type { CalendarEvent } from '@/features/event/types/event';
import { changedFields } from './eventChanges';

const base: CalendarEvent = {
  id: 1,
  ownerId: 1,
  visibility: 'SHARED',
  title: '저녁 데이트',
  description: null,
  location: '성수동',
  allDay: false,
  startAt: new Date('2026-12-24T19:00').toISOString(),
  endAt: new Date('2026-12-24T21:00').toISOString(),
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

describe('changedFields', () => {
  it('바뀐 것이 없으면 빈 목록', () => {
    expect(changedFields(base, { ...base, version: 1 })).toEqual([]);
  });

  it('제목·시간·장소·공개 범위·반복을 바뀐 뒤 값으로 보여 준다', () => {
    const after: CalendarEvent = {
      ...base,
      title: '이브 저녁',
      startAt: new Date('2026-12-24T20:00').toISOString(),
      endAt: new Date('2026-12-24T22:30').toISOString(),
      location: null,
      visibility: 'PUBLIC',
      repeat: { frequency: 'WEEKLY', until: null },
    };
    expect(changedFields(base, after)).toEqual([
      { label: '제목', value: '이브 저녁' },
      { label: '시간', value: '12월 24일 20:00 – 22:30' },
      { label: '장소', value: '없음' },
      { label: '공개 범위', value: '전체 공개' },
      { label: '반복', value: '매주 목요일' },
    ]);
  });

  it('종일 일정은 날짜로', () => {
    const after: CalendarEvent = { ...base, allDay: true, startDate: '2026-12-24', endDate: '2026-12-25' };
    expect(changedFields(base, after)).toEqual([{ label: '시간', value: '12월 24일 – 12월 25일 종일' }]);
  });
});
