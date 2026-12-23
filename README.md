<img src="./assets/smallerLogo.png" width="120" alt="mate" />

[![CI](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml/badge.svg)](https://github.com/GSCotrim/Mate/actions/workflows/ci.yml)

## About

Mate (product name: Sabiá) is a learning platform for Brazilian university-entrance exam prep. Students work through structured tracks of lessons and exercises, with their progress tracked across sessions. Pre-launch: in testing via emulator and distributed test builds, no production users yet.

Monorepo: `backend/` (Kotlin / Spring Boot API) and `frontend/` (Flutter app — see `frontend/README.md`).

## Stack

- Kotlin 2.2 (K2 compiler) on Java 21 LTS
- Spring Boot 3.5 + Spring Security (JWT + Google OAuth2)
- PostgreSQL 18 + Flyway
- bucket4j (rate limiting)
- Gradle 9.1
- Media: Cloudflare R2 (S3-compatible), DSN-gated, presigned-URL ingest/serve
- Error reporting: Sentry (backend + app), DSN-gated — off unless configured
- App: Flutter + Riverpod + go_router + dio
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
- `MEDIA_ENABLED` — turn on lesson media (default `false`; with it off a no-op storage port is wired: a media upload request carrying the operator secret gets 503, every other caller gets 401 or 403). When `true`, these are required: `MEDIA_BUCKET`, `MEDIA_REGION` (R2 wants the literal `auto`), `MEDIA_ENDPOINT` (the account-root R2 endpoint, no bucket suffix), `MEDIA_ACCESS_KEY`, `MEDIA_SECRET_KEY`. Private bucket; bytes flow device↔R2 via presigned URLs, never through the API. See `docs/first-deployment-runbook.md` §8.
- `MEDIA_OPERATOR_SECRET` — the secret that authorizes media upload (`POST /api/v1/media` and its confirm), sent in the `X-API-Key` header; a user token does not grant access. Default empty: while it is unset, blank or shorter than 32 characters, upload is closed for everyone and the rest of the API is unaffected. For a local ingest, export one value of 32+ characters (for example `openssl rand -hex 32`) in the shell that runs `make dev` and in the shell that runs `./gradlew ingestMedia --args="http://localhost:8080 <file> <altText>"`; the CLI reads the variable and takes no token argument.
- `SENTRY_DSN` — enable backend error reporting (default empty = disabled; local dev, CI, tests, and demo mode never report). The app takes its own DSN via `--dart-define=SENTRY_DSN=...`. See runbook §9.

Run locally — a `Makefile` fronts the dev scripts (run `make` for the menu):

```bash
make dev          # full local stack: Docker Postgres + backend + Flutter app
make test         # backend unit suite + Flutter tests
make run-live     # run the app against the deployed backend
make analyze      # flutter analyze
```

Under the hood these call `scripts/start-dev.sh` / `scripts/run-live.sh`. The backend alone:

```bash
docker compose up -d           # Start Postgres
./gradlew bootRun              # Start the API
./gradlew test                 # Unit tests
./gradlew integrationTest      # Integration tests (requires Docker)
```

## License

See [LICENSE](LICENSE).