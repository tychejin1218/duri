import { ChevronLeft } from 'lucide-react';
import { Link } from 'react-router-dom';

/** 뒤로 가기가 있는 하위 화면 제목 */
const SubPageHeader = ({ title, backTo }: { title: string; backTo: string }) => (
  <header className="flex h-14 items-center gap-2">
    <Link to={backTo} aria-label="뒤로" className="-ml-2 flex size-11 items-center justify-center">
      <ChevronLeft size={24} strokeWidth={1.7} aria-hidden />
    </Link>
    <h1 className="truncate text-xl font-bold">{title}</h1>
  </header>
);

export default SubPageHeader;
