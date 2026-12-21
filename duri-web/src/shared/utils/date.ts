import { format, parseISO } from 'date-fns';

/** 요일 이름, 일요일부터 */
export const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'] as const;

/** 날짜 키 YYYY-MM-DD (브라우저 타임존) */
export const dayKey = (date: Date) => format(date, 'yyyy-MM-dd');

/** YYYY-MM-DD → 그 날 0시 (브라우저 타임존) */
export const parseDayKey = (key: string) => parseISO(key);

/** 브라우저 기준 오늘 (YYYY-MM-DD). date input 의 max 로 쓴다 */
export const todayIsoDate = () => {
  const now = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
};

/** YYYY-MM-DD → 2025년 3월 20일 */
export const formatKoreanDate = (isoDate: string) => {
  const [year, month, day] = isoDate.split('-').map(Number);
  return `${year}년 ${month}월 ${day}일`;
};

/** YYYY-MM-DD → 12월 25일 (금) */
export const formatMonthDay = (isoDate: string) => {
  const parsed = parseISO(isoDate);
  return `${format(parsed, 'M월 d일')} (${WEEKDAYS[parsed.getDay()]})`;
};
