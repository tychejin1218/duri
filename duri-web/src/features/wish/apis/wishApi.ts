import type { CalendarEvent, EventInput } from '@/features/event/types/event';
import type { Wish, WishInput } from '@/features/wish/types/wish';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 위시 목록 (가고 싶은 곳, 다녀온 곳 순) */
export const getWishes = (): Promise<Wish[]> => api.get<ApiResponse<Wish[]>>('/wishes').then((res) => res.data.data);

export const getWish = (id: number): Promise<Wish> => api.get<ApiResponse<Wish>>(`/wishes/${id}`).then((res) => res.data.data);

export const postWish = (input: WishInput): Promise<Wish> => api.post<ApiResponse<Wish>>('/wishes', input).then((res) => res.data.data);

export const patchWish = (id: number, input: WishInput): Promise<Wish> => api.patch<ApiResponse<Wish>>(`/wishes/${id}`, input).then((res) => res.data.data);

/** 다녀옴 체크·해제 */
export const patchWishDone = (id: number, done: boolean): Promise<Wish> =>
  api.patch<ApiResponse<Wish>>(`/wishes/${id}/done`, { done }).then((res) => res.data.data);

export const deleteWish = (id: number): Promise<void> => api.delete(`/wishes/${id}`).then(() => undefined);

/** 일정을 만들고 항목에 연결 */
export const postWishEvent = (id: number, input: EventInput): Promise<CalendarEvent> =>
  api.post<ApiResponse<CalendarEvent>>(`/wishes/${id}/event`, input).then((res) => res.data.data);
