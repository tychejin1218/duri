import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

/** Tailwind 클래스 합치기 (shadcn/ui 표준 유틸) */
export const cn = (...inputs: ClassValue[]) => twMerge(clsx(inputs));
