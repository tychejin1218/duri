# API 명세

요청·응답 필드의 정확한 모양은 **Swagger가 기준**이다. 코드에서 만들어지므로 늘 최신이다. 이 문서는 전체 목록과 권한, 오류 코드를 한눈에 보기 위한 요약이다.

## Swagger 보기

1. 백엔드를 local 프로필로 띄운다(`cd duri-api && ./gradlew bootRun`).
2. `http://localhost:9091/api/swagger-ui.html`을 연다. 원본 JSON은 `/api/api-docs/{그룹 이름}`이다.
3. 오른쪽 위 그룹 선택에서 인증·사용자·커플·일정·댓글·기념일·공휴일·위시리스트 중 하나를 고른다.
4. 인증이 필요한 API는 **Authorize**에 액세스 토큰을 넣는다. 토큰은 개발용 로그인으로 받는다.

```bash
curl -s -X POST localhost:9091/api/auth/dev-login -H 'Content-Type: application/json' -d '{"account":"A"}'
```

- Swagger는 local·dev·stg에서만 켜고 prd에서는 끈다.
- 설명은 컨트롤러 옆의 `*ControllerDocs` 인터페이스에, 필드 설명은 DTO의 `@Schema`에 있다. API를 바꾸면 이 둘을 같이 고친다.

## 공통

- **기본 경로:** `/api` (서버 context-path). 아래 경로는 모두 그 뒤에 붙는다.
- **인증:** `Authorization: Bearer {액세스 토큰}`. 토큰의 세션(`sid`)이 로그아웃됐으면 유효 기간이 남아도 401이다. 공개 경로는 `/health`, `/auth/refresh`, `/auth/logout`, `/auth/dev-login`, 소셜 로그인 경로, Swagger뿐이다.
- **시각:** 요청·응답 모두 UTC ISO-8601(`2026-12-24T10:00:00Z`). 날짜만 있는 값은 `2026-12-24`.
- **성공 응답:** `{ "statusCode": "OK", "message": "성공", "data": ... }`
- **실패 응답:** `{ "statusCode": "EVENT_NOT_FOUND", "message": "...", "method": "GET", "path": "/api/events/9", "timestamp": "20261215120000" }`
- `statusCode`는 서버 `ApiStatus` 이름이고 프론트(`shared/constants/apiStatus.ts`)와의 약속이다. 프론트는 HTTP 상태가 아니라 이 이름으로 분기한다.
- **커플 필요:** 일정·댓글·기념일·위시리스트 API는 연결된 커플이 있어야 한다. 없으면 404 `COUPLE_NOT_FOUND`.

## 엔드포인트

### 인증 (`auth/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /oauth2/authorization/{kakao\|google} | 소셜 로그인 시작. 끝나면 리프레시 쿠키를 심고 FE `/auth/callback`으로 리다이렉트 | |
| POST | /auth/refresh | 쿠키의 리프레시 토큰으로 액세스 토큰 발급. 리프레시 토큰도 교체 | 401 `AUTH_REFRESH_TOKEN_INVALID` |
| POST | /auth/logout | 이 기기 세션만 끝내고 액세스 토큰 차단. 항상 성공 | |
| GET | /auth/sessions | 로그인된 기기 목록(기기 이름, 휴대폰 여부, 로그인·마지막 사용 시각, 이 기기). 이 기기 먼저 | |
| DELETE | /auth/sessions/{id} | 그 기기 로그아웃. 그 기기는 다음 요청부터 401 | 404 `AUTH_SESSION_NOT_FOUND` |
| DELETE | /auth/sessions | 이 기기를 빼고 모두 로그아웃 | |
| POST | /auth/dev-login | 개발 계정 A/B 로그인. **local 프로필에서만** | |

### 사용자 (`user/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /users/me | 내 정보 | |
| PATCH | /users/me | 닉네임·생일(`birthday` 양력 날짜, `birthdayLunar` 음력 여부)·색·시간대 중 보낸 값만 수정. 상대에게 `PARTNER_UPDATED` | 400 `USER_COLOR_INVALID`, 409 `USER_COLOR_TAKEN`, 400 `VALIDATION_TIMEZONE_INVALID` |

### 커플 (`couple/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| POST | /couples/invites | 초대 코드 발급(쓸 수 있는 내 코드가 있으면 그것) | 409 `COUPLE_ALREADY_CONNECTED` |
| POST | /couples/invites/{code}/accept | 코드로 연결. 30일 안의 같은 상대면 복구 | 404 `COUPLE_INVITE_NOT_FOUND`, 400 `COUPLE_INVITE_EXPIRED`·`COUPLE_INVITE_SELF`, 409 `COUPLE_ALREADY_CONNECTED`, 429 `COUPLE_INVITE_ATTEMPT_LIMIT_EXCEEDED` |
| GET | /couples/me | 상대(닉네임·사진·생일·색), 사귄 날, D-day. 없으면 `data: null` | |
| PATCH | /couples/me | 사귄 날 수정(오늘 이후 불가) | 400 `VALIDATION_INVALID_REQUEST` |
| DELETE | /couples/me | 연결 해제. 30일 뒤 데이터 삭제 | 404 `COUPLE_NOT_FOUND` |

### 일정 (`event/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /events?from=&to= | 기간과 겹치는 일정(최대 62일). 반복은 회차로 펼침. 상대 PRIVATE 제외, BUSY는 시간만 | 400 `EVENT_RANGE_INVALID` |
| POST | /events | 생성. 시간 일정은 `startAt`·`endAt`, 종일은 `startDate`·`endDate`(끝 포함), 반복은 `repeat` | 400 `EVENT_TIME_INVALID`·`EVENT_REPEAT_INVALID` |
| GET | /events/{id}?occurrence= | 상세. 반복이면 그 회차(없으면 첫 회차) | 404 `EVENT_NOT_FOUND`·`EVENT_OCCURRENCE_NOT_FOUND` |
| PATCH | /events/{id}?scope=&occurrence= | 수정. 본문에 전체 값과 `version`. `scope`는 `THIS`·`FOLLOWING`·`ALL`(기본 ALL, 반복만) | 409 `RESOURCE_CONFLICT`, 403 `EVENT_FORBIDDEN`, 400 `EVENT_SCOPE_INVALID` |
| DELETE | /events/{id}?scope=&occurrence= | 삭제(논리). 반복은 범위별. 버전은 확인하지 않는다 | 403 `EVENT_FORBIDDEN`, 404 `EVENT_NOT_FOUND` |

권한: 상대는 `SHARED` 일정만 고치고 지울 수 있으며 공개 범위는 못 바꾼다. 상대의 `PRIVATE` 일정은 어떤 요청이든 404다. 자세한 표는 [flows.md 3장](flows.md#3-공개-범위-필터).

### 댓글 (`comment/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /events/{eventId}/comments?occurrence= | 오래된 순. 반복이면 그 회차의 댓글 | 403 `COMMENT_FORBIDDEN`(상대 BUSY), 404 `EVENT_NOT_FOUND`(상대 PRIVATE) |
| POST | /events/{eventId}/comments?occurrence= | 작성(1~1000자) | 위와 같음 |
| PATCH | /comments/{id} | 수정(작성자만) | 403 `COMMENT_FORBIDDEN`, 404 `COMMENT_NOT_FOUND` |
| DELETE | /comments/{id} | 삭제(작성자만, 논리) | 403 `COMMENT_FORBIDDEN`, 404 `COMMENT_NOT_FOUND` |

### 기념일 (`anniversary/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /anniversaries?from=&to= | 기간 안의 기념일(자동 100일·주년 + 생일 + 직접), 날짜순, `daysLeft` 포함. 음력이면 `lunarDate`(음력 월·일)도 있다. 날짜 둘 다 포함, 최대 400일 | 400 `ANNIVERSARY_RANGE_INVALID` |
| GET | /anniversaries/{id} | 직접 추가한 기념일 | 404 `ANNIVERSARY_NOT_FOUND` |
| POST | /anniversaries | 추가(`title`, `date`, `lunar`, `repeatYearly`). 음력이어도 `date`는 양력 날짜 | 400 `VALIDATION_*` |
| PATCH | /anniversaries/{id} | 수정(두 사람 모두 가능) | 404 `ANNIVERSARY_NOT_FOUND` |
| DELETE | /anniversaries/{id} | 삭제(논리) | 404 `ANNIVERSARY_NOT_FOUND` |
| GET | /lunar/years/{year} | 그 음력 해의 달 목록(`month`, `leap`, `days`, `startDate`). 음력 입력 화면용, 1900~2100년 | 400 `VALIDATION_INVALID_REQUEST` |

### 공휴일 (`holiday/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /holidays?from=&to= | 기간 안의 한국 공휴일(`date`, `name`), 날짜순. 대체공휴일·선거일·임시공휴일 포함, 같은 날 둘이면 항목도 둘. 날짜 둘 다 포함, 최대 400일. 2014~2100년 밖의 해는 빈 목록 | 400 `VALIDATION_INVALID_REQUEST` |

### 위시리스트 (`wish/`)

| Method | Path | 설명 | 주요 오류 |
| --- | --- | --- | --- |
| GET | /wishes | 전체 목록. 가고 싶은 곳(최근에 추가한 순) 다음에 다녀온 곳(최근에 다녀온 순). `event`는 연결된 일정(`id`, `allDay`, `startAt`, `startDate`)이고, 없거나 지워졌거나 상대의 바쁨·비공개 일정이면 null | |
| GET | /wishes/{id} | 항목 하나 | 404 `WISH_NOT_FOUND` |
| POST | /wishes | 추가(`title`, `place`, `url`, `memo`). 빈 값은 null로 저장. `url`은 `http://`·`https://`만 | 400 `VALIDATION_*` |
| PATCH | /wishes/{id} | 수정(두 사람 모두 가능) | 404 `WISH_NOT_FOUND` |
| PATCH | /wishes/{id}/done | 다녀옴 체크·해제(`done`) | 404 `WISH_NOT_FOUND` |
| DELETE | /wishes/{id} | 삭제(논리). 연결된 일정은 그대로 둔다 | 404 `WISH_NOT_FOUND` |
| POST | /wishes/{id}/event | 일정을 만들고 항목에 연결. 요청·응답은 `POST /events`와 같다. 이미 연결된 일정이 있으면 새 일정으로 바뀐다 | 404 `WISH_NOT_FOUND`, 일정 생성 오류(`EVENT_*`) |

### 실시간 (WebSocket)

| 항목 | 값 |
| --- | --- |
| 엔드포인트 | `ws(s)://{호스트}/api/ws` (STOMP, SockJS 없음) |
| 인증 | CONNECT 프레임 헤더 `Authorization: Bearer {액세스 토큰}` |
| 구독 | `/user/queue/changes` 하나만 허용. 클라이언트 SEND는 거부 |
| 하트비트 | 10초 |
| 메시지 | `{ "type": "EVENT_UPDATED", "eventId": 12, "actorId": 4 }` (`commentId`는 댓글만) |

메시지 종류와 받는 사람은 [spec.md 6장 "WebSocket 메시지"](spec.md#6-api)와 [flows.md 5장](flows.md#5-실시간-반영)에 있다.

## 오류 코드 (`ApiStatus`)

| 코드 | HTTP | 언제 |
| --- | --- | --- |
| `AUTH_UNAUTHORIZED` | 401 | 액세스 토큰 없음·만료·차단 |
| `AUTH_REFRESH_TOKEN_INVALID` | 401 | 리프레시 토큰 없음·만료·재사용 감지·다른 기기에서 로그아웃시킴. 다시 로그인 |
| `AUTH_SESSION_NOT_FOUND` | 404 | 없거나 이미 끝난 세션(기기)을 로그아웃 |
| `PERMISSION_FORBIDDEN` | 403 | 권한 없음(공통) |
| `USER_NOT_FOUND` | 404 | 사용자 없음 |
| `USER_COLOR_INVALID` | 400 | 팔레트 밖의 색 |
| `USER_COLOR_TAKEN` | 409 | 상대가 쓰는 색 |
| `COUPLE_NOT_FOUND` | 404 | 연결된 커플 없음 |
| `COUPLE_ALREADY_CONNECTED` | 409 | 이미 커플 있음(나 또는 상대) |
| `COUPLE_INVITE_NOT_FOUND` | 404 | 없는 코드 |
| `COUPLE_INVITE_EXPIRED` | 400 | 만료됐거나 쓴 코드 |
| `COUPLE_INVITE_SELF` | 400 | 내 코드 입력 |
| `COUPLE_INVITE_ATTEMPT_LIMIT_EXCEEDED` | 429 | 1시간에 10번 넘게 실패 |
| `EVENT_NOT_FOUND` | 404 | 없는 일정, 또는 상대의 비공개 일정 |
| `EVENT_FORBIDDEN` | 403 | 상대의 SHARED 아닌 일정 수정·삭제, 상대가 공개 범위 변경 |
| `EVENT_TIME_INVALID` | 400 | 끝이 시작보다 앞섬 |
| `EVENT_RANGE_INVALID` | 400 | 조회 기간이 0 이하이거나 62일 초과 |
| `EVENT_OCCURRENCE_NOT_FOUND` | 404 | 반복 일정에 그 회차가 없음 |
| `EVENT_SCOPE_INVALID` | 400 | "이 일정만"으로 반복 규칙·공개 범위 변경 |
| `EVENT_REPEAT_INVALID` | 400 | 반복 종료 날짜가 시작보다 앞섬 |
| `COMMENT_NOT_FOUND` | 404 | 없는 댓글 |
| `COMMENT_FORBIDDEN` | 403 | 상대 바쁨 일정의 댓글, 남의 댓글 수정·삭제 |
| `ANNIVERSARY_NOT_FOUND` | 404 | 없는 기념일 |
| `ANNIVERSARY_RANGE_INVALID` | 400 | 조회 기간이 400일 초과 |
| `WISH_NOT_FOUND` | 404 | 없는 위시 항목(다른 커플의 항목 포함) |
| `RESOURCE_CONFLICT` | 409 | `version`이 다름(동시 수정) |
| `RESOURCE_DUPLICATED` | 409 | 중복 요청(공통) |
| `RESOURCE_NOT_FOUND` | 404 | 없는 자원(공통) |
| `VALIDATION_INVALID_REQUEST` | 400 | 요청 값이 규칙에 어긋남(사귄 날이 미래 등) |
| `VALIDATION_METHOD_ARGUMENT_INVALID` | 400 | 본문 필드 검증 실패(`@Valid`) |
| `VALIDATION_PARAMETER_MISSING` | 400 | 필수 쿼리 파라미터 없음 |
| `VALIDATION_CONSTRAINT_VIOLATED` | 400 | 파라미터 제약 위반 |
| `VALIDATION_PARAMETER_TYPE_MISMATCH` | 400 | 파라미터 형식 오류(날짜·enum 등) |
| `VALIDATION_TIMEZONE_INVALID` | 400 | 없는 시간대 이름 |
| `VALIDATION_MESSAGE_NOT_READABLE` | 400 | 본문 JSON을 읽을 수 없음 |
| `SYSTEM_NO_HANDLER_FOUND` | 404 | 없는 URL |
| `SYSTEM_METHOD_NOT_SUPPORTED` | 405 | 지원하지 않는 메서드 |
| `SYSTEM_MEDIA_TYPE_NOT_SUPPORTED` | 415 | 지원하지 않는 Content-Type |
| `SYSTEM_CUSTOM_EXCEPTION` | 400 | 기타 처리된 오류 |
| `SYSTEM_INTERNAL_ERROR` | 500 | 예상하지 못한 오류 |

새 코드를 추가하거나 이름을 바꾸면 `ApiStatus.java`, `apiStatus.ts`, 이 표를 함께 고친다.
