import EventForm from '@/features/event/components/EventForm';
import { useEventCreate } from '@/features/event/hooks/useEventCreate';
import SubPageHeader from '@/shared/components/SubPageHeader';
import { getErrorMessage } from '@/shared/utils/apiError';

/** 일정 추가 (/events/new?date=YYYY-MM-DD&time=HH:mm, time 은 주·일 시간표 빈 칸에서). 위시 탭의 "일정 잡기"는 ?wish=ID 로 들어온다 */
const EventCreatePage = () => {
  const { title, backTo, ready, loadError, initial, mutation } = useEventCreate();

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title={title} backTo={backTo} />
      {loadError && <p className="text-sm text-muted">{getErrorMessage(loadError)}</p>}
      {ready && (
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

export default EventCreatePage;
