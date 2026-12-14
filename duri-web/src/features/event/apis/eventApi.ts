import type { CalendarEvent, EventInput } from '@/features/event/types/event';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 기간과 겹치는 일정 (from 포함, to 미포함, 최대 62일) */
export const getEvents = (from: Date, to: Date): Promise<CalendarEvent[]> =>
  api.get<ApiResponse<CalendarEvent[]>>('/events', { params: { from: from.toISOString(), to: to.toISOString() } }).then((res) => res.data.data);

export const getEvent = (id: number): Promise<CalendarEvent> => api.get<ApiResponse<CalendarEvent>>(`/events/${id}`).then((res) => res.data.data);

export const postEvent = (input: EventInput): Promise<CalendarEvent> => api.post<ApiResponse<CalendarEvent>>('/events', input).then((res) => res.data.data);

/** 수정 (전체 값 + 읽어 온 버전, 버전이 다르면 409 RESOURCE_CONFLICT) */
export const patchEvent = (id: number, input: EventInput & { version: number }): Promise<CalendarEvent> =>
  api.patch<ApiResponse<CalendarEvent>>(`/events/${id}`, input).then((res) => res.data.data);

export const deleteEvent = (id: number): Promise<void> => api.delete(`/events/${id}`).then(() => undefined);
