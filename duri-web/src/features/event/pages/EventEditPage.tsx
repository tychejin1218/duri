import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import ConflictDialog from '@/features/event/components/ConflictDialog';
import ConflictNotice from '@/features/event/components/ConflictNotice';
import EventForm from '@/features/event/components/EventForm';
import ScopeDialog from '@/features/event/components/ScopeDialog';
import { useEventEdit } from '@/features/event/hooks/useEventEdit';
import { eventToValues } from '@/features/event/utils/eventForm';
import { calendarPathOf, eventPath, sameRepeat } from '@/features/event/utils/repeat';
import SubPageHeader from '@/shared/components/SubPageHeader';
import { Button } from '@/shared/components/ui/button';
import { getErrorMessage } from '@/shared/utils/apiError';

/** 일정 수정 (/events/:id/edit?occurrence=). 상대가 우리 일정을 고칠 때는 공개 범위를 바꿀 수 없다. 반복 일정은 저장할 때 범위를 고른다 */
const EventEditPage = () => {
  const id = Number(useParams().id);
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const edit = useEventEdit(id, searchParams.get('occurrence'));
  const { base, editing, missing, changes, pending } = edit;

  return (
    <div className="flex flex-col gap-6">
      <SubPageHeader title="일정 수정" backTo={editing ? eventPath(editing) : `/events/${id}`} />
      {edit.loadError && <p className="text-sm text-muted">{getErrorMessage(edit.loadError)}</p>}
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
          {changes && !edit.conflictOpen && <ConflictNotice changes={changes} onReload={edit.reload} />}
          <EventForm
            key={base.version}
            initial={eventToValues(base)}
            canChangeVisibility={base.mine}
            submitting={edit.submitting}
            errorMessage={edit.saveError ? getErrorMessage(edit.saveError) : undefined}
            onSubmit={edit.submit}
          />
          <ScopeDialog
            open={pending !== null}
            onOpenChange={(open) => !open && edit.cancelScope()}
            title="반복 일정 수정"
            confirmLabel="저장"
            allowThis={pending !== null && sameRepeat(pending.repeat, base.repeat) && pending.visibility === base.visibility}
            onConfirm={edit.confirmScope}
          />
          <ConflictDialog open={edit.conflictOpen} changes={changes ?? []} onReload={edit.reload} onOverwrite={edit.overwrite} />
        </>
      )}
    </div>
  );
};

export default EventEditPage;
