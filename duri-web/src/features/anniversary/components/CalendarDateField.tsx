import { useQueryClient } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { lunarYearQuery, useLunarYear } from '@/features/anniversary/hooks/useLunarYear';
import { EMPTY_PICK, findLunarMonth, fitPick, LUNAR_MIN_YEAR, pickToSolar, solarToPick, type LunarPick } from '@/features/anniversary/utils/lunar';
import { Input } from '@/shared/components/ui/input';
import { Label } from '@/shared/components/ui/label';
import { cn } from '@/shared/lib/utils';
import { formatKoreanDate } from '@/shared/utils/date';

/** 앞으로의 기념일을 위해 올해 뒤로 더 보여줄 해 */
const FUTURE_YEARS = 10;

const SELECT_CLASS =
  'h-12 w-full min-w-0 rounded-control border border-line bg-bg px-3 text-base text-ink outline-none focus-visible:border-ink disabled:text-muted';

/** 날짜와 음력 여부. date 는 음력이어도 양력 날짜이고, 덜 골랐으면 빈 문자열 */
export interface CalendarDate {
  date: string;
  lunar: boolean;
}

interface CalendarDateFieldProps {
  id: string;
  label: string;
  value: CalendarDate;
  onChange: (value: CalendarDate) => void;
  /** 고를 수 있는 마지막 양력 날짜 */
  max?: string;
  required?: boolean;
}

/** 날짜 입력: 양력은 날짜 선택기, 음력은 년·월(윤달 포함)·일 선택 */
const CalendarDateField = ({ id, label, value, onChange, max, required }: CalendarDateFieldProps) => {
  const { date, lunar } = value;
  const queryClient = useQueryClient();
  // 직접 고르기 전에는 양력 날짜에서 음력을 구한다
  const [edited, setEdited] = useState<LunarPick | null>(null);
  const [failed, setFailed] = useState(false);
  const request = useRef(0);

  const solarYear = date ? Number(date.slice(0, 4)) : null;
  const year = lunar ? (edited ? edited.year : solarYear) : null;
  const yearQuery = useLunarYear(year);
  // 설날 전의 양력 날짜는 지난 음력 해에 있다
  const beforeNewYear = !edited && solarYear !== null && !!yearQuery.data && date < yearQuery.data[0].startDate;
  const lastYearQuery = useLunarYear(lunar && beforeNewYear ? solarYear - 1 : null);

  const months = (beforeNewYear ? lastYearQuery : yearQuery).data;
  const derived = months && solarYear !== null ? solarToPick(date, beforeNewYear ? solarYear - 1 : solarYear, months) : null;
  const pick = edited ?? derived ?? EMPTY_PICK;
  const month = months && findLunarMonth(pick, months);

  const maxYear = max ? Number(max.slice(0, 4)) : new Date().getFullYear() + FUTURE_YEARS;
  const lastOption = Math.max(maxYear, pick.year ?? 0);
  const years = Array.from({ length: lastOption - LUNAR_MIN_YEAR + 1 }, (_, i) => lastOption - i);

  const switchTo = (nextLunar: boolean) => {
    if (nextLunar === lunar) return;
    request.current += 1;
    setEdited(null);
    setFailed(false);
    onChange({ date, lunar: nextLunar });
  };

  const changePick = async (next: LunarPick) => {
    const current = ++request.current;
    setEdited(next);
    setFailed(false);
    // 새 해를 불러오는 동안 이전 날짜가 저장되지 않게 비운다
    onChange({ date: '', lunar: true });
    if (next.year === null) return;
    try {
      const nextMonths = await queryClient.fetchQuery(lunarYearQuery(next.year));
      if (current !== request.current) return;
      const fitted = fitPick(next, nextMonths);
      setEdited(fitted);
      onChange({ date: pickToSolar(fitted, nextMonths), lunar: true });
    } catch {
      if (current === request.current) setFailed(true);
    }
  };

  const loadFailed = failed || yearQuery.isError || lastYearQuery.isError;

  return (
    <div className="flex flex-col gap-2">
      <Label htmlFor={id}>{label}</Label>
      <div role="radiogroup" aria-label={`${label} 달력`} className="grid grid-cols-2 gap-1 rounded-control bg-subtle p-1">
        {[false, true].map((option) => (
          <button
            key={String(option)}
            type="button"
            role="radio"
            aria-checked={lunar === option}
            onClick={() => switchTo(option)}
            className={cn('h-9 rounded-[9px] text-sm transition-colors', lunar === option ? 'bg-bg font-medium text-ink' : 'text-muted')}
          >
            {option ? '음력' : '양력'}
          </button>
        ))}
      </div>

      {!lunar && <Input id={id} type="date" required={required} value={date} max={max} onChange={(e) => onChange({ date: e.target.value, lunar: false })} />}

      {lunar && (
        <>
          <div className="grid grid-cols-[1.3fr_1fr_1fr] gap-2">
            <select
              id={id}
              aria-label="음력 년"
              required={required}
              value={pick.year ?? ''}
              onChange={(e) => void changePick({ ...pick, year: Number(e.target.value) })}
              className={SELECT_CLASS}
            >
              <option value="" disabled>
                년
              </option>
              {years.map((y) => (
                <option key={y} value={y}>
                  {y}년
                </option>
              ))}
            </select>
            <select
              aria-label="음력 월"
              required={required}
              disabled={!months}
              value={month ? `${month.month}${month.leap ? 'L' : ''}` : ''}
              onChange={(e) => void changePick({ ...pick, month: parseInt(e.target.value, 10), leap: e.target.value.endsWith('L') })}
              className={SELECT_CLASS}
            >
              <option value="" disabled>
                월
              </option>
              {months?.map((m) => (
                <option key={m.startDate} value={`${m.month}${m.leap ? 'L' : ''}`}>
                  {m.leap ? '윤' : ''}
                  {m.month}월
                </option>
              ))}
            </select>
            <select
              aria-label="음력 일"
              required={required}
              disabled={!month}
              value={month && pick.day !== null ? pick.day : ''}
              onChange={(e) => void changePick({ ...pick, day: Number(e.target.value) })}
              className={SELECT_CLASS}
            >
              <option value="" disabled>
                일
              </option>
              {Array.from({ length: month?.days ?? 0 }, (_, i) => i + 1).map((d) => (
                <option key={d} value={d}>
                  {d}일
                </option>
              ))}
            </select>
          </div>
          {date && <p className="text-xs text-muted">양력 {formatKoreanDate(date)}</p>}
          {pick.leap && <p className="text-xs text-muted">윤달은 다음 해부터 평달 {pick.month}월에 챙겨요.</p>}
          {pick.day === 30 && <p className="text-xs text-muted">30일이 없는 해에는 29일에 챙겨요.</p>}
          {max && date > max && (
            <p role="alert" className="text-sm text-partner">
              오늘까지의 날짜만 고를 수 있어요.
            </p>
          )}
          {loadFailed && (
            <p role="alert" className="text-sm text-partner">
              음력 달력을 불러오지 못했어요. 다시 골라 주세요.
            </p>
          )}
        </>
      )}
    </div>
  );
};

export default CalendarDateField;
