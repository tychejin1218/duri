import { useMutation, useQueryClient } from '@tanstack/react-query';
import { format } from 'date-fns';
import { useState } from 'react';
import { deleteComment, patchComment } from '@/features/comment/apis/commentApi';
import { commentsQueryKey } from '@/features/comment/hooks/useComments';
import { COMMENT_MAX, type EventComment } from '@/features/comment/types/comment';
import EventDot from '@/features/event/components/EventDot';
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
import { Textarea } from '@/shared/components/ui/textarea';
import { getErrorMessage } from '@/shared/utils/apiError';

interface CommentItemProps {
  comment: EventComment;
  /** 작성자 이름 (나 / 상대 닉네임) */
  authorName: string;
}

/** 댓글 한 개: 작성자 색 점·이름·시각, 내용. 내 댓글은 제자리 수정과 삭제 */
const CommentItem = ({ comment, authorName }: CommentItemProps) => {
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(comment.content);
  const queryClient = useQueryClient();
  const onSuccess = () => {
    setEditing(false);
    void queryClient.invalidateQueries({ queryKey: commentsQueryKey });
  };
  const update = useMutation({ mutationFn: () => patchComment(comment.id, draft.trim()), meta: { skipErrorNotify: true }, onSuccess });
  const remove = useMutation({ mutationFn: () => deleteComment(comment.id), meta: { skipErrorNotify: true }, onSuccess });
  const error = update.error ?? remove.error;

  return (
    <li className="flex flex-col gap-1 py-3">
      <div className="flex items-center gap-2 text-sm">
        <EventDot tone={comment.mine ? 'me' : 'partner'} className="size-2" />
        <span className="font-medium">{authorName}</span>
        <span className="text-xs text-muted">
          {format(new Date(comment.createdAt), 'M월 d일 HH:mm')}
          {comment.edited && ' · 수정됨'}
        </span>
      </div>
      {editing ? (
        <div className="flex flex-col gap-2 pl-4">
          <Textarea aria-label="댓글 수정" value={draft} maxLength={COMMENT_MAX} className="min-h-20" onChange={(e) => setDraft(e.target.value)} />
          <div className="flex justify-end gap-2">
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                setDraft(comment.content);
                setEditing(false);
              }}
            >
              취소
            </Button>
            <Button size="sm" disabled={draft.trim().length === 0 || update.isPending} onClick={() => update.mutate()}>
              저장
            </Button>
          </div>
        </div>
      ) : (
        <p className="pl-4 text-base whitespace-pre-wrap break-words">{comment.content}</p>
      )}
      {comment.mine && !editing && (
        <div className="-my-1 flex gap-1 pl-1">
          <Button variant="ghost" size="sm" className="h-11 px-3 text-muted" onClick={() => setEditing(true)}>
            수정
          </Button>
          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button variant="ghost" size="sm" className="h-11 px-3 text-muted">
                삭제
              </Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
              <AlertDialogTitle>댓글을 삭제할까요?</AlertDialogTitle>
              <AlertDialogDescription>삭제한 댓글은 되돌릴 수 없어요.</AlertDialogDescription>
              <AlertDialogFooter>
                <AlertDialogCancel>취소</AlertDialogCancel>
                <AlertDialogAction onClick={() => remove.mutate()}>삭제</AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
        </div>
      )}
      {error && (
        <p role="alert" className="pl-4 text-sm text-partner">
          {getErrorMessage(error)}
        </p>
      )}
    </li>
  );
};

export default CommentItem;
