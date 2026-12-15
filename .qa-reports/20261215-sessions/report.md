# QA 결과 20261215-sessions (다른 기기 동시 로그인)

시나리오: [docs/qa/scenarios.md](../../docs/qa/scenarios.md) QA-SESSION-01 ~ 04. ego lite, 화면 390×844(모바일 에뮬레이션). 브라우저는 개발 계정 A(Chrome · macOS), 다른 기기는 curl 로 User-Agent 를 바꿔 같은 A 로 로그인. 백엔드 9092.

| ID | 결과 | 비고 |
| --- | --- | --- |
| QA-SESSION-01 | PASS | curl 로그인 뒤에도 브라우저 로그인 유지. 마이 행 "로그인된 기기 2대". 목록: "Chrome · macOS · 이 기기 · 지금 사용 중", "Safari · iOS · 방금 사용" ([01](01-devices-two.png)). 로그아웃 버튼 77×44 |
| QA-SESSION-02 | PASS | 확인 창 ([02](02-logout-confirm.png)) → 휴대폰 행이 사라지고 모두 로그아웃 버튼도 사라짐 ([03](03-after-logout.png)). 휴대폰 `/users/me` 401, `/auth/refresh` 401 `AUTH_REFRESH_TOKEN_INVALID` |
| QA-SESSION-03 | PASS | "다른 기기 2대를 로그아웃할까요?" ([04](04-others-confirm.png)) → 브라우저만 남음. iPhone·Galaxy 둘 다 401. 기기 이름 "Samsung Internet · Android" |
| QA-SESSION-04 | PASS | 휴대폰이 `DELETE /auth/sessions`(200) → 브라우저에서 캘린더 탭을 누르자 `/login`으로 이동 ([05](05-kicked-to-login.png)) |

## 발견한 문제와 조치

- 다른 기기 행의 보조 줄("방금 사용 · 2026년 12월 15일 로그인")이 390px 에서 두 줄로 넘쳤다. 올해 날짜는 연도를 빼도록(`loginDateLabel`) 고치고 단위 테스트를 더했다. 고친 뒤 두 행 모두 한 줄(19px)인 것을 확인했다.

## 참고 사항

- 확인 중 curl 로 리프레시를 호출하면서 새 쿠키를 저장하지 않아, 서버에는 회전된 토큰을 가진 휴대폰 세션이 남았다. 기능 문제는 아니고(그 기기는 이전 토큰을 다시 쓰면 재사용 감지로 그 세션만 끊긴다) 남은 세션은 API 로 지운 뒤 다시 확인했다.
- 이미 열려 있는 WebSocket 연결은 세션을 지워도 바로 끊지 않는다(인증은 CONNECT 때만 확인). 그 연결로는 "무엇이 바뀌었는지" 알림만 오고, 화면이 다시 불러오는 요청은 401 이 되어 로그인 화면으로 간다.
- 끝난 뒤 다른 기기 세션은 모두 로그아웃했고, 브라우저는 A 로 다시 로그인해 둔 상태다(기기 1대).
