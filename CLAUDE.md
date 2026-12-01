# CLAUDE.md

커플 캘린더 서비스 **Duri**의 모노레포. 작업 전 아래 문서를 기준으로 삼는다.

- 기획·도메인·API: `docs/spec.md`
- 디자인 규칙: `docs/design.md`

## 구조

- `duri-api/` — Spring Boot 3, Java 21, Gradle. 패키지 `com.duri`
- `duri-web/` — React + TypeScript + Vite + PWA, Tailwind + shadcn/ui
- `docker-compose.yml` — PostgreSQL, Redis (로컬 개발용)

## 백엔드 규칙

- 도메인별 패키지: `couple/`, `event/`, `anniversary/`, `comment/`, `user/`, `auth/`, `global/`
  - 각 도메인 안에 `api/`(Controller, DTO), `application/`(Service), `domain/`(Entity, Repository)
- 시각은 `Instant`(UTC)로 저장, 종일 일정은 `LocalDate`. 일정에 `timezone` 저장
- 공개 범위(visibility) 필터는 반드시 서버에서 적용. BUSY는 응답에서 제목·장소·메모 제거
- 스키마 변경은 Flyway 마이그레이션(`src/main/resources/db/migration`)으로만
- 엔티티를 컨트롤러 응답으로 직접 반환하지 않는다. Request/Response DTO는 record
- 에러는 `{ code, message }` 형식, `@RestControllerAdvice`로 처리
- 실시간 이벤트는 커밋 후(`@TransactionalEventListener(AFTER_COMMIT)`) 전송
- 서비스 로직에는 테스트 작성. DB 통합 테스트는 Testcontainers(PostgreSQL)

## 프론트엔드 규칙

- 기능별 폴더: `src/features/{auth,couple,home,event,anniversary,comment}`
- 서버 데이터는 TanStack Query, 클라이언트 상태는 Zustand
- UI는 shadcn/ui 컴포넌트를 우선 사용하고, 색·간격·모서리는 `docs/design.md`의 토큰만 사용
- 모바일(390px) 기준으로 먼저 만들고 하단 탭바 레이아웃 유지
- 아이콘은 lucide-react, 이모지 아이콘 금지

## 작업 방식

- 한 번에 한 기능(또는 한 화면)씩: 백엔드 API → 테스트 → 프론트 화면
- 기획과 다르게 구현해야 하면 `docs/spec.md`를 먼저 수정
- 커밋 메시지는 한국어 가능, 형식: `feat: 커플 초대 코드 발급 API`
