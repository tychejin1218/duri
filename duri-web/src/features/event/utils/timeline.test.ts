import type { CalendarEvent } from '@/features/event/types/event';
import { shiftDate, viewRange, viewTitle } from '@/features/event/utils/calendar';
import { layoutDay } from '@/features/event/utils/timeline';

let nextId = 1;
const timed = (start: string, end: string, overrides: Partial<CalendarEvent> = {}): CalendarEvent => ({
  id: nextId++,
  ownerId: 1,
  visibility: 'SHARED',
  title: '일정',
  description: null,
  location: null,
  allDay: false,
  startAt: new Date(start).toISOString(),
  endAt: new Date(end).toISOString(),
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
  ...overrides,
});

const DAY = new Date('2026-12-24T00:00');
const pick = (blocks: ReturnType<typeof layoutDay>) => blocks.map(({ top, bottom, column, columns }) => [top, bottom, column, columns]);

describe('layoutDay', () => {
  it('겹치지 않으면 한 열에 시작·끝 분으로 놓는다', () => {
    const blocks = layoutDay([timed('2026-12-24T09:00', '2026-12-24T10:30'), timed('2026-12-24T13:00', '2026-12-24T14:00')], DAY);
    expect(pick(blocks)).toEqual([
      [540, 630, 0, 1],
      [780, 840, 0, 1],
    ]);
  });

  it('겹치는 일정은 묶음 안에서 열을 나누고, 끝난 열은 다시 쓴다', () => {
    const blocks = layoutDay(
      [
        timed('2026-12-24T18:00', '2026-12-24T20:00'),
        timed('2026-12-24T19:00', '2026-12-24T21:00'),
        timed('2026-12-24T20:00', '2026-12-24T20:30'),
        timed('2026-12-24T22:00', '2026-12-24T23:00'),
      ],
      DAY,
    );
    expect(pick(blocks)).toEqual([
      [1080, 1200, 0, 2],
      [1140, 1260, 1, 2],
      [1200, 1230, 0, 2],
      [1320, 1380, 0, 1],
    ]);
  });

  it('세 개가 한꺼번에 겹치면 세 열', () => {
    const blocks = layoutDay(
      [timed('2026-12-24T10:00', '2026-12-24T12:00'), timed('2026-12-24T10:00', '2026-12-24T11:00'), timed('2026-12-24T10:30', '2026-12-24T11:30')],
      DAY,
    );
    expect(blocks.map((block) => [block.column, block.columns])).toEqual([
      [0, 3],
      [1, 3],
      [2, 3],
    ]);
  });

  it('날을 넘는 일정은 0시·24시에서 자르고, 짧은 일정은 30분 높이, 종일과 다른 날은 뺀다', () => {
    const blocks = layoutDay(
      [
        timed('2026-12-23T22:00', '2026-12-24T02:00'),
        timed('2026-12-24T23:00', '2026-12-25T01:00'),
        timed('2026-12-24T12:00', '2026-12-24T12:10'),
        timed('2026-12-24T00:00', '2026-12-25T00:00', { allDay: true, startDate: '2026-12-24', endDate: '2026-12-24' }),
        timed('2026-12-25T09:00', '2026-12-25T10:00'),
        timed('2026-12-23T09:00', '2026-12-24T00:00'),
      ],
      DAY,
    );
    expect(pick(blocks)).toEqual([
      [0, 120, 0, 1],
      [720, 750, 0, 1],
      [1380, 1440, 0, 1],
    ]);
  });
});

describe('보기 기간과 제목', () => {
  const thursday = new Date('2026-12-17T15:00');

  it('주는 일요일부터 7일, 일은 그 날 하루', () => {
    expect(viewRange('week', thursday)).toEqual({ from: new Date('2026-12-13T00:00'), to: new Date('2026-12-20T00:00') });
    expect(viewRange('day', thursday)).toEqual({ from: new Date('2026-12-17T00:00'), to: new Date('2026-12-18T00:00') });
  });

  it('이전·다음은 달은 1일, 주는 7일, 일은 하루씩', () => {
    expect(shiftDate('month', thursday, 1)).toEqual(new Date('2027-01-01T00:00'));
    expect(shiftDate('week', thursday, -1)).toEqual(new Date('2026-12-10T15:00'));
    expect(shiftDate('day', thursday, 1)).toEqual(new Date('2026-12-18T15:00'));
  });

  it('제목', () => {
    expect(viewTitle('month', thursday)).toBe('2026년 12월');
    expect(viewTitle('week', thursday)).toBe('12월 13일 – 19일');
    expect(viewTitle('week', new Date('2026-12-30'))).toBe('12월 27일 – 1월 2일');
    expect(viewTitle('day', thursday)).toBe('12월 17일 (목)');
  });
});
