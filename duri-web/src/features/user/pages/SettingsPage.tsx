import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Check, ChevronLeft } from 'lucide-react';
import { useMemo, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { anniversariesQueryKey } from '@/features/anniversary/hooks/useAnniversaries';
import { myCoupleQueryKey, useMyCouple } from '@/features/couple/hooks/useMyCouple';
import type { Partner } from '@/features/couple/types/couple';
import { patchMe, type UpdateMeRequest } from '@/features/user/apis/userApi';
import { meQueryKey, useMe } from '@/features/user/hooks/useMe';
import type { User } from '@/features/user/types/user';
import { Button } from '@/shared/components/ui/button';
import { Label } from '@/shared/components/ui/label';
import { API_STATUS } from '@/shared/constants/apiStatus';
import { COLOR_PALETTE, colorTopic, isSameColor, resolveColors } from '@/shared/constants/colors';
import { getErrorMessage, isApiError } from '@/shared/utils/apiError';
import { deviceTimezone, timezoneLabel, timezoneOptions } from '@/shared/utils/timezone';

interface SettingsFormProps {
  me: User;
  partner: Partner | null;
}

const SettingsForm = ({ me, partner }: SettingsFormProps) => {
  // 정하지 않은 색(null)은 화면 기본색을 고른 것으로 보여주되, 바꾸지 않으면 보내지 않는다
  const [color, setColor] = useState<string | null>(me.color);
  const [timezone, setTimezone] = useState(me.timezone);
  const device = deviceTimezone();
  const zones = useMemo(() => timezoneOptions(me.timezone, device), [me.timezone, device]);
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const { me: shownColor, partner: partnerColor } = resolveColors(color, partner?.color);
  const partnerTaken = partner?.color ?? null;

  const mutation = useMutation({
    mutationFn: patchMe,
    meta: { skipErrorNotify: true },
    onSuccess: (updated) => {
      queryClient.setQueryData(meQueryKey, updated);
      // 시간대는 D-day·기념일 D-N 의 "오늘" 기준이라 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: myCoupleQueryKey });
      void queryClient.invalidateQueries({ queryKey: anniversariesQueryKey });
      void navigate('/my', { replace: true });
    },
    onError: (error) => {
      // 그사이 상대가 같은 색을 골랐으면 상대 색을 다시 불러와 견본을 막는다
      if (isApiError(error) && error.statusCode === API_STATUS.USER_COLOR_TAKEN) {
        void queryClient.invalidateQueries({ queryKey: myCoupleQueryKey });
      }
    },
  });

  const request: UpdateMeRequest = {
    ...(color !== me.color && color ? { color } : {}),
    ...(timezone !== me.timezone ? { timezone } : {}),
  };
  const changed = Object.keys(request).length > 0;

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    mutation.mutate(request);
  };

  return (
    <form onSubmit={onSubmit} className="flex flex-col gap-8">
      <section aria-labelledby="color-label" className="flex flex-col gap-3">
        <p id="color-label" className="text-sm font-medium">
          일정 색
        </p>
        <div role="radiogroup" aria-labelledby="color-label" className="flex flex-wrap gap-2">
          {COLOR_PALETTE.map((option) => {
            const selected = isSameColor(option.value, shownColor);
            const taken = isSameColor(option.value, partnerTaken);
            return (
              <button
                key={option.value}
                type="button"
                role="radio"
                aria-checked={selected}
                aria-label={taken ? `${option.name} (상대 색)` : option.name}
                disabled={taken}
                onClick={() => setColor(option.value)}
                className="flex size-11 items-center justify-center rounded-full disabled:opacity-25"
                // 설정 화면의 견본만 팔레트 값을 직접 쓴다 (docs/design.md)
                style={{ backgroundColor: option.value }}
              >
                {selected && <Check size={20} strokeWidth={2.4} className="text-bg" aria-hidden />}
              </button>
            );
          })}
        </div>
        <p className="text-xs text-muted">
          내 일정과 {partner ? `${partner.nickname}님 화면의 내 일정` : '상대 화면의 내 일정'}이 이 색으로 보여요.
          {partnerTaken && ` ${colorTopic(partnerTaken)} 상대가 쓰고 있어요.`}
        </p>
        <div aria-label="미리보기" className="flex items-center gap-4 text-sm">
          <span className="flex items-center gap-2">
            <span aria-hidden className="size-2 rounded-full" style={{ backgroundColor: shownColor }} />나
          </span>
          {partner && (
            <span className="flex items-center gap-2">
              <span aria-hidden className="size-2 rounded-full" style={{ backgroundColor: partnerColor }} />
              {partner.nickname}
            </span>
          )}
        </div>
      </section>

      <section className="flex flex-col gap-3">
        <Label htmlFor="timezone">시간대</Label>
        {timezone !== device && (
          <div role="status" className="flex flex-col items-start gap-3 rounded-card bg-subtle p-4">
            <p className="text-sm">이 기기 시간대({device})와 달라요. D-day와 기념일의 오늘은 저장한 시간대로 계산해요.</p>
            <Button type="button" variant="outline" size="sm" onClick={() => setTimezone(device)}>
              이 기기 시간대로
            </Button>
          </div>
        )}
        <select
          id="timezone"
          value={timezone}
          onChange={(event) => setTimezone(event.target.value)}
          className="h-12 w-full rounded-control border border-line bg-bg px-4 text-base text-ink outline-none focus-visible:border-ink"
        >
          {zones.map((zone) => (
            <option key={zone} value={zone}>
              {timezoneLabel(zone)}
            </option>
          ))}
        </select>
        <p className="text-xs text-muted">캘린더 시각은 이 기기 시간대로 보여요.</p>
      </section>

      {mutation.isError && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(mutation.error)}
        </p>
      )}
      <Button type="submit" disabled={!changed || mutation.isPending}>
        저장
      </Button>
    </form>
  );
};

/** 설정 (/my/settings): 일정 색, 시간대 */
const SettingsPage = () => {
  const { data: me } = useMe();
  const { data: couple } = useMyCouple();

  return (
    <div className="flex flex-col gap-6">
      <header className="flex h-14 items-center gap-2">
        <Link to="/my" aria-label="뒤로" className="-ml-2 flex size-11 items-center justify-center">
          <ChevronLeft size={24} strokeWidth={1.7} aria-hidden />
        </Link>
        <h1 className="text-xl font-bold">설정</h1>
      </header>
      {me ? <SettingsForm me={me} partner={couple?.partner ?? null} /> : <p className="text-sm text-muted">불러오는 중</p>}
    </div>
  );
};

export default SettingsPage;
