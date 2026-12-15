import { colorName, colorTopic, isSameColor, resolveColors } from '@/shared/constants/colors';

const BLUE = '#2F5BD3';
const ORANGE = '#D9661F';
const GREEN = '#1F8A5B';

describe('resolveColors', () => {
  it('둘 다 정하지 않았으면 나는 파랑, 상대는 주황', () => {
    expect(resolveColors(null, null)).toEqual({ me: BLUE, partner: ORANGE });
  });

  it('고른 색은 그대로 쓴다 (소문자도 대문자로)', () => {
    expect(resolveColors('#1f8a5b', '#7a4fd3')).toEqual({ me: GREEN, partner: '#7A4FD3' });
  });

  it('상대가 파랑을 골랐으면 내 기본은 주황', () => {
    expect(resolveColors(null, BLUE)).toEqual({ me: ORANGE, partner: BLUE });
  });

  it('내가 주황이면 상대 기본은 파랑', () => {
    expect(resolveColors(ORANGE, null)).toEqual({ me: ORANGE, partner: BLUE });
  });

  it('연결 전에 같은 색을 골랐으면 상대를 다른 기본색으로 보여준다', () => {
    expect(resolveColors(GREEN, GREEN)).toEqual({ me: GREEN, partner: ORANGE });
  });
});

describe('colorName / isSameColor', () => {
  it('팔레트 이름과 대소문자 무관 비교', () => {
    expect(colorName('#1f8a5b')).toBe('초록');
    expect(colorTopic('#1F8A5B')).toBe('초록은');
    expect(colorTopic('#7A4FD3')).toBe('보라는');
    expect(isSameColor('#1f8a5b', GREEN)).toBe(true);
    expect(isSameColor(null, null)).toBe(false);
  });
});
