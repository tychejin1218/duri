import type { ReactNode } from 'react';

interface PageHeaderProps {
  title: string;
  action?: ReactNode;
}

/** 탭 화면 상단 제목 */
const PageHeader = ({ title, action }: PageHeaderProps) => (
  <header className="flex h-14 items-center justify-between">
    <h1 className="text-xl font-bold">{title}</h1>
    {action}
  </header>
);

export default PageHeader;
