import { queryOptions, useQuery } from '@tanstack/react-query';
import { getLunarYear } from '@/features/anniversary/apis/anniversaryApi';
import { isLunarYear } from '@/features/anniversary/utils/lunar';

/** 음력 해의 달 목록. 바뀌지 않는 값이라 한 번만 불러온다 */
export const lunarYearQuery = (year: number) => queryOptions({ queryKey: ['lunar', year], queryFn: () => getLunarYear(year), staleTime: Infinity });

/** 음력 해의 달 목록 (year 가 null 이면 불러오지 않는다) */
export const useLunarYear = (year: number | null) => useQuery({ ...lunarYearQuery(year ?? 0), enabled: year !== null && isLunarYear(year) });
