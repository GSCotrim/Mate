# Mate — Flutter app

The mobile client for Mate, a learning platform for Brazilian university-entrance
exam prep. v1 learning loop: dev sign-in → browse subjects/tracks/lessons → study
a lesson (markdown + LaTeX, interleaved exercises) → answer → mark complete → see
progress/streak.

**Stack:** Flutter, Riverpod (state/DI), go_router (navigation), dio (HTTP),
flutter_secure_storage (tokens), gpt_markdown + flutter_math_fork (content).

## Prerequisites

- Flutter SDK (project pinned to 3.24.x). In this environment it lives at
  `/opt/flutter` — add it to `PATH`:

  ```bash
  export PATH=/opt/flutter/bin:$PATH
  ```

- `flutter pub get` to fetch dependencies.

## Running against a local backend

### 1. Start the backend in dev mode

The app authenticates via a dev-only login endpoint (`POST /api/v1/dev/login`),
which is gated behind both the `dev` Spring profile and a feature flag. From
`backend/`:

```bash
SPRING_PROFILES_ACTIVE=dev AUTH_DEV_LOGIN_ENABLED=true \
  JAVA_HOME=/tmp/jdk21 PATH=/tmp/jdk21/bin:$PATH ./gradlew bootRun --console=plain
```

This serves the API at `http://localhost:8080/api/v1`.

> The dev login hole only exists when **both** the `dev` profile and
> `AUTH_DEV_LOGIN_ENABLED=true` are set, so it can never be enabled in prod.

### 2. Run the app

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
