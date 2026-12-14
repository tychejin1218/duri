import { useQuery } from '@tanstack/react-query';
import { getComments } from '@/features/comment/apis/commentApi';

/** 댓글 쿼리 키. 작성·수정·삭제 후 commentsQueryKey 를 invalidate 한다 */
export const commentsQueryKey = ['comments'] as const;

/** 일정(반복이면 그 회차)의 댓글 */
export const useComments = (eventId: number, occurrence: string | null, enabled = true) =>
  useQuery({
    queryKey: [...commentsQueryKey, eventId, occurrence],
    queryFn: () => getComments(eventId, occurrence),
    enabled,
  });
