# QA 결과 20261214-anniversary (기념일)

시나리오: [docs/qa/scenarios.md](../../docs/qa/scenarios.md) QA-ANNIV-01 ~ 05. ego lite, 화면 390×844(모바일 에뮬레이션). A 는 브라우저, B 는 API(curl).

| ID | 결과 | 비고 |
| --- | --- | --- |
| QA-ANNIV-01 | PASS | 목록 6개: B 생일 12/25 D-11, 100일 3/3 D-79, A 생일 3/20 D-96, 200일 6/11, 300일 9/19, 1주년 11/24 D-345. 홈에는 앞의 2개만 ([01](01-home.png), [02](02-anniversary-tab.png)) |
| QA-ANNIV-02 | PASS | "첫 여행" 12/20 매년 반복 저장 → 목록 맨 위 D-6, 이 줄만 `/anniversaries/1/edit` 링크 ([03](03-add-form.png), [04](04-after-add.png)) |
| QA-ANNIV-03 | PASS (수정 후) | B 의 수정 200("첫 제주 여행", 12/24). 없는 번호 404 `ANNIVERSARY_NOT_FOUND`, 400일 초과 400 `ANNIVERSARY_RANGE_INVALID`. 매년 반복 값이 빠진 요청의 오류 코드 문제 발견 → 수정. 아래 문제 1 |
| QA-ANNIV-04 | PASS | 12/24 칸 "12월 24일, 기념일, 일정 3개", 12/25 칸 "12월 25일, 기념일". 속 빈 점이 일정 점 앞에, 선택한 날 목록 맨 위에 "첫 제주 여행 D-10" ([05](05-calendar.png)) |
| QA-ANNIV-05 | PASS | 수정 화면 값 "첫 제주 여행"·2026-12-24·반복 켬, 확인 대화상자 문구 일치, 삭제 후 목록 6개 ([06](06-edit-form.png), [07](07-delete-confirm.png), [08](08-after-delete.png)) |

## 발견한 문제와 조치

### 1. 매년 반복 값이 없으면 "읽을 수 없는 요청" 오류 (QA-ANNIV-03, 수정함)
- 증상: `repeatYearly` 를 빼고 보내면 검증 오류가 아니라 `VALIDATION_MESSAGE_NOT_READABLE` 이 왔다.
- 원인: 요청 DTO 의 `repeatYearly` 가 기본형 `boolean` 이라 값이 없으면 JSON 변환 단계에서 실패했다.
- 조치: `@NotNull Boolean` 으로 바꿨다. 재확인 결과 400 `VALIDATION_METHOD_ARGUMENT_INVALID`. 컨트롤러 테스트에 두 경우(이름 공백, 반복 값 없음)를 추가했다. 화면은 항상 값을 보내므로 사용자 영향은 없었다.

## 참고 사항

1. **포트:** dbank 가 9091 을 쓰고 있어 Duri 백엔드를 9092 로 띄우고 Vite 프록시만 `API_PROXY_TARGET=http://localhost:9092` 로 돌렸다. 설정 파일은 바꾸지 않았다.
2. **화면 크기:** 페이지를 옮기면 390px 에뮬레이션이 풀려 스크린샷 전에 다시 적용했다.
3. **실행 후 상태:** B 생일 1996-12-25 를 넣었고 그대로 둔다. 직접 추가한 기념일은 삭제해 남아 있지 않다. ego lite 는 A 로그인 상태에서 닫았다.

## 실행 환경

- BE: http://localhost:9092/api (bootRun, local 프로파일, Flyway V4 적용), FE: http://localhost:5173 (프록시 → 9092)
