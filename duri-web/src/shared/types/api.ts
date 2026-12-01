/** BE 성공 응답 (BaseResponse). 실제 값은 data 에 있다 */
export interface ApiResponse<T> {
  statusCode: string;
  message: string;
  data: T;
}

/** BE 페이지 응답 (PageResponse) */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

/** BE 실패 응답 (ErrorResponse). statusCode 는 BE ApiStatus enum 이름 */
export interface ErrorResponse {
  statusCode: string;
  message: string;
  method: string;
  path: string;
  timestamp: string;
}

/** instance.ts 가 reject 하는 오류. BE 본문에 HTTP 상태를 붙인다 (4xx/5xx 구분용) */
export interface ApiError extends ErrorResponse {
  httpStatus: number;
}
