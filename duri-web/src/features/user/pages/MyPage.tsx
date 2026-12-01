import EmptyState from '@/shared/components/EmptyState';
import PageHeader from '@/shared/components/PageHeader';

/** 마이: 내 정보, 커플 연결·해제, 설정 (인증·커플 기능에서 구현) */
const MyPage = () => (
  <div className="flex flex-col gap-6">
    <PageHeader title="마이" />
    <EmptyState message="로그인 후 내 정보가 보여요." />
  </div>
);

export default MyPage;
