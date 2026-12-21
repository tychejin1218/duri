import { useQuery } from '@tanstack/react-query';
import { getWish, getWishes } from '@/features/wish/apis/wishApi';

/** 위시 쿼리 키. 항목이 바뀌면 전체를 invalidate 한다 */
export const wishesQueryKey = ['wishes'] as const;

/** 위시 목록 */
export const useWishes = () => useQuery({ queryKey: [...wishesQueryKey, 'list'], queryFn: getWishes });

/** 위시 항목 하나 */
export const useWish = (id: number, enabled = true) =>
  useQuery({
    queryKey: [...wishesQueryKey, 'detail', id],
    queryFn: () => getWish(id),
    enabled: enabled && Number.isFinite(id),
  });
