import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { anniversariesQueryKey } from '@/features/anniversary/hooks/useAnniversaries';
import { patchStartedOn } from '@/features/couple/apis/coupleApi';
import { myCoupleQueryKey } from '@/features/couple/hooks/useMyCouple';
import { Button } from '@/shared/components/ui/button';
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { getErrorMessage } from '@/shared/utils/apiError';
import { todayIsoDate } from '@/shared/utils/date';

interface StartedOnFormProps {
  initialValue?: string | null;
  onSaved?: () => void;
}

/** 사귄 날 입력 (홈의 첫 입력, 마이 탭의 수정에서 같이 쓴다) */
const StartedOnForm = ({ initialValue, onSaved }: StartedOnFormProps) => {
  const [startedOn, setStartedOn] = useState(initialValue ?? '');
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: patchStartedOn,
    meta: { skipErrorNotify: true },
    onSuccess: (couple) => {
      queryClient.setQueryData(myCoupleQueryKey, couple);
      // 자동 기념일(100일·주년)이 사귄 날로 계산되므로 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: anniversariesQueryKey });
      onSaved?.();
    },
  });

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    if (startedOn) mutation.mutate(startedOn);
  };

  return (
    <form onSubmit={onSubmit} className="flex flex-col gap-3">
      <Label htmlFor="started-on">사귄 날</Label>
      <div className="flex gap-2">
        <Input id="started-on" type="date" value={startedOn} max={todayIsoDate()} onChange={(event) => setStartedOn(event.target.value)} className="flex-1" />
        <Button type="submit" disabled={!startedOn || mutation.isPending}>
          저장
        </Button>
      </div>
      {mutation.isError && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(mutation.error)}
        </p>
      )}
    </form>
  );
};

export default StartedOnForm;
