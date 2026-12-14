import { useState } from 'react';
import type { EventScope } from '@/features/event/types/event';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogTitle,
} from '@/shared/components/ui/alert-dialog';
import { cn } from '@/shared/lib/utils';

const SCOPE_LABEL: Record<EventScope, string> = {
  THIS: '이 일정만',
  FOLLOWING: '이 일정과 이후 일정 모두',
  ALL: '전체 일정',
};

interface ScopeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** 대화상자 제목 (예: 반복 일정 수정) */
  title: string;
  /** 확인 버튼 문구 (저장 / 삭제) */
  confirmLabel: string;
  /** "이 일정만"을 고를 수 있는지 (반복 규칙·공개 범위를 바꿨으면 false) */
  allowThis: boolean;
  onConfirm: (scope: EventScope) => void;
}

/** 반복 일정의 수정·삭제 범위 선택 */
const ScopeDialog = ({ open, onOpenChange, title, confirmLabel, allowThis, onConfirm }: ScopeDialogProps) => {
  const options: EventScope[] = allowThis ? ['THIS', 'FOLLOWING', 'ALL'] : ['FOLLOWING', 'ALL'];
  const [picked, setPicked] = useState<EventScope | null>(null);
  const scope = picked && options.includes(picked) ? picked : options[0];

  return (
    <AlertDialog open={open} onOpenChange={onOpenChange}>
      <AlertDialogContent>
        <AlertDialogTitle>{title}</AlertDialogTitle>
        <AlertDialogDescription>
          {allowThis ? '반복 일정이에요. 어디까지 적용할까요?' : '반복 규칙이나 공개 범위를 바꾸면 이 일정만 바꿀 수는 없어요.'}
        </AlertDialogDescription>
        <div role="radiogroup" aria-label="적용 범위" className="flex flex-col gap-2">
          {options.map((option) => (
            <button
              key={option}
              type="button"
              role="radio"
              aria-checked={scope === option}
              onClick={() => setPicked(option)}
              className={cn(
                'flex h-11 items-center gap-3 rounded-control border px-4 text-left text-sm',
                scope === option ? 'border-ink font-medium' : 'border-line active:bg-subtle',
              )}
            >
              <span aria-hidden className={cn('size-4 shrink-0 rounded-full border', scope === option ? 'border-[5px] border-ink' : 'border-line')} />
              {SCOPE_LABEL[option]}
            </button>
          ))}
        </div>
        <AlertDialogFooter>
          <AlertDialogCancel>취소</AlertDialogCancel>
          <AlertDialogAction onClick={() => onConfirm(scope)}>{confirmLabel}</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  );
};

export default ScopeDialog;
