# Duri (두리)

연인 두 사람이 일정과 기념일을 함께 관리하는 커플 캘린더.

- 기획서: [docs/spec.md](docs/spec.md)
- 디자인 가이드: [docs/design.md](docs/design.md)

## 구조

```
duri/
├─ duri-api/          # Spring Boot (Java 21)
├─ duri-web/          # React + TypeScript + Vite (PWA)
├─ docs/
├─ docker-compose.yml # PostgreSQL, Redis
└─ CLAUDE.md
```

## 로컬 실행

```bash
cp .env.example .env
docker compose up -d
```

- PostgreSQL: `localhost:5432` (db/user/password는 `.env`)
- Redis: `localhost:6379`
