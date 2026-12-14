import type { ComponentProps } from 'react';
import { cn } from '@/shared/lib/utils';

// shadcn/ui Textarea 를 Input 과 같은 토큰(모서리 12px, 1px line 테두리)에 맞췄다
const Textarea = ({ className, ...props }: ComponentProps<'textarea'>) => (
  <textarea
    data-slot="textarea"
    className={cn(
      'min-h-24 w-full rounded-control border border-line bg-bg px-4 py-3 text-base text-ink outline-none placeholder:text-muted focus-visible:border-ink disabled:opacity-40',
      className,
    )}
    {...props}
  />
);

export { Textarea };
