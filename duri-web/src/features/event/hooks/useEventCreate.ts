import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { postEvent } from '@/features/event/apis/eventApi';
import { eventsQueryKey } from '@/features/event/hooks/useEvents';
import type { EventInput } from '@/features/event/types/event';
import { newEventValues } from '@/features/event/utils/eventForm';
import { calendarPathOf } from '@/features/event/utils/repeat';
import { postWishEvent } from '@/features/wish/apis/wishApi';
import { useWish, wishesQueryKey } from '@/features/wish/hooks/useWishes';
import { wishEventDescription } from '@/features/wish/utils/wish';
import { dayKey } from '@/shared/utils/date';

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/;

/**
 * 일정 추가 화면의 처음 값과 저장.
 * 주소의 date·time 으로 시작 시각을 정한다. ?wish=ID 로 들어오면 위시 내용을 채우고, 저장할 때 일정을 만들어 그 항목에 연결한 뒤 위시 탭으로 돌아간다.
 */
export const useEventCreate = () => {
  const [searchParams] = useSearchParams();
  const rawWish = searchParams.get('wish');
  const wishId = rawWish !== null && /^\d+$/.test(rawWish) ? Number(rawWish) : null;
  const fromWish = wishId !== null;
  const wish = useWish(wishId ?? Number.NaN, fromWish);
  const rawDate = searchParams.get('date') ?? '';
  const date = DATE_PATTERN.test(rawDate) ? rawDate : dayKey(new Date());
  const rawTime = searchParams.get('time') ?? '';
  const time = TIME_PATTERN.test(rawTime) ? rawTime : undefined;
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const mutation = useMutation({
    mutationFn: (input: EventInput) => (wishId === null ? postEvent(input) : postWishEvent(wishId, input)),
    meta: { skipErrorNotify: true },
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      if (fromWish) void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
      void navigate(fromWish ? '/wishes' : calendarPathOf(created), { replace: true });
    },
  });

  const blank = newEventValues(date, time);
  const initial = wish.data ? { ...blank, title: wish.data.title, location: wish.data.place ?? '', description: wishEventDescription(wish.data) } : blank;

  return {
    title: fromWish ? '일정 잡기' : '일정 추가',
    backTo: fromWish ? '/wishes' : `/calendar?date=${date}`,
    /** 위시에서 들어왔으면 위시를 불러온 뒤에 폼을 보여 준다 */
    ready: !fromWish || wish.data !== undefined,
    loadError: wish.isError ? wish.error : null,
    initial,
    mutation,
  };
};
