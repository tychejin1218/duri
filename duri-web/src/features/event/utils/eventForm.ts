import { format } from 'date-fns';
import type { CalendarEvent, EventInput, EventVisibility } from '@/features/event/types/event';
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
}

/** 새 일정 기본값: 선택한 날 10:00 – 11:00, 우리 일정 */
export const newEventValues = (date: string): EventFormValues => ({
  title: '',
  visibility: 'SHARED',
  allDay: false,
  startDate: date,
  startTime: '10:00',
  endDate: date,
  endTime: '11:00',
  location: '',
  description: '',
});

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

/** 끝이 시작보다 앞서는지 */
export const isEndBeforeStart = (values: EventFormValues) =>
  values.allDay ? values.endDate < values.startDate : `${values.endDate}T${values.endTime}` < `${values.startDate}T${values.startTime}`;
