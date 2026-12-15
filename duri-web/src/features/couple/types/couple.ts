/** POST /couples/invites 응답 */
export interface Invite {
  code: string;
  /** UTC ISO 시각 */
  expiresAt: string;
}

export interface Partner {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
  birthday: string | null;
  /** 일정 색 #RRGGBB (정하지 않았으면 null) */
  color: string | null;
}

/** GET /couples/me 응답 (duri-api CoupleDto.CoupleResponse) */
export interface Couple {
  id: number;
  partner: Partner;
  /** 사귄 날 YYYY-MM-DD */
  startedOn: string | null;
  /** 사귄 날이 1일인 D-day */
  dday: number | null;
  connectedAt: string;
}
