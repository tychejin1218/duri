import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { patchEvent, postEvent } from '@/features/event/apis/eventApi';
import EventForm from '@/features/event/components/EventForm';
import ScopeDialog from '@/features/event/components/ScopeDialog';
import SubPageHeader from '@/features/event/components/SubPageHeader';
import { eventsQueryKey, useEvent } from '@/features/event/hooks/useEvents';
import ConflictDialog from '@/features/event/components/ConflictDialog';
import ConflictNotice from '@/features/event/components/ConflictNotice';
import type { CalendarEvent, EventInput, EventScope } from '@/features/event/types/event';
import { dayKey } from '@/features/event/utils/calendar';
import { changedFields } from '@/features/event/utils/eventChanges';
import { eventToValues, newEventValues } from '@/features/event/utils/eventForm';
import { calendarPathOf, eventPath, sameRepeat } from '@/features/event/utils/repeat';
import { postWishEvent } from '@/features/wish/apis/wishApi';
import { useWish, wishesQueryKey } from '@/features/wish/hooks/useWishes';
import { wishEventDescription } from '@/features/wish/utils/wish';
import { Button } from '@/shared/components/ui/button';
import { API_STATUS } from '@/shared/constants/apiStatus';
import { getErrorMessage, isApiError } from '@/shared/utils/apiError';

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/;

/**
 * 일정 추가 (/events/new?date=YYYY-MM-DD&time=HH:mm, time 은 주·일 시간표 빈 칸에서).
 * 위시 탭의 "일정 잡기"는 ?wish=ID 로 들어온다. 위시 내용을 채워 주고, 저장하면 일정을 만들어 그 항목에 연결한다.
 */
export const EventCreatePage = () => {
  const [searchParams] = useSearchParams();
  const rawWish = searchParams.get('wish');
  const wishId = rawWish !== null && /^\d+$/.test(rawWish) ? Number(rawWish) : null;
  const wish = useWish(wishId ?? Number.NaN, wishId !== null);
  const raw = searchParams.get('date') ?? '';
  const date = DATE_PATTERN.test(raw) ? raw : dayKey(new Date());
  const rawTime = searchParams.get('time') ?? '';
  const time = TIME_PATTERN.test(rawTime) ? rawTime : undefined;
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: (input: EventInput) => (wishId === null ? postEvent(input) : postWishEvent(wishId, input)),
    meta: { skipErrorNotify: true },
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      if (wishId !== null) void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
      void navigate(wishId === null ? calendarPathOf(created) : '/wishes', { replace: true });
    },
  });

  const blank = newEventValues(date, time);
  const initial = wish.data ? { ...blank, title: wish.data.title, location: wish.data.place ?? '', description: wishEventDescription(wish.data) } : blank;

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title={wishId === null ? '일정 추가' : '일정 잡기'} backTo={wishId === null ? `/calendar?date=${date}` : '/wishes'} />
      {wish.isError && <p className="text-sm text-muted">{getErrorMessage(wish.error)}</p>}
      {(wishId === null || wish.data) && (
        <EventForm
          initial={initial}
          canChangeVisibility
          submitting={mutation.isPending}
          errorMessage={mutation.isError ? getErrorMessage(mutation.error) : undefined}
          onSubmit={(input) => mutation.mutate(input)}
        />
      )}
    </div>
  );
};

/** 저장 요청. 충돌하면 같은 입력·범위로 최신 버전을 붙여 다시 보낸다 */
interface SaveRequest {
  input: EventInput;
  scope?: EventScope;
  version: number;
}

const isStatus = (error: unknown, ...statuses: string[]) => isApiError(error) && statuses.includes(error.statusCode);
const isGone = (error: unknown) => isStatus(error, API_STATUS.EVENT_NOT_FOUND, API_STATUS.EVENT_OCCURRENCE_NOT_FOUND);

/**
 * 일정 수정 (/events/:id/edit?occurrence=). 상대가 우리 일정을 고칠 때는 공개 범위를 바꿀 수 없다. 반복 일정은 저장할 때 범위를 고른다.
 * 화면을 연 순간의 일정(base)의 버전으로 저장한다. 실시간으로 캐시(latest)가 바뀌어도 base 는 그대로라 상대 변경을 조용히 덮어쓰지 않는다.
 */
export const EventEditPage = () => {
  const id = Number(useParams().id);
  const [searchParams] = useSearchParams();
  const occurrence = searchParams.get('occurrence');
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

  const submit = (input: EventInput) => {
    if (base?.repeat) {
      setPending(input);
    } else {
      save(input);
    }
  };

  /** 최신 내용으로 폼을 다시 채운다 (EventForm 은 base.version 을 key 로 다시 만든다) */
  const reload = () => {
    if (latest) setBase(latest);
    setConflict(null);
    mutation.reset();
  };

  const overwrite = () => {
    if (conflict && latest) mutation.mutate({ ...conflict, version: latest.version });
    setConflict(null);
  };

  const editing = base ?? latest;
  const changes = base && latest && latest.version !== base.version ? changedFields(base, latest) : null;
  // 편집 중 실시간으로 다시 조회한 상세가 404 여도 없어진 것이다
  const missing = gone || (base !== null && isError && isGone(error));
  const conflicted = conflict !== null || (mutation.isError && isStatus(mutation.error, API_STATUS.RESOURCE_CONFLICT));

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="일정 수정" backTo={editing ? eventPath(editing) : `/events/${id}`} />
      {isError && !base && <p className="text-sm text-muted">{getErrorMessage(error)}</p>}
      {missing && base && (
        <section role="alert" className="flex flex-col gap-3 rounded-card bg-subtle p-4">
          <p className="text-sm text-ink">이 일정을 더는 찾을 수 없어요. 상대가 지웠거나 반복을 바꿨을 수 있어요.</p>
          <Button type="button" variant="outline" size="sm" className="self-start" onClick={() => void navigate(calendarPathOf(base), { replace: true })}>
            캘린더로
          </Button>
        </section>
      )}
      {!missing && base && !base.editable && <p className="text-sm text-muted">이 일정은 수정할 수 없어요.</p>}
      {!missing && base?.editable && (
        <>
          {changes && !conflict && <ConflictNotice changes={changes} onReload={reload} />}
          <EventForm
            key={base.version}
            initial={eventToValues(base)}
            canChangeVisibility={base.mine}
            submitting={mutation.isPending}
            errorMessage={mutation.isError && !conflicted ? getErrorMessage(mutation.error) : undefined}
            onSubmit={submit}
          />
          <ScopeDialog
            open={pending !== null}
            onOpenChange={(open) => !open && setPending(null)}
            title="반복 일정 수정"
            confirmLabel="저장"
            allowThis={pending !== null && sameRepeat(pending.repeat, base.repeat) && pending.visibility === base.visibility}
            onConfirm={(scope) => {
              if (pending) save(pending, scope);
              setPending(null);
            }}
          />
          <ConflictDialog open={conflict !== null} changes={changes ?? []} onReload={reload} onOverwrite={overwrite} />
        </>
      )}
    </div>
  );
};
