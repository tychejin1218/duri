# 통합 테스트 시나리오

실제 로컬 환경(duri-api, MySQL, Redis, Vite 개발 서버)에 붙여 ego lite 브라우저로 확인하는 시나리오다.
Vitest·JUnit 자동 테스트가 목업이나 컨테이너로 확인하는 동작을, 실제 화면과 실제 소셜 로그인으로 한 번 더 본다.

| 구분 | 자동 테스트 (Vitest, JUnit) | 이 시나리오 |
| --- | --- | --- |
| 백엔드 | msw 목업 / Testcontainers | 실제 로컬 BE, MySQL, Redis |
| 로그인 | 가짜 OAuth 사용자 | 실제 카카오·구글 계정 |
| 확인 범위 | 함수·화면 동작 | 화면 + DB·Redis 부수 효과 + 모바일 화면 이상 여부 |

## 공통 규칙

- **사전 조건:** `docker compose up -d`(MySQL 3307, Redis 6380), `./gradlew bootRun`(9091), `npm run dev`(5173)가 떠 있어야 한다. SSL 검사 프록시 환경이면 `~/.duri/truststore.jks` 가 있어야 카카오 로그인이 된다 (README "프록시 SSL 검사 환경").
- **화면 크기:** 모바일 기준 390×844 로 맞춰 확인한다 (CLAUDE.md "모바일(390px) 기준").
- **계정 역할**
  - 브라우저(ego lite): 개발 계정 A, 카카오 계정, 구글 계정
  - API(curl): 개발 계정 B. 같은 브라우저에서 두 계정에 로그인하면 리프레시 토큰 쿠키가 하나라 서로 덮어쓴다
- **세션 주의:** 리프레시 토큰은 사용자당 하나다. API 로 A 를 로그인시키면 브라우저의 A 세션이 다음 갱신 때 끊긴다. 그래서 A 는 브라우저에서만 로그인한다.
- **데이터 준비:** 시작 전에 A·B 를 커플이 없는 상태로 만들고, 이전 A·B 커플 행도 지운다. 해제만 하면 30일 안 재연결 규칙 때문에 이전 사귄 날이 복구돼 QA-COUPLE-04 의 "사귄 날을 입력해 주세요" 를 볼 수 없다.
  ```bash
  docker exec duri-mysql mysql -uduri -pduri duri -e "DELETE FROM couple WHERE (user_a_id, user_b_id) = ((SELECT id FROM users WHERE provider_id='dev-a'), (SELECT id FROM users WHERE provider_id='dev-b'))"
  ```
- **날짜 입력 (자동화):** ego lite 의 `page.fill` 은 React 가 관리하는 `type=date` 값을 바꾸지 못한다. `HTMLInputElement` 의 value setter 로 값을 넣고 `input` 이벤트를 보낸다.
- **증거:** 실패하면 스크린샷과 응답 헤더 `X-Trace-Id` 를 남기고, traceId 로 BE 로그를 찾는다.
- **결과:** `.qa-reports/<실행 시각>/report.md` 에 시나리오별 PASS/FAIL 과 참고 사항, 스크린샷을 남긴다.

DB·Redis 조회:

```bash
docker exec duri-mysql mysql -uduri -pduri duri -e "<SQL>"
docker exec duri-redis redis-cli <명령>
```

## 시나리오 목록

| ID | 이름 | 비고 |
| --- | --- | --- |
| QA-AUTH-01 | 로그인 없이 보호 경로 접근 | |
| QA-AUTH-02 | 개발 계정 로그인과 세션 유지 | |
| QA-AUTH-03 | 로그아웃과 토큰 차단 | |
| QA-AUTH-04 | 소셜 로그인 실패 안내 | |
| QA-AUTH-05 | 카카오 로그인 | 카카오 계정이 ego lite 에 로그인돼 있어야 함 |
| QA-AUTH-06 | 구글 로그인 | 구글 계정이 ego lite 에 로그인돼 있어야 함 |
| QA-COUPLE-01 | 커플 없으면 연결 화면 | |
| QA-COUPLE-02 | 초대 코드 표시와 재발급 | |
| QA-COUPLE-03 | 잘못된 코드 입력 | |
| QA-COUPLE-04 | 상대가 내 코드로 연결 | B 는 API |
| QA-COUPLE-05 | 사귄 날과 D-day | |
| QA-COUPLE-06 | 연결 해제와 30일 내 재연결 복구 | |
| QA-COUPLE-07 | 공유 링크로 들어오기 | |
| QA-PROFILE-01 | 프로필 수정 | |
| QA-UI-01 | 모바일 화면 점검 | 스크린샷으로 판단 |
| QA-ACCESS-01 | 휴대폰(LAN 주소) 접속 | |

API 검증으로 충분해 이 문서에서 다루지 않는 것: 이미 연결된 사람의 코드 입력(409), 동시 수락, 코드 입력 10회 제한(429), 30일이 지난 재연결. JUnit `CoupleServiceTest` 가 확인한다.

---

## QA-AUTH-01 로그인 없이 보호 경로 접근

**단계**
1. 로그인하지 않은 상태로 `/`, `/my`, `/couple/connect` 를 차례로 연다.

**기대 결과**
- 세 경로 모두 `/login` 으로 이동하고 "카카오로 시작하기", "Google로 시작하기", 개발 계정 A/B 버튼이 보인다.

## QA-AUTH-02 개발 계정 로그인과 세션 유지

**단계**
1. `/login` 에서 "개발 계정 A" 를 누른다.
2. 이동한 화면에서 새로고침한다.

**기대 결과**
- 1번 뒤 커플이 없으면 `/couple/connect`, 있으면 `/` 로 간다.
- 2번 뒤에도 로그인 화면으로 가지 않고 같은 화면이 유지된다 (쿠키로 세션 복구).

**부수 효과**
- `redis-cli EXISTS DURI:AUTH:REFRESH_TOKEN:<A 번호>` 가 `1`
- 브라우저에서 `document.cookie` 에 `duri_refresh` 가 보이지 않는다 (httpOnly)

## QA-AUTH-03 로그아웃과 토큰 차단

**단계**
1. 로그인한 상태에서 로그아웃한다 (커플이 있으면 마이 탭, 없으면 연결 화면의 "다른 계정으로 로그인").
2. 뒤로 가기 또는 `/my` 로 다시 들어간다.

**기대 결과**
- 1번 뒤 `/login` 으로 간다.
- 2번에서 다시 `/login` 으로 간다.

**부수 효과**
- `DURI:AUTH:REFRESH_TOKEN:<A 번호>` 가 사라진다.
- `DURI:AUTH:ACCESS_TOKEN_DENY:*` 에 키가 하나 생긴다 (로그아웃한 액세스 토큰).

## QA-AUTH-04 소셜 로그인 실패 안내

**단계**
1. `/login?error=oauth` 를 연다.

**기대 결과**
- "로그인하지 못했어요. 다시 시도해주세요." 안내가 버튼 위에 보인다.

## QA-AUTH-05 카카오 로그인

**단계**
1. `/login` 에서 "카카오로 시작하기" 를 누른다. 카카오 로그인·동의 화면이 나오면 사람이 처리한다.
2. Duri 로 돌아온 뒤 화면을 확인한다.

**기대 결과**
- Duri 로 돌아오고, 카카오 계정은 커플이 없으므로 `/couple/connect` 가 보인다.
- 연결 화면 하단 "다른 계정으로 로그인" 으로 로그아웃할 수 있다.

**부수 효과**
- `users` 에 `provider='KAKAO'` 행이 하나뿐이다 (재로그인해도 늘지 않는다).

## QA-AUTH-06 구글 로그인

QA-AUTH-05 와 같다. "Google로 시작하기" 로 진행하고 `provider='GOOGLE'` 행을 확인한다.

## QA-COUPLE-01 커플 없으면 연결 화면

**단계**
1. 커플이 없는 개발 계정 A 로 로그인한 뒤 `/`, `/calendar`, `/my` 를 차례로 연다.

**기대 결과**
- 모두 `/couple/connect` 로 이동한다. 하단 탭바는 보이지 않는다.

## QA-COUPLE-02 초대 코드 표시와 재발급

**단계**
1. 연결 화면에서 내 초대 코드와 남은 시간을 확인한다.
2. 새로고침한다.

**기대 결과**
- 코드는 6자리이고 `23456789ABCDEFGHJKMNPQRSTUVWXYZ` 문자만 쓴다 (0 O 1 I L 없음).
- 남은 시간이 "23시간 5x분 남음" 처럼 24시간 안쪽으로 보인다.
- 2번 뒤에도 같은 코드가 보인다 (유효한 코드 재사용).

**부수 효과**
- `couple_invite` 에 A 의 미사용 코드가 하나다.

## QA-COUPLE-03 잘못된 코드 입력

**단계**
1. 입력칸에 `abc` 를 입력한다.
2. 입력칸을 지우고 `zz zz zz` 를 입력한 뒤 "연결하기" 를 누른다.
3. 입력칸에 내 코드를 입력하고 "연결하기" 를 누른다.

**기대 결과**
- 1번: 입력칸이 `ABC` 로 바뀌고 "연결하기" 가 비활성이다.
- 2번: 입력칸이 `ZZZZZZ` 로 바뀌고 "초대 코드를 찾을 수 없습니다. 코드를 다시 확인해주세요." 가 보인다.
- 3번: "내 초대 코드는 입력할 수 없습니다." 가 보인다.

**부수 효과**
- 2번 뒤 `redis-cli GET DURI:COUPLE:INVITE_FAIL:<A 번호>` 가 `1` (내 코드 입력은 횟수에 넣지 않는다)

## QA-COUPLE-04 상대가 내 코드로 연결

**단계**
1. A 의 연결 화면을 연 채로, B(API) 가 A 의 코드를 소문자로 수락한다: `POST /api/couples/invites/<code 소문자>/accept`
2. A 화면을 지켜본다.

**기대 결과**
- B 의 응답에 `partner.nickname` 이 "개발 계정 A".
- A 화면이 새로고침 없이 5초 안에 홈으로 바뀌고 "개발 계정 A · 개발 계정 B" 와 "사귄 날을 입력해 주세요" 가 보인다. 이름 색은 나 `me`(파랑), 상대 `partner`(주황).

**부수 효과**
- `couple` 에 ACTIVE 행 하나, `user_a_id < user_b_id`
- A 의 초대 코드 `used_at` 이 채워진다.
- `DURI:COUPLE:INVITE_FAIL:<A 번호>` 는 남아 있어도 되지만 B 의 실패 키는 없다.

## QA-COUPLE-05 사귄 날과 D-day

**단계**
1. 홈의 날짜 입력에 오늘로부터 99일 전 날짜를 넣고 "저장" 한다.
2. 마이 탭에서 사귄 날이 "YYYY년 M월 D일" 로 보이는지 확인하고 "수정" 으로 9일 전으로 바꾼다.
3. 홈으로 돌아간다.
4. B(API) 로 `GET /api/couples/me` 를 조회한다.
5. B(API) 로 내일 날짜를 `PATCH /api/couples/me` 한다.

**기대 결과**
- 1번 뒤 홈에 "D+100".
- 3번 뒤 홈에 "D+10".
- 4번 응답의 `dday` 가 10.
- 5번은 400 `VALIDATION_INVALID_REQUEST` ("사귄 날은 오늘 이후로 정할 수 없습니다.").
- 화면의 날짜 입력은 오늘 이후를 고를 수 없다 (`max` 가 오늘).

## QA-COUPLE-06 연결 해제와 30일 내 재연결 복구

**단계**
1. 마이 탭 "연결 해제" → 대화상자 문구 확인 → "취소".
2. 다시 "연결 해제" → "해제".
3. B(API) 로 `GET /api/couples/me` 를 조회한다.
4. B(API) 로 초대 코드를 발급하고, A 화면의 입력칸에 그 코드를 넣어 "연결하기" 한다.

**기대 결과**
- 1번: 대화상자에 "30일 안에 개발 계정 B님과 다시 연결하면 지금 기록이 그대로 돌아와요" 가 보이고, 취소하면 그대로 마이 탭.
- 2번: A 가 `/couple/connect` 로 간다.
- 3번: `data` 가 null.
- 4번: A 가 홈으로 가고 사귄 날이 복구돼 "D+10".

**부수 효과**
- 2번 뒤 `couple.status='DISCONNECTED'`, `disconnected_at` 채워짐, `active_user_a_id` NULL.
- 4번 뒤 같은 `couple.id` 가 다시 ACTIVE (새 행이 생기지 않는다).

## QA-COUPLE-07 공유 링크로 들어오기

**단계**
1. B(API) 와 연결을 해제한 상태에서, B 가 초대 코드를 발급한다.
2. A 를 로그아웃한 뒤 `/couple/join?code=<B 코드 소문자>` 를 연다.
3. 로그인 화면에서 "개발 계정 A" 로 로그인한다.

**기대 결과**
- 2번 뒤 `/login` 으로 간다.
- 3번 뒤 `/couple/connect` 의 입력칸에 B 의 코드가 대문자로 미리 채워져 있다. "연결하기" 를 누르면 홈으로 간다.

## QA-PROFILE-01 프로필 수정

**단계**
1. 마이 탭에서 프로필 카드를 눌러 `/my/profile` 로 간다.
2. 닉네임을 공백만 남기면 "저장" 이 비활성인지 본다.
3. 닉네임 `QA 민수`, 생일 `1995-03-20` 으로 저장한다.
4. 홈으로 간다. B(API) 로 `GET /api/couples/me` 를 조회한다.
5. 원래 닉네임 "개발 계정 A" 로 되돌린다.

**기대 결과**
- 3번 뒤 `/my` 로 돌아오고 카드에 "QA 민수".
- 4번: 홈 이름 줄에 "QA 민수", B 응답의 `partner.nickname` 이 "QA 민수", `partner.birthday` 가 `1995-03-20`.

## QA-UI-01 모바일 화면 점검

390×844 에서 로그인, 커플 연결, 홈(사귄 날 입력 전·후), 캘린더, 기념일, 마이, 프로필 수정, 연결 해제 대화상자, 404 화면을 스크린샷으로 확인한다.

**기대 결과**
- 글자가 잘리거나 겹치지 않고, 가로 스크롤이 없다.
- 하단 탭바가 내용을 가리지 않는다. 캘린더의 일정 추가 버튼이 탭바 위에 있다.
- 색은 design.md 토큰만 보인다 (그림자, 그라데이션, 이모지 없음). 카카오 버튼만 노란색.
- 터치 대상(버튼, 탭)이 44px 이상이다.

## QA-ACCESS-01 휴대폰(LAN 주소) 접속

**단계**
1. 맥 IP(`ipconfig getifaddr en0` 등)로 `http://<맥 IP>:5173/login` 을 연다.
2. 개발 계정 A 로 로그인한다.

**기대 결과**
- 로그인 화면이 열리고, 로그인 후 연결 화면 또는 홈으로 간다 (API 가 Vite 프록시로 백엔드에 닿는다).
- 연결 화면의 "코드 복사" 를 누르면 "코드를 복사했어요." 가 보인다 (HTTPS 가 아니어서 대체 복사 방식).
