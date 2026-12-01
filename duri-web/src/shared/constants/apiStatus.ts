/**
 * BE ApiStatus enum 이름 (duri-api/src/main/java/com/duri/common/type/ApiStatus.java).
 * FE 가 코드로 분기해야 하는 것만 둔다. BE 에서 이름을 바꾸면 여기도 바꾼다.
 */
export const API_STATUS = {
  OK: 'OK',
  AUTH_UNAUTHORIZED: 'AUTH_UNAUTHORIZED',
  PERMISSION_FORBIDDEN: 'PERMISSION_FORBIDDEN',
  RESOURCE_CONFLICT: 'RESOURCE_CONFLICT',
} as const;

export type ApiStatus = (typeof API_STATUS)[keyof typeof API_STATUS];
