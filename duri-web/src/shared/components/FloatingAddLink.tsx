import { Plus } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Button } from '@/shared/components/ui/button';

/** 탭 화면 우하단의 원형 추가 버튼 (하단 탭바 위에 뜬다) */
const FloatingAddLink = ({ to, label }: { to: string; label: string }) => (
  <div className="pointer-events-none fixed inset-x-0 bottom-[calc(56px+env(safe-area-inset-bottom)+16px)] z-10 mx-auto flex max-w-[480px] justify-end px-6">
    <Button asChild size="icon" className="pointer-events-auto size-14 rounded-full">
      <Link to={to} aria-label={label}>
        <Plus size={24} strokeWidth={1.8} aria-hidden />
      </Link>
    </Button>
  </div>
);

export default FloatingAddLink;
