import { useQuery } from '@tanstack/react-query';
import { getMe } from '@/features/user/apis/userApi';

export const meQueryKey = ['users', 'me'] as const;

/** 내 정보 (서버 상태) */
export const useMe = () => useQuery({ queryKey: meQueryKey, queryFn: getMe });
