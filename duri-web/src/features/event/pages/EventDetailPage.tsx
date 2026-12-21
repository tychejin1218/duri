import { useMutation, useQueryClient } from '@tanstack/react-query';
import { format, parseISO } from 'date-fns';
import { AlignLeft, CalendarDays, MapPin, Repeat } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import CommentSection from '@/features/comment/components/CommentSection';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { deleteEvent } from '@/features/event/apis/eventApi';
import EventDot from '@/features/event/components/EventDot';
import ScopeDialog from '@/features/event/components/ScopeDialog';
import SubPageHeader from '@/features/event/components/SubPageHeader';
import { eventsQueryKey, useEvent } from '@/features/event/hooks/useEvents';
import { wishesQueryKey } from '@/features/wish/hooks/useWishes';
import { VISIBILITY_LABEL, type CalendarEvent, type EventScope } from '@/features/event/types/event';
import { dayKey, eventTone } from '@/features/event/utils/calendar';
import { describeRepeat, eventPath } from '@/features/event/utils/repeat';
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
import { getErrorMessage } from '@/shared/utils/apiError';

/** 상세 화면 날짜·시간 문구 */
const formatWhen = (event: CalendarEvent) => {
  if (event.allDay && event.startDate && event.endDate) {
    const start = format(parseISO(event.startDate), 'yyyy년 M월 d일');
    return event.startDate === event.endDate ? `${start} 종일` : `${start} – ${format(parseISO(event.endDate), 'M월 d일')} 종일`;
  }
  const start = new Date(event.startAt);
  const end = new Date(event.endAt);
  const sameDay = dayKey(start) === dayKey(end);
  return `${format(start, 'yyyy년 M월 d일 HH:mm')} – ${format(end, sameDay ? 'HH:mm' : 'M월 d일 HH:mm')}`;
};

/** 일정 화면으로 돌아갈 때 보던 날짜 */
const backToCalendar = (event?: CalendarEvent) => (event ? `/calendar?date=${event.startDate ?? dayKey(new Date(event.startAt))}` : '/calendar');

/** 일정 상세 (/events/:id?occurrence=): 공개 범위, 날짜·시간, 반복, 장소, 메모. 고칠 수 있으면 수정·삭제 */
const EventDetailPage = () => {
  const id = Number(useParams().id);
  const [searchParams] = useSearchParams();
  const { data: event, isError, error } = useEvent(id, searchParams.get('occurrence'));
  const [scopeOpen, setScopeOpen] = useState(false);
  const { data: couple } = useMyCouple();
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const remove = useMutation({
    mutationFn: (scope?: EventScope) => deleteEvent(id, { scope, occurrence: event?.occurrence }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: eventsQueryKey });
      // 위시 항목에 연결된 일정이었으면 그 항목의 날짜도 없어진다
      void queryClient.invalidateQueries({ queryKey: wishesQueryKey });
      void navigate(backToCalendar(event), { replace: true });
    },
  });

  if (isError) {
    return (
      <div className="flex flex-col gap-6">
        <SubPageHeader title="일정" backTo="/calendar" />
        <p className="text-sm text-muted">{getErrorMessage(error)}</p>
      </div>
    );
  }
  if (!event) {
    return (
      <div className="flex flex-col gap-6">
        <SubPageHeader title="일정" backTo="/calendar" />
        <p className="text-sm text-muted">불러오는 중</p>
      </div>
    );
  }

  const owner = event.visibility === 'SHARED' ? '우리 일정' : event.mine ? '내 일정' : `${couple?.partner.nickname ?? '상대'}님의 일정`;

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title={event.busy ? '바쁨' : (event.title ?? '')} backTo={backToCalendar(event)} />

      <div className="flex flex-wrap items-center gap-2 text-sm">
        <span className="inline-flex h-8 items-center gap-2 rounded-full border border-line px-3">
          <EventDot tone={eventTone(event)} className="size-2" />
          {owner}
        </span>
        {event.mine && event.visibility !== 'SHARED' && (
          <span className="inline-flex h-8 items-center rounded-full bg-subtle px-3 text-muted">{VISIBILITY_LABEL[event.visibility]}</span>
        )}
      </div>

      <dl className="flex flex-col gap-4 text-base">
        <div className="flex gap-3">
          <dt className="sr-only">날짜</dt>
          <CalendarDays size={20} strokeWidth={1.7} className="mt-0.5 shrink-0 text-muted" aria-hidden />
          <dd>{formatWhen(event)}</dd>
        </div>
        {event.repeat && (
          <div className="flex gap-3">
            <dt className="sr-only">반복</dt>
            <Repeat size={20} strokeWidth={1.7} className="mt-0.5 shrink-0 text-muted" aria-hidden />
            <dd>
              {describeRepeat(event.repeat, event.startDate ?? dayKey(new Date(event.occurrence ?? event.startAt)))}
              {event.exception && <span className="text-muted"> · 이 일정만 바뀜</span>}
            </dd>
          </div>
        )}
        {event.location && (
          <div className="flex gap-3">
            <dt className="sr-only">장소</dt>
            <MapPin size={20} strokeWidth={1.7} className="mt-0.5 shrink-0 text-muted" aria-hidden />
            <dd>{event.location}</dd>
          </div>
        )}
        {event.description && (
          <div className="flex gap-3">
            <dt className="sr-only">메모</dt>
            <AlignLeft size={20} strokeWidth={1.7} className="mt-0.5 shrink-0 text-muted" aria-hidden />
            <dd className="whitespace-pre-wrap">{event.description}</dd>
          </div>
        )}
      </dl>

      {event.busy && <p className="text-sm text-muted">{couple?.partner.nickname ?? '상대'}님이 시간만 보이게 한 일정이에요.</p>}

      {event.editable && (
        <div className="flex gap-2">
          <Button asChild variant="outline" className="flex-1">
            <Link to={eventPath(event, '/edit')}>수정</Link>
          </Button>
          {event.repeat ? (
            <>
              <Button variant="outline" className="flex-1" onClick={() => setScopeOpen(true)}>
                삭제
              </Button>
              <ScopeDialog
                open={scopeOpen}
                onOpenChange={setScopeOpen}
                title="반복 일정 삭제"
                confirmLabel="삭제"
                allowThis
                onConfirm={(scope) => remove.mutate(scope)}
              />
            </>
          ) : (
            <AlertDialog>
              <AlertDialogTrigger asChild>
                <Button variant="outline" className="flex-1">
                  삭제
                </Button>
              </AlertDialogTrigger>
              <AlertDialogContent>
                <AlertDialogTitle>일정을 삭제할까요?</AlertDialogTitle>
                <AlertDialogDescription>
                  {event.visibility === 'SHARED' ? '우리 일정이라 두 사람 모두의 캘린더에서 사라져요.' : '삭제한 일정은 되돌릴 수 없어요.'}
                </AlertDialogDescription>
                <AlertDialogFooter>
                  <AlertDialogCancel>취소</AlertDialogCancel>
                  <AlertDialogAction onClick={() => remove.mutate()}>삭제</AlertDialogAction>
                </AlertDialogFooter>
              </AlertDialogContent>
            </AlertDialog>
          )}
        </div>
      )}
      {remove.isError && (
        <p role="alert" className="text-sm text-partner">
          {getErrorMessage(remove.error)}
        </p>
      )}

      {/* 상대의 바쁨 일정은 내용이 안 보이므로 댓글도 없다 */}
      {!event.busy && (
        <CommentSection
          eventId={event.id}
          occurrence={event.occurrence}
          privateNote={event.mine && (event.visibility === 'BUSY' || event.visibility === 'PRIVATE')}
        />
      )}
    </div>
  );
};

export default EventDetailPage;
