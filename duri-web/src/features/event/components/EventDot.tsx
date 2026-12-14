import type { EventTone } from '@/features/event/utils/calendar';
import { cn } from '@/shared/lib/utils';

const TONE_CLASS: Record<EventTone, string> = {
  shared: 'bg-ink',
  me: 'bg-me',
  partner: 'bg-partner',
};

/** 누구의 일정인지 나타내는 색 점 */
const EventDot = ({ tone, className }: { tone: EventTone; className?: string }) => (
  <span aria-hidden className={cn('inline-block size-1.5 shrink-0 rounded-full', TONE_CLASS[tone], className)} />
);

export default EventDot;
