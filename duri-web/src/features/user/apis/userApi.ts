import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';
import type { User } from '@/features/user/types/user';

export const getMe = (): Promise<User> => api.get<ApiResponse<User>>('/users/me').then((res) => res.data.data);
