import { Outlet } from 'react-router-dom';
import BottomTabBar from './BottomTabBar';
import { useCoupleColors } from './useCoupleColors';

/**
 * 탭 화면 공통 레이아웃. 모바일(390px) 기준이고 넓은 화면에서는 가운데 480px 로 고정한다.
 * 본문 아래에 탭바 높이(56px)와 홈 인디케이터 영역만큼 여백을 둔다. 두 사람이 고른 일정 색도 여기서 적용한다.
 */
const AppLayout = () => {
  useCoupleColors();
  return (
    <div className="mx-auto min-h-dvh max-w-[480px] bg-bg pt-[env(safe-area-inset-top)]">
      <main className="px-6 pb-[calc(56px+env(safe-area-inset-bottom)+24px)]">
        <Outlet />
      </main>
      <BottomTabBar />
    </div>
  );
};

export default AppLayout;
