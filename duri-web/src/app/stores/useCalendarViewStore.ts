import { create } from 'zustand';
import type { CalendarView } from '@/features/event/utils/calendar';

interface CalendarViewState {
  view: CalendarView;
  setView: (view: CalendarView) => void;
}

/** 마지막으로 본 캘린더 보기. 상세에서 ?date= 만으로 돌아와도 보던 뷰를 유지한다 (메모리만) */
export const useCalendarViewStore = create<CalendarViewState>()((set) => ({
  view: 'month',
  setView: (view) => set({ view }),
}));
