import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { patchEvent, postEvent } from '@/features/event/apis/eventApi';
import EventForm from '@/features/event/components/EventForm';
import ScopeDialog from '@/features/event/components/ScopeDialog';
import SubPageHeader from '@/features/event/components/SubPageHeader';
import { eventsQueryKey, useEvent } from '@/features/event/hooks/useEvents';
import type { EventInput, EventScope } from '@/features/event/types/event';
import { dayKey } from '@/features/event/utils/calendar';
import { eventToValues, newEventValues } from '@/features/event/utils/eventForm';
import { calendarPathOf, eventPath, sameRepeat } from '@/features/event/utils/repeat';
import { getErrorMessage } from '@/shared/utils/apiError';

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/;

/** 일정 추가 (/events/new?date=YYYY-MM-DD&time=HH:mm, time 은 주·일 시간표 빈 칸에서) */
export const EventCreatePage = () => {
  const [searchParams] = useSearchParams();
  const raw = searchParams.get('date') ?? '';
  const date = DATE_PATTERN.test(raw) ? raw : dayKey(new Date());
  const rawTime = searchParams.get('time') ?? '';
  const time = TIME_PATTERN.test(rawTime) ? rawTime : undefined;
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: postEvent,
    meta: { skipErrorNotify: true },
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      void navigate(calendarPathOf(created), { replace: true });
    },
  });

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="일정 추가" backTo={`/calendar?date=${date}`} />
      <EventForm
        initial={newEventValues(date, time)}
        canChangeVisibility
        submitting={mutation.isPending}
        errorMessage={mutation.isError ? getErrorMessage(mutation.error) : undefined}
        onSubmit={(input) => mutation.mutate(input)}
      />
    </div>
  );
};

/** 일정 수정 (/events/:id/edit?occurrence=). 상대가 우리 일정을 고칠 때는 공개 범위를 바꿀 수 없다. 반복 일정은 저장할 때 범위를 고른다 */
export const EventEditPage = () => {
  const id = Number(useParams().id);
  const [searchParams] = useSearchParams();
  const occurrence = searchParams.get('occurrence');
  const { data: event, isError, error } = useEvent(id, occurrence);
  const [pending, setPending] = useState<EventInput | null>(null);
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const mutation = useMutation({
    mutationFn: ({ input, scope }: { input: EventInput; scope?: EventScope }) =>
      patchEvent(id, { ...input, version: event?.version ?? 0 }, { scope, occurrence: event?.occurrence }),
    meta: { skipErrorNotify: true },
    onSuccess: (updated, { scope }) => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      // 이 일정만 바꿨으면 그 회차 상세로, 시리즈를 바꿨으면 그 날 캘린더로
      const target = !updated.repeat && !event?.repeat ? `/events/${id}` : scope === 'THIS' ? eventPath(updated) : calendarPathOf(updated);
      void navigate(target, { replace: true });
    },
  });

  const submit = (input: EventInput) => {
    if (event?.repeat) {
      setPending(input);
    } else {
      mutation.mutate({ input });
    }
  };

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="일정 수정" backTo={event ? eventPath(event) : `/events/${id}`} />
      {isError && <p className="text-sm text-muted">{getErrorMessage(error)}</p>}
      {event && !event.editable && <p className="text-sm text-muted">이 일정은 수정할 수 없어요.</p>}
      {event?.editable && (
        <>
          <EventForm
            initial={eventToValues(event)}
            canChangeVisibility={event.mine}
            submitting={mutation.isPending}
            errorMessage={mutation.isError ? getErrorMessage(mutation.error) : undefined}
            onSubmit={submit}
          />
          <ScopeDialog
            open={pending !== null}
            onOpenChange={(open) => !open && setPending(null)}
            title="반복 일정 수정"
            confirmLabel="저장"
            allowThis={pending !== null && sameRepeat(pending.repeat, event.repeat) && pending.visibility === event.visibility}
            onConfirm={(scope) => {
              if (pending) mutation.mutate({ input: pending, scope });
              setPending(null);
            }}
          />
        </>
      )}
    </div>
  );
};
