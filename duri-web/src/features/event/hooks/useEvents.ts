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

/** 일정 상세 (반복 일정은 occurrence 회차) */
export const useEvent = (id: number, occurrence?: string | null) =>
  useQuery({
    queryKey: [...eventsQueryKey, 'detail', id, occurrence ?? null],
    queryFn: () => getEvent(id, occurrence),
    enabled: Number.isFinite(id),
  });
