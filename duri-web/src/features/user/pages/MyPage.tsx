import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ChevronRight, MonitorSmartphone } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { postLogout } from '@/features/auth/apis/authApi';
import { useSessions } from '@/features/auth/hooks/useSessions';
import { deleteCouple } from '@/features/couple/apis/coupleApi';
import StartedOnForm from '@/features/couple/components/StartedOnForm';
import { myCoupleQueryKey, useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { useMe } from '@/features/user/hooks/useMe';
import type { AuthProvider } from '@/features/user/types/user';
import Avatar from '@/shared/components/Avatar';
import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/shared/components/ui/alert-dialog';
import { Button } from '@/shared/components/ui/button';
import { formatKoreanDate } from '@/shared/utils/date';
import { deviceTimezone } from '@/shared/utils/timezone';

const PROVIDER_LABEL: Record<AuthProvider, string> = {
  KAKAO: '카카오 로그인',
  GOOGLE: 'Google 로그인',
  APPLE: 'Apple 로그인',
  DEV: '개발 계정',
};

/** 마이: 내 프로필, 커플(사귄 날, 연결 해제), 로그아웃 */
const MyPage = () => {
  const { data: me, isError } = useMe();
  const { data: couple } = useMyCouple();
  const { data: sessions } = useSessions();
  const [editingStartedOn, setEditingStartedOn] = useState(false);
  const clear = useAuthStore((state) => state.clear);
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const disconnect = useMutation({
    mutationFn: deleteCouple,
    // 커플이 없어지면 CoupleGuard 가 연결 화면으로 보낸다
    onSuccess: () => queryClient.setQueryData(myCoupleQueryKey, null),
  });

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

      {isError && <EmptyState message="내 정보를 불러오지 못했어요." />}
      {me && (
        <Link to="/my/profile" className="flex items-center gap-4 rounded-card border border-line p-4 active:bg-subtle">
          <Avatar name={me.nickname} imageUrl={me.profileImageUrl} className="size-14" />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <p className="truncate text-md font-bold">{me.nickname}</p>
            <p className="text-sm text-muted">{PROVIDER_LABEL[me.provider]}</p>
          </div>
          <span className="sr-only">프로필 수정</span>
          <ChevronRight size={20} strokeWidth={1.7} className="text-muted" aria-hidden />
        </Link>
      )}

      {me && (
        <Link to="/my/settings" className="flex items-center gap-3 rounded-card border border-line p-4 active:bg-subtle">
          <span aria-hidden className="size-3 rounded-full bg-me" />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <p className="text-base font-medium">설정</p>
            <p className="truncate text-sm text-muted">
              일정 색 · {me.timezone}
              {me.timezone !== deviceTimezone() && <span className="text-partner"> · 기기와 달라요</span>}
            </p>
          </div>
          <ChevronRight size={20} strokeWidth={1.7} className="text-muted" aria-hidden />
        </Link>
      )}

      {me && (
        <Link to="/my/devices" className="flex items-center gap-3 rounded-card border border-line p-4 active:bg-subtle">
          <MonitorSmartphone size={20} strokeWidth={1.7} className="text-muted" aria-hidden />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <p className="text-base font-medium">로그인된 기기</p>
            <p className="truncate text-sm text-muted">{sessions ? `${sessions.length}대` : '기기별로 로그아웃할 수 있어요'}</p>
          </div>
          <ChevronRight size={20} strokeWidth={1.7} className="text-muted" aria-hidden />
        </Link>
      )}

      {couple && (
        <section aria-label="커플" className="flex flex-col gap-4 rounded-card border border-line p-4">
          <div className="flex items-center gap-3">
            <Avatar name={couple.partner.nickname} imageUrl={couple.partner.profileImageUrl} className="size-10 text-sm" />
            <div className="flex flex-col">
              <p className="text-xs text-muted">연결된 상대</p>
              <p className="text-base font-medium text-partner">{couple.partner.nickname}</p>
            </div>
          </div>

          {editingStartedOn ? (
            <StartedOnForm initialValue={couple.startedOn} onSaved={() => setEditingStartedOn(false)} />
          ) : (
            <div className="flex items-center justify-between">
              <div className="flex flex-col">
                <p className="text-xs text-muted">사귄 날</p>
                <p className="text-base">{couple.startedOn ? formatKoreanDate(couple.startedOn) : '아직 입력하지 않았어요'}</p>
              </div>
              <Button variant="ghost" size="sm" onClick={() => setEditingStartedOn(true)}>
                수정
              </Button>
            </div>
          )}

          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button variant="outline" size="sm">
                연결 해제
              </Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
              <AlertDialogTitle>연결을 해제할까요?</AlertDialogTitle>
              <AlertDialogDescription>
                30일 안에 {couple.partner.nickname}님과 다시 연결하면 지금 기록이 그대로 돌아와요. 30일이 지나면 함께 쓴 기록이 삭제돼요.
              </AlertDialogDescription>
              <AlertDialogFooter>
                <AlertDialogCancel>취소</AlertDialogCancel>
                <AlertDialogAction onClick={() => disconnect.mutate()}>해제</AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
        </section>
      )}

      <Button variant="secondary" onClick={() => void onLogout()}>
        로그아웃
      </Button>
    </div>
  );
};

export default MyPage;
