import { addDays, differenceInCalendarDays, format, parseISO } from 'date-fns';
import type { LunarMonth, LunarMonthDay } from '@/features/anniversary/types/anniversary';

/** 서버가 지원하는 음력 해 (duri-api LunarCalendars) */
export const LUNAR_MIN_YEAR = 1900;
export const LUNAR_MAX_YEAR = 2100;

export const isLunarYear = (year: number) => year >= LUNAR_MIN_YEAR && year <= LUNAR_MAX_YEAR;

/** 화면에서 고른 음력 날짜. 아직 고르지 않은 칸은 null */
export interface LunarPick {
  year: number | null;
  month: number | null;
  leap: boolean;
  day: number | null;
}

export const EMPTY_PICK: LunarPick = { year: null, month: null, leap: false, day: null };

export const findLunarMonth = (pick: LunarPick, months: LunarMonth[]) => months.find((m) => m.month === pick.month && m.leap === pick.leap);

/** 해·달을 바꿔 없어진 날짜를 맞춘다: 그 해에 없는 윤달은 평달로, 30일이 없으면 29일로 */
export const fitPick = (pick: LunarPick, months: LunarMonth[]): LunarPick => {
  const fitted = pick.leap && !findLunarMonth(pick, months) ? { ...pick, leap: false } : pick;
  const month = findLunarMonth(fitted, months);
  return month && fitted.day !== null && fitted.day > month.days ? { ...fitted, day: month.days } : fitted;
};

/** 고른 음력 날짜 → 양력 (YYYY-MM-DD). 다 고르지 않았으면 빈 문자열 */
export const pickToSolar = (pick: LunarPick, months: LunarMonth[]) => {
  const month = findLunarMonth(pick, months);
  return month && pick.day !== null ? format(addDays(parseISO(month.startDate), pick.day - 1), 'yyyy-MM-dd') : '';
};

/** 양력 날짜 → 그 음력 해의 월·일. 그 해에 없는 날짜면 null */
export const solarToPick = (date: string, year: number, months: LunarMonth[]): LunarPick | null => {
  const month = months.filter((m) => m.startDate <= date).at(-1);
  if (!month) return null;
  const day = differenceInCalendarDays(parseISO(date), parseISO(month.startDate)) + 1;
  return day <= month.days ? { year, month: month.month, leap: month.leap, day } : null;
};

/** 음력 1월 15일 / 음력 윤6월 10일 */
export const formatLunar = ({ month, day, leap }: LunarMonthDay) => `음력 ${leap ? '윤' : ''}${month}월 ${day}일`;
