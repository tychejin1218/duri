import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import SubPageHeader from '@/features/event/components/SubPageHeader';
import { deleteWish, patchWish, postWish } from '@/features/wish/apis/wishApi';
import { useWish, wishesQueryKey } from '@/features/wish/hooks/useWishes';
import type { WishInput } from '@/features/wish/types/wish';
import { isValidWishUrl } from '@/features/wish/utils/wish';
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
import { Textarea } from '@/shared/components/ui/textarea';
import { getErrorMessage } from '@/shared/utils/apiError';

const TITLE_MAX = 100;
const PLACE_MAX = 100;
const URL_MAX = 500;
const MEMO_MAX = 500;

interface WishFormProps {
  initial: WishInput;
  submitting: boolean;
  errorMessage?: string;
  onSubmit: (input: WishInput) => void;
}

/** 위시 폼: 제목, 장소, 링크, 메모 */
const WishForm = ({ initial, submitting, errorMessage, onSubmit }: WishFormProps) => {
  const [values, setValues] = useState(initial);
  const set = (key: keyof WishInput, value: string) => setValues((prev) => ({ ...prev, [key]: value }));
  const title = values.title.trim();
  const urlInvalid = !isValidWishUrl(values.url);
  const canSubmit = title.length > 0 && !urlInvalid && !submitting;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (canSubmit) onSubmit({ title, place: values.place.trim(), url: values.url.trim(), memo: values.memo.trim() });
  };

  return (
    <form onSubmit={submit} className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <Label htmlFor="wish-title">제목</Label>
        <Input id="wish-title" value={values.title} maxLength={TITLE_MAX} placeholder="어디에 가고 싶나요?" onChange={(e) => set('title', e.target.value)} />
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="wish-place">장소</Label>
        <Input id="wish-place" value={values.place} maxLength={PLACE_MAX} placeholder="예: 성수동" onChange={(e) => set('place', e.target.value)} />
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="wish-url">링크</Label>
        <Input
          id="wish-url"
          type="url"
          inputMode="url"
          value={values.url}
          maxLength={URL_MAX}
          placeholder="https://"
          aria-invalid={urlInvalid}
          aria-describedby={urlInvalid ? 'wish-url-error' : undefined}
          onChange={(e) => set('url', e.target.value)}
        />
        {urlInvalid && (
          <p id="wish-url-error" className="text-sm text-partner">
            링크는 http:// 또는 https:// 로 시작해야 해요.
          </p>
        )}
      </div>
      <div className="flex flex-col gap-2">
        <Label htmlFor="wish-memo">메모</Label>
        <Textarea id="wish-memo" value={values.memo} maxLength={MEMO_MAX} rows={3} onChange={(e) => set('memo', e.target.value)} />
      </div>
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

/** 위시 추가 (/wishes/new) */
export const WishCreatePage = () => {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: postWish,
    meta: { skipErrorNotify: true },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
      void navigate('/wishes', { replace: true });
    },
  });

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="위시 추가" backTo="/wishes" />
      <WishForm
        initial={{ title: '', place: '', url: '', memo: '' }}
        submitting={mutation.isPending}
        errorMessage={mutation.isError ? getErrorMessage(mutation.error) : undefined}
        onSubmit={(input) => mutation.mutate(input)}
      />
    </div>
  );
};

/** 위시 수정 (/wishes/:id/edit). 두 사람 모두 고치거나 지울 수 있다 */
export const WishEditPage = () => {
  const id = Number(useParams().id);
  const { data: wish, isError, error } = useWish(id);
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const done = () => {
    void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
    void navigate('/wishes', { replace: true });
  };
  const update = useMutation({ mutationFn: (input: WishInput) => patchWish(id, input), meta: { skipErrorNotify: true }, onSuccess: done });
  const remove = useMutation({ mutationFn: () => deleteWish(id), onSuccess: done });

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="위시 수정" backTo="/wishes" />
      {isError && <p className="text-sm text-muted">{getErrorMessage(error)}</p>}
      {wish && (
        <>
          <WishForm
            initial={{ title: wish.title, place: wish.place ?? '', url: wish.url ?? '', memo: wish.memo ?? '' }}
            submitting={update.isPending}
            errorMessage={update.isError ? getErrorMessage(update.error) : undefined}
            onSubmit={(input) => update.mutate(input)}
          />
          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button variant="outline">삭제</Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
              <AlertDialogTitle>위시 항목을 삭제할까요?</AlertDialogTitle>
              <AlertDialogDescription>두 사람 모두의 위시리스트에서 사라져요. 이미 잡은 일정은 그대로 남아요.</AlertDialogDescription>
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
