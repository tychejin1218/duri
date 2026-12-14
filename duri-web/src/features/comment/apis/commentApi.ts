import type { EventComment } from '@/features/comment/types/comment';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

const occurrenceParams = (occurrence?: string | null) => (occurrence ? { occurrence } : {});

/** 일정(반복이면 그 회차)의 댓글, 오래된 순 */
export const getComments = (eventId: number, occurrence?: string | null): Promise<EventComment[]> =>
  api.get<ApiResponse<EventComment[]>>(`/events/${eventId}/comments`, { params: occurrenceParams(occurrence) }).then((res) => res.data.data);

export const postComment = (eventId: number, occurrence: string | null | undefined, content: string): Promise<EventComment> =>
  api.post<ApiResponse<EventComment>>(`/events/${eventId}/comments`, { content }, { params: occurrenceParams(occurrence) }).then((res) => res.data.data);

export const patchComment = (id: number, content: string): Promise<EventComment> =>
  api.patch<ApiResponse<EventComment>>(`/comments/${id}`, { content }).then((res) => res.data.data);

export const deleteComment = (id: number): Promise<void> => api.delete(`/comments/${id}`).then(() => undefined);
