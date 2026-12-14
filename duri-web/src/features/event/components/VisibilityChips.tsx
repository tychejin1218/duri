import { VISIBILITY_DESCRIPTION, VISIBILITY_LABEL, type EventVisibility } from '@/features/event/types/event';
import { cn } from '@/shared/lib/utils';

const OPTIONS: EventVisibility[] = ['SHARED', 'PUBLIC', 'BUSY', 'PRIVATE'];

interface VisibilityChipsProps {
  value: EventVisibility;
  onChange: (value: EventVisibility) => void;
}

/** 공개 범위 선택 칩 4개 */
const VisibilityChips = ({ value, onChange }: VisibilityChipsProps) => (
  <div className="flex flex-col gap-2">
    <div role="radiogroup" aria-label="공개 범위" className="flex flex-wrap gap-2">
      {OPTIONS.map((option) => (
        <button
          key={option}
          type="button"
          role="radio"
          aria-checked={value === option}
          onClick={() => onChange(option)}
          className={cn(
            'h-11 rounded-full border px-4 text-sm font-medium transition-colors',
            value === option ? 'border-ink bg-ink text-bg' : 'border-line bg-bg text-ink active:bg-subtle',
          )}
        >
          {VISIBILITY_LABEL[option]}
        </button>
      ))}
    </div>
    <p className="text-xs text-muted">{VISIBILITY_DESCRIPTION[value]}</p>
  </div>
);

export default VisibilityChips;
