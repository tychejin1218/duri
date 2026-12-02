import { useQuery } from '@tanstack/react-query';
import { getMyCouple } from '@/features/couple/apis/coupleApi';

export const myCoupleQueryKey = ['couples', 'me'] as const;

/** 내 커플 (서버 상태). 없으면 data 가 null */
export const useMyCouple = (options: { refetchInterval?: number } = {}) =>
  useQuery({ queryKey: myCoupleQueryKey, queryFn: getMyCouple, refetchInterval: options.refetchInterval });
