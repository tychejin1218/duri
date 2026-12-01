import { useState } from 'react';
import { Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { getOauthAuthorizationUrl, postDevLogin, type DevAccount } from '@/features/auth/apis/authApi';
import { Button } from '@/shared/components/ui/button';
import { getErrorMessage } from '@/shared/utils/apiError';

const OAUTH_ERROR_MESSAGE = '로그인하지 못했어요. 다시 시도해주세요.';

/** 로그인: 카카오·구글 소셜 로그인, 개발 모드에서는 개발 계정 A/B */
const LoginPage = () => {
  const accessToken = useAuthStore((state) => state.accessToken);
  const setAccessToken = useAuthStore((state) => state.setAccessToken);
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [devError, setDevError] = useState<string | null>(null);

  if (accessToken) return <Navigate to="/" replace />;

  const errorMessage = devError ?? (searchParams.get('error') ? OAUTH_ERROR_MESSAGE : null);

  const onDevLogin = async (account: DevAccount) => {
    try {
      setAccessToken(await postDevLogin(account));
      void navigate('/', { replace: true });
    } catch (error) {
      setDevError(getErrorMessage(error, '개발 로그인은 local 백엔드에서만 쓸 수 있어요.'));
    }
  };

  return (
    <div className="mx-auto flex min-h-dvh max-w-[480px] flex-col px-6 pt-[env(safe-area-inset-top)] pb-[calc(env(safe-area-inset-bottom)+32px)]">
      <div className="flex flex-1 flex-col items-center justify-center gap-3 text-center">
        <h1 className="text-2xl font-bold">Duri</h1>
        <p className="text-muted">둘이 함께 쓰는 커플 캘린더</p>
      </div>

      <div className="flex flex-col gap-3">
        {errorMessage && (
          <p role="alert" className="text-center text-sm text-muted">
            {errorMessage}
          </p>
        )}
        <a
          href={getOauthAuthorizationUrl('kakao')}
          className="flex h-12 items-center justify-center rounded-control bg-kakao text-base font-medium text-kakao-ink active:opacity-80"
        >
          카카오로 시작하기
        </a>
        <a
          href={getOauthAuthorizationUrl('google')}
          className="flex h-12 items-center justify-center rounded-control border border-line bg-bg text-base font-medium text-ink active:bg-subtle"
        >
          Google로 시작하기
        </a>

        {import.meta.env.DEV && (
          <div className="mt-4 flex flex-col gap-2 border-t border-line pt-4">
            <p className="text-center text-xs text-muted">개발 로그인 (local 전용)</p>
            <div className="flex gap-2">
              <Button variant="secondary" size="sm" className="flex-1" onClick={() => void onDevLogin('A')}>
                개발 계정 A
              </Button>
              <Button variant="secondary" size="sm" className="flex-1" onClick={() => void onDevLogin('B')}>
                개발 계정 B
              </Button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default LoginPage;
