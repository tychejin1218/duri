import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { deleteAnniversary, patchAnniversary, postAnniversary } from '@/features/anniversary/apis/anniversaryApi';
import CalendarDateField from '@/features/anniversary/components/CalendarDateField';
import { anniversariesQueryKey, useAnniversary } from '@/features/anniversary/hooks/useAnniversaries';
import type { AnniversaryInput } from '@/features/anniversary/types/anniversary';
import SubPageHeader from '@/features/event/components/SubPageHeader';
import { dayKey } from '@/features/event/utils/calendar';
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
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { Switch } from '@/shared/components/ui/switch';
import { getErrorMessage } from '@/shared/utils/apiError';

const TITLE_MAX = 50;

interface AnniversaryFormProps {
  initial: AnniversaryInput;
  submitting: boolean;
  errorMessage?: string;
  onSubmit: (input: AnniversaryInput) => void;
}

/** 기념일 폼: 제목, 날짜, 매년 반복 */
const AnniversaryForm = ({ initial, submitting, errorMessage, onSubmit }: AnniversaryFormProps) => {
  const [values, setValues] = useState(initial);
  const title = values.title.trim();
  const canSubmit = title.length > 0 && values.date.length > 0 && !submitting;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (canSubmit) onSubmit({ ...values, title });
  };

  return (
    <form onSubmit={submit} className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <Label htmlFor="anniversary-title">이름</Label>
        <Input
          id="anniversary-title"
          value={values.title}
          maxLength={TITLE_MAX}
          placeholder="예: 첫 여행"
          onChange={(e) => setValues((prev) => ({ ...prev, title: e.target.value }))}
        />
      </div>
      <CalendarDateField
        id="anniversary-date"
        label="날짜"
        required
        value={{ date: values.date, lunar: values.lunar }}
        onChange={(next) => setValues((prev) => ({ ...prev, ...next }))}
      />
      <label htmlFor="anniversary-repeat" className="flex h-11 items-center justify-between">
        <span className="flex flex-col">
          <span className="text-sm font-medium">매년 반복</span>
          <span className="text-xs text-muted">{values.lunar ? '해마다 음력 같은 날 다시 알려줘요.' : '해마다 같은 날 다시 알려줘요.'}</span>
        </span>
        <Switch
          id="anniversary-repeat"
          checked={values.repeatYearly}
          onCheckedChange={(checked) => setValues((prev) => ({ ...prev, repeatYearly: checked }))}
        />
      </label>
      {errorMessage && (
        <p role="alert" className="text-sm text-partner">
          {errorMessage}
        </p>
      )}
      <Button type="submit" disabled={!canSubmit}>
        저장
      </Button>
    </form>
  );
};

/** 기념일 추가 (/anniversaries/new) */
export const AnniversaryCreatePage = () => {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: postAnniversary,
    meta: { skipErrorNotify: true },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: anniversariesQueryKey });
      void navigate('/anniversaries', { replace: true });
    },
  });

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="기념일 추가" backTo="/anniversaries" />
      <AnniversaryForm
        initial={{ title: '', date: dayKey(new Date()), lunar: false, repeatYearly: true }}
        submitting={mutation.isPending}
        errorMessage={mutation.isError ? getErrorMessage(mutation.error) : undefined}
        onSubmit={(input) => mutation.mutate(input)}
      />
    </div>
  );
};

/** 기념일 수정 (/anniversaries/:id/edit). 두 사람 모두 고치거나 지울 수 있다 */
export const AnniversaryEditPage = () => {
  const id = Number(useParams().id);
  const { data: anniversary, isError, error } = useAnniversary(id);
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const done = () => {
    void queryClient.invalidateQueries({ queryKey: anniversariesQueryKey });
    void navigate('/anniversaries', { replace: true });
  };
  const update = useMutation({ mutationFn: (input: AnniversaryInput) => patchAnniversary(id, input), meta: { skipErrorNotify: true }, onSuccess: done });
  const remove = useMutation({ mutationFn: () => deleteAnniversary(id), onSuccess: done });

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="기념일 수정" backTo="/anniversaries" />
      {isError && <p className="text-sm text-muted">{getErrorMessage(error)}</p>}
      {anniversary && (
        <>
          <AnniversaryForm
            initial={{ title: anniversary.title, date: anniversary.date, lunar: anniversary.lunar, repeatYearly: anniversary.repeatYearly }}
            submitting={update.isPending}
            errorMessage={update.isError ? getErrorMessage(update.error) : undefined}
            onSubmit={(input) => update.mutate(input)}
          />
          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button variant="outline">삭제</Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
              <AlertDialogTitle>기념일을 삭제할까요?</AlertDialogTitle>
              <AlertDialogDescription>두 사람 모두의 기념일 목록에서 사라져요.</AlertDialogDescription>
              <AlertDialogFooter>
                <AlertDialogCancel>취소</AlertDialogCancel>
                <AlertDialogAction onClick={() => remove.mutate()}>삭제</AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
          {remove.isError && (
            <p role="alert" className="text-sm text-partner">
              {getErrorMessage(remove.error)}
            </p>
          )}
        </>
      )}
    </div>
  );
};
