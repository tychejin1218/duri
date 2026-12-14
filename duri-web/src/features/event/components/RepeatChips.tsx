import type { RepeatFrequency } from '@/features/event/types/event';
import { REPEAT_LABEL } from '@/features/event/utils/repeat';
import { cn } from '@/shared/lib/utils';

type RepeatOption = RepeatFrequency | 'NONE';

const OPTIONS: RepeatOption[] = ['NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY'];

interface RepeatChipsProps {
  value: RepeatOption;
  onChange: (value: RepeatOption) => void;
}

/** 반복 선택 칩: 안 함 · 매일 · 매주 · 매월 · 매년 */
const RepeatChips = ({ value, onChange }: RepeatChipsProps) => (
  <div role="radiogroup" aria-label="반복" className="flex flex-wrap gap-2">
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
        {option === 'NONE' ? '안 함' : REPEAT_LABEL[option]}
      </button>
    ))}
  </div>
);

export default RepeatChips;
