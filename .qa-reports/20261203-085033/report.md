# QA 결과 20261203-085033

시나리오: [docs/qa/scenarios.md](../../docs/qa/scenarios.md). ego lite, 화면 390×844(모바일 에뮬레이션).

| ID | 결과 | 비고 |
| --- | --- | --- |
| QA-AUTH-01 | PASS | `/`, `/my`, `/couple/connect` 모두 `/login`, 버튼 4개 표시 |
| QA-AUTH-02 | PASS | 로그인 후 `/couple/connect`, 새로고침 후 유지. `duri_refresh` 는 JS 에서 안 보임(httpOnly), Redis 리프레시 키 존재 |
| QA-AUTH-03 | PASS | 로그아웃 → `/login`, `/my` 재진입도 `/login`. 리프레시 키 삭제, 액세스 토큰 차단 키 0 → 1 |
| QA-AUTH-04 | PASS | `?error=oauth` 에 "로그인하지 못했어요. 다시 시도해주세요." |
| QA-AUTH-05 | PASS | 카카오 로그인 → `/couple/connect` → 로그아웃 정상. KAKAO 행 1개 유지 |
| QA-AUTH-06 | PASS | 구글 로그인 → `/couple/connect` → 로그아웃 정상. GOOGLE 행 1개 유지 |
| QA-COUPLE-01 | PASS | 커플 없으면 `/`, `/calendar`, `/my` 모두 연결 화면, 탭바 없음 |
| QA-COUPLE-02 | PASS | 코드 `8PAC7P`(허용 문자만), "23시간 59분 남음", 새로고침 후 같은 코드 |
| QA-COUPLE-03 | PASS | `abc`→`ABC` 버튼 비활성, `zz zz zz`→`ZZZZZZ` "초대 코드를 찾을 수 없습니다…", 내 코드 "내 초대 코드는 입력할 수 없습니다." 실패 카운터 1(내 코드는 미포함) |
| QA-COUPLE-04 | PASS | B 가 소문자로 수락 → A 화면 새로고침 없이 홈 전환. 이름 색 나 `rgb(47,91,211)`, 상대 `rgb(217,102,31)`. 아래 참고 1 |
| QA-COUPLE-05 | PASS | 홈 입력 → D+100, 마이 탭 "2026년 8월 26일" → 9일 전으로 수정 → 홈 D+10, B 조회 dday 10, 내일 날짜 400, 날짜 입력 `max` 오늘 |
| QA-COUPLE-06 | PASS | 대화상자 문구·취소 정상, 해제 → 연결 화면, B 조회 null, DB DISCONNECTED·active 컬럼 NULL, B 코드로 재연결 → 같은 커플 id, D+10 복구 |
| QA-COUPLE-07 | PASS | 로그아웃 상태에서 `/couple/join?code=소문자` → `/login` → 로그인 후 입력칸에 대문자 코드 → 연결 → 홈 |
| QA-PROFILE-01 | PASS | 공백 닉네임은 저장 비활성, "QA 민수"·1995-03-20 저장 → 마이·홈 반영, B 의 partner 에도 반영. 원래 닉네임으로 복구 |
| QA-UI-01 | PASS (수정 후) | 처음에는 44px 버튼이 41px 로 측정됨 → 수정 후 재확인 통과. 아래 참고 2 |
| QA-ACCESS-01 | PASS | `http://<맥 IP>:5173` (보안 연결 아님) 에서 로그인·연결 화면 정상, "코드 복사" → "코드를 복사했어요." |

## 발견한 문제와 조치

### 1. 터치 영역이 44px 보다 작음 (QA-UI-01, 수정함)
- 증상: `h-11`(44px) 버튼·링크가 41px 로 측정됨 (마이 탭 "수정"·"연결 해제", 프로필 수정의 뒤로 버튼).
- 원인: `duri-web/src/index.css` 가 `html` 에도 글자 크기 15px 을 줘서 rem 기준이 16px → 15px 로 줄었다. rem 으로 정한 모든 크기가 15/16 로 작아졌다.
- 조치: `html` 은 기본 16px 로 두고 본문 15px 은 `body` 에만 준다. 재확인 결과 root 16px, body 15px, 44px 미만 터치 대상 0개.

## 참고 사항

1. **QA-COUPLE-04 데이터 준비:** 준비 단계에서 A·B 커플을 "해제"만 했더니, 30일 안 재연결 규칙대로 이전 사귄 날이 복구돼 "사귄 날을 입력해 주세요" 대신 D+100 이 나왔다. 동작은 맞고 시나리오 준비가 부족했다. 첫 입력 화면은 DB 에서 `started_on` 을 비우고 QA-COUPLE-05 에서 확인했다. 시나리오 문서의 데이터 준비를 "이전 A·B 커플 행 삭제"로 고쳤다.
2. **ego lite 날짜 입력:** `page.fill` 로는 React 가 관리하는 `type=date` 값이 바뀌지 않아(저장 버튼 비활성 유지) input 이벤트를 직접 보내 입력했다. 화면 문제가 아니라 자동화 도구 쪽 제약이다.
3. **맥 IP 변경:** 실행 중 맥 IP 가 `172.17.x.x` 에서 `192.168.137.233` 으로 바뀌어 있었다. 휴대폰 접속 주소는 그때그때 확인해야 한다.
4. **실행 후 상태:** A·B 는 다시 커플로 연결됨(사귄 날 D+10), A 닉네임 "개발 계정 A" 로 복구. ego lite 는 로그아웃 상태.

## 실행 환경

- BE: http://localhost:9091/api (bootRun, local 프로파일), FE: http://localhost:5173
- DB: MySQL 3307, Redis 6380 (docker compose)
- 계정: 개발 계정 A(브라우저, id 1), 개발 계정 B(API, id 4), 카카오(id 2), 구글(id 3)
