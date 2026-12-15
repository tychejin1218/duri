const MINUTE = 60_000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

/** 마지막 사용: 방금, 5분 전, 3시간 전, 2일 전, 그보다 오래면 날짜 */
export const lastUsedLabel = (iso: string, now: Date = new Date()) => {
  const diff = now.getTime() - new Date(iso).getTime();
  if (diff < MINUTE) return '방금 사용';
  if (diff < HOUR) return `${Math.floor(diff / MINUTE)}분 전 사용`;
  if (diff < DAY) return `${Math.floor(diff / HOUR)}시간 전 사용`;
  if (diff < 7 * DAY) return `${Math.floor(diff / DAY)}일 전 사용`;
  return `${loginDateLabel(iso, now)} 사용`;
};

/** 12월 15일, 올해가 아니면 2025년 12월 15일 (이 기기 시간대) */
export const loginDateLabel = (iso: string, now: Date = new Date()) => {
  const date = new Date(iso);
  const day = `${date.getMonth() + 1}월 ${date.getDate()}일`;
  return date.getFullYear() === now.getFullYear() ? day : `${date.getFullYear()}년 ${day}`;
};
