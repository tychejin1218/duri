# CLAUDE.md

커플 캘린더 서비스 **Duri**의 모노레포. 작업 전 아래 문서를 기준으로 삼는다.

- 기획·도메인(무엇을, 왜): `docs/spec.md`
- 디자인 규칙: `docs/design.md`
- 현재 구현(어떻게): `docs/architecture.md`(구성·코드 위치), `docs/db.md`(테이블·Redis 키), `docs/flows.md`(로그인·커플·공개 범위·반복·실시간·충돌 흐름), `docs/api.md`(API 목록·오류 코드. 필드는 Swagger 기준)

## 구조

- `duri-api/` — Spring Boot 4.1, Java 25, Gradle 9.3. 패키지 `com.duri`. 포트 9091, context-path `/api`
- `duri-web/` — React 19 + TypeScript + Vite 7 + PWA, Tailwind 4 + shadcn/ui. Node 22. 포트 5173
- `docker-compose.yml` — MySQL 8, Redis (로컬 개발용)
- 백엔드 골격은 `spring-react-boilerplate/springboot-boilerplate`를 따른다 (MyBatis, 메일, S3, Jasypt는 제외)
- 실행·휴대폰 확인 방법은 `README.md`

## 명령

- BE: `cd duri-api && ./gradlew bootRun` / `./gradlew checkstyleMain pmdMain test` (테스트는 Docker 필요)
- FE: `cd duri-web && npm run dev` / `npm run lint && npm run typecheck && npm run test:run`
- 커밋 전 정적 검사는 `.githooks/pre-commit`이 한다. `--no-verify`로 건너뛰지 않는다

## 백엔드 규칙

- 패키지 구조 (`com.duri`)
  - `common/`: `advice/`(ExceptionAdvice), `exception/`(ApiException), `response/`(BaseResponse, ErrorResponse, PageResponse), `type/`(ApiStatus), `constants/`, `util/`(LunarCalendars), `controller/`(Health)
  - `config/`: `MainDataSourceConfig`(Writer/Reader 분리 + JPA + QueryDSL), `security/`, `web/`, `OpenApiConfig`
  - `domain/entity/`: 모든 JPA 엔티티 (`BaseAudit` 상속), `domain/repository/`: JPA Repository
  - 기능 패키지 `auth/`, `user/`, `couple/`, `event/`, `anniversary/`, `comment/`, `holiday/`, `wish/` 안에 `controller/`, `service/`, `dto/`, 필요하면 `repository/`(QueryDSL)
- 계층: Controller → Service → `{기능}/repository`(QueryDSL) / `domain/repository`(JPA) → MySQL
- 조회 메서드는 `@Transactional(readOnly = true)`(Reader DB로 라우팅), 변경 메서드는 `@Transactional`
- 성공 응답은 `BaseResponse.ok(data)` / `BaseResponse.ok()`. 페이지는 `PageResponse`
- 예외는 `throw new ApiException(ApiStatus.XXX)`. HTTP 상태는 `ApiStatus`에만 둔다. 실패 응답은 `ErrorResponse`(`statusCode`, `message`, `method`, `path`, `timestamp`)
- `ApiStatus` 이름은 FE와의 규약. 바꾸면 `duri-web/src/shared/constants/apiStatus.ts`도 바꾼다. 접두는 도메인(`AUTH_`, `USER_`, `COUPLE_`, `EVENT_`, `COMMENT_`, `ANNIVERSARY_`, `WISH_`) 또는 공통(`VALIDATION_`, `PERMISSION_`, `RESOURCE_`, `SYSTEM_`)
- DTO는 기능별 `XxxDto` 클래스 안의 중첩 record. 생성은 `of(...)`(요청), `from(entity)`(응답) 정적 팩토리로
- 네이밍: Controller/Service `getXxx`, `getXxxList`, `insertXxx`, `updateXxx`, `deleteXxx` / Repository `selectXxx`, `selectXxxList`
- 코드 스타일은 Google Java Style(Checkstyle) + PMD (`duri-api/config/`). 위반 0건이어야 한다. `System.out` 대신 `@Slf4j`
- 설정은 `application.yml` + `config/datasource/datasource-{profile}.yml` + `config/environment/environment-{profile}.yml` (local, dev, stg, prd)
- 시각은 `Instant`(UTC, MySQL `DATETIME(6)`)로 저장, 종일 일정은 `LocalDate`. 일정에 `timezone` 저장
- 공개 범위(visibility) 필터는 반드시 서버에서 적용. BUSY는 응답에서 제목·장소·메모 제거
- 스키마 변경은 Flyway 마이그레이션(`src/main/resources/db/migration`)으로만. JPA `ddl-auto`는 쓰지 않는다
- 엔티티를 컨트롤러 응답으로 직접 반환하지 않는다
- 실시간 이벤트는 커밋 후(`@TransactionalEventListener(AFTER_COMMIT)`) 전송
- 서비스 로직에는 테스트 작성. DB 통합 테스트는 Testcontainers(MySQL)로 `support/IntegrationTestSupport`를 상속. 커플 연결은 `TestUsers.connect`, MockMvc는 `newMockMvc()`, 오류 코드 확인은 `statusOf`를 쓴다
- 연결된 커플이 있어야 하는 기능은 `CoupleRepository.getActiveByUserId`(없으면 `COUPLE_NOT_FOUND`), 사용자 조회는 `UserRepository.getUser`(없으면 `USER_NOT_FOUND`)를 쓴다. 서비스마다 같은 조회 메서드를 다시 만들지 않는다

## 프론트엔드 규칙

- 기능별 폴더: `src/features/{auth,couple,home,event,anniversary,wish,comment,user}` (`user`는 마이 탭)
  - 앱 공통은 `src/app/`(router, layout, providers, stores), 재사용 코드는 `src/shared/`(apis, components/ui, lib, utils)
  - shadcn 컴포넌트는 `src/shared/components/ui/`에 둔다 (`components.json`)
  - 기능 둘 이상이 쓰는 화면 조각·도우미는 `src/shared/`에 둔다. 확인 창은 `ConfirmDialog`, 하위 화면 제목은 `SubPageHeader`, 우하단 추가 버튼은 `FloatingAddLink`, 날짜 키와 요일은 `shared/utils/date.ts`를 쓴다
- API는 `shared/apis/instance.ts`로 상대 경로(`/api`) 호출. 개발 중에는 Vite 프록시가 백엔드(9091)로 넘긴다 (휴대폰 확인도 이 경로)
- 성공 응답은 `ApiResponse<T>`(`statusCode`, `message`, `data`)라서 API 함수에서 `data`만 꺼내 돌려준다. 오류 코드 분기는 `shared/constants/apiStatus.ts`
- 디자인 토큰은 `src/index.css`의 `@theme` (`bg-bg`, `text-ink`, `text-muted`, `border-line`, `bg-subtle`, `text-me`, `text-partner`, `rounded-card`, `rounded-control`)
- 서버 데이터는 TanStack Query, 클라이언트 상태는 Zustand
- UI는 shadcn/ui 컴포넌트를 우선 사용하고, 색·간격·모서리는 `docs/design.md`의 토큰만 사용
- 모바일(390px) 기준으로 먼저 만들고 하단 탭바 레이아웃 유지
- 아이콘은 lucide-react, 이모지 아이콘 금지

## 작업 방식

- 한 번에 한 기능(또는 한 화면)씩: 백엔드 API → 테스트 → 프론트 화면
- 기획과 다르게 구현해야 하면 `docs/spec.md`를 먼저 수정
- 기능을 마치면 바뀐 부분을 구현 문서에도 반영한다: 마이그레이션 → `db.md`, API·`ApiStatus` → `api.md`와 `*ControllerDocs`, 흐름 → `flows.md`, 새 패키지·폴더 → `architecture.md`
- 커밋 메시지는 한국어 가능, 형식: `feat: 커플 초대 코드 발급 API`
