# Duri (두리)

연인 두 사람이 일정과 기념일을 함께 관리하는 커플 캘린더.

- 기획서: [docs/spec.md](docs/spec.md)
- 디자인 가이드: [docs/design.md](docs/design.md)
- 구현 문서: [아키텍처](docs/architecture.md), [DB 명세](docs/db.md), [시스템 흐름](docs/flows.md), [API 명세](docs/api.md)
- 기능 테스트: [테스트용 앱 안내](docs/qa/app-guide.md), [시나리오](docs/qa/scenarios.md)

## 구조

```
duri/
├─ duri-api/          # Spring Boot 4.1 · Java 25 · JPA/QueryDSL · Flyway · MySQL 8 · Redis
├─ duri-web/          # React 19 · TypeScript · Vite 7 · PWA · Tailwind 4 + shadcn/ui
├─ docs/
├─ .githooks/         # pre-commit 정적 검사
├─ .github/workflows/ # BE, FE CI
├─ docker-compose.yml # MySQL(3307), Redis(6380)
└─ CLAUDE.md
```

## 준비물

- JDK 25 (`duri-api/.sdkmanrc`, `sdk env`로 맞춘다)
- Node 22 (`duri-web/.nvmrc`, `nvm use`로 맞춘다)
- Docker (로컬 DB와 테스트용 Testcontainers)

## 로컬 실행

백엔드 골격은 `spring-react-boilerplate/springboot-boilerplate`(Boot 4, 패키지 구조, `BaseResponse`/`ErrorResponse`, 프로파일별 설정, Writer/Reader 분리)를 따른다.
MySQL과 Redis 포트는 보일러플레이트(3306, 6379)와 동시에 띄울 수 있게 3307, 6380을 쓴다.

```bash
cp .env.example .env
docker compose up -d
git config core.hooksPath .githooks   # 클론 후 한 번
```

백엔드 (http://localhost:9091/api, Swagger: http://localhost:9091/api/swagger-ui.html)

```bash
cd duri-api
./gradlew bootRun
```

프론트엔드 (http://localhost:5173)

```bash
cd duri-web
npm install
npm run dev
```

프론트는 API를 상대 경로(`/api`)로 호출하고, Vite 개발 서버가 `/api`(REST와 WebSocket `/api/ws`)를 백엔드(`localhost:9091`)로 프록시한다.
그래서 CORS 설정 없이 같은 오리진으로 동작한다.

## 로그인

- 로컬에서는 로그인 화면의 **개발 계정 A / B** 버튼으로 소셜 로그인 없이 들어갈 수 있다 (local 프로파일 전용 `POST /api/auth/dev-login`). 휴대폰 확인과 커플 기능처럼 계정 두 개가 필요할 때 쓴다.
- 리프레시 토큰은 httpOnly 쿠키(`Path=/api/auth`), 액세스 토큰은 FE 메모리에만 둔다. 흐름은 `docs/spec.md` "인증".

### 소셜 로그인 설정 (카카오, 구글)

키를 루트 `.env`(git 제외)에 넣으면 `duri-api`가 읽는다. 키가 없으면 해당 버튼은 제공자 화면에서 오류가 난다.

**카카오** ([Kakao Developers](https://developers.kakao.com) → 내 애플리케이션)
1. 앱 추가 → 앱 키의 **REST API 키**가 `KAKAO_CLIENT_ID`
2. 카카오 로그인 활성화, Redirect URI 에 `http://localhost:5173/api/login/oauth2/code/kakao` 등록
3. 동의항목: 닉네임, 프로필 사진 (이메일은 비즈 앱 전환 후 선택)
4. 보안 → Client Secret 을 사용하면 그 값이 `KAKAO_CLIENT_SECRET`

**구글** ([Google Cloud Console](https://console.cloud.google.com) → API 및 서비스 → 사용자 인증 정보)
1. OAuth 동의 화면 구성 (외부, 테스트 사용자에 내 계정 추가)
2. OAuth 클라이언트 ID 만들기 → 웹 애플리케이션
3. 승인된 리디렉션 URI 에 `http://localhost:5173/api/login/oauth2/code/google`
4. 클라이언트 ID·보안 비밀이 `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`

제공자는 사설 IP(`http://172.x.x.x`) 리디렉션을 받지 않으므로 휴대폰에서 실제 소셜 로그인을 시험하려면 HTTPS 터널 주소를 등록하고 `OAUTH2_REDIRECT_BASE_URL`, `FRONTEND_URL` 을 그 주소로 바꾼다. 휴대폰 화면 확인은 개발 계정으로 하면 된다.

## 휴대폰에서 확인하기

1. 맥과 휴대폰을 같은 Wi-Fi에 연결한다.
2. 백엔드와 `npm run dev`를 띄우면 터미널에 `Network: http://<맥 IP>:5173` 주소가 나온다. 맥 IP는 `ipconfig getifaddr en0`로도 확인할 수 있다.
3. 휴대폰 브라우저에서 그 주소를 연다. API 요청도 같은 주소의 프록시를 거쳐 맥의 백엔드로 간다.

접속이 안 되면 macOS 방화벽(시스템 설정 > 네트워크 > 방화벽)에서 node의 수신 연결을 허용한다.
공용 Wi-Fi처럼 기기끼리 통신을 막는 네트워크에서는 접속할 수 없다.

홈 화면에 추가(PWA 설치)와 서비스 워커는 HTTPS 또는 localhost에서만 동작한다. LAN 주소(http)에서는 화면 확인만 된다.
설치까지 시험하려면 `npm run build && npm run preview`를 HTTPS 터널(예: cloudflared, ngrok)로 연다.

## 선거일·임시공휴일 추가하기

설날·추석·대체공휴일 등은 자동으로 계산한다. 선거일과 임시공휴일만 새로 지정되면 `duri-api/src/main/resources/config/holiday/extra-holidays.yml`에 한 줄 추가하고 백엔드를 다시 띄운다.

```yaml
      - { date: 2028-04-12, name: 국회의원 선거일 }
```

## 테스트와 검사

```bash
cd duri-api && ./gradlew checkstyleMain pmdMain test   # 테스트는 Docker 필요 (Testcontainers)
cd duri-web && npm run lint && npm run typecheck && npm run test:run
```
