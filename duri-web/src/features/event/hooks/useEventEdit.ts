import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { patchEvent } from '@/features/event/apis/eventApi';
import { eventsQueryKey, useEvent } from '@/features/event/hooks/useEvents';
import type { CalendarEvent, EventInput, EventScope } from '@/features/event/types/event';
import { changedFields } from '@/features/event/utils/eventChanges';
import { calendarPathOf, eventPath } from '@/features/event/utils/repeat';
import { wishesQueryKey } from '@/features/wish/hooks/useWishes';
import { API_STATUS } from '@/shared/constants/apiStatus';
import { isApiError } from '@/shared/utils/apiError';

/** 저장 요청. 충돌하면 같은 입력·범위로 최신 버전을 붙여 다시 보낸다 */
interface SaveRequest {
  input: EventInput;
  scope?: EventScope;
  version: number;
}

const isStatus = (error: unknown, ...statuses: string[]) => isApiError(error) && statuses.includes(error.statusCode);
const isGone = (error: unknown) => isStatus(error, API_STATUS.EVENT_NOT_FOUND, API_STATUS.EVENT_OCCURRENCE_NOT_FOUND);

/**
 * 일정 수정 화면의 상태: 편집 기준, 저장, 반복 범위 고르기, 동시 수정 충돌.
 * 화면을 연 순간의 일정(base)의 버전으로 저장한다. 실시간으로 캐시(latest)가 바뀌어도 base 는 그대로라 상대 변경을 조용히 덮어쓰지 않는다.
 */
export const useEventEdit = (id: number, occurrence: string | null) => {
  const { data: latest, isError, error, refetch } = useEvent(id, occurrence);
  const [base, setBase] = useState<CalendarEvent | null>(null);
  const [pending, setPending] = useState<EventInput | null>(null);
  const [conflict, setConflict] = useState<SaveRequest | null>(null);
  const [gone, setGone] = useState(false);
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  // 처음 받은 일정을 편집 기준으로 기억한다 (렌더 중 상태 맞추기)
  if (latest && base === null) setBase(latest);

  const mutation = useMutation({
    mutationFn: ({ input, scope, version }: SaveRequest) => patchEvent(id, { ...input, version }, { scope, occurrence: base?.occurrence }),
    meta: { skipErrorNotify: true },
    onSuccess: (updated, { scope }) => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      // 위시 항목에 연결된 일정이면 그 항목의 날짜도 바뀐다
      void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
      // 이 일정만 바꿨으면 그 회차 상세로, 시리즈를 바꿨으면 그 날 캘린더로
      const target = !updated.repeat && !base?.repeat ? `/events/${id}` : scope === 'THIS' ? eventPath(updated) : calendarPathOf(updated);
      void navigate(target, { replace: true });
    },
    onError: async (saveError, request) => {
      if (isGone(saveError)) {
        setGone(true);
        return;
      }
      if (!isStatus(saveError, API_STATUS.RESOURCE_CONFLICT)) return;
      const result = await refetch();
      if (result.data) {
        setConflict(request);
      } else {
        setGone(true);
      }
    },
  });

  const save = (input: EventInput, scope?: EventScope) => {
    if (base) mutation.mutate({ input, scope, version: base.version });
  };

  const changes = base && latest && latest.version !== base.version ? changedFields(base, latest) : null;
  const conflicted = conflict !== null || (mutation.isError && isStatus(mutation.error, API_STATUS.RESOURCE_CONFLICT));

  return {
    /** 편집 기준 일정. 아직 못 받았으면 null */
    base,
    /** 뒤로 가기 대상을 정할 때 쓰는 일정 (기준이 없으면 최신) */
    editing: base ?? latest,
    /** 처음 불러오기에 실패했을 때의 오류 */
    loadError: isError && !base ? error : null,
    // 편집 중 실시간으로 다시 조회한 상세가 404 여도 없어진 것이다
    missing: gone || (base !== null && isError && isGone(error)),
    /** 화면을 연 뒤 상대가 바꾼 항목. 없으면 null */
    changes,
    /** 저장이 충돌해 덮어쓸지 묻는 중 */
    conflictOpen: conflict !== null,
    /** 반복 일정이라 범위를 고르는 중인 입력 */
    pending,
    submitting: mutation.isPending,
    /** 충돌 말고 화면에 보여 줄 저장 오류 */
    saveError: mutation.isError && !conflicted ? mutation.error : null,
    /** 폼 제출: 반복 일정이면 범위를 먼저 묻는다 */
    submit: (input: EventInput) => {
      if (base?.repeat) {
        setPending(input);
      } else {
        save(input);
      }
    },
    confirmScope: (scope: EventScope) => {
      if (pending) save(pending, scope);
      setPending(null);
    },
    cancelScope: () => setPending(null),
    /** 최신 내용으로 폼을 다시 채운다 (EventForm 은 base.version 을 key 로 다시 만든다) */
    reload: () => {
      if (latest) setBase(latest);
      setConflict(null);
      mutation.reset();
    },
    /** 내 입력으로 덮어쓴다: 같은 요청을 최신 버전으로 다시 보낸다 */
    overwrite: () => {
      if (conflict && latest) mutation.mutate({ ...conflict, version: latest.version });
      setConflict(null);
    },
  };
};
