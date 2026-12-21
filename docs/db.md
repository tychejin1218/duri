# DB 명세

현재 스키마를 설명하는 문서다. 기준은 Flyway 마이그레이션(`duri-api/src/main/resources/db/migration` V1~V8)이고, 스키마를 바꾸면 이 문서도 같이 고친다. 기획 단계의 데이터 모델(2차 테이블 포함)은 [spec.md 5장](spec.md#5-데이터-모델)에 있다.

## 공통 규칙

- **DBMS:** MySQL 8, InnoDB, `utf8mb4_unicode_ci`
- **시각:** 모두 UTC `DATETIME(6)`이다. 엔티티는 `Instant`, JDBC 연결은 `time_zone=UTC`다. 날짜만 있는 값(생일, 사귄 날, 종일 일정)은 `DATE` / `LocalDate`다.
- **감사 컬럼:** 모든 테이블에 `created_at`, `updated_at`, `deleted_at`이 있다(`BaseAudit`).
- **삭제**
  - 사용자 요청으로 지우는 것은 논리 삭제다(`deleted_at` 채움). 엔티티의 `@SQLRestriction("deleted_at IS NULL")`이 조회에서 뺀다.
  - `event_exception`은 논리 삭제를 쓰지 않는다. 회차 예외는 시리즈를 고칠 때 물리 삭제·재작성된다.
  - 커플 해제 30일 뒤 정리 작업(`CoupleDataPurgeService`)은 그 커플의 일정·회차 예외·댓글·기념일·위시 항목을 **물리 삭제**한다.
- **낙관적 잠금:** `event.version`만 쓴다(JPA `@Version`). 다르면 409 `RESOURCE_CONFLICT`.
- **스키마 변경:** Flyway 마이그레이션으로만 한다. `ddl-auto`는 쓰지 않는다.

## ERD

```mermaid
erDiagram
    users ||--o{ couple : "user_a_id / user_b_id"
    users ||--o{ couple_invite : "inviter_id"
    couple ||--o{ event : "couple_id"
    users ||--o{ event : "owner_id"
    event ||--o{ event_exception : "event_id"
    event ||--o{ event_comment : "event_id"
    users ||--o{ event_comment : "user_id"
    couple ||--o{ anniversary : "couple_id"
    users ||--o{ anniversary : "created_by"
    couple ||--o{ wish_item : "couple_id"
    users ||--o{ wish_item : "created_by"
    event ||--o{ wish_item : "event_id"

    users {
        BIGINT id PK
        VARCHAR email
        VARCHAR nickname
        VARCHAR profile_image_url
        DATE birthday
        BOOLEAN birthday_lunar
        VARCHAR provider "KAKAO GOOGLE APPLE DEV"
        VARCHAR provider_id
        VARCHAR timezone
        VARCHAR color "#RRGGBB"
    }
    couple {
        BIGINT id PK
        BIGINT user_a_id FK "작은 번호"
        BIGINT user_b_id FK "큰 번호"
        DATE started_on
        VARCHAR status "ACTIVE DISCONNECTED"
        DATETIME connected_at
        DATETIME disconnected_at
        BIGINT active_user_a_id "생성 컬럼, UNIQUE"
        BIGINT active_user_b_id "생성 컬럼, UNIQUE"
    }
    couple_invite {
        BIGINT id PK
        BIGINT inviter_id FK
        CHAR code "6자리, UNIQUE"
        DATETIME expires_at
        DATETIME used_at
    }
    event {
        BIGINT id PK
        BIGINT couple_id FK
        BIGINT owner_id FK
        VARCHAR visibility "SHARED PUBLIC BUSY PRIVATE"
        VARCHAR title
        VARCHAR description
        VARCHAR location
        BOOLEAN all_day
        DATETIME start_at
        DATETIME end_at
        DATE start_date
        DATE end_date
        VARCHAR timezone
        VARCHAR rrule
        DATETIME recurrence_end_at
        INT exception_revision
        BIGINT version
    }
    event_exception {
        BIGINT id PK
        BIGINT event_id FK
        DATETIME original_start_at "UNIQUE(event_id, ~)"
        BOOLEAN cancelled
        VARCHAR title
        DATETIME start_at
        DATETIME end_at
    }
    event_comment {
        BIGINT id PK
        BIGINT event_id FK
        BIGINT user_id FK
        DATETIME occurrence_start_at
        VARCHAR content
    }
    anniversary {
        BIGINT id PK
        BIGINT couple_id FK
        BIGINT created_by FK
        VARCHAR title
        DATE date
        BOOLEAN is_lunar
        BOOLEAN repeat_yearly
    }
    wish_item {
        BIGINT id PK
        BIGINT couple_id FK
        BIGINT created_by FK
        VARCHAR title
        VARCHAR place
        VARCHAR url
        VARCHAR memo
        BIGINT event_id FK
        DATETIME done_at
    }
```

`event_exception`은 그림에서 일부 컬럼만 적었다. 전체 컬럼은 아래 표에 있다.

## 테이블

### users (V1) — 사용자

소셜 로그인 계정 하나가 한 행이다.

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| email | VARCHAR(255) | Y | 제공자가 준 이메일. 카카오는 동의하지 않으면 없다 |
| nickname | VARCHAR(50) | N | 처음엔 제공자 닉네임, 마이 탭에서 바꾼다 |
| profile_image_url | VARCHAR(500) | Y | 제공자 프로필 사진. 로그인할 때마다 갱신 |
| birthday | DATE | Y | 넣으면 기념일 목록에 생일로 나온다. 음력 생일이어도 태어난 날의 양력 날짜 |
| birthday_lunar | BOOLEAN | N | 생일을 음력으로 챙기는지 (V7, 기본 FALSE) |
| provider | VARCHAR(20) | N | `KAKAO`, `GOOGLE`, `APPLE`(미구현), `DEV`(개발용 로그인) |
| provider_id | VARCHAR(100) | N | 제공자 쪽 사용자 식별자 |
| timezone | VARCHAR(50) | N | 기본 `Asia/Seoul`. D-day·기념일의 "오늘"을 정할 때 쓴다 |
| color | VARCHAR(7) | Y | 일정 색. 팔레트 6색(`ColorPalette`) 중 하나. NULL이면 기본색 |

- 유니크: `uk_users_provider (provider, provider_id)`

### couple (V2) — 커플

- `user_a_id`에는 작은 사용자 번호, `user_b_id`에는 큰 사용자 번호를 넣는다. 같은 두 사람은 항상 같은 순서로 저장된다.

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| user_a_id | BIGINT | N | FK users. 작은 번호 |
| user_b_id | BIGINT | N | FK users. 큰 번호 |
| started_on | DATE | Y | 사귄 날. D-day 1일 |
| status | VARCHAR(20) | N | `ACTIVE`, `DISCONNECTED` |
| connected_at | DATETIME(6) | N | 연결(또는 재연결) 시각 |
| disconnected_at | DATETIME(6) | Y | 해제 시각. 이 시각부터 30일 뒤 정리 대상 |
| active_user_a_id | BIGINT | 생성 | `IF(status='ACTIVE', user_a_id, NULL)` STORED |
| active_user_b_id | BIGINT | 생성 | `IF(status='ACTIVE', user_b_id, NULL)` STORED |

- **한 사람은 ACTIVE 커플 1개만:** MySQL에는 부분 유니크 인덱스가 없다. 그래서 생성 컬럼 두 개에 각각 UNIQUE를 건다(NULL은 중복 허용).
  - 한 사람이 다른 커플의 반대편 자리(a↔b)에 들어가는 경우는 인덱스로 못 막는다. 서비스가 트랜잭션 안에서 잠그고 확인한다(`CoupleService.lockAndCheckNotConnected`).
- **재연결:** 해제 후 30일 안에 같은 두 사람이 다시 연결하면 새 행을 만들지 않고 기존 행을 `ACTIVE`로 되돌린다. 일정·기념일이 그대로 돌아온다.
- 인덱스: `uk_couple_active_user_a`, `uk_couple_active_user_b`, `idx_couple_pair (user_a_id, user_b_id)`, `idx_couple_user_b`

### couple_invite (V2) — 초대 코드

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| inviter_id | BIGINT | N | FK users. 코드를 만든 사람 |
| code | CHAR(6) | N | 영문 대문자+숫자 6자리(헷갈리는 0 O 1 I L 제외). UNIQUE |
| expires_at | DATETIME(6) | N | 발급 후 24시간 |
| used_at | DATETIME(6) | Y | 연결에 쓰였거나 닫힌 시각 |

- 아직 쓸 수 있는 코드가 있으면 새로 만들지 않고 그 코드를 돌려준다.
- 연결되면 두 사람의 열린 코드를 모두 닫는다(`used_at` 채움).
- 코드 입력 실패는 Redis `DURI:COUPLE:INVITE_FAIL:{사용자 번호}`에 센다. 1시간에 10번이 넘으면 429를 낸다.

### event (V3, V5) — 일정

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| couple_id | BIGINT | N | FK couple |
| owner_id | BIGINT | N | FK users. 만든 사람 |
| visibility | VARCHAR(20) | N | `SHARED`(우리 일정), `PUBLIC`(전체 공개), `BUSY`(바쁨만), `PRIVATE`(비공개) |
| title | VARCHAR(100) | N | |
| description | VARCHAR(2000) | Y | 메모 |
| location | VARCHAR(100) | Y | |
| all_day | BOOLEAN | N | 종일 일정 여부 |
| start_at | DATETIME(6) | N | 시작. 종일 일정은 timezone 기준 시작일 0시(조회용 경계) |
| end_at | DATETIME(6) | N | 끝. 종일 일정은 끝 날짜 다음날 0시(조회용 경계) |
| start_date | DATE | Y | 종일 일정 시작일 |
| end_date | DATE | Y | 종일 일정 끝 날짜(포함) |
| timezone | VARCHAR(50) | N | 일정을 만든 기기의 시간대. 종일 경계와 반복 계산 기준 |
| rrule | VARCHAR(100) | Y | 반복 규칙. `FREQ=DAILY\|WEEKLY\|MONTHLY\|YEARLY[;UNTIL=yyyyMMdd]`. NULL이면 반복 아님 |
| recurrence_end_at | DATETIME(6) | Y | 마지막 회차가 끝나는 시각. 종료 없는 반복이면 NULL |
| exception_revision | INT | N | "이 일정만" 수정·삭제 횟수. 회차만 바꿔도 시리즈 `version`이 올라가게 하려고 둔다 |
| version | BIGINT | N | 낙관적 잠금 |

- **종일 일정:** `start_date`·`end_date`가 기준이다. `start_at`·`end_at`은 기간 조회를 한 가지 조건으로 하려고 계산해 둔 값이다.
- **반복 일정:** 첫 회차 값만 저장한다. 회차는 조회할 때 계산한다([flows.md "반복 일정"](flows.md#4-반복-일정-조회와-범위-수정)).
- 인덱스: `idx_event_couple_start (couple_id, start_at)`, `idx_event_owner_start (owner_id, start_at)`, `idx_event_couple_recurrence_end (couple_id, recurrence_end_at)`

### event_exception (V5) — 반복 회차 예외

반복 일정에서 특정 회차만 바꾸거나 지운 기록이다.

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| event_id | BIGINT | N | FK event |
| original_start_at | DATETIME(6) | N | 그 회차의 원래 시작. 회차를 찾는 키 |
| cancelled | BOOLEAN | N | true면 이 회차는 지워짐 |
| title, description, location | | Y | 바뀐 값. NULL이면 시리즈 값을 쓴다 |
| all_day, start_at, end_at, start_date, end_date | | Y | 바뀐 시간 |

- 유니크: `uk_event_exception_original (event_id, original_start_at)`. 한 회차에 예외는 하나다.
- 공개 범위와 반복 규칙은 회차 단위로 바꿀 수 없다(시리즈 단위).

### event_comment (V6) — 일정 댓글

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| event_id | BIGINT | N | FK event |
| user_id | BIGINT | N | FK users. 작성자 |
| occurrence_start_at | DATETIME(6) | Y | 반복 일정이면 회차의 원래 시작. 반복 아니면 NULL |
| content | VARCHAR(1000) | N | |

- 반복 일정의 댓글은 회차마다 따로 달린다. 시리즈를 "이후 모두"나 "전체"로 고치면 댓글의 `event_id`·`occurrence_start_at`을 새 회차로 옮긴다(`EventEditor`).
- 인덱스: `idx_event_comment_event (event_id, occurrence_start_at, id)`

### anniversary (V4) — 직접 추가한 기념일

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| couple_id | BIGINT | N | FK couple |
| created_by | BIGINT | N | FK users |
| title | VARCHAR(50) | N | |
| date | DATE | N | 양력 |
| is_lunar | BOOLEAN | N | 음력으로 챙기는지 (V7, 기본 FALSE). 음력이어도 `date`는 처음 날의 양력 날짜 |
| repeat_yearly | BOOLEAN | N | 매년 반복 |

- 자동 기념일(100일 단위·주년)과 생일은 저장하지 않는다. `couple.started_on`과 `users.birthday`로 조회할 때마다 계산한다(`AnniversaryCalculator`).
- 음력 년·월·일·윤달은 저장하지 않는다. 양력 날짜에서 `LunarCalendars`(ICU4J)로 구한다.
- 인덱스: `idx_anniversary_couple (couple_id)`

### wish_item (V8) — 위시리스트 항목

| 컬럼 | 타입 | NULL | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | N | PK |
| couple_id | BIGINT | N | FK couple |
| created_by | BIGINT | N | FK users. 만든 사람(수정·삭제는 두 사람 모두 가능) |
| title | VARCHAR(100) | N | |
| place | VARCHAR(100) | Y | 장소 |
| url | VARCHAR(500) | Y | 링크. `http://`·`https://`만 |
| memo | VARCHAR(500) | Y | |
| event_id | BIGINT | Y | "일정 잡기"로 만든 일정. FK event, `ON DELETE SET NULL` |
| done_at | DATETIME(6) | Y | 다녀온 시각. NULL이면 아직 안 간 곳 |
| created_at, updated_at, deleted_at | DATETIME(6) | | 논리 삭제 |

- `event_id`의 일정이 논리 삭제됐거나 보는 사람에게 제목이 가려지는 일정(상대의 BUSY·PRIVATE)이면 응답에서 연결을 뺀다. 컬럼 값은 그대로 두고 조회할 때 판단한다(`WishService`).
- 다시 "일정 잡기"를 하면 `event_id`가 새 일정으로 바뀐다. 이전 일정은 지우지 않는다.
- 인덱스: `idx_wish_item_couple (couple_id)`

## Redis 키

DB는 아니지만 상태를 저장하는 곳이라 같이 적는다. 정의는 `common/type/RedisKeys.java`.

| 키 | 값 | TTL |
| --- | --- | --- |
| `DURI:AUTH:REFRESH_TOKEN:{사용자 번호}:{세션 번호}` | 그 세션(기기)의 현재 리프레시 토큰 | 미활동 만료 30일 (갱신마다 연장) |
| `DURI:AUTH:SESSION:{사용자 번호}:{세션 번호}` | 기기 정보 JSON: `device`, `mobile`, `createdAt`, `lastUsedAt` | 리프레시 토큰과 같음 |
| `DURI:AUTH:SESSIONS:{사용자 번호}` | 그 사용자의 세션 번호 집합 (최대 10개). 목록을 볼 때 만료된 번호를 정리 | 마지막으로 연장한 세션과 같음 |
| `DURI:AUTH:ACCESS_TOKEN_DENY:{jti}` | 로그아웃한 액세스 토큰 차단 표시 | 토큰 남은 유효 시간 |
| `DURI:AUTH:OAUTH_AUTH_REQUEST:{state}` | 소셜 로그인 인가 요청 | 10분 |
| `DURI:COUPLE:INVITE_FAIL:{사용자 번호}` | 초대 코드 입력 실패 횟수 | 1시간 |

Pub/Sub 채널 `duri:realtime`은 실시간 메시지를 서버 사이에 전달한다([flows.md "실시간 반영"](flows.md#5-실시간-반영)).
