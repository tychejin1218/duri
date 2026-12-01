import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';

/** 기념일 목록 (기념일 기능에서 구현) */
const AnniversaryPage = () => (
  <div className="flex flex-col gap-6">
    <PageHeader title="기념일" />
    <EmptyState message="아직 기념일이 없어요." />
  </div>
);

export default AnniversaryPage;
