#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKEND="$ROOT/backend"
FRONTEND="$ROOT/frontend"
BACKEND_LOG="$BACKEND/dev-bootrun.log"

TARGET="${TARGET:-android}"
WITH_MEDIA="${WITH_MEDIA:-true}"
JWT_SECRET="${JWT_SECRET:-mate-local-dev-jwt-secret-change-me-please}"
COMPOSE_PROJECT="$(basename "$BACKEND")"

GOOGLE_SERVER_CLIENT_ID="${GOOGLE_SERVER_CLIENT_ID:-}"
FLUTTER_DEFINES="--dart-define=DEV_LOGIN=true \
  --dart-define=GOOGLE_SERVER_CLIENT_ID=$GOOGLE_SERVER_CLIENT_ID"

if [ "$TARGET" = "android" ]; then
  API_BASE_URL="http://10.0.2.2:8080/api/v1"
else
  API_BASE_URL="http://localhost:8080/api/v1"
fi

backend_pid=""
cleanup() {
  echo ""
  echo "==> Shutting down"
  if [ -n "$backend_pid" ] && kill -0 "$backend_pid" 2>/dev/null; then
    echo "==> Stopping backend (pid $backend_pid)"
    kill "$backend_pid" 2>/dev/null || true
    wait "$backend_pid" 2>/dev/null || true
  fi
  forked_backend="$(lsof -ti tcp:8080 2>/dev/null || true)"
  if [ -n "$forked_backend" ]; then
    kill -9 $forked_backend 2>/dev/null || true
  fi
  echo "==> Docker left running. Stop it with: (cd \"$BACKEND\" && docker compose stop)"
}
trap cleanup EXIT INT TERM

if ! java -version 2>&1 | head -1 | grep -q '"21'; then
  echo "WARNING: JDK 21 not detected. Point JAVA_HOME at a JDK 21 if the backend fails to start."
fi

if [ "$WITH_MEDIA" = "true" ]; then
  SERVICES="db minio"
else
  SERVICES="db"
fi

echo "==> Starting Docker services (waiting for healthy)"
if ! ( cd "$BACKEND" && docker compose up -d --wait $SERVICES ); then
  echo "ERROR: a Docker service failed to start or become healthy. Recent logs:"
  ( cd "$BACKEND" && docker compose logs --tail 40 $SERVICES ) || true
  echo "If Postgres reports an incompatible data directory, reset the dev volumes and retry:"
  echo "  (cd \"$BACKEND\" && docker compose down -v)"
  exit 1
fi
echo "==> Docker services healthy"

if [ "$WITH_MEDIA" = "true" ]; then
  echo "==> Ensuring bucket 'mate-media'"
  docker run --rm --network "${COMPOSE_PROJECT}_default" \
    -e AWS_ACCESS_KEY_ID=minioadmin -e AWS_SECRET_ACCESS_KEY=minioadmin -e AWS_REGION=us-east-1 \
    amazon/aws-cli --endpoint-url http://minio:9000 s3api head-bucket --bucket mate-media >/dev/null 2>&1 \
    || docker run --rm --network "${COMPOSE_PROJECT}_default" \
      -e AWS_ACCESS_KEY_ID=minioadmin -e AWS_SECRET_ACCESS_KEY=minioadmin -e AWS_REGION=us-east-1 \
      amazon/aws-cli --endpoint-url http://minio:9000 s3api create-bucket --bucket mate-media >/dev/null 2>&1 \
    || echo "WARNING: bucket auto-create failed (network '${COMPOSE_PROJECT}_default'?). Create 'mate-media' manually, e.g.: aws --endpoint-url http://localhost:9000 s3api create-bucket --bucket mate-media (credentials minioadmin/minioadmin)."
fi

echo "==> Freeing port 8080 if a previous backend is still bound"
stale_backend="$(lsof -ti tcp:8080 2>/dev/null || true)"
if [ -n "$stale_backend" ]; then
  echo "==> Killing stale process on :8080 ($stale_backend)"
  kill -9 $stale_backend 2>/dev/null || true
  sleep 1
fi

echo "==> Starting backend (logs: $BACKEND_LOG)"
(
  cd "$BACKEND"
  export SPRING_PROFILES_ACTIVE=dev
  export JWT_SECRET="$JWT_SECRET"
  export CONTENT_SYNC_ON_STARTUP=true
  export CONTENT_DIR=../content
  export AUTH_DEV_LOGIN_ENABLED=true
  export GOOGLE_SERVER_CLIENT_ID="$GOOGLE_SERVER_CLIENT_ID"
  export GOOGLE_ALLOWED_AZP_CLIENT_IDS="${GOOGLE_ALLOWED_AZP_CLIENT_IDS:-}"
  # SENTRY SMOKE TEST — REMOVE BEFORE COMMIT
  export SENTRY_DSN="https://5b02e328aacfa6c328fe7ba0bafb46da@o4512222134009856.ingest.us.sentry.io/4512240749903872"
  if [ "$WITH_MEDIA" = "true" ]; then
    export MEDIA_ENABLED=true
    export MEDIA_ENDPOINT=http://localhost:9000
    export MEDIA_BUCKET=mate-media
    export MEDIA_ACCESS_KEY=minioadmin
    export MEDIA_SECRET_KEY=minioadmin
    export MEDIA_FORCE_PATH_STYLE=true
  fi
  ./gradlew bootRun --console=plain --args='--spring.profiles.active=dev'
) >"$BACKEND_LOG" 2>&1 &
backend_pid=$!

echo "==> Waiting for backend on :8080 (first run compiles + migrates + syncs content; can take a minute)"
until curl -s -o /dev/null "http://localhost:8080/"; do
  if ! kill -0 "$backend_pid" 2>/dev/null; then
    echo "ERROR: backend exited early. Last log lines:"
    tail -40 "$BACKEND_LOG"
    exit 1
  fi
  sleep 2
done
echo "==> Backend ready"

echo "==> Launching Flutter (target: $TARGET) against $API_BASE_URL"
cd "$FRONTEND"
flutter pub get
case "$TARGET" in
  web)
    flutter run -d chrome --dart-define=API_BASE_URL="$API_BASE_URL" $FLUTTER_DEFINES
    ;;
  ios)
    open -a Simulator || true
    if [ -n "${DEVICE:-}" ]; then
      flutter run -d "$DEVICE" --dart-define=API_BASE_URL="$API_BASE_URL" $FLUTTER_DEFINES
    else
      flutter run --dart-define=API_BASE_URL="$API_BASE_URL" $FLUTTER_DEFINES
    fi
    ;;
  *)
    if [ -n "${DEVICE:-}" ]; then
      flutter run -d "$DEVICE" --dart-define=API_BASE_URL="$API_BASE_URL" $FLUTTER_DEFINES
    else
      flutter run --dart-define=API_BASE_URL="$API_BASE_URL" $FLUTTER_DEFINES
    fi
    ;;
esac
