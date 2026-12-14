import { useQuery } from '@tanstack/react-query';
import { addDays } from 'date-fns';
import { getAnniversaries, getAnniversary } from '@/features/anniversary/apis/anniversaryApi';
import { dayKey } from '@/features/event/utils/calendar';

/** 기념일 쿼리 키. 기념일·사귄 날·생일이 바뀌면 전체를 invalidate 한다 */
export const anniversariesQueryKey = ['anniversaries'] as const;

/** 기간 안의 기념일 회차 (YYYY-MM-DD, 둘 다 포함) */
export const useAnniversaries = (from: string, to: string) =>
  useQuery({
    queryKey: [...anniversariesQueryKey, 'range', from, to],
    queryFn: () => getAnniversaries(from, to),
  });

/** 오늘부터 1년 동안의 기념일 */
export const useUpcomingAnniversaries = () => {
  const today = new Date();
  return useAnniversaries(dayKey(today), dayKey(addDays(today, 365)));
};

/** 직접 추가한 기념일 */
export const useAnniversary = (id: number) =>
  useQuery({
    queryKey: [...anniversariesQueryKey, 'detail', id],
    queryFn: () => getAnniversary(id),
    enabled: Number.isFinite(id),
  });
