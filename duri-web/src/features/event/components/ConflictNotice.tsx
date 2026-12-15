import { RefreshCw } from 'lucide-react';
import ChangeList from '@/features/event/components/ChangeList';
import type { FieldChange } from '@/features/event/utils/eventChanges';
import { Button } from '@/shared/components/ui/button';

interface ConflictNoticeProps {
  changes: FieldChange[];
  onReload: () => void;
}

/** 수정 중 상대가 같은 일정을 저장했을 때 폼 위에 띄우는 안내. 입력하던 내용은 그대로 둔다 */
const ConflictNotice = ({ changes, onReload }: ConflictNoticeProps) => (
  <section role="status" aria-label="상대 변경 안내" className="flex flex-col gap-3 rounded-card bg-subtle p-4">
    <div className="flex items-center gap-2 text-sm font-medium text-ink">
      <RefreshCw aria-hidden className="size-4 shrink-0" />
      {changes.length > 0 ? '상대가 방금 이 일정을 바꿨어요' : '상대가 이 반복 일정의 다른 회차를 바꿨어요'}
    </div>
    {changes.length > 0 && <ChangeList changes={changes} />}
    <Button type="button" variant="outline" size="sm" className="self-start" onClick={onReload}>
      최신 내용 불러오기
    </Button>
  </section>
);

export default ConflictNotice;
