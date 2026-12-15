import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ChevronLeft, Laptop, Smartphone } from 'lucide-react';
import { Link } from 'react-router-dom';
import { deleteOtherSessions, deleteSession, type AuthSession } from '@/features/auth/apis/authApi';
import { sessionsQueryKey, useSessions } from '@/features/auth/hooks/useSessions';
import EmptyState from '@/shared/components/EmptyState';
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
import { loginDateLabel, lastUsedLabel } from '@/features/user/utils/sessionTime';
import { getErrorMessage } from '@/shared/utils/apiError';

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
        <AlertDialog>
          <AlertDialogTrigger asChild>
            <Button variant="ghost" size="sm" disabled={pending} aria-label={`${session.device} 로그아웃`}>
              로그아웃
            </Button>
          </AlertDialogTrigger>
          <AlertDialogContent>
            <AlertDialogTitle>이 기기를 로그아웃할까요?</AlertDialogTitle>
            <AlertDialogDescription>{session.device}에서 다시 쓰려면 로그인해야 해요.</AlertDialogDescription>
            <AlertDialogFooter>
              <AlertDialogCancel>취소</AlertDialogCancel>
              <AlertDialogAction onClick={() => onLogout(session)}>로그아웃</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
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
      <header className="flex h-14 items-center gap-2">
        <Link to="/my" aria-label="뒤로" className="-ml-2 flex size-11 items-center justify-center">
          <ChevronLeft size={24} strokeWidth={1.7} aria-hidden />
        </Link>
        <h1 className="text-xl font-bold">로그인된 기기</h1>
      </header>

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
        <AlertDialog>
          <AlertDialogTrigger asChild>
            <Button variant="outline" disabled={logoutOthers.isPending}>
              다른 기기 모두 로그아웃
            </Button>
          </AlertDialogTrigger>
          <AlertDialogContent>
            <AlertDialogTitle>다른 기기 {others}대를 로그아웃할까요?</AlertDialogTitle>
            <AlertDialogDescription>이 기기만 로그인된 채로 남아요.</AlertDialogDescription>
            <AlertDialogFooter>
              <AlertDialogCancel>취소</AlertDialogCancel>
              <AlertDialogAction onClick={() => logoutOthers.mutate()}>모두 로그아웃</AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      )}
      <p className="text-xs text-muted">휴대폰을 잃어버렸다면 그 기기를 로그아웃하세요. 다음 요청부터 바로 막혀요.</p>
    </div>
  );
};

export default DevicesPage;
