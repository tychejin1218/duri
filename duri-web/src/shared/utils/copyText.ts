/**
 * 텍스트를 클립보드에 복사한다.
 * navigator.clipboard 는 HTTPS(또는 localhost)에서만 있어서, 휴대폰으로 http://<맥 IP> 에 접속하면 없다.
 * 그때는 숨긴 textarea 를 선택해 execCommand('copy') 로 복사한다.
 */
export const copyText = async (text: string): Promise<boolean> => {
  if (navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch {
      // 권한 거부 등은 아래 방식으로 다시 시도
    }
  }
  const textarea = document.createElement('textarea');
  textarea.value = text;
  textarea.setAttribute('readonly', '');
  textarea.style.position = 'fixed';
  textarea.style.opacity = '0';
  document.body.appendChild(textarea);
  textarea.select();
  try {
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    document.body.removeChild(textarea);
  }
};
