import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Copy, Share2 } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/app/stores/useAuthStore';
import { postLogout } from '@/features/auth/apis/authApi';
import { postAcceptInvite, postInvite } from '@/features/couple/apis/coupleApi';
import { myCoupleQueryKey, useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { takePendingInviteCode } from '@/features/couple/pendingInviteCode';
import { Button } from '@/shared/components/ui/button';
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { getErrorMessage } from '@/shared/utils/apiError';
import { copyText } from '@/shared/utils/copyText';

const CODE_LENGTH = 6;
/** 상대가 내 코드를 입력했는지 확인하는 간격 (실시간 알림은 WebSocket 단계에서) */
const POLL_INTERVAL_MS = 3_000;

const remainingText = (expiresAt: string) => {
  const minutes = Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 60_000));
  const hours = Math.floor(minutes / 60);
  return hours > 0 ? `${hours}시간 ${minutes % 60}분 남음` : `${minutes}분 남음`;
};

/** 입력한 코드를 대문자로 바꾸고 영문·숫자만 남긴다 */
const normalizeCode = (value: string) =>
  value
    .toUpperCase()
    .replace(/[^0-9A-Z]/g, '')
    .slice(0, CODE_LENGTH);

/** 커플 연결: 내 초대 코드 공유 + 받은 코드 입력 */
const CoupleConnectPage = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const clearAuth = useAuthStore((state) => state.clear);
  const [code, setCode] = useState(() => normalizeCode(takePendingInviteCode() ?? ''));
  const [notice, setNotice] = useState<string | null>(null);

  // 상대가 내 코드를 입력하면 커플이 생긴다. 화면이 열려 있는 동안 주기적으로 확인한다
  const { data: couple } = useMyCouple({ refetchInterval: POLL_INTERVAL_MS });
  const invite = useQuery({ queryKey: ['couples', 'invite'], queryFn: postInvite, staleTime: 60_000, meta: { skipErrorNotify: true } });
  const accept = useMutation({
    mutationFn: postAcceptInvite,
    meta: { skipErrorNotify: true },
    onSuccess: (connected) => {
      queryClient.setQueryData(myCoupleQueryKey, connected);
      void navigate('/', { replace: true });
    },
  });

  if (couple) return <Navigate to="/" replace />;

  const shareUrl = invite.data ? `${window.location.origin}/couple/join?code=${invite.data.code}` : '';

  const onCopyCode = async () => {
    if (!invite.data) return;
    setNotice((await copyText(invite.data.code)) ? '코드를 복사했어요.' : '복사하지 못했어요. 코드를 직접 알려주세요.');
  };

  const onShare = async () => {
    if (!invite.data) return;
    if (navigator.share) {
      try {
        await navigator.share({ title: 'Duri 커플 연결', text: `Duri에서 커플로 연결해요. 초대 코드: ${invite.data.code}`, url: shareUrl });
        return;
      } catch {
        // 사용자가 공유를 취소했거나 공유할 수 없으면 링크 복사로 대신한다
      }
    }
    setNotice((await copyText(shareUrl)) ? '초대 링크를 복사했어요.' : '복사하지 못했어요. 코드를 직접 알려주세요.');
  };

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    if (code.length === CODE_LENGTH) accept.mutate(code);
  };

  const onLogout = async () => {
    try {
      await postLogout();
    } catch {
      // 서버 로그아웃이 실패해도 이 기기에서는 로그아웃한다
    }
    clearAuth();
    queryClient.clear();
    void navigate('/login', { replace: true });
  };

  return (
    <div className="mx-auto flex min-h-dvh max-w-[480px] flex-col gap-8 px-6 pt-[calc(env(safe-area-inset-top)+24px)] pb-[calc(env(safe-area-inset-bottom)+24px)]">
      <header className="flex flex-col gap-2">
        <h1 className="text-xl font-bold">커플 연결</h1>
        <p className="text-sm text-muted">내 코드를 보내거나, 받은 코드를 입력하면 둘이 연결돼요.</p>
      </header>

      <section aria-label="내 초대 코드" className="flex flex-col gap-4 rounded-card border border-line p-6">
        <p className="text-sm text-muted">내 초대 코드</p>
        {invite.isPending && <p className="text-sm text-muted">코드를 만드는 중</p>}
        {invite.isError && (
          <p role="alert" className="text-sm text-partner">
            {getErrorMessage(invite.error)}
          </p>
        )}
        {invite.data && (
          <>
            <p className="font-mono text-2xl font-bold tracking-[0.3em]" data-testid="invite-code">
              {invite.data.code}
            </p>
            <p className="text-xs text-muted">{remainingText(invite.data.expiresAt)}</p>
            <div className="flex gap-2">
              <Button variant="secondary" size="sm" className="flex-1" onClick={() => void onCopyCode()}>
                <Copy size={18} strokeWidth={1.7} aria-hidden />
                코드 복사
              </Button>
              <Button variant="secondary" size="sm" className="flex-1" onClick={() => void onShare()}>
                <Share2 size={18} strokeWidth={1.7} aria-hidden />
                링크 공유
              </Button>
            </div>
          </>
        )}
        {notice && (
          <p role="status" className="text-sm text-muted">
            {notice}
          </p>
        )}
      </section>

      <form onSubmit={onSubmit} className="flex flex-col gap-3">
        <Label htmlFor="invite-code-input">받은 코드 입력</Label>
        <Input
          id="invite-code-input"
          value={code}
          onChange={(event) => setCode(normalizeCode(event.target.value))}
          placeholder="6자리 코드"
          autoComplete="off"
          autoCapitalize="characters"
          inputMode="text"
          aria-invalid={accept.isError}
          className="font-mono tracking-[0.3em] uppercase placeholder:font-sans placeholder:tracking-normal"
        />
        {accept.isError && (
          <p role="alert" className="text-sm text-partner">
            {getErrorMessage(accept.error)}
          </p>
        )}
        <Button type="submit" disabled={code.length !== CODE_LENGTH || accept.isPending}>
          연결하기
        </Button>
      </form>

      <button type="button" onClick={() => void onLogout()} className="mt-auto h-11 text-sm text-muted">
        다른 계정으로 로그인
      </button>
    </div>
  );
};

export default CoupleConnectPage;
