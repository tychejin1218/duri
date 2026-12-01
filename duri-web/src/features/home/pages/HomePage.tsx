import EmptyState from '@/shared/components/EmptyState';

/** 홈: 커플 이름, D+N, 다가오는 기념일, 오늘 일정 (커플·일정 기능에서 데이터 연결) */
const HomePage = () => (
  <div className="flex flex-col gap-8">
    <header className="flex h-14 items-center">
      <span className="text-md font-bold">Duri</span>
    </header>

    <section aria-label="D-day" className="flex flex-col items-center gap-2 py-4">
      <p className="text-sm text-muted">우리 함께한 지</p>
      <p className="text-dday leading-none font-bold">D+0</p>
    </section>

    <section className="flex flex-col gap-3">
      <h2 className="text-md font-bold">다가오는 기념일</h2>
      <EmptyState message="커플을 연결하면 기념일이 보여요." />
    </section>

    <section className="flex flex-col gap-3">
      <h2 className="text-md font-bold">오늘 일정</h2>
      <EmptyState message="오늘은 일정이 없어요." />
    </section>
  </div>
);

export default HomePage;
