#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_PID=""
FRONTEND_PID=""

cleanup() {
  echo ""
  echo "Stopping Lost Slot dev servers..."
  if [[ -n "$FRONTEND_PID" ]]; then kill "$FRONTEND_PID" 2>/dev/null || true; fi
  if [[ -n "$BACKEND_PID" ]]; then kill "$BACKEND_PID" 2>/dev/null || true; fi
}
trap cleanup EXIT INT TERM

echo "Starting Java 21 DDD Backend (WebSocket: ws://localhost:8080/ws/slot)..."
(cd "$ROOT_DIR/backend" && mvn spring-boot:run) &
BACKEND_PID=$!

echo "Waiting for backend health at http://localhost:8080/api/health..."
for _ in $(seq 1 45); do
  if curl -sf http://localhost:8080/api/health >/dev/null 2>&1; then
    echo "Backend is UP!"
    break
  fi
  sleep 1
done

echo "Starting ReactJS Frontend (http://localhost:5173 -> WS proxy /ws/slot)..."
if [[ ! -d "$ROOT_DIR/frontend/node_modules" ]]; then
  (cd "$ROOT_DIR/frontend" && npm install)
fi
(cd "$ROOT_DIR/frontend" && npm run dev) &
FRONTEND_PID=$!

wait "$BACKEND_PID" "$FRONTEND_PID"
