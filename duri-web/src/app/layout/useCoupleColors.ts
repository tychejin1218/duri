import { useEffect } from 'react';
import { useMyCouple } from '@/features/couple/hooks/useMyCouple';
import { useMe } from '@/features/user/hooks/useMe';
import { resolveColors } from '@/shared/constants/colors';

/**
 * 두 사람이 고른 일정 색을 루트 CSS 변수(--color-me, --color-partner)에 넣는다.
 * text-me, bg-partner/10 같은 토큰 클래스가 그대로 이 색을 따른다. 화면을 떠나면 기본값으로 돌린다.
 */
export const useCoupleColors = () => {
  const { data: me } = useMe();
  const { data: couple } = useMyCouple();
  const { me: myColor, partner: partnerColor } = resolveColors(me?.color, couple?.partner.color);

  useEffect(() => {
    const root = document.documentElement.style;
    root.setProperty('--color-me', myColor);
    root.setProperty('--color-partner', partnerColor);
    return () => {
      root.removeProperty('--color-me');
      root.removeProperty('--color-partner');
    };
  }, [myColor, partnerColor]);
};
