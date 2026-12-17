import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ChevronLeft } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import CalendarDateField from '@/features/anniversary/components/CalendarDateField';
import { anniversariesQueryKey } from '@/features/anniversary/hooks/useAnniversaries';
import { patchMe } from '@/features/user/apis/userApi';
import { meQueryKey, useMe } from '@/features/user/hooks/useMe';
import type { User } from '@/features/user/types/user';
import { Button } from '@/shared/components/ui/button';
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { getErrorMessage } from '@/shared/utils/apiError';
import { todayIsoDate } from '@/shared/utils/date';

const NICKNAME_MAX = 20;

const ProfileForm = ({ me }: { me: User }) => {
  const [nickname, setNickname] = useState(me.nickname);
  const [birthday, setBirthday] = useState({ date: me.birthday ?? '', lunar: me.birthdayLunar });
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: patchMe,
    meta: { skipErrorNotify: true },
    onSuccess: (updated) => {
      queryClient.setQueryData(meQueryKey, updated);
      // 생일·닉네임이 기념일(생일)에 쓰이므로 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: anniversariesQueryKey });
      void navigate('/my', { replace: true });
    },
  });

  const trimmed = nickname.trim();
  const today = todayIsoDate();
  // 음력을 덜 골랐거나 앞으로의 날짜면 저장하지 않는다
  const birthdayReady = !birthday.lunar || (birthday.date !== '' && birthday.date <= today);
  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    mutation.mutate({ nickname: trimmed, ...(birthday.date ? { birthday: birthday.date, birthdayLunar: birthday.lunar } : {}) });
  };

  return (
    <form onSubmit={onSubmit} className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <Label htmlFor="nickname">닉네임</Label>
        <Input id="nickname" value={nickname} maxLength={NICKNAME_MAX} onChange={(event) => setNickname(event.target.value)} />
        <p className="text-xs text-muted">
          상대에게 보이는 이름이에요. {trimmed.length}/{NICKNAME_MAX}
        </p>
      </div>
      <div className="flex flex-col gap-2">
        <CalendarDateField id="birthday" label="생일" value={birthday} max={today} onChange={setBirthday} />
        <p className="text-xs text-muted">기념일에 서로의 생일로 표시돼요.</p>
      </div>
      {mutation.isError && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(mutation.error)}
        </p>
      )}
      <Button type="submit" disabled={trimmed.length === 0 || !birthdayReady || mutation.isPending}>
        저장
      </Button>
    </form>
  );
};

/** 프로필 수정 (/my/profile): 닉네임, 생일 */
const ProfileEditPage = () => {
  const { data: me } = useMe();

  return (
    <div className="flex flex-col gap-6">
      <header className="flex h-14 items-center gap-2">
        <Link to="/my" aria-label="뒤로" className="-ml-2 flex size-11 items-center justify-center">
          <ChevronLeft size={24} strokeWidth={1.7} aria-hidden />
        </Link>
        <h1 className="text-xl font-bold">프로필 수정</h1>
      </header>
      {me ? <ProfileForm me={me} /> : <p className="text-sm text-muted">불러오는 중</p>}
    </div>
  );
};

export default ProfileEditPage;
