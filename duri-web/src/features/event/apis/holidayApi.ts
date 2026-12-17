import type { Holiday } from '@/features/event/types/holiday';
import api from '@/shared/apis/instance';
import type { ApiResponse } from '@/shared/types/api';

/** 기간 안의 한국 공휴일 (YYYY-MM-DD, 둘 다 포함) */
export const getHolidays = (from: string, to: string): Promise<Holiday[]> =>
  api.get<ApiResponse<Holiday[]>>('/holidays', { params: { from, to } }).then((res) => res.data.data);
