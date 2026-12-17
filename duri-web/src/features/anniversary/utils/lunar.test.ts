import { fitPick, formatLunar, pickToSolar, solarToPick } from '@/features/anniversary/utils/lunar';
import { lunarYear } from '@/test/handlers';

describe('음력 선택값', () => {
  it('양력과 음력을 오간다', () => {
    const pick = { year: 2025, month: 6, leap: true, day: 10 };
    expect(pickToSolar(pick, lunarYear(2025))).toBe('2025-08-03');
    expect(solarToPick('2025-08-03', 2025, lunarYear(2025))).toEqual(pick);
  });

  it('덜 골랐으면 빈 문자열, 그 해에 없는 양력 날짜면 null', () => {
    expect(pickToSolar({ year: 2025, month: 6, leap: false, day: null }, lunarYear(2025))).toBe('');
    expect(solarToPick('2026-02-16', 2026, lunarYear(2026))).toBeNull();
    expect(solarToPick('2026-02-17', 2025, lunarYear(2025))).toBeNull();
  });

  it('없는 윤달은 평달로, 없는 30일은 29일로', () => {
    expect(fitPick({ year: 2026, month: 6, leap: true, day: 10 }, lunarYear(2026)).leap).toBe(false);
    // 2025년 윤6월은 29일까지
    expect(fitPick({ year: 2025, month: 6, leap: true, day: 30 }, lunarYear(2025)).day).toBe(29);
  });

  it('윤달 표기', () => {
    expect(formatLunar({ month: 1, day: 15, leap: false })).toBe('음력 1월 15일');
    expect(formatLunar({ month: 6, day: 10, leap: true })).toBe('음력 윤6월 10일');
  });
});
