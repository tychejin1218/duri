import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';
import type { User } from '@/features/user/types/user';

export const getMe = (): Promise<User> => api.get<ApiResponse<User>>('/users/me').then((res) => res.data.data);

/** 내 정보 부분 수정. 보낸 값만 바뀐다 */
export interface UpdateMeRequest {
  nickname?: string;
  birthday?: string;
  birthdayLunar?: boolean;
  color?: string;
  timezone?: string;
}

export const patchMe = (request: UpdateMeRequest): Promise<User> => api.patch<ApiResponse<User>>('/users/me', request).then((res) => res.data.data);
