import { addDays, startOfDay } from 'date-fns';
import type { CalendarEvent } from '@/features/event/types/event';

/** 하루 분 */
export const DAY_MINUTES = 24 * 60;

/** 블록 최소 길이 (분). 짧은 일정도 제목이 보이게 */
export const MIN_BLOCK_MINUTES = 30;

/** 시간표의 일정 블록. top·bottom 은 그 날 0시부터의 분 */
export interface TimelineBlock {
  event: CalendarEvent;
  top: number;
  bottom: number;
  /** 겹친 묶음 안에서 몇 번째 열인지 (0부터) */
  column: number;
  /** 겹친 묶음의 열 개수 */
  columns: number;
}

/** 그 날 0시부터 분 (벽시계 기준이라 서머타임 날에도 눈금과 맞는다) */
const minutesOf = (date: Date) => date.getHours() * 60 + date.getMinutes();

/**
 * 하루 시간표 배치. 종일 일정은 뺀다.
 * 날을 넘는 일정은 그 날 0시·24시에서 자르고, 겹치는 일정은 묶음 안에서 왼쪽부터 빈 열에 넣는다.
 */
export const layoutDay = (events: CalendarEvent[], day: Date): TimelineBlock[] => {
  const dayStart = startOfDay(day);
  const dayEnd = addDays(dayStart, 1);
  const items = events
    .filter((event) => !event.allDay)
    .flatMap((event) => {
      const start = new Date(event.startAt);
      const end = new Date(event.endAt);
      // 그 날에 걸치지 않으면 뺀다 (0분 일정은 시작 시각이 그 날이면 넣는다)
      if (start >= dayEnd || (end <= dayStart && start < dayStart)) return [];
      const from = start <= dayStart ? 0 : minutesOf(start);
      const to = end >= dayEnd ? DAY_MINUTES : minutesOf(end);
      const top = Math.min(from, DAY_MINUTES - MIN_BLOCK_MINUTES);
      return [{ event, top, bottom: Math.min(DAY_MINUTES, Math.max(to, top + MIN_BLOCK_MINUTES)) }];
    })
    .sort((a, b) => a.top - b.top || b.bottom - a.bottom || a.event.id - b.event.id);

  const blocks: TimelineBlock[] = [];
  let cluster: TimelineBlock[] = [];
  let columnEnds: number[] = [];
  let clusterEnd = -1;
  const closeCluster = () => {
    cluster.forEach((block) => {
      block.columns = columnEnds.length;
    });
    cluster = [];
    columnEnds = [];
  };

  items.forEach((item) => {
    if (item.top >= clusterEnd) closeCluster();
    let column = columnEnds.findIndex((end) => end <= item.top);
    if (column === -1) {
      column = columnEnds.length;
      columnEnds.push(item.bottom);
    } else {
      columnEnds[column] = item.bottom;
    }
    const block = { ...item, column, columns: 1 };
    cluster.push(block);
    blocks.push(block);
    clusterEnd = Math.max(clusterEnd, item.bottom);
  });
  closeCluster();
  return blocks;
};
