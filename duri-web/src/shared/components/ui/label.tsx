import * as LabelPrimitive from '@radix-ui/react-label';
import type { ComponentProps } from 'react';
import { cn } from '@/shared/lib/utils';

const Label = ({ className, ...props }: ComponentProps<typeof LabelPrimitive.Root>) => (
  <LabelPrimitive.Root data-slot="label" className={cn('text-sm font-medium text-muted', className)} {...props} />
);

export { Label };
