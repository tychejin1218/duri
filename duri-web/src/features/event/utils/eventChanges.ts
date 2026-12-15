import { format } from 'date-fns';
import { VISIBILITY_LABEL, type CalendarEvent } from '@/features/event/types/event';
import { dayKey } from '@/features/event/utils/calendar';
import { describeRepeat, sameRepeat } from '@/features/event/utils/repeat';

export interface FieldChange {
  /** 항목 이름 (제목, 시간 ...) */
  label: string;
  /** 바뀐 뒤 값 */
  value: string;
}

const describeTime = (event: CalendarEvent) => {
  if (event.allDay && event.startDate && event.endDate) {
    const start = format(new Date(`${event.startDate}T00:00`), 'M월 d일');
    const end = format(new Date(`${event.endDate}T00:00`), 'M월 d일');
    return start === end ? `${start} 종일` : `${start} – ${end} 종일`;
  }
  const start = new Date(event.startAt);
  const end = new Date(event.endAt);
  const endText = dayKey(start) === dayKey(end) ? format(end, 'HH:mm') : format(end, 'M월 d일 HH:mm');
  return `${format(start, 'M월 d일 HH:mm')} – ${endText}`;
};

const sameTime = (a: CalendarEvent, b: CalendarEvent) =>
  a.allDay === b.allDay && (a.allDay ? a.startDate === b.startDate && a.endDate === b.endDate : a.startAt === b.startAt && a.endAt === b.endAt);

const orNone = (text: string | null) => (text && text.trim() ? text : '없음');

/** 두 시점의 일정에서 바뀐 항목과 바뀐 뒤 값. 상대가 무엇을 바꿨는지 보여 줄 때 쓴다 */
export const changedFields = (before: CalendarEvent, after: CalendarEvent): FieldChange[] => {
  const changes: FieldChange[] = [];
  if ((before.title ?? '') !== (after.title ?? '')) changes.push({ label: '제목', value: orNone(after.title) });
  if (!sameTime(before, after)) changes.push({ label: '시간', value: describeTime(after) });
  if ((before.location ?? '') !== (after.location ?? '')) changes.push({ label: '장소', value: orNone(after.location) });
  if ((before.description ?? '') !== (after.description ?? '')) changes.push({ label: '메모', value: orNone(after.description) });
  if (before.visibility !== after.visibility) changes.push({ label: '공개 범위', value: VISIBILITY_LABEL[after.visibility] });
  if (!sameRepeat(before.repeat, after.repeat)) {
    changes.push({
      label: '반복',
      value: after.repeat ? describeRepeat(after.repeat, after.startDate ?? dayKey(new Date(after.startAt))) : '반복 안 함',
    });
  }
  return changes;
};
