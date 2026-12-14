/** 공개 범위 (duri-api EventVisibility) */
export type EventVisibility = 'SHARED' | 'PUBLIC' | 'BUSY' | 'PRIVATE';

/** 반복 빈도 (duri-api RepeatFrequency) */
export type RepeatFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY';

/** 반복 규칙. until 은 YYYY-MM-DD (그 날 시작하는 회차까지 포함), 없으면 끝없이 */
export interface EventRepeat {
  frequency: RepeatFrequency;
  until: string | null;
}

/** 반복 일정 수정·삭제 범위 (duri-api EventScope) */
export type EventScope = 'THIS' | 'FOLLOWING' | 'ALL';

/** 일정 응답 (duri-api EventDto.EventResponse). 상대의 BUSY 일정은 title·location·description 이 null */
export interface CalendarEvent {
  id: number;
  ownerId: number;
  visibility: EventVisibility;
  title: string | null;
  description: string | null;
  location: string | null;
  allDay: boolean;
  /** UTC ISO. 종일 일정은 일정 타임존의 시작일 0시 */
  startAt: string;
  /** UTC ISO. 종일 일정은 끝 다음날 0시 */
  endAt: string;
  /** 종일 일정 시작일 YYYY-MM-DD */
  startDate: string | null;
  /** 종일 일정 끝 날짜 YYYY-MM-DD (포함) */
  endDate: string | null;
  timezone: string;
  version: number;
  mine: boolean;
  editable: boolean;
  busy: boolean;
  /** 반복 일정 회차의 원래 시작 (UTC ISO). 반복 아니면 null */
  occurrence: string | null;
  repeat: EventRepeat | null;
  /** "이 일정만" 바뀐 회차인지 */
  exception: boolean;
}

/** 일정 생성 요청. 시간 일정은 startAt·endAt, 종일 일정은 startDate·endDate */
export interface EventInput {
  visibility: EventVisibility;
  title: string;
  description: string | null;
  location: string | null;
  allDay: boolean;
  startAt?: string;
  endAt?: string;
  startDate?: string;
  endDate?: string;
  timezone: string;
  repeat: EventRepeat | null;
}

export const VISIBILITY_LABEL: Record<EventVisibility, string> = {
  SHARED: '우리 일정',
  PUBLIC: '전체 공개',
  BUSY: '바쁨만',
  PRIVATE: '비공개',
};

export const VISIBILITY_DESCRIPTION: Record<EventVisibility, string> = {
  SHARED: '둘이 함께 보고 고칠 수 있어요.',
  PUBLIC: '상대도 볼 수 있어요. 고치는 건 나만.',
  BUSY: '상대에게는 시간만 "바쁨"으로 보여요.',
  PRIVATE: '나만 볼 수 있어요.',
};
