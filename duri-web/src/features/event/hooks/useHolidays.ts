import { useQuery } from '@tanstack/react-query';
import { getHolidays } from '@/features/event/apis/holidayApi';
import type { Holiday } from '@/features/event/types/holiday';

const ONE_DAY = 24 * 60 * 60 * 1000;

/** 날짜 키별 공휴일 이름. 같은 날 둘이면 "추석 · 개천절" */
const namesByDay = (holidays: Holiday[]) => {
  const map = new Map<string, string>();
  holidays.forEach(({ date, name }) => map.set(date, map.has(date) ? `${map.get(date)} · ${name}` : name));
  return map;
};

const NO_HOLIDAYS = new Map<string, string>();

/** 기간 안의 공휴일 이름 (YYYY-MM-DD, 둘 다 포함). 못 불러와도 캘린더는 쓸 수 있어 오류를 알리지 않는다 */
export const useHolidays = (from: string, to: string) => {
  const { data } = useQuery({
    queryKey: ['holidays', from, to],
    queryFn: () => getHolidays(from, to),
    select: namesByDay,
    staleTime: ONE_DAY,
    meta: { skipErrorNotify: true },
  });
  return data ?? NO_HOLIDAYS;
};
