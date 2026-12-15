import { lastUsedLabel, loginDateLabel } from '@/features/user/utils/sessionTime';

describe('lastUsedLabel', () => {
  const now = new Date('2026-12-15T12:00:00Z');
  const ago = (ms: number) => new Date(now.getTime() - ms).toISOString();

  it.each([
    [30_000, '방금 사용'],
    [5 * 60_000, '5분 전 사용'],
    [3 * 3_600_000, '3시간 전 사용'],
    [2 * 86_400_000, '2일 전 사용'],
  ])('%d ms 전 → %s', (ms, label) => {
    expect(lastUsedLabel(ago(ms), now)).toBe(label);
  });

  it('일주일보다 오래면 날짜', () => {
    expect(lastUsedLabel(ago(10 * 86_400_000), now)).toMatch(/^12월 \d+일 사용$/);
  });

  it('올해가 아닌 날짜는 연도를 붙인다', () => {
    expect(loginDateLabel('2025-03-02T03:00:00Z', now)).toBe('2025년 3월 2일');
    expect(loginDateLabel('2026-03-02T03:00:00Z', now)).toBe('3월 2일');
  });
});
