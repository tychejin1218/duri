# QA 결과 20261215-settings (색·시간대 설정)

시나리오: [docs/qa/scenarios.md](../../docs/qa/scenarios.md) QA-SETTINGS-01 ~ 04. ego lite, 화면 390×844(모바일 에뮬레이션), 기기 시간대 Asia/Seoul. A 는 브라우저, B 는 API(스크립트의 fetch). 백엔드 9092.

| ID | 결과 | 비고 |
| --- | --- | --- |
| QA-SETTINGS-01 | PASS | 처음엔 파랑 선택, 막힌 색 없음 ([01](01-settings.png)). 초록 저장 → 마이로 이동, `--color-me` `#1F8A5B`, 캘린더 내 일정 블록 초록 톤 ([02](02-week-green.png)) |
| QA-SETTINGS-02 | PASS | B 가 보라 선택(200) → A 화면 `--color-partner` `#D9661F` → `#7A4FD3`, 새로고침 없음 ([03](03-partner-purple.png)) |
| QA-SETTINGS-03 | PASS | B 가 초록 → 409 `USER_COLOR_TAKEN`, `#123456` → 400 `USER_COLOR_INVALID`. A 설정에서 "보라 (상대 색)" 비활성, "보라는 상대가 쓰고 있어요" ([04](04-partner-taken.png)) |
| QA-SETTINGS-04 | PASS | Asia/Tokyo 저장 → 마이 행 "일정 색 · Asia/Tokyo · 기기와 달라요" ([05](05-my-row-mismatch.png)), 설정 안내 ([06](06-timezone-notice.png)). "이 기기 시간대로" 저장 → "일정 색 · Asia/Seoul". 견본 44×44 |

## 발견한 문제와 조치

- 상대 색 안내 문구가 색 이름과 관계없이 "은"을 붙였다(보라은). 받침에 따라 은/는을 고르도록 고치고(`colorTopic`) 단위 테스트를 더했다. 고친 뒤 "보라는 상대가 쓰고 있어요"를 화면에서 확인했다.

## 참고 사항

- QA 를 시작할 때 브라우저의 A 로그인이 끝나 있어 개발 계정 A 로 다시 로그인했다.
- 끝난 뒤 로컬 DB 에서 A·B 의 색을 원래대로(정하지 않음, NULL) 되돌렸다. API 로는 색을 비울 수 없어 DB 로 되돌렸다. 시간대는 둘 다 Asia/Seoul.
