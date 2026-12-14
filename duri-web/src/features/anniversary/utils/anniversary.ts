import { format, parseISO } from 'date-fns';

const WEEKDAY = ['일', '월', '화', '수', '목', '금', '토'];

/** 남은 날 문구: 오늘 / D-11 / D+3 */
export const formatDaysLeft = (daysLeft: number) => {
  if (daysLeft === 0) return '오늘';
  return daysLeft > 0 ? `D-${daysLeft}` : `D+${-daysLeft}`;
};

/** YYYY-MM-DD → 12월 25일 (금) */
export const formatAnniversaryDate = (date: string) => {
  const parsed = parseISO(date);
  return `${format(parsed, 'M월 d일')} (${WEEKDAY[parsed.getDay()]})`;
};
