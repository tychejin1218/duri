export type AuthProvider = 'KAKAO' | 'GOOGLE' | 'APPLE' | 'DEV';

/** GET /users/me 응답 (duri-api UserDto.UserResponse) */
export interface User {
  id: number;
  nickname: string;
  email: string | null;
  profileImageUrl: string | null;
  provider: AuthProvider;
  birthday: string | null;
  timezone: string;
  color: string | null;
}
