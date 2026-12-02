import { cn } from '@/shared/lib/utils';

interface AvatarProps {
  name: string;
  imageUrl?: string | null;
  className?: string;
}

/** 원형 프로필 (이미지가 없으면 이름 첫 글자) */
const Avatar = ({ name, imageUrl, className }: AvatarProps) =>
  imageUrl ? (
    <img src={imageUrl} alt="" className={cn('size-12 shrink-0 rounded-full object-cover', className)} />
  ) : (
    <div aria-hidden className={cn('flex size-12 shrink-0 items-center justify-center rounded-full bg-subtle text-md font-bold text-muted', className)}>
      {name.slice(0, 1)}
    </div>
  );

export default Avatar;
