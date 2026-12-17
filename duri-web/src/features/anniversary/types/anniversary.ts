/** 기념일 종류 (duri-api AnniversaryType) */
export type AnniversaryType = 'AUTO' | 'BIRTHDAY' | 'CUSTOM';

/** 음력 월·일 (duri-api LunarDto.MonthDayResponse) */
export interface LunarMonthDay {
  month: number;
  day: number;
  leap: boolean;
}

/** 음력 해의 한 달 (duri-api LunarDto.MonthResponse) */
export interface LunarMonth {
  month: number;
  leap: boolean;
  /** 29 또는 30 */
  days: number;
  /** 1일의 양력 날짜 (YYYY-MM-DD) */
  startDate: string;
}

/** 기념일 회차 (duri-api AnniversaryDto.OccurrenceResponse) */
export interface AnniversaryOccurrence {
  type: AnniversaryType;
  /** 직접 추가한 기념일 번호 (CUSTOM 만) */
  id: number | null;
  /** 생일 주인 (BIRTHDAY 만) */
  userId: number | null;
  title: string;
  /** YYYY-MM-DD */
  date: string;
  /** 음력 월·일 (음력으로 챙기는 기념일만) */
  lunarDate: LunarMonthDay | null;
  /** 오늘부터 남은 날 (0 = 오늘, 음수 = 지남) */
  daysLeft: number;
}

/** 직접 추가한 기념일 (duri-api AnniversaryDto.AnniversaryResponse) */
export interface Anniversary {
  id: number;
  title: string;
  /** YYYY-MM-DD. 음력이어도 처음 날의 양력 날짜 */
  date: string;
  /** 음력으로 챙기는지 */
  lunar: boolean;
  repeatYearly: boolean;
}

export type AnniversaryInput = Omit<Anniversary, 'id'>;
