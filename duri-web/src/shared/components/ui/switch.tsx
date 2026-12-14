import * as SwitchPrimitive from '@radix-ui/react-switch';
import type { ComponentProps } from 'react';
import { cn } from '@/shared/lib/utils';

// shadcn/ui Switch 를 Duri 토큰에 맞췄다 (켜짐 ink, 꺼짐 line, 그림자 없음)
const Switch = ({ className, ...props }: ComponentProps<typeof SwitchPrimitive.Root>) => (
  <SwitchPrimitive.Root
    data-slot="switch"
    className={cn(
      'inline-flex h-7 w-12 shrink-0 items-center rounded-full bg-line p-0.5 transition-colors outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-40 data-[state=checked]:bg-ink',
      className,
    )}
    {...props}
  >
    <SwitchPrimitive.Thumb className="block size-6 rounded-full bg-bg transition-transform data-[state=checked]:translate-x-5" />
  </SwitchPrimitive.Root>
);

export { Switch };
