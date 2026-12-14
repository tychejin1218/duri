import { format, parseISO } from 'date-fns';
import type { CalendarEvent, EventRepeat, RepeatFrequency } from '@/features/event/types/event';
import { dayKey } from '@/features/event/utils/calendar';

const WEEKDAY = ['일', '월', '화', '수', '목', '금', '토'];

export const REPEAT_LABEL: Record<RepeatFrequency, string> = {
  DAILY: '매일',
  WEEKLY: '매주',
  MONTHLY: '매월',
  YEARLY: '매년',
};

/** 반복 문구: 매일 / 매주 목요일 / 매월 3일 / 매년 12월 3일, 종료 날짜가 있으면 "· 2027년 3월 1일까지" */
export const describeRepeat = (repeat: EventRepeat, startDate: string) => {
  const date = parseISO(startDate);
  const base = {
    DAILY: '매일',
    WEEKLY: `매주 ${WEEKDAY[date.getDay()]}요일`,
    MONTHLY: `매월 ${date.getDate()}일`,
    YEARLY: `매년 ${format(date, 'M월 d일')}`,
  }[repeat.frequency];
  return repeat.until ? `${base} · ${format(parseISO(repeat.until), 'yyyy년 M월 d일')}까지` : base;
};

/** 두 반복 규칙이 같은지 (반복 안 함끼리도 같다) */
export const sameRepeat = (a: EventRepeat | null, b: EventRepeat | null) =>
  a === null || b === null ? a === b : a.frequency === b.frequency && (a.until ?? null) === (b.until ?? null);

/** 일정 상세 경로 (반복 일정은 회차까지) */
export const eventPath = (event: Pick<CalendarEvent, 'id' | 'occurrence'>, suffix = '') =>
  `/events/${event.id}${suffix}${event.occurrence ? `?occurrence=${encodeURIComponent(event.occurrence)}` : ''}`;

/** 이 일정 날짜의 캘린더 경로 */
export const calendarPathOf = (event: Pick<CalendarEvent, 'startDate' | 'startAt'>) => `/calendar?date=${event.startDate ?? dayKey(new Date(event.startAt))}`;
