import { formatAnniversaryDate } from '@/features/anniversary/utils/anniversary';
import { dayKey } from '@/features/event/utils/calendar';
import type { Wish, WishEvent } from '@/features/wish/types/wish';

const URL_PATTERN = /^https?:\/\/\S+$/;

/** 링크가 비었거나 http(s) 주소인지 */
export const isValidWishUrl = (url: string) => url.trim() === '' || URL_PATTERN.test(url.trim());

/** 링크에서 보여줄 주소 (호스트). 해석할 수 없으면 그대로 */
export const wishUrlLabel = (url: string) => {
  try {
    return new URL(url).host.replace(/^www\./, '');
  } catch {
    return url;
  }
};

/** 연결된 일정의 날짜 (기기 시간대 기준): 3월 6일 (토) */
export const formatWishEventDate = (event: WishEvent) => formatAnniversaryDate(event.startDate ?? dayKey(new Date(event.startAt)));

/** 일정 메모에 넣을 내용: 메모 다음 줄에 링크 */
export const wishEventDescription = (wish: Pick<Wish, 'memo' | 'url'>) => [wish.memo, wish.url].filter(Boolean).join('\n');
