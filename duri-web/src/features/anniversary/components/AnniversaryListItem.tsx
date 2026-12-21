import { Cake, CalendarHeart, Flag, type LucideIcon } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { AnniversaryOccurrence, AnniversaryType } from '@/features/anniversary/types/anniversary';
import { formatDaysLeft } from '@/features/anniversary/utils/anniversary';
import { formatLunar } from '@/features/anniversary/utils/lunar';
import { cn } from '@/shared/lib/utils';
import { formatMonthDay } from '@/shared/utils/date';

const TYPE_ICON: Record<AnniversaryType, LucideIcon> = {
  AUTO: Flag,
  BIRTHDAY: Cake,
  CUSTOM: CalendarHeart,
};

interface AnniversaryListItemProps {
  occurrence: AnniversaryOccurrence;
  /** 날짜를 보여줄지 (캘린더의 선택한 날 목록에서는 숨긴다) */
  showDate?: boolean;
}

/** 기념일 한 줄: 종류 아이콘, 제목, 날짜, D-day. 직접 추가한 기념일은 눌러서 수정 */
const AnniversaryListItem = ({ occurrence, showDate = true }: AnniversaryListItemProps) => {
  const Icon = TYPE_ICON[occurrence.type];
  const isToday = occurrence.daysLeft === 0;
  const dateText = [showDate && formatMonthDay(occurrence.date), occurrence.lunarDate && formatLunar(occurrence.lunarDate)].filter(Boolean).join(' · ');
  const content = (
    <>
      <Icon size={20} strokeWidth={1.7} className="shrink-0 text-muted" aria-hidden />
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="truncate text-base">{occurrence.title}</span>
        {dateText && <span className="text-xs text-muted">{dateText}</span>}
      </div>
      <span className={cn('shrink-0 rounded-full px-2.5 py-1 text-sm font-medium', isToday ? 'bg-ink text-bg' : 'bg-subtle text-ink')}>
        {formatDaysLeft(occurrence.daysLeft)}
      </span>
    </>
  );
  const className = 'flex min-h-14 items-center gap-3 rounded-card border border-line px-4 py-3';

  return (
    <li>
      {occurrence.type === 'CUSTOM' && occurrence.id !== null ? (
        <Link to={`/anniversaries/${occurrence.id}/edit`} className={cn(className, 'active:bg-subtle')}>
          {content}
        </Link>
      ) : (
        <div className={className}>{content}</div>
      )}
    </li>
  );
};

export default AnniversaryListItem;
