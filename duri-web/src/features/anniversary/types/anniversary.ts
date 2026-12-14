/** 기념일 종류 (duri-api AnniversaryType) */
export type AnniversaryType = 'AUTO' | 'BIRTHDAY' | 'CUSTOM';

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
  /** 오늘부터 남은 날 (0 = 오늘, 음수 = 지남) */
  daysLeft: number;
}

/** 직접 추가한 기념일 (duri-api AnniversaryDto.AnniversaryResponse) */
export interface Anniversary {
  id: number;
  title: string;
  date: string;
  repeatYearly: boolean;
}

export type AnniversaryInput = Omit<Anniversary, 'id'>;
