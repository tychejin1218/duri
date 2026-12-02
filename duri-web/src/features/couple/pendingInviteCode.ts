/**
 * 공유 링크(/couple/join?code=)로 들어온 초대 코드를 로그인하는 동안 보관한다.
 * 소셜 로그인은 페이지를 떠났다 돌아오므로 메모리 대신 sessionStorage 를 쓴다 (탭을 닫으면 사라진다).
 */
const KEY = 'duri:pending-invite-code';

export const savePendingInviteCode = (code: string) => {
  try {
    sessionStorage.setItem(KEY, code);
  } catch {
    // 저장소를 쓸 수 없으면(사생활 보호 모드 등) 코드를 직접 입력하면 된다
  }
};

/** 꺼내면서 지운다 */
export const takePendingInviteCode = (): string | null => {
  try {
    const code = sessionStorage.getItem(KEY);
    sessionStorage.removeItem(KEY);
    return code;
  } catch {
    return null;
  }
};
