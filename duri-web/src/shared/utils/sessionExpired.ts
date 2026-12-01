/**
 * 세션 만료 처리
 * instance.ts 는 컴포넌트 밖이라 라우터 훅을 쓸 수 없어, 라우터가 이동 함수를 등록해 둔다.
 * 전체 새로고침(window.location) 대신 라우터 이동을 써서 메모리 상태를 불필요하게 날리지 않는다.
 */
type SessionExpiredHandler = () => void;

let handler: SessionExpiredHandler | null = null;

export const registerSessionExpiredHandler = (next: SessionExpiredHandler) => {
  handler = next;
};

export const handleSessionExpired = () => {
  handler?.();
};
