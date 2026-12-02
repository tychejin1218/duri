import { Navigate, useSearchParams } from 'react-router-dom';
import { savePendingInviteCode } from '@/features/couple/pendingInviteCode';

/**
 * 공유 링크 진입점 (/couple/join?code=XXXXXX)
 * 코드를 보관하고 연결 화면으로 보낸다. 로그인 전이면 RouteGuard 가 로그인으로 보내고, 로그인 후 연결 화면에서 코드가 채워진다.
 */
const CoupleJoinPage = () => {
  const [searchParams] = useSearchParams();
  const code = searchParams.get('code');
  if (code) savePendingInviteCode(code.trim().toUpperCase());
  return <Navigate to="/couple/connect" replace />;
};

export default CoupleJoinPage;
