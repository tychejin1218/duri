import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { postComment } from '@/features/comment/apis/commentApi';
import CommentItem from '@/features/comment/components/CommentItem';
import { commentsQueryKey, useComments } from '@/features/comment/hooks/useComments';
import { COMMENT_MAX } from '@/features/comment/types/comment';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { Button } from '@/shared/components/ui/button';
import { Textarea } from '@/shared/components/ui/textarea';
import { getErrorMessage } from '@/shared/utils/apiError';

interface CommentSectionProps {
  eventId: number;
  /** 반복 일정 회차의 원래 시작 (반복 아니면 null) */
  occurrence: string | null;
  /** 나만 보는 일정(내 바쁨·비공개)인지 */
  privateNote: boolean;
}

/** 일정 상세 아래 댓글: 목록(오래된 순)과 입력창 */
const CommentSection = ({ eventId, occurrence, privateNote }: CommentSectionProps) => {
  const { data: comments, isError, error } = useComments(eventId, occurrence);
  const { data: couple } = useMyCouple();
  const [content, setContent] = useState('');
  const queryClient = useQueryClient();
  const send = useMutation({
    mutationFn: () => postComment(eventId, occurrence, content.trim()),
    meta: { skipErrorNotify: true },
    onSuccess: () => {
      setContent('');
      void queryClient.invalidateQueries({ queryKey: commentsQueryKey });
    },
  });
  const canSend = content.trim().length > 0 && !send.isPending;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (canSend) send.mutate();
  };

  return (
    <section aria-label="댓글" className="flex flex-col gap-2 border-t border-line pt-4">
      <h2 className="text-md font-bold">댓글 {comments?.length ? comments.length : ''}</h2>
      {privateNote && <p className="text-xs text-muted">나만 보는 일정이라 댓글도 나만 볼 수 있어요.</p>}
      {isError && <p className="text-sm text-muted">{getErrorMessage(error)}</p>}
      {comments && comments.length > 0 && (
        <ul className="flex flex-col divide-y divide-line">
          {comments.map((comment) => (
            <CommentItem key={comment.id} comment={comment} authorName={comment.mine ? '나' : (couple?.partner.nickname ?? '상대')} />
          ))}
        </ul>
      )}
      {comments?.length === 0 && <p className="py-2 text-sm text-muted">첫 댓글을 남겨 보세요.</p>}
      <form onSubmit={submit} className="flex items-end gap-2 pt-1">
        <Textarea
          aria-label="댓글 입력"
          placeholder="댓글 달기"
          value={content}
          maxLength={COMMENT_MAX}
          rows={1}
          className="min-h-11 flex-1 resize-none py-2.5"
          onChange={(e) => setContent(e.target.value)}
        />
        <Button type="submit" disabled={!canSend} className="h-11 shrink-0">
          보내기
        </Button>
      </form>
      {send.isError && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(send.error)}
        </p>
      )}
    </section>
  );
};

export default CommentSection;
