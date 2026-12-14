import type { CalendarEvent, EventInput, EventScope } from '@/features/event/types/event';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 기간과 겹치는 일정 (from 포함, to 미포함, 최대 62일) */
export const getEvents = (from: Date, to: Date): Promise<CalendarEvent[]> =>
  api.get<ApiResponse<CalendarEvent[]>>('/events', { params: { from: from.toISOString(), to: to.toISOString() } }).then((res) => res.data.data);

/** 반복 일정 회차를 가리키는 값 (반복 아니면 둘 다 생략) */
export interface OccurrenceTarget {
  scope?: EventScope;
  /** 회차의 원래 시작 (UTC ISO) */
  occurrence?: string | null;
}

const targetParams = ({ scope, occurrence }: OccurrenceTarget = {}) => ({
  ...(scope ? { scope } : {}),
  ...(occurrence ? { occurrence } : {}),
});

/** 상세 (반복 일정은 occurrence 회차, 없으면 첫 회차) */
export const getEvent = (id: number, occurrence?: string | null): Promise<CalendarEvent> =>
  api.get<ApiResponse<CalendarEvent>>(`/events/${id}`, { params: targetParams({ occurrence }) }).then((res) => res.data.data);

export const postEvent = (input: EventInput): Promise<CalendarEvent> => api.post<ApiResponse<CalendarEvent>>('/events', input).then((res) => res.data.data);

/** 수정 (전체 값 + 읽어 온 버전, 버전이 다르면 409 RESOURCE_CONFLICT) */
export const patchEvent = (id: number, input: EventInput & { version: number }, target?: OccurrenceTarget): Promise<CalendarEvent> =>
  api.patch<ApiResponse<CalendarEvent>>(`/events/${id}`, input, { params: targetParams(target) }).then((res) => res.data.data);

/** 삭제 (반복 일정은 scope·occurrence 로 범위를 정한다) */
export const deleteEvent = (id: number, target?: OccurrenceTarget): Promise<void> =>
  api.delete(`/events/${id}`, { params: targetParams(target) }).then(() => undefined);
