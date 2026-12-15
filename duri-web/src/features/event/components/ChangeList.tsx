import type { FieldChange } from '@/features/event/utils/eventChanges';

/** 상대가 바꾼 항목과 바뀐 뒤 값 */
const ChangeList = ({ changes }: { changes: FieldChange[] }) => (
  <dl className="flex flex-col gap-1 text-sm">
    {changes.map((change) => (
      <div key={change.label} className="flex gap-2">
        <dt className="w-16 shrink-0 text-muted">{change.label}</dt>
        <dd className="min-w-0 break-words text-ink">{change.value}</dd>
      </div>
    ))}
  </dl>
);

export default ChangeList;
