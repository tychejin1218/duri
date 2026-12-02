import { Navigate, Outlet } from 'react-router-dom';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import FullScreenLoader from '@/shared/components/FullScreenLoader';

/**
 * 커플로 연결된 사용자만 탭 화면으로 통과
 * 커플 캘린더라 연결 전에는 할 수 있는 게 거의 없어 연결 화면으로 먼저 보낸다.
 */
const CoupleGuard = () => {
  const { data: couple, isPending, isError } = useMyCouple();

  if (isPending) return <FullScreenLoader label="커플 정보 확인 중" />;
  if (isError || couple === null) return <Navigate to="/couple/connect" replace />;
  return <Outlet />;
};

export default CoupleGuard;
