# Mate — Flutter app

The mobile client for Mate, a learning platform for Brazilian university-entrance
exam prep. v1 learning loop: dev sign-in → browse subjects/tracks/lessons → study
a lesson (markdown + LaTeX, interleaved exercises) → answer → mark complete → see
progress/streak.

**Stack:** Flutter, Riverpod (state/DI), go_router (navigation), dio (HTTP),
flutter_secure_storage (tokens), gpt_markdown + flutter_math_fork (content).

## Prerequisites

- Flutter SDK on your `PATH` (`flutter --version`), then `flutter pub get` to fetch
  dependencies. (Keeping the Flutter version aligned between machines is tracked as
  SB-19; commit `pubspec.lock` changes from one machine to avoid churn.)

## Running against a local backend

### Easiest: the whole stack at once

From the repo root, `make dev` starts Docker Postgres, the backend (dev profile,
dev-login enabled), and this app together (via `scripts/start-dev.sh`):

```bash
make dev                 # defaults to the Android target
make dev TARGET=ios      # iOS simulator
```

### Manual: backend, then app

Start the backend in dev mode from `backend/` (the app authenticates via a dev-only
login endpoint `POST /api/v1/dev/login`, gated behind both the `dev` Spring profile
and `AUTH_DEV_LOGIN_ENABLED=true`, so it can never be enabled in prod):

```bash
SPRING_PROFILES_ACTIVE=dev AUTH_DEV_LOGIN_ENABLED=true ./gradlew bootRun --console=plain
```

This serves the API at `http://localhost:8080/api/v1`. Then run the app:

### Run the app

The API base URL (including the `/api/v1` prefix) is injected at build time via
`--dart-define=API_BASE_URL=...`. Pick the host that maps to your machine:

- **Android emulator** (host is reachable at `10.0.2.2`):

  ```bash
  flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080/api/v1
  ```

- **iOS simulator** (shares the host network):

  ```bash
  flutter run --dart-define=API_BASE_URL=http://localhost:8080/api/v1
  ```

If `API_BASE_URL` is omitted it defaults to `http://10.0.2.2:8080/api/v1`
(Android emulator). Android debug builds allow cleartext to `10.0.2.2`.

### 3. Sign in

On the sign-in screen tap **"Continuar (dev)"**. This calls `/dev/login`, stores
the returned token pair in secure storage, and lands on the subjects screen.
The subjects (home) AppBar has a sign-out icon that clears tokens and returns to
sign-in.

## Running against the live backend

To run the app (or build a release APK) against the deployed backend, use
`scripts/run-live.sh` — fronted by `make` from the repo root:

```bash
make run-live            # run on device against the deployed backend
make apk                 # build a release APK for distribution
```

It reads config from a gitignored `app-live.defines.json` (one `--dart-define-from-file`
flag instead of hand-typing them). Copy `app-live.defines.json.example` and fill in
`API_BASE_URL`, `GOOGLE_SERVER_CLIENT_ID`, and `SENTRY_DSN`.

## Media and error reporting

- **Media:** lessons reference images with a `mate-media:<key>` token; the app
  fetches the bytes directly from object storage via a presigned URL returned in the
  lesson payload. SVGs render vector, rasters render as images.
- **Error reporting:** when `SENTRY_DSN` is passed at build time (and not in demo
  mode), uncaught errors and selected handled failures report to Sentry via the
  `ErrorReporter` port. Omit the DSN (all local/dev runs) and it is a no-op.

## Tests

All tests are **mocked end to end** — no backend, emulator, or network is
required. Run them from `frontend/`:

```bash
export PATH=/opt/flutter/bin:$PATH
flutter test       # unit + widget tests
flutter analyze    # static analysis (expect zero issues)
```

## Manual end-to-end smoke checklist

Run once a backend is up (with the `dev` profile + `AUTH_DEV_LOGIN_ENABLED=true`)
and at least one subject/track/lesson is authored:

1. Launch the app pointed at the running backend (commands above).
2. On the sign-in screen, tap **"Continuar (dev)"** → lands on **Matérias**.
3. Tap a subject → see its **Trilhas**.
4. Tap a track → see the **trilha** (lesson nodes + `concluídas/total` progress).
5. Tap the current lesson node → the lesson opens (markdown + LaTeX rendered).
6. Answer a **multiple-choice** exercise:
   - correct → green verdict + explanation, locks;
   - wrong → red verdict + the chosen option's feedback, retryable.
7. Answer a **written** exercise:
   - correct → green verdict + explanation;
   - wrong → red verdict only (written answers return no per-option feedback),
     retryable.
8. Tap **"Concluir aula"** → pops back to the trilha; the progress ring/label
   reflects the newly completed lesson.
9. Back out (AppBar back) through track → subject → home.
10. Streak card: with the streak feature flag **on** the card shows current /
    longest streak; with it **off** (backend returns 404) the card is hidden and
    the rest of the screen renders normally.
11. Tap the sign-out icon in the home AppBar → returns to the sign-in screen.
