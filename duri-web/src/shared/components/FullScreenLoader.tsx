import { LoaderCircle } from 'lucide-react';

/** 화면 전체 로딩 (세션 복구, 로그인 콜백) */
const FullScreenLoader = ({ label = '불러오는 중' }: { label?: string }) => (
  <div role="status" aria-label={label} className="flex min-h-dvh items-center justify-center bg-bg">
    <LoaderCircle size={28} strokeWidth={1.7} className="animate-spin text-muted" aria-hidden />
  </div>
);

export default FullScreenLoader;
