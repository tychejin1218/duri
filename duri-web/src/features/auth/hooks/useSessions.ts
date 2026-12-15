import { useQuery } from '@tanstack/react-query';
import { getSessionList } from '@/features/auth/apis/authApi';

export const sessionsQueryKey = ['auth', 'sessions'] as const;

/** 로그인된 기기 목록 (서버 상태) */
export const useSessions = () => useQuery({ queryKey: sessionsQueryKey, queryFn: getSessionList });
