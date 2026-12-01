import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { refreshAccessToken } from '@/shared/apis/instance';
import FullScreenLoader from '@/shared/components/FullScreenLoader';

/**
 * 소셜 로그인 콜백 (/auth/callback)
 * 서버가 리프레시 토큰을 쿠키로 내려준 뒤 여기로 보낸다. 쿠키로 액세스 토큰을 받아 홈으로 간다.
 */
const AuthCallbackPage = () => {
  const navigate = useNavigate();

  useEffect(() => {
    refreshAccessToken()
      .then(() => navigate('/', { replace: true }))
      .catch(() => navigate('/login?error=oauth', { replace: true }));
  }, [navigate]);

  return <FullScreenLoader label="로그인 중" />;
};

export default AuthCallbackPage;
