import type { Couple, Invite } from '@/features/couple/types/couple';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 내 커플. 연결된 커플이 없으면 null */
export const getMyCouple = (): Promise<Couple | null> => api.get<ApiResponse<Couple | null>>('/couples/me').then((res) => res.data.data ?? null);

/** 초대 코드 발급 (유효한 내 코드가 있으면 그 코드) */
export const postInvite = (): Promise<Invite> => api.post<ApiResponse<Invite>>('/couples/invites').then((res) => res.data.data);

export const postAcceptInvite = (code: string): Promise<Couple> =>
  api.post<ApiResponse<Couple>>(`/couples/invites/${encodeURIComponent(code)}/accept`).then((res) => res.data.data);

export const patchStartedOn = (startedOn: string): Promise<Couple> => api.patch<ApiResponse<Couple>>('/couples/me', { startedOn }).then((res) => res.data.data);

export const deleteCouple = (): Promise<void> => api.delete('/couples/me').then(() => undefined);
