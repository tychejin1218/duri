export type AuthProvider = 'KAKAO' | 'GOOGLE' | 'APPLE' | 'DEV';

/** GET /users/me 응답 (duri-api UserDto.UserResponse) */
export interface User {
  id: number;
  nickname: string;
  email: string | null;
  profileImageUrl: string | null;
  provider: AuthProvider;
  /** 양력 날짜 */
  birthday: string | null;
  /** 생일을 음력으로 챙기는지 */
  birthdayLunar: boolean;
  timezone: string;
  color: string | null;
}
