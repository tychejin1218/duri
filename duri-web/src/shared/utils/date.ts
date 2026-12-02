/** 브라우저 기준 오늘 (YYYY-MM-DD). date input 의 max 로 쓴다 */
export const todayIsoDate = () => {
  const now = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
};

/** YYYY-MM-DD → 2025년 3월 20일 */
export const formatKoreanDate = (isoDate: string) => {
  const [year, month, day] = isoDate.split('-').map(Number);
  return `${year}년 ${month}월 ${day}일`;
};
