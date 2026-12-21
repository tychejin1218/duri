# 아키텍처

지금 코드가 어떻게 짜여 있는지 설명하는 문서다. 기능을 왜, 무엇을 만드는지는 [spec.md](spec.md)에, 테이블은 [db.md](db.md)에, 동작 순서는 [flows.md](flows.md)에, API 목록은 [api.md](api.md)에 있다.

## 1. 전체 구성

Spring Boot 서버 하나(모놀리식)와 React PWA로 이루어진다. 브라우저는 조회·변경을 REST로 하고, 상대가 바꾼 것은 WebSocket(STOMP)으로 알림만 받는다.

```mermaid
flowchart LR
    subgraph Browser["브라우저 (PWA)"]
        Web["duri-web<br/>React 19 + TanStack Query"]
    end
    subgraph Dev["개발: Vite :5173"]
        Proxy["/api 프록시<br/>(HTTP + WebSocket)"]
    end
    subgraph Api["duri-api :9091 (context-path /api)"]
        Rest["REST 컨트롤러"]
        Ws["STOMP /api/ws"]
        Svc["서비스"]
        Relay["RealtimeRelay"]
    end
    MySQL[("MySQL 8<br/>Writer / Reader")]
    Redis[("Redis 7<br/>토큰 · Pub/Sub")]
    OAuth["카카오 · 구글"]

    Web -- "REST /api/**" --> Proxy --> Rest
    Web -- "ws /api/ws" --> Proxy --> Ws
    Rest --> Svc --> MySQL
    Svc -- "커밋 후 발행" --> Redis
    Redis -- "duri:realtime 구독" --> Relay --> Ws
    Rest -- "토큰 저장 · 차단 목록" --> Redis
    Api -- "소셜 로그인" --> OAuth
```

- **같은 오리진:** 프론트는 API를 상대 경로 `/api`로 부른다. 개발 중에는 Vite 프록시가 백엔드로 넘긴다. 그래서 리프레시 토큰 쿠키(`SameSite=Lax`)와 WebSocket이 별도 CORS 설정 없이 동작한다. 휴대폰 확인도 같은 경로를 쓴다.
- **배포 구성:** 아직 정하지 않았다. 후보는 VPS 한 대에 앱·MySQL·Redis·Caddy를 Docker Compose로 올리는 방식이다. Caddy가 정적 파일과 `/api` 프록시를 맡아 개발 구성과 같은 모양이 된다.

## 2. 백엔드 (duri-api)

Spring Boot 4.1, Java 25, Gradle. 패키지는 `com.duri`.

### 요청이 지나가는 길

```mermaid
flowchart TB
    Req["HTTP 요청"] --> Trace["TraceIdFilter<br/>요청마다 추적 ID"]
    Trace --> Jwt["JwtAuthenticationFilter<br/>Bearer 검증, 차단 jti·세션 확인"]
    Jwt --> Sec{"SecurityConfig<br/>공개 경로?"}
    Sec -- "아니고 인증 없음" --> E401["401 AUTH_UNAUTHORIZED"]
    Sec -- "통과" --> Ctrl["Controller<br/>@AuthenticationPrincipal userId"]
    Ctrl --> Svc["Service<br/>@Transactional"]
    Svc --> QRepo["{기능}/repository<br/>QueryDSL"]
    Svc --> JRepo["domain/repository<br/>Spring Data JPA"]
    QRepo --> DS{"readOnly?"}
    JRepo --> DS
    DS -- "예" --> Reader[("Reader DB")]
    DS -- "아니오" --> Writer[("Writer DB")]
    Svc -. "ApiException" .-> Advice["ExceptionAdvice<br/>ErrorResponse"]
    Svc -. "RealtimeNotifier" .-> After["커밋 후 RealtimePublisher"]
```

- **응답:** 성공은 `BaseResponse.ok(data)`(`statusCode`, `message`, `data`), 실패는 `ErrorResponse`(`statusCode`, `message`, `method`, `path`, `timestamp`)다. HTTP 상태와 오류 코드는 `ApiStatus` 한 곳에만 있다.
- **DB 라우팅:** `MainDataSourceConfig`가 `@Transactional(readOnly = true)`면 Reader로, 아니면 Writer로 보낸다. 로컬에서는 둘 다 같은 MySQL이다.
- **시간:** `ClockConfig`의 `Clock` 빈을 쓴다. 테스트에서 시각을 고정하려고 둔다.
- **스케줄:** `SchedulingConfig`가 켜고, `CoupleDataPurgeService`가 매일 04:00(UTC)에 돈다.

### 패키지

| 패키지 | 내용 |
| --- | --- |
| `common/` | `advice/ExceptionAdvice`, `exception/ApiException`, `response/`(BaseResponse·ErrorResponse·PageResponse), `type/`(ApiStatus·RedisKeys), `constants/`(Constants·ColorPalette), `component/RedisComponent`, `util/LunarCalendars`(한국 음력 변환, ICU4J), `controller/HealthController` |
| `config/` | `MainDataSourceConfig`(Writer/Reader + JPA + QueryDSL), `OpenApiConfig`(Swagger 그룹), `ClockConfig`, `SchedulingConfig` |
| `config/security/` | `SecurityConfig`(필터 체인, CORS, 공개 경로), JWT 필터(서명·차단 jti·세션 존재 확인)·401/403 핸들러 |
| `config/security/oauth/` | 소셜 로그인: 인가 요청을 Redis에 저장, 성공 시 토큰 발급 후 프론트로 리다이렉트 |
| `config/jwt/` | `JwtTokenProvider`: 액세스·리프레시 토큰 생성·검증 |
| `config/websocket/` | `WebSocketConfig`(`/ws`, 메모리 브로커 `/queue`), `StompAuthInterceptor`(CONNECT 인증, 구독 제한) |
| `domain/entity/` | JPA 엔티티(모두 `BaseAudit` 상속)와 enum |
| `domain/repository/` | Spring Data JPA 리포지토리 |
| `auth/` | 토큰 갱신·로그아웃, 로그인된 기기(`AuthSessionStore`: 기기별 세션을 Redis에, `DeviceNames`: User-Agent → 기기 이름), 개발용 로그인(`DevAuthController`, local 프로필에서만) |
| `user/` | 내 정보 조회·수정(닉네임·생일·색·시간대) |
| `couple/` | 초대 코드, 연결·해제, 사귄 날, 해제 30일 뒤 정리(`CoupleDataPurgeService`) |
| `event/` | 일정 CRUD. 아래 표 참고 |
| `comment/` | 일정 댓글 |
| `anniversary/` | 기념일 조회(자동·생일·음력 계산 포함)와 직접 추가 기념일 CRUD, 음력 해 조회(`LunarController`) |
| `holiday/` | 한국 공휴일 조회. `HolidayCalculator`가 음력·대체공휴일까지 계산하고, 선거일·임시공휴일만 `config/holiday/extra-holidays.yml`에서 읽는다(DB 없음) |
| `wish/` | 위시리스트 CRUD, 다녀옴 체크, 위시 항목으로 일정 만들기(`EventService` 재사용) |
| `realtime/` | 실시간 메시지 발행·중계 |

일정 패키지는 클래스가 많아서 따로 적는다.

| 클래스 | 역할 |
| --- | --- |
| `EventService` | 조회·생성·수정·삭제의 입구. 권한·버전 확인 후 `EventEditor`에 맡긴다 |
| `EventEditor` | 반복 일정 범위별 수정·삭제(이 일정만/이후 모두/전체), 댓글 회차 옮기기 |
| `EventRecurrence` | 반복 규칙으로 기간 안의 회차를 계산, 회차 찾기, 마지막 회차 끝 계산 |
| `EventTimes` | 종일·시간 일정의 시작·끝 계산과 검증 |
| `EventAudience` | 실시간 메시지와 댓글을 누구에게 보낼지(공개 범위 반영) |
| `EventQueryRepository` | 기간 조회 QueryDSL(상대 PRIVATE 제외) |

### 설정 파일

- `application.yml`: 공통 값과 프로필 선택
- `config/datasource/datasource-{local,dev,stg,prd}.yml`: DB 접속
- `config/environment/environment-{profile}.yml`: JWT 비밀키, 프론트 주소, 쿠키, Swagger 켜기 등
- `config/holiday/extra-holidays.yml`: 선거일·임시공휴일 목록(모든 프로필 공통)
- 비밀 값은 환경 변수로 넣고, 로컬 키는 gitignore된 `.env`에 둔다.
- Swagger는 local/dev/stg에서만 켠다: `http://localhost:9091/api/swagger-ui.html`

## 3. 프론트엔드 (duri-web)

React 19, TypeScript, Vite 7, PWA, Tailwind 4 + shadcn/ui.

### 폴더

| 폴더 | 내용 |
| --- | --- |
| `src/app/router/` | 라우트 정의. 가드는 `features/auth/components/RouteGuard`(로그인), `features/couple/components/CoupleGuard`(커플 연결) |
| `src/app/layout/` | 하단 탭바 레이아웃, 커플 색을 CSS 변수로 넣는 `useCoupleColors` |
| `src/app/realtime/` | STOMP 연결(`useRealtime`)과 메시지 → 다시 불러올 쿼리 키 매핑 |
| `src/app/stores/` | Zustand: 액세스 토큰(`useAuthStore`, 메모리에만), 캘린더 보기(`useCalendarViewStore`) |
| `src/app/providers/` | TanStack Query 클라이언트 |
| `src/features/{기능}/` | `apis/`(API 함수), `hooks/`(쿼리 훅), `pages/`, `components/`, `types/`, `utils/` |
| `src/shared/apis/instance.ts` | axios 인스턴스: 토큰 붙이기, 401이면 한 번만 갱신 후 재시도 |
| `src/shared/components/` | 여러 기능이 함께 쓰는 화면 조각: `PageHeader`(탭 화면 제목), `SubPageHeader`(뒤로 가기가 있는 제목), `ConfirmDialog`(삭제·해제·로그아웃 확인 창), `FloatingAddLink`(우하단 추가 버튼), `EmptyState`, `Avatar` |
| `src/shared/components/ui/` | shadcn 컴포넌트 |
| `src/shared/utils/` | 기능과 무관한 도우미: `date.ts`(날짜 키 `dayKey`, 요일 이름, 날짜 표시), `apiError.ts`, `timezone.ts` |
| `src/shared/constants/` | `apiStatus.ts`(서버 `ApiStatus`와 이름 맞춤), `colors.ts`(팔레트) |
| `src/test/` | msw 핸들러, 렌더 도우미 |

### 라우트와 가드

```mermaid
flowchart TB
    Public["공개<br/>/login · /auth/callback · /couple/join"]
    RG["RouteGuard<br/>액세스 토큰 없으면 갱신 시도, 실패 시 /login"]
    RT["RealtimeOutlet<br/>STOMP 연결 하나 유지"]
    Connect["/couple/connect<br/>커플 연결 화면"]
    CG["CoupleGuard<br/>커플 없으면 /couple/connect"]
    Layout["AppLayout (하단 탭바)"]
    Pages["/ 홈 · /calendar · /events/* · /anniversaries/* · /wishes/* · /my/*"]

    RG --> RT --> Connect
    RT --> CG --> Layout --> Pages
```

### 상태 관리

- **서버 데이터:** TanStack Query. 쿼리 키는 기능별 훅에 있다(`eventsQueryKey`, `commentsQueryKey`, `anniversariesQueryKey`, `wishesQueryKey`, `myCoupleQueryKey`, `meQueryKey`).
- **실시간 반영:** 메시지에는 데이터가 없다. 받으면 해당 쿼리를 invalidate해서 다시 불러온다.
- **클라이언트 상태:** Zustand. 액세스 토큰은 메모리에만 두고, 새로고침하면 리프레시 쿠키로 다시 받는다.

## 4. 기능별 코드 위치

| 기능 | 백엔드 | 프론트 |
| --- | --- | --- |
| 로그인·토큰 | `auth/`, `config/security/`, `config/jwt/` | `features/auth/`, `shared/apis/instance.ts`, `features/auth/components/RouteGuard` |
| 내 정보·설정 | `user/` | `features/user/` (MyPage, ProfileEditPage, SettingsPage, DevicesPage) |
| 커플 연결 | `couple/` | `features/couple/` (CoupleConnectPage, CoupleJoinPage, CoupleGuard) |
| 일정·반복 | `event/` | `features/event/` (CalendarPage, EventDetailPage, EventCreatePage, EventEditPage. 작성·수정의 상태는 `hooks/useEventCreate`, `hooks/useEventEdit`) |
| 댓글 | `comment/` | `features/comment/` (일정 상세 안의 댓글 영역) |
| 기념일 | `anniversary/` | `features/anniversary/`, 홈·캘린더 표시 |
| 공휴일 | `holiday/` | `features/event/`의 `useHolidays`(캘린더 전용) |
| 위시리스트 | `wish/` | `features/wish/` (WishPage, WishFormPage), "일정 잡기"는 `features/event/hooks/useEventCreate`의 `?wish=` |
| 실시간 | `realtime/`, `config/websocket/` | `app/realtime/` |
| 홈 | (일정·기념일·커플 API 조합) | `features/home/` |

## 5. 품질 관리

- **로컬:** `.githooks/pre-commit`이 커밋 전에 Checkstyle·PMD(백엔드), ESLint·Prettier·tsc(프론트)를 돌린다.
- **CI:** `.github/workflows/be-ci.yml`(Checkstyle·PMD·테스트·JaCoCo), `fe-ci.yml`(lint·format·typecheck·test·build). 각 폴더가 바뀐 커밋에서만 돈다.
- **테스트:** 백엔드 DB 통합 테스트는 Testcontainers(MySQL·Redis)로 `IntegrationTestSupport`를 상속한다. 프론트는 Vitest + Testing Library + msw.
- **QA:** 기능마다 브라우저 시나리오를 [qa/scenarios.md](qa/scenarios.md)에 두고, 결과 보고서는 `.qa-reports/`에 남긴다.
