import { Plus } from 'lucide-react';
import { Link } from 'react-router-dom';
import AnniversaryListItem from '@/features/anniversary/components/AnniversaryListItem';
import { useUpcomingAnniversaries } from '@/features/anniversary/hooks/useAnniversaries';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';
import { Button } from '@/shared/components/ui/button';

/** 기념일 탭: 오늘부터 1년 동안의 기념일(자동·생일·직접 추가) */
const AnniversaryPage = () => {
  const { data: couple } = useMyCouple();
  const { data: occurrences, isError, refetch } = useUpcomingAnniversaries();

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="기념일" />

      {couple && !couple.startedOn && (
        <p className="rounded-card bg-subtle px-4 py-3 text-sm text-muted">
          사귄 날을 입력하면 100일·주년이 자동으로 표시돼요.{' '}
          <Link to="/" className="font-medium text-ink underline underline-offset-2">
            입력하러 가기
          </Link>
        </p>
      )}

      {isError ? (
        <div className="flex flex-col items-start gap-2">
          <p className="text-sm text-muted">기념일을 불러오지 못했어요.</p>
          <Button variant="outline" size="sm" onClick={() => void refetch()}>
            다시 시도
          </Button>
        </div>
      ) : occurrences && occurrences.length > 0 ? (
        <ul aria-label="다가오는 기념일" className="flex flex-col gap-2">
          {occurrences.map((occurrence) => (
            <AnniversaryListItem
              key={`${occurrence.type}-${occurrence.id ?? occurrence.userId ?? occurrence.title}-${occurrence.date}`}
              occurrence={occurrence}
            />
          ))}
        </ul>
      ) : (
        occurrences && <EmptyState message="1년 안에 다가오는 기념일이 없어요." />
      )}

      <div className="pointer-events-none fixed inset-x-0 bottom-[calc(56px+env(safe-area-inset-bottom)+16px)] z-10 mx-auto flex max-w-[480px] justify-end px-6">
        <Button asChild size="icon" className="pointer-events-auto size-14 rounded-full">
          <Link to="/anniversaries/new" aria-label="기념일 추가">
            <Plus size={24} strokeWidth={1.8} aria-hidden />
          </Link>
        </Button>
      </div>
    </div>
  );
};

export default AnniversaryPage;
