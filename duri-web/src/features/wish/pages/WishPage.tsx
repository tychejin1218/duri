import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ChevronDown, Plus } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { patchWishDone } from '@/features/wish/apis/wishApi';
import WishListItem from '@/features/wish/components/WishListItem';
import { useWishes, wishesQueryKey } from '@/features/wish/hooks/useWishes';
import type { Wish } from '@/features/wish/types/wish';
import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';
import { Button } from '@/shared/components/ui/button';
import { cn } from '@/shared/lib/utils';

/** 위시 탭: 가고 싶은 곳과 접어 둔 다녀온 곳 */
const WishPage = () => {
  const { data: wishes, isError, refetch } = useWishes();
  const [showDone, setShowDone] = useState(false);
  const queryClient = useQueryClient();
  const toggle = useMutation({
    mutationFn: ({ id, done }: { id: number; done: boolean }) => patchWishDone(id, done),
    onSettled: () => queryClient.invalidateQueries({ queryKey: wishesQueryKey }),
  });

  const todo = wishes?.filter((wish) => !wish.done) ?? [];
  const done = wishes?.filter((wish) => wish.done) ?? [];
  const renderItem = (wish: Wish) => (
    <WishListItem
      key={wish.id}
      wish={wish}
      toggling={toggle.isPending && toggle.variables.id === wish.id}
      onToggleDone={(next) => toggle.mutate({ id: wish.id, done: next })}
    />
  );

  return (
    <div className="flex flex-col gap-6 pb-20">
      <PageHeader title="위시리스트" />

      {isError ? (
        <div className="flex flex-col items-start gap-2">
          <p className="text-sm text-muted">위시리스트를 불러오지 못했어요.</p>
          <Button variant="outline" size="sm" onClick={() => void refetch()}>
            다시 시도
          </Button>
        </div>
      ) : (
        wishes && (
          <>
            <section className="flex flex-col gap-2">
              <h2 className="text-sm font-medium text-muted">가고 싶은 곳 {todo.length}</h2>
              {todo.length > 0 ? (
                <ul aria-label="가고 싶은 곳" className="flex flex-col gap-2">
                  {todo.map(renderItem)}
                </ul>
              ) : (
                <EmptyState message={done.length > 0 ? '모두 다녀왔어요. 새로 가고 싶은 곳을 추가해 보세요.' : '가고 싶은 곳을 추가해 보세요.'} />
              )}
            </section>

            {done.length > 0 && (
              <section className="flex flex-col gap-2">
                <button
                  type="button"
                  aria-expanded={showDone}
                  className="flex h-11 items-center justify-between text-sm font-medium text-muted"
                  onClick={() => setShowDone((prev) => !prev)}
                >
                  다녀온 곳 {done.length}
                  <ChevronDown size={20} strokeWidth={1.7} className={cn(showDone && 'rotate-180')} aria-hidden />
                </button>
                {showDone && (
                  <ul aria-label="다녀온 곳" className="flex flex-col gap-2">
                    {done.map(renderItem)}
                  </ul>
                )}
              </section>
            )}
          </>
        )
      )}

      <div className="pointer-events-none fixed inset-x-0 bottom-[calc(56px+env(safe-area-inset-bottom)+16px)] z-10 mx-auto flex max-w-[480px] justify-end px-6">
        <Button asChild size="icon" className="pointer-events-auto size-14 rounded-full">
          <Link to="/wishes/new" aria-label="위시 추가">
            <Plus size={24} strokeWidth={1.8} aria-hidden />
          </Link>
        </Button>
      </div>
    </div>
  );
};

export default WishPage;
