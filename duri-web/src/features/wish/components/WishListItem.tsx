import { Check, ExternalLink } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { Wish } from '@/features/wish/types/wish';
import { formatWishEventDate, wishUrlLabel } from '@/features/wish/utils/wish';
import { cn } from '@/shared/lib/utils';

interface WishListItemProps {
  wish: Wish;
  /** 다녀옴 체크를 바꾸는 중인지 */
  toggling: boolean;
  onToggleDone: (done: boolean) => void;
}

/** 위시 한 줄: 다녀옴 체크, 제목·장소·메모(눌러서 수정), 링크, 일정 잡기 또는 연결된 일정 날짜 */
const WishListItem = ({ wish, toggling, onToggleDone }: WishListItemProps) => {
  const detail = [wish.place, wish.memo].filter(Boolean).join(' · ');
  return (
    <li className="flex items-start gap-1 rounded-card border border-line py-1.5 pr-3 pl-1">
      <button
        type="button"
        role="checkbox"
        aria-checked={wish.done}
        aria-label={`${wish.title} 다녀옴`}
        disabled={toggling}
        className="flex size-11 shrink-0 items-center justify-center"
        onClick={() => onToggleDone(!wish.done)}
      >
        <span className={cn('flex size-6 items-center justify-center rounded-full border', wish.done ? 'border-ink bg-ink text-bg' : 'border-muted')}>
          {wish.done && <Check size={16} strokeWidth={2.2} aria-hidden />}
        </span>
      </button>
      <div className="flex min-w-0 flex-1 flex-col">
        <Link to={`/wishes/${wish.id}/edit`} className="flex min-h-11 flex-col justify-center py-1 active:bg-subtle">
          <span className={cn('truncate text-base', wish.done && 'text-muted line-through')}>{wish.title}</span>
          {detail && <span className="truncate text-sm text-muted">{detail}</span>}
        </Link>
        {wish.url && (
          <a
            href={wish.url}
            target="_blank"
            rel="noopener noreferrer"
            className="flex h-8 items-center gap-1 self-start text-sm text-ink underline underline-offset-2"
          >
            <ExternalLink size={14} strokeWidth={1.7} aria-hidden />
            <span className="truncate">{wishUrlLabel(wish.url)}</span>
          </a>
        )}
      </div>
      {wish.event ? (
        <Link
          to={`/events/${wish.event.id}`}
          aria-label={`${wish.title} 일정 ${formatWishEventDate(wish.event)}`}
          className="mt-1.5 flex h-8 shrink-0 items-center rounded-full bg-subtle px-3 text-sm font-medium"
        >
          {formatWishEventDate(wish.event)}
        </Link>
      ) : (
        !wish.done && (
          <Link
            to={`/events/new?wish=${wish.id}`}
            aria-label={`${wish.title} 일정 잡기`}
            className="mt-1.5 flex h-8 shrink-0 items-center rounded-full border border-line px-3 text-sm font-medium active:bg-subtle"
          >
            일정 잡기
          </Link>
        )
      )}
    </li>
  );
};

export default WishListItem;
