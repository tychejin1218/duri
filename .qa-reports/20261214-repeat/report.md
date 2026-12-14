# QA 결과 20261214-repeat (반복 일정)

시나리오: [docs/qa/scenarios.md](../../docs/qa/scenarios.md) QA-REPEAT-01 ~ 05. ego lite, 화면 390×844(모바일 에뮬레이션). A 는 브라우저, B 는 API(curl).

| ID | 결과 | 비고 |
| --- | --- | --- |
| QA-REPEAT-01 | PASS | 반복 칩·종료 날짜 입력 표시, 저장 후 12/17 캘린더. 12/17·24·31·1/7 칸에 점, 목록 줄 반복 아이콘 ([01](01-create-form.png), [02](02-calendar.png)) |
| QA-REPEAT-02 | PASS | 상세 URL `/events/8?occurrence=2026-12-24T10:00:00Z`, "매주 목요일". 대화상자 "이 일정만"(기본)·"이 일정과 이후 일정 모두"·"전체 일정". 저장 후 "20:00 – 21:00", "이 일정만 바뀜" ([03](03-detail.png), [04](04-scope-dialog.png)) |
| QA-REPEAT-03 | PASS | 12/31·1/7 "필라테스 19:00 – 20:00", 12/24 "요가 20:00 – 21:00" 유지 |
| QA-REPEAT-04 | PASS | 12/17 칸 점 사라짐([05](05-after-edits.png)). 요가 전체 삭제 후 12/31·1/7 필라테스 남음, 필라테스 전체 삭제 후 두 칸 빔([06](06-after-delete-all.png)) |
| QA-REPEAT-05 | PASS | B 목록 바쁨 회차 3개(title null, busy true, 회차마다 occurrence), 바쁨 삭제 403 `EVENT_FORBIDDEN`, B 의 이 일정만 수정 200(exception true, version 1), A 옛 버전 409 `RESOURCE_CONFLICT`, 규칙 변경 400 `EVENT_SCOPE_INVALID` |

## 발견한 문제와 조치

화면·API 에서 발견한 문제는 없다. 단위 테스트 작성 중 서머타임 테스트의 날짜를 잘못 잡은 것(2027년 미국 서머타임 시작은 3월 14일)을 고쳤고, 계산 코드는 바꾸지 않았다.

## 참고 사항

1. **포트:** dbank 가 9091 을 쓰고 있어 Duri 백엔드를 9092 로 띄우고 Vite 프록시만 `API_PROXY_TARGET=http://localhost:9092` 로 돌렸다. 설정 파일은 바꾸지 않았다.
2. **화면 크기:** 페이지를 옮기면 390px 에뮬레이션이 풀려 스크린샷 전에 다시 적용했다.
3. **실행 후 상태:** 브라우저에서 만든 요가·필라테스는 모두 지웠다. API 로 만든 A 의 "병원 치료"(바쁨, 12/21~23 매일 10:00)와 "주말 장보기"(우리 일정, 12/19 부터 매주 토 11:00, 12/26 회차는 B 가 바꿈)는 남아 있다. ego lite 는 A 로그인 상태에서 닫았다.

## 실행 환경

- BE: http://localhost:9092/api (bootRun, local 프로파일, Flyway V5 적용), FE: http://localhost:5173 (프록시 → 9092)
