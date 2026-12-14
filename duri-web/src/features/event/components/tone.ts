import type { EventTone } from '@/features/event/utils/calendar';

/** 시간표·종일 칩의 옅은 배경 (톤 색 10%) */
export const TONE_TINT: Record<EventTone, string> = {
  shared: 'bg-ink/10',
  me: 'bg-me/10',
  partner: 'bg-partner/10',
};
