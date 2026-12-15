import ChangeList from '@/features/event/components/ChangeList';
import type { FieldChange } from '@/features/event/utils/eventChanges';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogTitle,
} from '@/shared/components/ui/alert-dialog';

interface ConflictDialogProps {
  open: boolean;
  changes: FieldChange[];
  /** 최신 내용으로 폼을 다시 채운다 (내 입력은 버린다) */
  onReload: () => void;
  /** 최신 버전으로 내 입력을 다시 저장한다 (상대 변경을 덮어쓴다) */
  onOverwrite: () => void;
}

/** 저장하려는데 상대가 먼저 저장했을 때 (409) */
const ConflictDialog = ({ open, changes, onReload, onOverwrite }: ConflictDialogProps) => (
  // 닫기는 두 버튼으로만 한다 (Action 을 눌러도 onOpenChange(false) 가 불리므로 여기서 불러오기를 하면 안 된다)
  <AlertDialog open={open}>
    <AlertDialogContent>
      <AlertDialogTitle>상대가 먼저 저장했어요</AlertDialogTitle>
      <AlertDialogDescription>
        {changes.length > 0
          ? '상대가 바꾼 내용이에요. 최신 내용을 불러오거나, 내가 입력한 내용으로 덮어쓸 수 있어요.'
          : '상대가 이 반복 일정의 다른 회차를 바꿨어요. 이 회차 내용은 그대로예요.'}
      </AlertDialogDescription>
      {changes.length > 0 && <ChangeList changes={changes} />}
      <AlertDialogFooter>
        <AlertDialogCancel onClick={onReload}>최신 내용 불러오기</AlertDialogCancel>
        <AlertDialogAction onClick={onOverwrite}>내 내용으로 저장</AlertDialogAction>
      </AlertDialogFooter>
    </AlertDialogContent>
  </AlertDialog>
);

export default ConflictDialog;
