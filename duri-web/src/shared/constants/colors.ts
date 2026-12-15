/**
 * 일정 색 팔레트 (docs/spec.md "색·시간대"). 서버 ColorPalette 와 같은 목록이다.
 * 사용자가 고른 색은 앱이 루트 CSS 변수 --color-me / --color-partner 로 덮어써서
 * text-me, bg-partner/10 같은 토큰 클래스가 그대로 따라온다.
 */
export const COLOR_PALETTE = [
  { name: '파랑', value: '#2F5BD3' },
  { name: '주황', value: '#D9661F' },
  { name: '초록', value: '#1F8A5B' },
  { name: '보라', value: '#7A4FD3' },
  { name: '분홍', value: '#D23F7A' },
  { name: '청록', value: '#0E8A9A' },
] as const;

const BLUE = '#2F5BD3';
const ORANGE = '#D9661F';

const normalize = (color: string | null | undefined) => (color ? color.toUpperCase() : null);

/** 색 이름 + 은/는 (받침이 있으면 은) */
export const colorTopic = (color: string) => {
  const name = colorName(color);
  const code = name.charCodeAt(name.length - 1) - 0xac00;
  const hasFinal = code >= 0 && code <= 11171 && code % 28 !== 0;
  return `${name}${hasFinal ? '은' : '는'}`;
};

export const colorName = (color: string) => COLOR_PALETTE.find((c) => c.value === normalize(color))?.name ?? color;

/**
 * 화면에 쓸 나·상대 색. 정하지 않은 쪽은 파랑(나)·주황(상대)이 기본이고,
 * 두 사람이 같은 색으로 보이지 않게 겹치면 상대를 다른 기본색으로 보여준다.
 */
export const resolveColors = (myColor: string | null | undefined, partnerColor: string | null | undefined) => {
  const mine = normalize(myColor);
  const theirs = normalize(partnerColor);
  const me = mine ?? (theirs === BLUE ? ORANGE : BLUE);
  const fallback = me === ORANGE ? BLUE : ORANGE;
  const partner = theirs && theirs !== me ? theirs : fallback;
  return { me, partner };
};

export const isSameColor = (a: string | null | undefined, b: string | null | undefined) => normalize(a) !== null && normalize(a) === normalize(b);
