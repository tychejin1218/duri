import { useQuery } from '@tanstack/react-query';
import { getMyCouple } from '@/features/couple/apis/coupleApi';

export const myCoupleQueryKey = ['couples', 'me'] as const;

/** 내 커플 (서버 상태). 없으면 data 가 null. 연결·해제는 실시간 메시지가 다시 불러온다 */
export const useMyCouple = () => useQuery({ queryKey: myCoupleQueryKey, queryFn: getMyCouple });
