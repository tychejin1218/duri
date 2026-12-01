import { Plus } from 'lucide-react';
import { Button } from '@/shared/components/ui/button';
import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';

/** 월간 캘린더 (일정 기능에서 구현). 일정 추가는 우하단 원형 검정 버튼 */
const CalendarPage = () => (
  <div className="flex flex-col gap-6">
    <PageHeader title="캘린더" />
    <EmptyState message="월간 캘린더가 들어올 자리예요." />

    <div className="pointer-events-none fixed inset-x-0 bottom-[calc(56px+env(safe-area-inset-bottom)+16px)] z-10 mx-auto flex max-w-[480px] justify-end px-6">
      <Button size="icon" aria-label="일정 추가" className="pointer-events-auto size-14 rounded-full">
        <Plus size={24} strokeWidth={1.8} aria-hidden />
      </Button>
    </div>
  </div>
);

export default CalendarPage;
