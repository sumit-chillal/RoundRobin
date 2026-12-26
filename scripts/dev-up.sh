#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAVA21_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
if [[ -d "/opt/homebrew/opt/openjdk@21" ]]; then
  JAVA21_HOME="/opt/homebrew/opt/openjdk@21"
fi

echo "Starting RoundRobin infrastructure (PostgreSQL 16 + Mailpit)..."
docker compose -f "$ROOT_DIR/docker-compose.yml" up -d

cat <<EOF

Infrastructure is up!
Run each service in its own terminal (or run with --start to launch them in background):

  # Backend (Java 21 + Spring Boot on :8080)
  JAVA_HOME=$JAVA21_HOME mvn -f "$ROOT_DIR/backend/pom.xml" spring-boot:run

  # Frontend (React + Vite + Tailwind on :5173)
  npm --prefix "$ROOT_DIR/frontend" run dev

  # Widget Loader (on :5174)
  python3 -m http.server 5174 --directory "$ROOT_DIR/widget"

  # Demo Storefront (on :5175)
  python3 -m http.server 5175 --directory "$ROOT_DIR/demo-site"

  # Health Check
  "$ROOT_DIR/scripts/check_services.sh"

EOF

if [[ "${1:-}" == "--start" ]]; then
  LOG_DIR="$ROOT_DIR/.dev-logs"
  mkdir -p "$LOG_DIR"
  echo "Launching backend, frontend, widget, and demo-site in background (logs in .dev-logs/)..."
  nohup env JAVA_HOME="$JAVA21_HOME" mvn -f "$ROOT_DIR/backend/pom.xml" spring-boot:run > "$LOG_DIR/backend.log" 2>&1 &
  nohup npm --prefix "$ROOT_DIR/frontend" run dev > "$LOG_DIR/frontend.log" 2>&1 &
  nohup python3 -m http.server 5174 --directory "$ROOT_DIR/widget" > "$LOG_DIR/widget.log" 2>&1 &
  nohup python3 -m http.server 5175 --directory "$ROOT_DIR/demo-site" > "$LOG_DIR/demo-site.log" 2>&1 &
  echo "Launched! Give Spring Boot ~3s, then run: ./scripts/check_services.sh"
fi
