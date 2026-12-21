/** 항목에 연결된 일정 ("일정 잡기"로 만든 일정) */
export interface WishEvent {
  id: number;
  allDay: boolean;
  /** 시작 (UTC ISO, 반복이면 첫 회차) */
  startAt: string;
  /** 종일 시작일 YYYY-MM-DD */
  startDate: string | null;
}

/** 위시 항목 */
export interface Wish {
  id: number;
  title: string;
  place: string | null;
  url: string | null;
  memo: string | null;
  done: boolean;
  doneAt: string | null;
  createdBy: number;
  /** 연결된 일정. 없거나, 지워졌거나, 상대의 바쁨·비공개 일정이면 null */
  event: WishEvent | null;
}

/** 위시 항목 생성·수정 값 */
export interface WishInput {
  title: string;
  place: string;
  url: string;
  memo: string;
}
