import { useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { postLogout } from '@/features/auth/apis/authApi';
import { useMe } from '@/features/user/hooks/useMe';
import type { AuthProvider } from '@/features/user/types/user';
import { Button } from '@/shared/components/ui/button';
import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';

const PROVIDER_LABEL: Record<AuthProvider, string> = {
  KAKAO: '카카오 로그인',
  GOOGLE: 'Google 로그인',
  APPLE: 'Apple 로그인',
  DEV: '개발 계정',
};

/** 마이: 내 정보, 로그아웃 (프로필 수정·커플 설정은 다음 단계) */
const MyPage = () => {
  const { data: me, isPending, isError } = useMe();
  const clear = useAuthStore((state) => state.clear);
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const onLogout = async () => {
    try {
      await postLogout();
    } catch {
      // 서버 로그아웃이 실패해도 이 기기에서는 로그아웃한다
    }
    clear();
    queryClient.clear();
    void navigate('/login', { replace: true });
  };

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="마이" />

      {isPending && <p className="text-sm text-muted">불러오는 중</p>}
      {isError && <EmptyState message="내 정보를 불러오지 못했어요." />}
      {me && (
        <section className="flex items-center gap-4 rounded-card border border-line p-4">
          {me.profileImageUrl ? (
            <img src={me.profileImageUrl} alt="" className="size-14 rounded-full object-cover" />
          ) : (
            <div aria-hidden className="flex size-14 items-center justify-center rounded-full bg-subtle text-xl font-bold text-muted">
              {me.nickname.slice(0, 1)}
            </div>
          )}
          <div className="flex min-w-0 flex-col gap-1">
            <p className="truncate text-md font-bold">{me.nickname}</p>
            <p className="text-sm text-muted">{PROVIDER_LABEL[me.provider]}</p>
          </div>
        </section>
      )}

      <Button variant="secondary" onClick={() => void onLogout()}>
        로그아웃
      </Button>
    </div>
  );
};

export default MyPage;
