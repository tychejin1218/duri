import { addDays, eachDayOfInterval, endOfMonth, format, isSameDay, parseISO, startOfMonth, startOfWeek } from 'date-fns';
import type { CalendarEvent } from '@/features/event/types/event';

/** 날짜 키 YYYY-MM-DD (브라우저 타임존) */
export const dayKey = (date: Date) => format(date, 'yyyy-MM-dd');

/** YYYY-MM-DD → 그 날 0시 (브라우저 타임존) */
export const parseDayKey = (key: string) => parseISO(key);

/** 월간 그리드: 그 달 1일이 있는 주의 일요일부터 6주(42일) */
export const monthGrid = (month: Date): Date[] => {
  const first = startOfWeek(startOfMonth(month));
  return Array.from({ length: 42 }, (_, index) => addDays(first, index));
};

/** 그리드 전체를 덮는 조회 기간 [from, to) */
export const gridRange = (month: Date) => {
  const days = monthGrid(month);
  return { from: days[0], to: addDays(days[days.length - 1], 1) };
};

/** 일정이 걸친 날짜 키. 종일 일정은 날짜 그대로, 시간 일정은 브라우저 타임존 기준 */
export const eventDayKeys = (event: CalendarEvent): string[] => {
  if (event.allDay && event.startDate && event.endDate) {
    return eachDayOfInterval({ start: parseISO(event.startDate), end: parseISO(event.endDate) }).map(dayKey);
  }
  const start = new Date(event.startAt);
  const endMs = new Date(event.endAt).getTime();
  // 끝 시각은 미포함이라 자정에 끝나는 일정은 다음 날에 걸치지 않는다
  const end = new Date(Math.max(start.getTime(), endMs - 1));
  return eachDayOfInterval({ start, end }).map(dayKey);
};

/** 날짜 키별 일정 */
export const groupByDay = (events: CalendarEvent[]) => {
  const map = new Map<string, CalendarEvent[]>();
  events.forEach((event) => {
    eventDayKeys(event).forEach((key) => {
      map.set(key, [...(map.get(key) ?? []), event]);
    });
  });
  return map;
};

export type EventTone = 'shared' | 'me' | 'partner';

/** 색 구분: 우리 일정 ink, 내 일정 me, 상대 일정 partner (docs/design.md) */
export const eventTone = (event: CalendarEvent): EventTone => {
  if (event.visibility === 'SHARED') return 'shared';
  return event.mine ? 'me' : 'partner';
};

export const TONE_ORDER: EventTone[] = ['shared', 'me', 'partner'];

/** 그 날 일정의 색 점 (종류별 하나씩, 최대 3개) */
export const dayTones = (events: CalendarEvent[] = []) => TONE_ORDER.filter((tone) => events.some((event) => eventTone(event) === tone));

/** 목록용 시간 문구 */
export const formatEventTime = (event: CalendarEvent): string => {
  if (event.allDay && event.startDate && event.endDate) {
    return event.startDate === event.endDate ? '종일' : `${format(parseISO(event.startDate), 'M/d')} – ${format(parseISO(event.endDate), 'M/d')}`;
  }
  const start = new Date(event.startAt);
  const end = new Date(event.endAt);
  if (isSameDay(start, end)) return `${format(start, 'HH:mm')} – ${format(end, 'HH:mm')}`;
  return `${format(start, 'M/d HH:mm')} – ${format(end, 'M/d HH:mm')}`;
};

export const isInMonth = (date: Date, month: Date) => date >= startOfMonth(month) && date <= endOfMonth(month);
