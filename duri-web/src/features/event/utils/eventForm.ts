import { addHours, format } from 'date-fns';
import type { CalendarEvent, EventInput, EventVisibility, RepeatFrequency } from '@/features/event/types/event';
import { dayKey } from '@/features/event/utils/calendar';

/** 폼 값. 날짜·시간은 브라우저 타임존 기준 문자열 */
export interface EventFormValues {
  title: string;
  visibility: EventVisibility;
  allDay: boolean;
  startDate: string;
  startTime: string;
  endDate: string;
  endTime: string;
  location: string;
  description: string;
  /** 반복 빈도, 'NONE' 이면 반복 안 함 */
  repeat: RepeatFrequency | 'NONE';
  /** 반복 종료 날짜 YYYY-MM-DD, 빈 문자열이면 끝없이 */
  repeatUntil: string;
}

/** 새 일정 기본값: 선택한 날 10:00 – 11:00, 우리 일정 */
export const newEventValues = (date: string, time = '10:00'): EventFormValues => {
  // 끝은 시작 1시간 뒤 (23시에 시작하면 다음 날 0시)
  const end = addHours(new Date(`${date}T${time}`), 1);
  return {
    title: '',
    visibility: 'SHARED',
    allDay: false,
    startDate: date,
    startTime: time,
    endDate: format(end, 'yyyy-MM-dd'),
    endTime: format(end, 'HH:mm'),
    location: '',
    description: '',
    repeat: 'NONE',
    repeatUntil: '',
  };
};

/** 기존 일정을 폼 값으로 */
export const eventToValues = (event: CalendarEvent): EventFormValues => {
  const start = new Date(event.startAt);
  const end = new Date(event.endAt);
  return {
    title: event.title ?? '',
    visibility: event.visibility,
    allDay: event.allDay,
    startDate: event.startDate ?? dayKey(start),
    startTime: event.allDay ? '10:00' : format(start, 'HH:mm'),
    endDate: event.endDate ?? dayKey(end),
    endTime: event.allDay ? '11:00' : format(end, 'HH:mm'),
    location: event.location ?? '',
    description: event.description ?? '',
    repeat: event.repeat?.frequency ?? 'NONE',
    repeatUntil: event.repeat?.until ?? '',
  };
};

const browserTimezone = () => Intl.DateTimeFormat().resolvedOptions().timeZone;

/** 폼 값을 API 요청으로. 시간 일정은 브라우저 타임존의 날짜·시간을 UTC 로 바꾼다 */
export const valuesToInput = (values: EventFormValues): EventInput => {
  const common = {
    visibility: values.visibility,
    title: values.title.trim(),
    description: values.description.trim() || null,
    location: values.location.trim() || null,
    timezone: browserTimezone(),
    repeat: values.repeat === 'NONE' ? null : { frequency: values.repeat, until: values.repeatUntil || null },
  };
  if (values.allDay) {
    return { ...common, allDay: true, startDate: values.startDate, endDate: values.endDate };
  }
  return {
    ...common,
    allDay: false,
    startAt: new Date(`${values.startDate}T${values.startTime}`).toISOString(),
    endAt: new Date(`${values.endDate}T${values.endTime}`).toISOString(),
  };
};

/** 반복 종료 날짜가 시작 날짜보다 앞서는지 */
export const isRepeatUntilBeforeStart = (values: EventFormValues) =>
  values.repeat !== 'NONE' && values.repeatUntil !== '' && values.repeatUntil < values.startDate;

/** 끝이 시작보다 앞서는지 */
export const isEndBeforeStart = (values: EventFormValues) =>
  values.allDay ? values.endDate < values.startDate : `${values.endDate}T${values.endTime}` < `${values.startDate}T${values.startTime}`;
