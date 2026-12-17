import type { Anniversary, AnniversaryInput, AnniversaryOccurrence, LunarMonth } from '@/features/anniversary/types/anniversary';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 기간 안의 기념일 회차 (YYYY-MM-DD, 둘 다 포함, 최대 400일) */
export const getAnniversaries = (from: string, to: string): Promise<AnniversaryOccurrence[]> =>
  api.get<ApiResponse<AnniversaryOccurrence[]>>('/anniversaries', { params: { from, to } }).then((res) => res.data.data);

export const getAnniversary = (id: number): Promise<Anniversary> => api.get<ApiResponse<Anniversary>>(`/anniversaries/${id}`).then((res) => res.data.data);

export const postAnniversary = (input: AnniversaryInput): Promise<Anniversary> =>
  api.post<ApiResponse<Anniversary>>('/anniversaries', input).then((res) => res.data.data);

export const patchAnniversary = (id: number, input: AnniversaryInput): Promise<Anniversary> =>
  api.patch<ApiResponse<Anniversary>>(`/anniversaries/${id}`, input).then((res) => res.data.data);

export const deleteAnniversary = (id: number): Promise<void> => api.delete(`/anniversaries/${id}`).then(() => undefined);

/** 음력 해의 달 목록 (1900~2100) */
export const getLunarYear = (year: number): Promise<LunarMonth[]> => api.get<ApiResponse<LunarMonth[]>>(`/lunar/years/${year}`).then((res) => res.data.data);
