<img src="./assets/smallerLogo.png" width="120" alt="mate" />

[![CI](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml/badge.svg)](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml)

## About

Mate is a learning platform. Students work through structured tracks of lessons and exercises, with their progress tracked across sessions.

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

- `GOOGLE_ANDROID_CLIENT_ID` / `GOOGLE_ANDROID_REDIRECT_URI` and `GOOGLE_IOS_CLIENT_ID` / `GOOGLE_IOS_REDIRECT_URI` — public OAuth clients (no client secret) registered in the Google Cloud console for the Android and iOS apps respectively, each keyed to the app's package/bundle ID + signing cert and paired with its deep-link redirect URI. The mobile client sends `{code, codeVerifier, platform}` to `POST /api/v1/users/oauth/google/exchange`; the server selects the matching pair from `platform`. Omit a pair to disable PKCE for that platform — requests with that platform then return 401.
- `GOOGLE_TOKEN_ENDPOINT` — override Google's OIDC token endpoint (test sandboxes only). Defaults to `https://oauth2.googleapis.com/token`.
- `AUTH_PASSWORD_ENABLED` — enable email/password register, login, and change-password (default `false`). Left off at launch (Google-only) until email infrastructure for verification and reset exists; while off, those three endpoints return 404 and Google sign-in is the sole auth path.
- `FEATURE_STREAKS_ENABLED` — enable the daily-streak feature (default `true`). While off, `GET /api/v1/me/streak` returns 404 and clients hide the streak UI.
- `CONTENT_DIR` — directory the content-sync pipeline reads course YAML from (default `content`).
- `CONTENT_SYNC_ON_STARTUP` — sync course content from `CONTENT_DIR` into the database on application startup (default `false`). For production, content publishes out-of-band instead: pushes to `main` touching `content/**` trigger `.github/workflows/content-sync.yml`, which runs the app in sync-only mode (`--spring.profiles.active=sync`) against the prod database and exits.
- `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD` — override the local Postgres connection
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