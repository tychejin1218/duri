import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Laptop, Smartphone } from 'lucide-react';
import { deleteOtherSessions, deleteSession, type AuthSession } from '@/features/auth/apis/authApi';
import { sessionsQueryKey, useSessions } from '@/features/auth/hooks/useSessions';
import EmptyState from '@/shared/components/EmptyState';
import ConfirmDialog from '@/shared/components/ConfirmDialog';
import { Button } from '@/shared/components/ui/button';
import { loginDateLabel, lastUsedLabel } from '@/features/user/utils/sessionTime';
import { getErrorMessage } from '@/shared/utils/apiError';
import SubPageHeader from '@/shared/components/SubPageHeader';

interface SessionRowProps {
  session: AuthSession;
  onLogout: (session: AuthSession) => void;
  pending: boolean;
}

const SessionRow = ({ session, onLogout, pending }: SessionRowProps) => {
  const Icon = session.mobile ? Smartphone : Laptop;
  return (
    <li className="flex items-center gap-3 py-4">
      <Icon size={22} strokeWidth={1.7} className="shrink-0 text-muted" aria-hidden />
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <p className="flex items-center gap-2 text-base font-medium">
          <span className="truncate">{session.device}</span>
          {session.current && <span className="shrink-0 rounded-control bg-subtle px-2 py-0.5 text-xs text-ink">이 기기</span>}
        </p>
        <p className="text-sm text-muted">
          {session.current ? '지금 사용 중' : lastUsedLabel(session.lastUsedAt)} · {loginDateLabel(session.createdAt)} 로그인
        </p>
      </div>
      {!session.current && (
        <ConfirmDialog
          trigger={
            <Button variant="ghost" size="sm" disabled={pending} aria-label={`${session.device} 로그아웃`}>
              로그아웃
            </Button>
          }
          title="이 기기를 로그아웃할까요?"
          description={`${session.device}에서 다시 쓰려면 로그인해야 해요.`}
          confirmLabel="로그아웃"
          onConfirm={() => onLogout(session)}
        />
      )}
    </li>
  );
};

/** 로그인된 기기 (/my/devices): 기기별 로그아웃, 다른 기기 모두 로그아웃 */
const DevicesPage = () => {
  const { data: sessions, isError } = useSessions();
  const queryClient = useQueryClient();
  const onDone = () => queryClient.invalidateQueries({ queryKey: sessionsQueryKey });
  const logoutOne = useMutation({ mutationFn: (session: AuthSession) => deleteSession(session.id), onSettled: onDone });
  const logoutOthers = useMutation({ mutationFn: deleteOtherSessions, onSettled: onDone });
  const others = sessions?.filter((session) => !session.current).length ?? 0;
  const error = logoutOne.error ?? logoutOthers.error;

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="로그인된 기기" backTo="/my" />

      {isError && <EmptyState message="기기 목록을 불러오지 못했어요." />}
      {!sessions && !isError && <p className="text-sm text-muted">불러오는 중</p>}
      {sessions && (
        <ul aria-label="로그인된 기기" className="flex flex-col divide-y divide-line rounded-card border border-line px-4">
          {sessions.map((session) => (
            <SessionRow
              key={session.id}
              session={session}
              onLogout={(target) => logoutOne.mutate(target)}
              pending={logoutOne.isPending || logoutOthers.isPending}
            />
          ))}
        </ul>
      )}

      {error && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(error)}
        </p>
      )}

      {others > 0 && (
        <ConfirmDialog
          trigger={
            <Button variant="outline" disabled={logoutOthers.isPending}>
              다른 기기 모두 로그아웃
            </Button>
          }
          title={`다른 기기 ${others}대를 로그아웃할까요?`}
          description="이 기기만 로그인된 채로 남아요."
          confirmLabel="모두 로그아웃"
          onConfirm={() => logoutOthers.mutate()}
        />
      )}
      <p className="text-xs text-muted">휴대폰을 잃어버렸다면 그 기기를 로그아웃하세요. 다음 요청부터 바로 막혀요.</p>
    </div>
  );
};

export default DevicesPage;
