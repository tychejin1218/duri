import { useQuery } from '@tanstack/react-query';
import { getEvent, getEvents } from '@/features/event/apis/eventApi';

/** 일정 쿼리 키. 변경 후에는 eventsQueryKey 전체를 invalidate 한다 */
export const eventsQueryKey = ['events'] as const;

/** 기간 내 일정 */
export const useEvents = (from: Date, to: Date) =>
  useQuery({
    queryKey: [...eventsQueryKey, 'range', from.toISOString(), to.toISOString()],
    queryFn: () => getEvents(from, to),
  });

/** 일정 상세 */
export const useEvent = (id: number) =>
  useQuery({
    queryKey: [...eventsQueryKey, 'detail', id],
    queryFn: () => getEvent(id),
    enabled: Number.isFinite(id),
  });
