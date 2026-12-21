/** 남은 날 문구: 오늘 / D-11 / D+3 */
export const formatDaysLeft = (daysLeft: number) => {
  if (daysLeft === 0) return '오늘';
  return daysLeft > 0 ? `D-${daysLeft}` : `D+${-daysLeft}`;
};
