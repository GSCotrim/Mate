<img src="./assets/smallerLogo.png" width="120" alt="mate" />

[![CI](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml/badge.svg)](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml)

## About

Mate is a math learning platform. Students work through structured tracks of lessons and exercises, with their progress tracked across sessions. The current focus is on the backend API: authentication, user management, and the foundation for content delivery.

## Stack

- Kotlin 2.2 (K2 compiler) on Java 21 LTS
- Spring Boot 3.5 + Spring Security (JWT + Google OAuth2)
- PostgreSQL 18 + Flyway
- bucket4j (rate limiting)
- Gradle 9.1
- Deploy: Render.com (app) + Neon (Postgres)

## Getting started

Prerequisites: Docker and JDK 21.

Required environment variable:

- `JWT_SECRET` — at least 32 bytes

Optional:

- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` — enables Google OAuth2 sign-in
- `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD` — override the local Postgres connection
- `FRONTEND_OAUTH_REDIRECT_URL` — redirect target after OAuth login
- `RATE_LIMIT_AUTH_CAPACITY`, `RATE_LIMIT_AUTH_PERIOD_SECONDS` — tune auth rate limits

Run locally:

```bash
docker compose up -d           # Start Postgres
./gradlew bootRun              # Start the API
./gradlew test                 # Unit tests
./gradlew integrationTest      # Integration tests (requires Docker)
```

## License

See [LICENSE](LICENSE).