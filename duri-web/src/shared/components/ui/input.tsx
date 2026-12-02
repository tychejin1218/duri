import type { ComponentProps } from 'react';
import { cn } from '@/shared/lib/utils';

// shadcn/ui Input 을 Duri 토큰(모서리 12px, 높이 48px, 1px line 테두리)에 맞췄다
const Input = ({ className, type, ...props }: ComponentProps<'input'>) => (
  <input
    type={type}
    data-slot="input"
    className={cn(
      'h-12 w-full min-w-0 rounded-control border border-line bg-bg px-4 text-base text-ink outline-none placeholder:text-muted focus-visible:border-ink disabled:opacity-40 aria-invalid:border-partner',
      className,
    )}
    {...props}
  />
);

export { Input };
