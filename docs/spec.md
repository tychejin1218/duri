# Duri (두리) — 커플 캘린더 서비스 기획서

> 원본: Claude Docs "커플 캘린더 서비스 개발 기획서" (2026-12-01 기준). 이 파일이 개발 기준 문서다. 변경 시 이 파일을 먼저 고친다.
>
> 지금 코드가 어떻게 짜여 있는지는 구현 문서를 본다: [architecture.md](architecture.md), [db.md](db.md), [flows.md](flows.md), [api.md](api.md).

## 1. 개요

연인 두 사람이 일정·기념일을 함께 관리하는 커플 전용 캘린더. TimeTree의 공유 캘린더에 커플 앱의 D-day·기념일을 더한 형태이며, 사용은 주로 휴대폰에서 일어나므로 MVP부터 **모바일 우선 PWA**로 만든다. 차별점은 "일정 공유"다.

- 프로젝트명: **Duri (두리)** — "둘이"
- 패키지: `com.duri`
- 레포: 모노레포 `duri/` (`duri-api/`, `duri-web/`)

## 2. 핵심 기능

멤버는 항상 두 명이므로 역할·권한 체계는 없다. 대신 내 일정을 상대에게 어디까지 보여줄지(공개 범위)를 둔다.

| 구분 | 기능 | 설명 |
| --- | --- | --- |
| MVP | 회원/인증 | 카카오·애플·구글 소셜 로그인, JWT 인증 |
| MVP | 커플 연결 | 초대 코드·링크로 1:1 연결, 사귄 날 입력, 연결 해제(유예 기간 후 공유 데이터 삭제) |
| MVP | 우리 일정 / 내 일정 | 둘이 함께 편집하는 공동 일정 + 각자의 개인 일정을 한 화면에, 색으로 구분 |
| MVP | 공개 범위 | 내 일정을 상대에게 전체 공개 / "바쁨"만 표시 / 비공개 |
| MVP | 일정 CRUD + 반복 | 종일/시간 일정, 장소·메모, 매일·매주·매월·매년 반복, 월·주·일 뷰 |
| MVP | 기념일·D-day | 사귄 날 기준 100일 단위·주년 자동 계산, 서로의 생일, 직접 추가, 홈 D-day |
| MVP | 공휴일 | 캘린더에 한국 공휴일·대체공휴일 표시 (3차에서 앞당김) |
| MVP | 위시리스트 | 가고 싶은 곳을 모아두고 일정으로 전환 (2차에서 앞당김) |
| MVP | 일정 댓글 + 실시간 | 일정별 댓글, 상대 변경이 새로고침 없이 반영 |
| 2차 | 알림 | 기념일·일정 리마인더, "상대가 일정을 추가했어요" (웹 푸시) |
| 2차 | 데이트 기록 | 지난 일정에 사진·한줄 후기 → 추억 타임라인 |
| 2차 | 메모/할 일 | 함께 체크하는 체크리스트 |
| 3차 | 외부 연동 | 구글 캘린더 가져오기 |
| 3차 | 네이티브 앱 | React Native, 홈 화면 D-day 위젯 |

## 3. 기술 스택

| 영역 | 선택 |
| --- | --- |
| 백엔드 | Java 25, Spring Boot 4.1 (spring-react-boilerplate 기준) |
| 인증 | Spring Security + JWT(Access/Refresh), OAuth2 Client(카카오·애플·구글) |
| 데이터 접근 | Spring Data JPA + QueryDSL |
| DB | MySQL 8.0+ (utf8mb4, Writer/Reader 분리 `LazyConnectionDataSourceProxy`) |
| 마이그레이션 | Flyway |
| 캐시/메시징 | Redis (캐시, Refresh Token, Pub/Sub) |
| 실시간 | Spring WebSocket + STOMP |
| 반복 규칙 | RFC 5545 RRULE 부분 집합(FREQ, UNTIL)을 문자열로 저장, 회차 계산은 직접 구현(`EventRecurrence`) |
| API 문서 | springdoc-openapi (Swagger UI) |
| 테스트 | JUnit 5, Mockito, Testcontainers |
| 프론트 | React 18+, TypeScript, Vite + PWA(vite-plugin-pwa) |
| UI | Tailwind CSS + shadcn/ui, lucide-react, Pretendard |
| 서버 상태 | TanStack Query |
| 클라이언트 상태 | Zustand |
| 캘린더 UI | FullCalendar (React) 또는 직접 구현 |
| 날짜 | date-fns / dayjs + 타임존 |
| WebSocket | @stomp/stompjs |
| 인프라 | Docker Compose(로컬), GitHub Actions, AWS 또는 NCP |

## 4. 아키텍처

MVP는 Spring Boot 서버 하나(모놀리식). 브라우저는 조회·변경을 REST로, 상대방의 변경 알림을 WebSocket으로 받는다.

```
React PWA (duri-web)
   │ REST /api             │ WebSocket /api/ws (STOMP)
   ▼                       ▼
Spring Boot API (duri-api) ── OAuth 제공자(카카오·애플·구글)
   │ JPA                   │ Pub/Sub · 캐시
   ▼                       ▼
MySQL                    Redis
```

실시간 이벤트는 처음부터 Redis Pub/Sub(채널 `duri:realtime`)을 거친다. 모든 서버가 구독해 자기에게 붙은 WebSocket 세션에 전달하므로 서버를 늘려도 구조가 같다.

## 5. 데이터 모델

모든 시각은 UTC로 저장(`DATETIME(6)`, 엔티티는 `Instant`, JDBC `time_zone=UTC`), 일정별 타임존을 따로 둔다.

| 테이블 | 주요 컬럼 | 비고 |
| --- | --- | --- |
| `users` | id, email, nickname, profile_image_url, birthday, birthday_lunar, provider, provider_id, timezone, color, created_at | 생일은 기념일로 자동 표시 |
| `couple` | id, user_a_id, user_b_id, started_on, status(ACTIVE/DISCONNECTED), connected_at, disconnected_at | 한 사람은 ACTIVE 커플 1개만 |
| `couple_invite` | id, inviter_id, code, expires_at, used_at | 6자리 코드, 24시간 만료 |
| `event` | id, couple_id, owner_id, visibility(SHARED/PUBLIC/BUSY/PRIVATE), title, description, location, all_day, start_at, end_at, start_date, end_date, timezone, rrule, recurrence_end_at, exception_revision, version, deleted_at | SHARED = 공동 일정. 종일 일정은 start_date·end_date(끝 포함)가 기준, start_at·end_at 은 조회용 경계. 반복 일정은 첫 회차 값을 저장하고 rrule(`FREQ=WEEKLY;UNTIL=20270301`)과 마지막 회차 끝 시각(recurrence_end_at, 종료 없음이면 NULL)을 둔다. exception_revision 은 "이 일정만" 변경에도 시리즈 version 을 올리려고 둔다 |
| `event_exception` | id, event_id, original_start_at, cancelled, title, description, location, all_day, start_at, end_at, start_date, end_date | 반복 중 특정 회차만 수정·삭제. 공개 범위·반복 규칙은 시리즈 단위 |
| `event_comment` | id, event_id, user_id, occurrence_start_at, content, created_at, updated_at, deleted_at | 반복 일정은 회차마다 따로 단다(occurrence_start_at = 회차의 원래 시작, 반복 아니면 NULL). 내용 최대 1000자 |
| `anniversary` | id, couple_id, created_by, title, date, is_lunar, repeat_yearly | 직접 추가한 기념일(CUSTOM)만 저장. AUTO(100일 단위·주년)와 BIRTHDAY 는 조회할 때 계산. 음력이어도 `date`는 처음 날의 양력 날짜이고 `is_lunar`로 구분 |
| `wish_item` | id, couple_id, created_by, title, place, url, memo, event_id, done_at, deleted_at | 커플 공유 위시 항목. `event_id`는 "일정 잡기"로 만든 일정(없으면 NULL), `done_at`은 다녀온 시각(안 갔으면 NULL) |
| `reminder` (2차) | id, target_type, target_id, user_id, minutes_before | |
| `date_log` (2차) | id, couple_id, event_id, memo, photo_urls, created_by | |

인덱스: `event(couple_id, start_at)`, `event(owner_id, start_at)`, `couple_invite(code)` 유니크, `event_exception(event_id, original_start_at)` 유니크.

ACTIVE 커플 보장: MySQL은 부분 유니크 인덱스가 없으므로 생성 컬럼으로 대체한다. `active_user_a_id = IF(status = 'ACTIVE', user_a_id, NULL)`, `active_user_b_id`도 같은 방식으로 두고 각각 UNIQUE 인덱스를 건다 (NULL은 중복 허용). 한 사람이 다른 커플의 반대편 자리에 들어가는 경우는 서비스의 트랜잭션 확인으로 막는다.

`photo_urls` 같은 목록 컬럼은 MySQL `JSON` 타입을 쓴다.

## 6. API

서버 context-path는 `/api`(포트 9091)이고 아래 경로는 그 뒤에 붙는다. 실시간은 STOMP 엔드포인트 `/api/ws`, 사용자 개인 큐 `/user/queue/changes`.

| Method | Path | 설명 |
| --- | --- | --- |
| GET | /oauth2/authorization/{provider} | 소셜 로그인 시작 (kakao, google. apple 은 추후) |
| POST | /auth/refresh, /auth/logout | 토큰 갱신·로그아웃 (리프레시 토큰은 httpOnly 쿠키) |
| POST | /auth/dev-login | 개발 계정 A/B 로그인 (local 프로파일 전용) |
| GET / DELETE | /auth/sessions, /auth/sessions/{id} | 로그인된 기기 목록 / 이 기기 빼고 모두 로그아웃 / 그 기기 로그아웃 |
| GET / PATCH | /users/me | 내 정보 / 부분 수정(닉네임·생일·생일 음력 여부·색·타임존) |
| POST | /couples/invites | 초대 코드 발급 (유효한 내 코드가 있으면 그 코드) |
| POST | /couples/invites/{code}/accept | 초대 수락 → 커플 연결 |
| GET / PATCH | /couples/me | 커플 정보(상대, 사귄 날, D-day, 없으면 data null) / 사귄 날 수정 |
| DELETE | /couples/me | 연결 해제 |
| GET | /events?from=&to= | 기간 내 일정(UTC Instant, 최대 62일, 공개 범위 적용, 반복 일정은 회차로 펼침) |
| POST | /events | 일정 생성 |
| GET | /events/{id}?occurrence= | 일정 상세 (반복 일정은 그 회차) |
| PATCH | /events/{id}?scope=THIS\|FOLLOWING\|ALL&occurrence= | 수정 (본문에 version. scope·occurrence 는 반복 일정만) |
| DELETE | /events/{id}?scope=&occurrence= | 삭제 |
| GET / POST | /events/{id}/comments?occurrence= | 댓글 목록(오래된 순) / 작성 (반복 일정은 그 회차, 없으면 첫 회차) |
| PATCH / DELETE | /comments/{id} | 댓글 수정 / 삭제 (작성자만) |
| GET | /anniversaries?from=&to= | 기간 내 기념일 회차(자동 + 생일 + 직접, 날짜 둘 다 포함, 최대 400일, `daysLeft` 포함) |
| POST / GET·PATCH·DELETE | /anniversaries, /anniversaries/{id} | 직접 추가한 기념일 CRUD (두 사람 모두 가능) |
| GET | /lunar/years/{year} | 그 음력 해의 달 목록(월·윤달·일수·1일의 양력 날짜). 음력 입력 화면용, 1900~2100년 |
| GET | /holidays?from=&to= | 기간 안의 한국 공휴일(날짜, 이름). 날짜 둘 다 포함, 최대 400일 |
| GET / POST | /wishes | 위시 목록(가고 싶은 곳, 다녀온 곳 순) / 추가 |
| GET·PATCH·DELETE | /wishes/{id} | 위시 항목 조회·수정·삭제 (두 사람 모두 가능) |
| PATCH | /wishes/{id}/done | 다녀옴 체크·해제 (`done`) |
| POST | /wishes/{id}/event | 일정을 만들고 항목에 연결 (요청·응답은 `POST /events`와 같다) |

WebSocket 메시지:

```json
{ "type": "EVENT_UPDATED", "eventId": 345, "actorId": 7 }
```

메시지는 바뀐 것만 알리고 데이터는 담지 않는다. 클라이언트는 받으면 TanStack Query 캐시를 invalidate 해 다시 조회한다. 서버가 받는 사람마다 공개 범위를 적용해 개인 큐로 보낸다. 행위자 자신(다른 탭·기기)도 받는다.

| 타입 | 언제 | 받는 사람 |
| --- | --- | --- |
| EVENT_CREATED / UPDATED / DELETED | 일정 생성·수정(모든 범위)·삭제 | 만든 사람 + 상대(변경 전이나 후 공개 범위가 PRIVATE 가 아니면) |
| COMMENT_CREATED / UPDATED / DELETED | 댓글 변경 (`commentId` 포함) | 일정이 SHARED·PUBLIC 이면 둘 다, BUSY·PRIVATE 면 만든 사람만 |
| ANNIVERSARY_CHANGED | 직접 기념일 생성·수정·삭제 | 둘 다 |
| WISH_CHANGED | 위시 항목 추가·수정·삭제·다녀옴 체크·일정 연결 | 둘 다 |
| COUPLE_CONNECTED / UPDATED / DISCONNECTED | 초대 수락 / 사귄 날 수정 / 연결 해제 | 둘 다 |
| PARTNER_UPDATED | 프로필(닉네임·생일·색) 수정 | 상대 |

해제 30일 후 정리 스케줄러는 보내지 않는다.

인증:

- 소셜 로그인이 끝나면 서버가 리프레시 토큰을 httpOnly 쿠키(`Path=/api/auth`, `SameSite=Lax`)로 내려주고 FE `/auth/callback`으로 리다이렉트한다. FE는 `POST /auth/refresh`로 액세스 토큰을 받는다.
- 액세스 토큰은 FE 메모리에만 두고 `Authorization: Bearer`로 보낸다. 유효 기간 30분, 리프레시는 미활동 30일·절대 90일.
- 로그인 한 번이 세션 하나다(`sid`). 여러 기기에서 동시에 로그인할 수 있고, 한 사용자 세션은 최대 10개(넘으면 마지막 사용이 가장 오래된 세션을 지운다). 액세스·리프레시 토큰 모두 `sid`를 담는다.
- 리프레시 토큰은 갱신할 때마다 교체(Rotation)하고, 이미 쓴 토큰이 다시 오면 **그 세션만** 끊는다. 다른 기기는 그대로다.
- 로그아웃은 그 기기 세션만 끝낸다. 마이 → 로그인된 기기에서 기기 목록(기기 이름, 로그인 시각, 마지막 사용)을 보고 기기별로, 또는 "다른 기기 모두" 로그아웃할 수 있다(`GET /auth/sessions`, `DELETE /auth/sessions/{id}`, `DELETE /auth/sessions`).
- 서버는 요청마다 액세스 토큰의 세션이 남아 있는지 확인한다. 다른 기기에서 로그아웃시키면 그 기기는 다음 요청부터 401을 받는다.
- OAuth 인가 요청(state)은 서버 세션 대신 Redis에 10분간 저장한다.

응답 형식(@RestControllerAdvice로 통일):

- 성공: `{ "statusCode": "OK", "message": "성공", "data": ... }` (`BaseResponse`)
- 실패: `{ "statusCode": "COUPLE_NOT_FOUND", "message": "...", "method": "GET", "path": "/api/couples/me", "timestamp": "20261201120000" }` (`ErrorResponse`)
- `statusCode`는 `ApiStatus` enum 이름이고 FE와의 규약이다. HTTP 상태는 enum에만 정의한다.

## 7. 핵심 기술 과제

**반복 일정**
- 회차를 미리 저장하지 않는다. `event.rrule`에 규칙만 저장하고, 조회 기간 안의 회차만 서버에서 계산.
- "이 일정만" → `event_exception`에 기록. "이후 전체" → 기존 UNTIL을 자르고 새 event 생성.
- 후보 조회: `start_at < :to AND (rrule IS NULL AND end_at > :from OR rrule IS NOT NULL AND (recurrence_end_at IS NULL OR recurrence_end_at > :from))`.
- 빈도는 매일·매주·매월·매년, 종료는 없음 또는 날짜(UNTIL, 그 날 시작하는 회차까지 포함).
- 매월 31일·매년 2월 29일처럼 그 달에 없는 날은 건너뛴다(RFC 5545). 기념일의 2월 28일 이동과 다르다.
- 시간 일정은 일정 타임존의 벽시계 시각을 유지한다(서머타임에도 같은 시각).
- 회차 식별자 `occurrence` 는 그 회차의 원래 시작 Instant. 예외로 시각을 옮겨도 바뀌지 않는다.
- 수정·삭제 범위
  - THIS: 예외 기록(수정 = 값 덮어쓰기, 삭제 = cancelled). 반복 규칙·공개 범위는 바꿀 수 없다(400 `EVENT_SCOPE_INVALID`).
  - FOLLOWING: 첫 회차면 ALL 과 같다. 아니면 기존 시리즈 UNTIL 을 그 회차 전날로 자르고 그 뒤 예외를 지운 뒤, 수정이면 요청 값으로 새 시리즈를 만든다.
  - ALL: 편집한 회차의 날짜 변화만큼 시리즈 시작을 옮긴다. 시각이나 규칙이 바뀌면 예외를 모두 지운다. 반복을 끄면 편집한 회차 값의 단일 일정이 된다.
- 권한·낙관적 락은 시리즈 기준. "이 일정만" 수정·삭제도 시리즈 version 을 올린다.

**타임존**
- DB는 UTC(`DATETIME(6)` / `Instant`), 일정에 작성 타임존(`Asia/Seoul`) 저장.
- 반복 계산은 일정 타임존 기준. 종일 일정은 `LocalDate`.

**실시간**
- 서비스가 변경을 발행하면 `@TransactionalEventListener(AFTER_COMMIT)`가 Redis 로 보내고, 각 서버가 받아 STOMP 개인 큐로 전달한다. Redis 전송이 실패해도 요청은 이미 커밋됐으므로 로그만 남긴다.
- STOMP CONNECT 프레임의 `Authorization: Bearer` 헤더를 `ChannelInterceptor`에서 검증한다. 구독은 `/user/queue/changes`만, 클라이언트 SEND 는 받지 않는다. 연결 중 토큰이 만료돼도 연결은 유지하고 다시 연결할 때 새 토큰을 쓴다.
- 하트비트 10초. 클라이언트는 끊기면 5초 뒤 다시 연결하고, 다시 연결되면 놓친 변경에 대비해 캐시 전체를 invalidate 한다.
- 동시 수정은 `@Version` 낙관적 락, 충돌 시 409.

**공개 범위**

| visibility | 나 | 상대 |
| --- | --- | --- |
| SHARED | 조회·수정·삭제 | 조회·수정·삭제 |
| PUBLIC | 조회·수정·삭제 | 조회·댓글 |
| BUSY | 조회·수정·삭제 | 시간만 "바쁨" |
| PRIVATE | 조회·수정·삭제 | 안 보임 |

- 필터는 반드시 서버에서. BUSY는 DTO에서 제목·장소·메모 제거(`busy: true`). 상대의 PRIVATE 일정은 목록에서 빠지고 상세는 404(`EVENT_NOT_FOUND`)라 존재도 알 수 없다.
- 공개 범위를 바꾸는 건 작성자만 한다. 상대가 SHARED 일정을 고치면서 visibility 를 바꾸면 403(`EVENT_FORBIDDEN`).
- 초대 수락 시 두 사람 모두 ACTIVE 커플이 없는지 트랜잭션 안에서 확인(생성 컬럼 유니크 인덱스로 이중 보장).
- 연결 해제 시 공동 데이터 30일 보관 후 삭제, 그 사이 재연결하면 복구.
- D-day는 사귄 날을 1일로 계산. 100일 단위·주년은 서버에서 생성. 음력 변환은 서버에서 ICU4J의 한국 음력(dangi)으로 한다.

**댓글**
- 내용이 보이는 사람만 보고 쓴다. 우리 일정·전체 공개는 두 사람 모두, 바쁨·비공개는 만든 사람만(메모처럼). 상대의 비공개 일정은 404(`EVENT_NOT_FOUND`), 상대의 바쁨 일정은 403(`COMMENT_FORBIDDEN`). 공개 범위를 바꾸면 볼 수 있는 사람도 따라 바뀐다.
- 수정·삭제는 작성자만(`COMMENT_FORBIDDEN`). 댓글이 없거나 그 일정을 더는 볼 수 없으면 `COMMENT_NOT_FOUND`. 삭제는 논리 삭제.
- 반복 일정 수정 시 회차 키를 따라간다: "이후 일정 모두"는 자른 회차 이후 댓글을 새 시리즈로 옮기고 시작이 바뀐 만큼 회차 키를 민다. "전체"로 시작이 바뀌면 모든 댓글 회차 키를 같은 만큼 민다. 반복을 끄면 편집한 회차 댓글만 남기고(회차 키 NULL) 나머지는 지운다. 반복 아닌 일정을 반복으로 바꾸면 댓글은 첫 회차로 간다.

**일정**
- 모든 일정은 커플(`couple_id`)에 속하고 `owner_id`는 만든 사람이다. ACTIVE 커플이 없으면 일정 API 는 `COUPLE_NOT_FOUND`.
- 시간 일정: `startAt`·`endAt`(UTC Instant) + `timezone`. 종일 일정: `startDate`·`endDate`(끝 날짜 포함)를 받고, 조회용 `start_at`·`end_at`은 일정 timezone 의 시작일 0시 ~ 끝 다음날 0시로 계산해 함께 저장한다.
- 기간 조회: `start_at < :to AND end_at > :from AND deleted_at IS NULL`, 최대 62일(`EVENT_RANGE_INVALID`). 끝이 시작보다 앞서면 `EVENT_TIME_INVALID`.
- 수정은 본문에 받은 `version`이 다르면 409(`RESOURCE_CONFLICT`). 삭제는 논리 삭제.
- 충돌 화면: 수정 화면은 연 순간의 `version`으로 저장한다(실시간으로 캐시가 바뀌어도 그대로). 편집 중 상대가 저장하면 폼 위에 바뀐 항목과 "최신 내용 불러오기"를 보여 주고 입력은 유지한다. 저장이 409면 바뀐 항목과 함께 "최신 내용 불러오기"(내 입력 버림) / "내 내용으로 저장"(최신 version 으로 같은 범위 다시 저장)을 고른다. 다시 조회가 404면 "더는 찾을 수 없어요" 안내와 캘린더로 가는 버튼.
- 입력: 제목 1~100자(공백만 불가), 장소 100자, 메모 2000자.
- 화면: 캘린더는 직접 구현(date-fns). 상단 "월 | 주 | 일" 전환, 주소 `/calendar?view=month|week|day&date=YYYY-MM-DD`(view 없으면 마지막으로 본 뷰, 처음엔 월).
  - 월: 날짜별 색 점(우리=`ink`, 나=`me`, 상대=`partner`)과 선택한 날 목록.
  - 주: 일요일 시작 7열 시간표. 머리줄 날짜를 누르면 그 날 일 뷰. 종일 일정·기념일은 위쪽 "종일" 줄.
  - 일: 같은 시간표 1열, 블록에 제목·시간·장소.
  - 시간표: 0–24시, 1시간 48px, 처음엔 08시로 스크롤. 날을 넘는 일정은 그 날 0시·24시에서 자르고, 겹치는 일정은 나란히 나눈다. 빈 칸을 누르면 그 시각으로 일정 추가(`/events/new?date=&time=HH:00`).

**기념일**
- AUTO: 사귄 날이 1일. `N일` = 사귄 날 + (N−1)일(N = 100, 200, …), `N주년` = 사귄 날 + N년. 사귄 날이 없으면 없다.
- BIRTHDAY: 두 사람의 생일로 매년 "{닉네임} 생일".
- CUSTOM: 제목(50자), 날짜, 매년 반복 여부. 두 사람 모두 추가·수정·삭제.
- 2월 29일은 평년에 2월 28일. 같은 날은 AUTO → BIRTHDAY → CUSTOM 순.
- `daysLeft`는 요청자 타임존의 오늘 기준(0 = 오늘, 음수 = 지남).
- 화면: 기념일 탭(오늘부터 1년), 홈 "다가오는 기념일" 2개, 월간 캘린더(속 빈 점 + 선택한 날 목록 맨 위).
- 음력: 생일과 CUSTOM은 음력으로 챙길 수 있다(사귄 날과 일정은 양력만).
  - 음력 년·월(윤달 포함)·일을 직접 고르고, 화면에 변환한 양력 날짜를 보여준다. 저장은 처음 날의 양력 날짜 + 음력 여부.
  - 처음 날짜는 그대로 두고, 다음 음력 해부터 매년 같은 음력 월·일. 윤달은 항상 평달로 챙긴다. 30일이 없는 달이면 29일.
  - 음력 11·12월은 다음 양력 해로 넘어갈 수 있어, 양력 한 해에 두 번이거나 없을 수 있다.

**공휴일**
- 한국 공휴일을 캘린더(월·주·일)에 표시한다. DB에 저장하지 않고 조회할 때 계산한다. 지원 범위 2014~2100년, 범위 밖의 해는 오류 없이 빈 목록.
- 일정이 아니다. 기념일·일정 목록과 개수에 넣지 않는다.

| 공휴일 | 날짜 | 대체공휴일 |
| --- | --- | --- |
| 새해, 현충일 | 1/1, 6/6 | 없음 |
| 설날·추석 연휴 (앞뒤 하루씩 3일) | 음력 1/1, 8/15 | 일요일이나 다른 공휴일과 겹칠 때 |
| 어린이날 | 5/5 | 토·일요일이나 다른 공휴일과 겹칠 때 |
| 삼일절, 광복절, 개천절, 한글날 | 3/1, 8/15, 10/3, 10/9 | 어린이날과 같음, 2021년부터 |
| 부처님오신날, 성탄절 | 음력 4/8, 12/25 | 어린이날과 같음, 2023년부터 |
| 노동절, 제헌절 | 5/1, 7/17 (2026년부터 공휴일) | 어린이날과 같음 |

- 대체공휴일은 그날 뒤 첫 번째 "주말도 공휴일도 아닌 날". 평일에 두 공휴일이 겹치면 하루만, 주말에 대체 대상이 둘 겹치면 이틀. 이름은 "대체공휴일(설날)".
- 선거일과 임시공휴일은 규칙으로 계산할 수 없어 목록 파일(`extra-holidays.yml`)에 직접 적는다.
- 화면: 공휴일과 일요일 날짜는 빨간 글자(토요일은 그대로). 월 보기는 선택한 날 제목 옆에, 주·일 보기는 "종일" 줄에 이름을 보여준다. 공휴일 조회가 실패해도 캘린더는 그대로 쓴다.

**색·시간대 (마이 → 설정)**
- 일정 색은 각자 고르고 두 사람 화면 모두에 같은 색으로 보인다(내 화면의 "나", 상대 화면의 "상대"). 팔레트 6색만: 파랑 `#2F5BD3`, 주황 `#D9661F`, 초록 `#1F8A5B`, 보라 `#7A4FD3`, 분홍 `#D23F7A`, 청록 `#0E8A9A`. 밖이면 400 `USER_COLOR_INVALID`.
- 상대가 이미 고른 색은 고를 수 없다(409 `USER_COLOR_TAKEN`). 커플 응답의 상대 정보에 `color`를 담고, 바꾸면 `PARTNER_UPDATED`로 상대 화면에 반영된다.
- 정하지 않았으면(null) 나는 파랑, 상대는 주황. 상대가 파랑을 골랐으면 내 기본은 주황, 내가 주황이면 상대 기본은 파랑이라 두 사람이 같은 색으로 보이지 않는다.
- 연결 전에 각자 같은 색을 골랐으면 화면에서는 상대를 다른 기본색(파랑 또는 주황)으로 보여준다. 연결된 뒤에는 서버가 겹침을 막는다.
- 시간대는 서버가 D-day·기념일 D-N의 "오늘"을 정할 때 쓴다(가입 시 `Asia/Seoul`). 캘린더 표시는 기기 시간대. 설정에서 목록으로 고르거나 "이 기기 시간대로" 맞추고, 기기와 다르면 마이·설정에 안내한다.

**커플 연결**
- 초대 코드: 영문 대문자+숫자 6자리(헷갈리는 0 O 1 I L 제외), 24시간 만료. 발급은 멱등이라 유효한 내 코드가 있으면 그대로 준다. 연결되면 두 사람의 열린 코드는 모두 사용 처리.
- 공유 링크: `{프론트}/couple/join?code=XXXXXX`. 로그인 전이면 로그인 후 연결 화면에 코드가 미리 채워진다.
- 수락 실패(없는 코드·만료·사용됨)는 사용자당 1시간 10회까지, 넘으면 429.
- 커플 행은 `user_a_id`=작은 id, `user_b_id`=큰 id로 정규화. 수락할 때 두 사용자 행을 id 순서로 잠그고(`FOR UPDATE`) ACTIVE 커플이 없는지 확인한다.
- 재연결: 같은 두 사람이 해제 후 30일 안에 다시 연결하면 이전 커플을 ACTIVE로 되살려 사귄 날 등 공유 데이터를 복구한다. 30일이 지나면 새 커플.
- 해제 30일 후 그 커플의 일정(개인 일정 포함)·회차 예외·댓글·기념일을 매일 04:00 UTC 스케줄러가 물리 삭제한다. 재연결 복구 기간과 같은 기준이다. 서버를 여러 대로 늘리면 ShedLock 을 붙인다. 기념일·댓글이 생기면 같은 작업에 더한다.
- 커플이 없으면 FE는 탭 화면 대신 커플 연결 화면을 보여준다. 상대가 수락하면 COUPLE_CONNECTED 메시지로 알아채고 홈으로 간다.

**알림 (2차)**
- `@Scheduled` + ShedLock, 또는 Redis Sorted Set 대기열. 채널은 웹 푸시·이메일.

**위시리스트**
- 가고 싶은 곳을 두 사람이 함께 쓰는 목록에 모아 둔다. 두 사람 모두 추가·수정·삭제·다녀옴 체크를 할 수 있다. 분류는 두지 않는다.
- 입력: 제목(필수, 100자), 장소(100자), 링크(500자, `http://`·`https://`만), 메모(500자).
- 목록은 "가고 싶은 곳"(안 간 곳, 최근에 추가한 순)과 "다녀온 곳"(최근에 다녀온 순, 접어 둔다) 둘로 나눈다. 체크를 풀면 다시 위로 간다.
- 일정 잡기: 항목의 제목·장소·메모(메모 + 링크)가 채워진 일정 작성 화면을 연다. 저장하면 일정을 만들고 항목에 연결한다(한 트랜잭션). 연결된 항목은 "일정 잡기" 자리에 일정 날짜를 보여 주고, 누르면 일정 상세로 간다. 다녀옴은 자동으로 바뀌지 않고 직접 체크한다.
- 연결 일정은 서버가 보는 사람 기준으로 거른다. 일정이 지워졌거나, 상대의 "바쁨"·"비공개" 일정이면 연결이 없는 것처럼 응답한다(제목이 드러나지 않게). 그 상태에서 다시 일정을 잡으면 새 일정으로 바뀐다.
- 커플 연결 해제 후 유예가 끝나면 위시 항목도 함께 지운다.
- 화면: 하단 "위시" 탭(기념일과 마이 사이).

## 8. 로드맵 (1인 기준 약 9주)

| 단계 | 기간 | 내용 |
| --- | --- | --- |
| 0. 준비 | 1주 | 레포·CI, Docker Compose, ERD·API 확정 |
| 1. 인증·커플 | 2주 | 소셜 로그인·JWT, 커플 연결 코드 |
| 2. 일정 | 3주 | 일정·공개 범위, 기념일·D-day, 반복 일정·예외 |
| 3. 협업 | 2주 | 일정 댓글, WebSocket 실시간, 동시 수정 충돌 |
| 4. 배포 | 1주 | 배포, 모니터링·로그, 베타 테스트 |

각 단계는 백엔드 API → 테스트 → 프론트 화면 순서로 끝까지 완성하고 넘어간다.
