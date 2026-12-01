import { Link } from 'react-router-dom';
import { Button } from '@/shared/components/ui/button';

const NotFoundPage = () => (
  <div className="mx-auto flex min-h-dvh max-w-[480px] flex-col items-center justify-center gap-4 px-6 text-center">
    <h1 className="text-xl font-bold">페이지를 찾을 수 없어요</h1>
    <p className="text-muted">주소가 바뀌었거나 삭제된 페이지예요.</p>
    <Button asChild>
      <Link to="/">홈으로</Link>
    </Button>
  </div>
);

export default NotFoundPage;
