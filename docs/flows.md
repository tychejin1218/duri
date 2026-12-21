# 시스템 흐름

주요 동작이 어떤 순서로 일어나는지 정리한 문서다. 클래스 이름은 [architecture.md](architecture.md), 테이블은 [db.md](db.md)를 함께 본다. 규칙 자체(왜 그렇게 하는지)는 [spec.md 7장](spec.md#7-핵심-기술-과제)에 있다.

1. [소셜 로그인과 토큰 갱신](#1-소셜-로그인과-토큰-갱신)
2. [커플 연결·해제·정리](#2-커플-연결해제정리)
3. [공개 범위 필터](#3-공개-범위-필터)
4. [반복 일정 조회와 범위 수정](#4-반복-일정-조회와-범위-수정)
5. [실시간 반영](#5-실시간-반영)
6. [동시 수정 충돌](#6-동시-수정-충돌)

## 1. 소셜 로그인과 토큰 갱신

**토큰 두 가지**

| | 액세스 토큰 | 리프레시 토큰 |
| --- | --- | --- |
| 보관 | 프론트 메모리(Zustand) | httpOnly 쿠키 `duri_refresh` + Redis `DURI:AUTH:REFRESH_TOKEN:{userId}:{sid}` |
| 수명 | 30분 | 미활동 30일, 최초 로그인부터 최대 90일 |
| 쓰는 곳 | `Authorization: Bearer` (REST, STOMP CONNECT) | `POST /api/auth/refresh` |
| 세션 번호 | `sid` 클레임 | `sid` 클레임 |

**세션 = 로그인 한 번.** 로그인할 때마다 세션 번호(`sid`)를 새로 만들고, 세션마다 리프레시 토큰을 따로 둔다(`AuthSessionStore`). 그래서 휴대폰과 노트북에서 동시에 로그인할 수 있다. 한 사용자 세션은 최대 10개이고, 넘으면 마지막 사용이 가장 오래된 세션을 지운다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant W as duri-web
    participant A as duri-api
    participant P as 카카오·구글
    participant R as Redis

    U->>W: 카카오로 시작하기
    W->>A: GET /api/oauth2/authorization/kakao
    A->>R: 인가 요청 저장 (state, 10분)
    A-->>U: 제공자 로그인 화면으로 리다이렉트
    U->>P: 로그인·동의
    P-->>A: /api/login/oauth2/code/kakao?code&state
    A->>R: 인가 요청 꺼내기
    A->>P: 토큰·사용자 정보 요청
    A->>A: users 조회 또는 생성 (provider, provider_id)
    A->>R: 새 세션 저장 (sid, 리프레시 토큰, 기기 이름 = User-Agent)
    A-->>W: Set-Cookie duri_refresh + /auth/callback 으로 리다이렉트
    W->>A: POST /api/auth/refresh (쿠키)
    A-->>W: accessToken (+ 새 리프레시 쿠키)
    W->>W: 메모리에 저장, 홈 또는 커플 연결 화면으로
```

**갱신 규칙** (`AuthService.refresh`)
- 리프레시 토큰은 쓸 때마다 새것으로 바뀐다(회전). Redis에는 compare-and-set으로 바꿔서, 같은 토큰으로 동시에 두 번 갱신하면 한쪽만 성공한다.
- Redis에 저장된 토큰과 다른 토큰이 오면 재사용(탈취 가능성)으로 보고 **그 세션만** 지운다. 다른 기기는 그대로다.
- 갱신하면 그 세션의 마지막 사용 시각과 TTL(미활동 30일)이 연장된다.
- 프론트(`shared/apis/instance.ts`)는 401을 받으면 갱신을 한 번만 부르고, 동시에 실패한 다른 요청은 그 결과를 기다렸다가 재시도한다.
- **세션 확인:** JWT 필터와 STOMP 인증은 액세스 토큰의 `sid` 세션이 Redis에 남아 있는지 요청마다 확인한다. 세션이 지워지면 그 기기의 액세스 토큰은 유효 기간이 남아 있어도 바로 401이 된다.

**로그아웃:** 이 기기 세션만 지우고, 액세스 토큰의 `jti`를 남은 유효 시간 동안 차단 목록(`ACCESS_TOKEN_DENY`)에 넣는다.

**로그인된 기기** (마이 → 로그인된 기기, `/my/devices`)

```mermaid
sequenceDiagram
    autonumber
    actor U as 노트북 (이 기기)
    participant A as duri-api
    participant R as Redis
    actor P as 휴대폰

    U->>A: GET /auth/sessions
    A->>R: SESSIONS:{userId} 의 sid 마다 SESSION 정보 읽기 (만료된 sid 정리)
    A-->>U: [노트북(이 기기), 휴대폰(3시간 전 사용)]
    U->>A: DELETE /auth/sessions/{휴대폰 sid}
    A->>R: 휴대폰 세션의 리프레시 토큰·정보 삭제
    P->>A: GET /events (휴대폰의 액세스 토큰)
    A-->>P: 401 (세션 없음)
    P->>A: POST /auth/refresh
    A-->>P: 401 AUTH_REFRESH_TOKEN_INVALID → 로그인 화면
```

`DELETE /auth/sessions`는 이 기기만 남기고 모두 지운다.

## 2. 커플 연결·해제·정리

```mermaid
sequenceDiagram
    autonumber
    actor A as A (초대하는 사람)
    actor B as B (코드 입력)
    participant S as CoupleService
    participant DB as MySQL
    participant RT as 실시간

    A->>S: POST /couples/invites
    S->>DB: 쓸 수 있는 코드가 있으면 그대로, 없으면 6자리 새 코드 (24시간)
    S-->>A: code, 초대 링크
    A-->>B: 링크·코드 공유 (/couple/join?code=…)
    B->>S: POST /couples/invites/{code}/accept
    S->>S: 코드 확인 (없음 404, 만료 400, 내 코드 400, 1시간 10회 실패 429)
    S->>DB: 두 사람 행 잠금, 둘 다 연결 안 됐는지 확인
    S->>DB: 두 사람의 열린 코드 모두 닫기
    alt 30일 안에 같은 두 사람이 해제했던 커플이 있음
        S->>DB: 그 행을 ACTIVE 로 되돌림 (일정·기념일 복원)
    else
        S->>DB: 새 couple 행
    end
    S-->>RT: 커밋 후 COUPLE_CONNECTED → A, B
    RT-->>A: 연결 화면이 바로 홈으로
```

- **해제** (`DELETE /couples/me`): `status=DISCONNECTED`, `disconnected_at` 기록. 두 사람에게 `COUPLE_DISCONNECTED`를 보내고, 프론트는 전체를 다시 불러온 뒤 `CoupleGuard`가 연결 화면으로 보낸다.
- **정리** (`CoupleDataPurgeService`, 매일 04:00 UTC): 해제된 지 30일이 지난 커플의 위시 항목 → 회차 예외 → 댓글 → 일정 → 기념일 순으로 물리 삭제한다. 위시 항목·예외·댓글이 일정을 참조하므로 먼저 지운다.

## 3. 공개 범위 필터

공개 범위는 서버에서만 적용한다. 프론트가 받은 데이터에는 볼 수 없는 내용이 처음부터 없다.

| 상대가 만든 일정의 공개 범위 | 목록 | 상세 | 상대가 수정 | 댓글 |
| --- | --- | --- | --- | --- |
| `SHARED` 우리 일정 | 보임 | 보임 | 가능(공개 범위는 못 바꿈) | 둘 다 |
| `PUBLIC` 전체 공개 | 보임 | 보임 | 403 | 둘 다 |
| `BUSY` 바쁨만 | 시간만(제목·장소·메모 null) | 시간만 | 403 | 만든 사람만(상대는 403) |
| `PRIVATE` 비공개 | 안 보임 | 404 | 404 | 만든 사람만(상대는 404) |

```mermaid
flowchart TB
    Q["GET /events?from&to"] --> Range{"기간 0 초과 62일 이하?"}
    Range -- "아니오" --> E400["400 EVENT_RANGE_INVALID"]
    Range -- "예" --> Sel["EventQueryRepository.selectEventList<br/>내 커플 + 기간과 겹침<br/>+ (내가 만든 것 OR PRIVATE 아님)"]
    Sel --> Exp["반복 일정은 회차로 펼침 + 예외 적용"]
    Exp --> Mask["EventResponse.of(event, occurrence, viewer)<br/>상대의 BUSY 면 제목·장소·메모를 비움"]
    Mask --> Sort["종일 먼저, 시작 시각 순"]
```

- 상대의 비공개 일정을 상세로 요청하면 403이 아니라 404를 준다. 있다는 사실도 알 수 없게 하려는 것이다.
- 실시간 메시지와 댓글 알림도 같은 규칙으로 받는 사람을 정한다(`EventAudience`). [5장](#5-실시간-반영) 참고.

## 4. 반복 일정 조회와 범위 수정

**저장:** 첫 회차 값과 규칙(`rrule`)만 저장한다. 회차를 바꾸거나 지운 것은 `event_exception`에 `original_start_at`(그 회차의 원래 시작)을 키로 남긴다.

**조회 시 펼치기** (`EventRecurrence.between`)
1. 첫 회차의 **일정 시간대 기준 현지 날짜·시각**에서 시작해 FREQ만큼 날짜를 더한다(매일 +1일, 매주 +7일, 매월 +1달, 매년 +1년).
2. 매월 31일, 매년 2월 29일처럼 그 달에 없는 날은 건너뛴다(말일로 당기지 않는다).
3. 현지 시각을 UTC로 바꾼다. 서머타임이 바뀌어도 현지 시각(예: 오전 9시)이 유지된다.
4. `UNTIL` 날짜에 시작하는 회차까지 포함하고, 기간과 겹치는 회차만 남긴다.
5. 회차마다 예외를 찾아 취소된 것은 빼고, 바뀐 값은 덮어쓴다.

**범위별 수정·삭제** (`EventEditor`)

```mermaid
flowchart TB
    Req["PATCH 또는 DELETE /events/{id}<br/>?scope=THIS|FOLLOWING|ALL&occurrence=원래 시작"] --> V{"PATCH 면 version 같음?<br/>(DELETE 는 확인 안 함)"}
    V -- "아니오" --> C409["409 RESOURCE_CONFLICT"]
    V -- "예" --> S{"scope"}
    S -- "THIS" --> T["event_exception 저장 또는 갱신<br/>(삭제면 cancelled=true)<br/>exception_revision + 1 → version 증가"]
    S -- "FOLLOWING" --> F["기존 시리즈 UNTIL 을 전날로 자름<br/>그 회차 이후 예외 삭제<br/>수정이면 그 회차부터 새 시리즈 생성<br/>댓글을 새 시리즈 같은 순번 회차로 옮김"]
    S -- "ALL" --> A["시리즈 자체를 수정 또는 논리 삭제<br/>편집한 회차의 날짜 변화만큼 시작을 옮김<br/>시각·규칙이 바뀌면 예외를 모두 지움<br/>댓글 회차 키도 같이 옮김"]
```

- `THIS`로는 반복 규칙과 공개 범위를 바꿀 수 없다(400 `EVENT_SCOPE_INVALID`). 화면도 이때 "이 일정만"을 숨긴다.
- `FOLLOWING`을 첫 회차에서 고르면 `ALL`과 같다.
- 반복을 끄면 편집한 회차의 댓글만 남는다. 반복이 아니던 일정을 반복으로 바꾸면 기존 댓글은 첫 회차로 간다.

## 5. 실시간 반영

메시지는 "무엇이 바뀌었는지"만 담는다(`type`, `eventId`, `commentId`, `actorId`). 데이터는 담지 않고, 받은 쪽이 다시 조회한다.

```mermaid
sequenceDiagram
    autonumber
    actor B as B (변경)
    participant Svc as 서비스
    participant N as RealtimeNotifier
    participant P as RealtimePublisher
    participant R as Redis duri:realtime
    participant Rel as RealtimeRelay (모든 서버)
    participant WA as A 의 브라우저

    B->>Svc: PATCH /events/12
    Svc->>N: notify(EVENT_UPDATED, 받는 사람 = 공개 범위로 계산)
    N->>N: ApplicationEvent 로 발행 (아직 안 보냄)
    Svc-->>B: 200 (트랜잭션 커밋)
    Note over P: @TransactionalEventListener(AFTER_COMMIT)
    P->>R: PUBLISH {recipients, message}
    R-->>Rel: 구독 중인 모든 서버가 받음
    Rel->>WA: /user/{A}/queue/changes (A 가 이 서버에 붙어 있으면)
    WA->>WA: invalidationKeysOf → eventsQueryKey invalidate
    WA->>Svc: GET /events?... (다시 불러옴)
```

- **커밋 후에만 보낸다.** 롤백된 변경은 알리지 않는다. Redis 발행이 실패해도 요청은 이미 성공했으므로 로그만 남긴다.
- **받는 사람:** 일정·댓글·기념일·위시·커플 메시지는 바꾼 사람 자신도 받는다(다른 기기·탭 갱신용). `PARTNER_UPDATED`만 상대에게만 간다. 상대의 비공개 일정 변경은 상대에게 가지 않는다. 다만 비공개에서 공개로, 또는 그 반대로 바뀌는 순간에는 상대도 받는다. 바쁨·비공개 일정의 댓글은 만든 사람만 받는다.
- **연결:** `RealtimeOutlet`이 로그인한 화면 전체에서 STOMP 연결 하나를 유지한다. CONNECT 헤더의 Bearer 토큰을 `StompAuthInterceptor`가 검증하고, 구독은 `/user/queue/changes`만 허락한다. 클라이언트 SEND는 받지 않는다.
- **끊김:** 5초 뒤 다시 연결한다. 다시 연결되면 놓친 메시지가 있을 수 있어 모든 쿼리를 다시 불러온다. 서버가 ERROR 프레임을 보내면(토큰 만료 등) 다음 연결 전에 토큰을 갱신한다.

| 메시지 | 프론트가 다시 불러오는 것 |
| --- | --- |
| `EVENT_CREATED` | 일정 목록·상세 |
| `EVENT_UPDATED/DELETED` | 일정 목록·상세, 위시리스트(연결된 일정의 날짜가 바뀌거나 없어질 수 있다) |
| `COMMENT_CREATED/UPDATED/DELETED` | 그 일정의 댓글 |
| `ANNIVERSARY_CHANGED` | 기념일 |
| `WISH_CHANGED` | 위시리스트 |
| `COUPLE_UPDATED`, `PARTNER_UPDATED` | 커플 정보(상대 닉네임·색·사귄 날), 기념일 |
| `COUPLE_CONNECTED`, `COUPLE_DISCONNECTED` | 전체 |

## 6. 동시 수정 충돌

서버는 `event.version`으로 막고(409), 프론트는 편집 화면을 연 순간의 버전을 기준으로 저장한다.

```mermaid
sequenceDiagram
    autonumber
    actor A as A (편집 중)
    participant WA as A 의 편집 화면
    participant API as duri-api
    actor B as B

    WA->>API: GET /events/12 → version 3
    WA->>WA: 기준 값으로 보관 (baseline, version 3)
    B->>API: PATCH /events/12 (version 3) → 200, version 4
    API-->>WA: EVENT_UPDATED (실시간)
    WA->>API: GET /events/12 → version 4
    WA->>WA: 기준과 비교해 바뀐 항목 계산 → 폼 위에 안내
    A->>WA: 저장
    WA->>API: PATCH /events/12 (version 3)
    API-->>WA: 409 RESOURCE_CONFLICT
    WA->>A: "상대가 먼저 저장했어요" + 바뀐 항목
    alt 최신 내용 불러오기
        WA->>WA: 폼을 version 4 값으로 다시 채움
    else 내 내용으로 저장
        WA->>API: PATCH /events/12 (version 4, 같은 scope)
    end
```

- 반복 일정은 `exception_revision` 때문에 다른 회차만 바뀌어도 시리즈 버전이 오른다. 이때 지금 회차 내용이 그대로면 "이 회차 내용은 그대로"라고 안내한다.
- 편집 중에 일정이 지워지면 404를 받고 "이 일정을 더는 찾을 수 없어요"와 캘린더로 가는 버튼을 보여 준다.
- 관련 코드: `features/event/pages/EventEditPage.tsx`, `features/event/hooks/useEventEdit.ts`, `features/event/utils/eventChanges.ts`, `features/event/components/ConflictDialog.tsx`

## 7. 위시 항목을 일정으로

```mermaid
sequenceDiagram
    participant W as 위시 탭
    participant F as 일정 작성 화면
    participant S as WishService
    participant E as EventService
    participant DB as MySQL

    W->>F: "일정 잡기" (/events/new?wish=ID)
    F->>S: GET /wishes/{id}
    S-->>F: 제목·장소·메모·링크
    Note over F: 제목, 장소, 메모(메모 + 링크)를 채운다
    F->>S: POST /wishes/{id}/event (일정 내용)
    S->>E: insertEvent (같은 트랜잭션)
    E->>DB: event 저장
    S->>DB: wish_item.event_id = 새 일정
    S-->>F: 만든 일정
    Note over S: 커밋 후 EVENT_CREATED, WISH_CHANGED 전송
    F->>W: 위시 탭으로 이동, 항목에 일정 날짜 표시
```

- **한 트랜잭션:** 일정 저장이 실패하면 연결도 하지 않는다. 일정 검증·공개 범위·실시간 알림은 `EventService.insertEvent`를 그대로 쓴다.
- **연결 일정 보이기** (`WishService.isVisible`): 일정이 지워지지 않았고, 내 일정이거나 `SHARED`·`PUBLIC`일 때만 응답의 `event`에 담는다. 상대의 `BUSY`·`PRIVATE` 일정이면 위시 제목으로 일정 내용이 드러나므로 연결이 없는 것처럼 준다.
- **다녀옴은 따로:** 일정을 잡아도 `done_at`은 그대로다. 다녀온 뒤 사용자가 체크한다(`PATCH /wishes/{id}/done`).
- **다시 잡기:** 연결이 안 보이는 사람(일정이 지워졌거나 상대가 비공개로 잡음)에게는 "일정 잡기"가 다시 나오고, 저장하면 `event_id`가 새 일정으로 바뀐다.
