import { useState, type FormEvent } from 'react';
import RepeatChips from '@/features/event/components/RepeatChips';
import VisibilityChips from '@/features/event/components/VisibilityChips';
import type { EventInput } from '@/features/event/types/event';
import { isEndBeforeStart, isRepeatUntilBeforeStart, valuesToInput, type EventFormValues } from '@/features/event/utils/eventForm';
import { Button } from '@/shared/components/ui/button';
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { Switch } from '@/shared/components/ui/switch';
import { Textarea } from '@/shared/components/ui/textarea';

const TITLE_MAX = 100;
const LOCATION_MAX = 100;
const MEMO_MAX = 2000;

interface EventFormProps {
  initial: EventFormValues;
  /** 공개 범위를 바꿀 수 있는지 (상대가 우리 일정을 고칠 때는 false) */
  canChangeVisibility: boolean;
  submitting: boolean;
  errorMessage?: string;
  onSubmit: (input: EventInput) => void;
}

/** 일정 작성·수정 폼 */
const EventForm = ({ initial, canChangeVisibility, submitting, errorMessage, onSubmit }: EventFormProps) => {
  const [values, setValues] = useState(initial);
  const set = <K extends keyof EventFormValues>(key: K, value: EventFormValues[K]) => setValues((prev) => ({ ...prev, [key]: value }));

  const changeStartDate = (startDate: string) => setValues((prev) => ({ ...prev, startDate, endDate: prev.endDate < startDate ? startDate : prev.endDate }));

  const endBeforeStart = isEndBeforeStart(values);
  const untilBeforeStart = isRepeatUntilBeforeStart(values);
  const canSubmit = values.title.trim().length > 0 && values.startDate && values.endDate && !endBeforeStart && !untilBeforeStart && !submitting;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (canSubmit) onSubmit(valuesToInput(values));
  };

  return (
    <form onSubmit={submit} className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <Label htmlFor="event-title">제목</Label>
        <Input id="event-title" value={values.title} maxLength={TITLE_MAX} placeholder="무엇을 하나요?" onChange={(e) => set('title', e.target.value)} />
      </div>

      {canChangeVisibility && (
        <div className="flex flex-col gap-2">
          <span className="text-sm font-medium">공개 범위</span>
          <VisibilityChips value={values.visibility} onChange={(value) => set('visibility', value)} />
        </div>
      )}

      <div className="flex flex-col gap-3">
        <label htmlFor="event-all-day" className="flex h-11 items-center justify-between">
          <span className="text-sm font-medium">종일</span>
          <Switch id="event-all-day" checked={values.allDay} onCheckedChange={(checked) => set('allDay', checked)} />
        </label>
        <div className="flex flex-col gap-2">
          <Label htmlFor="event-start-date">시작</Label>
          <div className="flex gap-2">
            <Input id="event-start-date" type="date" required value={values.startDate} onChange={(e) => changeStartDate(e.target.value)} />
            {!values.allDay && (
              <Input
                aria-label="시작 시각"
                type="time"
                required
                className="w-38 shrink-0 px-3"
                value={values.startTime}
                onChange={(e) => set('startTime', e.target.value)}
              />
            )}
          </div>
        </div>
        <div className="flex flex-col gap-2">
          <Label htmlFor="event-end-date">끝</Label>
          <div className="flex gap-2">
            <Input
              id="event-end-date"
              type="date"
              required
              min={values.startDate}
              value={values.endDate}
              aria-invalid={endBeforeStart}
              onChange={(e) => set('endDate', e.target.value)}
            />
            {!values.allDay && (
              <Input
                aria-label="끝 시각"
                type="time"
                required
                className="w-38 shrink-0 px-3"
                value={values.endTime}
                aria-invalid={endBeforeStart}
                onChange={(e) => set('endTime', e.target.value)}
              />
            )}
          </div>
          {endBeforeStart && <p className="text-xs text-partner">끝이 시작보다 앞설 수 없어요.</p>}
        </div>
      </div>

      <div className="flex flex-col gap-2">
        <span className="text-sm font-medium">반복</span>
        <RepeatChips value={values.repeat} onChange={(value) => set('repeat', value)} />
        {values.repeat !== 'NONE' && (
          <div className="flex flex-col gap-2 pt-1">
            <Label htmlFor="event-repeat-until">종료 날짜 (비우면 계속)</Label>
            <Input
              id="event-repeat-until"
              type="date"
              min={values.startDate}
              value={values.repeatUntil}
              aria-invalid={untilBeforeStart}
              onChange={(e) => set('repeatUntil', e.target.value)}
            />
            {untilBeforeStart && <p className="text-xs text-partner">종료 날짜는 시작보다 앞설 수 없어요.</p>}
          </div>
        )}
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor="event-location">장소</Label>
        <Input id="event-location" value={values.location} maxLength={LOCATION_MAX} onChange={(e) => set('location', e.target.value)} />
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor="event-description">메모</Label>
        <Textarea id="event-description" value={values.description} maxLength={MEMO_MAX} onChange={(e) => set('description', e.target.value)} />
      </div>

      {errorMessage && (
        <p role="alert" className="text-sm text-partner">
          {errorMessage}
        </p>
      )}
      <Button type="submit" disabled={!canSubmit}>
        저장
      </Button>
    </form>
  );
};

export default EventForm;
