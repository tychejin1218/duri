import StartedOnForm from '@/features/couple/components/StartedOnForm';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { useMe } from '@/features/user/hooks/useMe';
import EmptyState from '@/shared/components/EmptyState';

/** 홈: 두 사람, D+N, 다가오는 기념일, 오늘 일정 (기념일·일정은 다음 단계에서 연결) */
const HomePage = () => {
  const { data: couple } = useMyCouple();
  const { data: me } = useMe();

  return (
    <div className="flex flex-col gap-8">
      <header className="flex h-14 items-center">
        <span className="text-md font-bold">Duri</span>
      </header>

      {couple && (
        <section aria-label="D-day" className="flex flex-col items-center gap-2 py-4 text-center">
          <p className="text-sm text-muted">
            <span className="text-me">{me?.nickname ?? '나'}</span>
            <span> · </span>
            <span className="text-partner">{couple.partner.nickname}</span>
          </p>
          {couple.dday !== null ? (
            <>
              <p className="text-sm text-muted">우리 함께한 지</p>
              <p className="text-dday leading-none font-bold">D+{couple.dday}</p>
            </>
          ) : (
            <div className="mt-2 w-full rounded-card border border-line p-4 text-left">
              <p className="mb-3 text-base font-medium">사귄 날을 입력해 주세요</p>
              <StartedOnForm />
            </div>
          )}
        </section>
      )}

      <section className="flex flex-col gap-3">
        <h2 className="text-md font-bold">다가오는 기념일</h2>
        <EmptyState message="기념일 기능이 곧 들어와요." />
      </section>

      <section className="flex flex-col gap-3">
        <h2 className="text-md font-bold">오늘 일정</h2>
        <EmptyState message="오늘은 일정이 없어요." />
      </section>
    </div>
  );
};

export default HomePage;
