#!/usr/bin/env bash
set -u

GREEN="\033[0;32m"
RED="\033[0;31m"
BOLD="\033[1m"
RESET="\033[0m"

FAIL=0

print_row() {
  local name="$1"
  local target="$2"
  local status="$3"
  local detail="$4"
  if [[ "$status" == "UP" ]]; then
    printf "  %-24s %-34s ${GREEN}%-8s${RESET} %s\n" "$name" "$target" "$status" "$detail"
  else
    printf "  %-24s %-34s ${RED}%-8s${RESET} %s\n" "$name" "$target" "$status" "$detail"
    FAIL=1
  fi
}

echo ""
echo -e "${BOLD}RoundRobin Service Health Check${RESET}"
echo "  --------------------------------------------------------------------------"
printf "  %-24s %-34s %-8s %s\n" "SERVICE" "ENDPOINT" "STATUS" "DETAIL"
echo "  --------------------------------------------------------------------------"

# 1. PostgreSQL Docker container (host 5433)
if command -v docker >/dev/null 2>&1; then
  PG_STATE=$(docker inspect -f '{{.State.Health.Status}}' roundrobin-postgres 2>/dev/null || echo "missing")
  if [[ "$PG_STATE" == "healthy" ]]; then
    print_row "PostgreSQL 16 (Docker)" "localhost:5433" "UP" "healthy"
  else
    print_row "PostgreSQL 16 (Docker)" "localhost:5433" "DOWN" "state=$PG_STATE"
  fi
else
  print_row "PostgreSQL 16 (Docker)" "localhost:5433" "DOWN" "docker CLI not found"
fi

# 2. Mailpit Docker container + UI
MP_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 "http://localhost:8025" 2>/dev/null || echo "000")
if [[ "$MP_CODE" =~ ^(200|301|302)$ ]]; then
  print_row "Mailpit UI (Docker)" "http://localhost:8025" "UP" "HTTP $MP_CODE (SMTP :1025)"
else
  print_row "Mailpit UI (Docker)" "http://localhost:8025" "DOWN" "HTTP $MP_CODE"
fi

# 3. Backend Spring Boot API
BE_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 4 "http://localhost:8080/v3/api-docs" 2>/dev/null || echo "000")
if [[ "$BE_CODE" == "200" ]]; then
  print_row "Backend API" "http://localhost:8080/v3/api-docs" "UP" "HTTP $BE_CODE"
else
  print_row "Backend API" "http://localhost:8080/v3/api-docs" "DOWN" "HTTP $BE_CODE"
fi

# 4. Frontend Vite App
FE_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 "http://localhost:5173" 2>/dev/null || echo "000")
if [[ "$FE_CODE" == "200" ]]; then
  print_row "Frontend (Vite)" "http://localhost:5173" "UP" "HTTP $FE_CODE"
else
  print_row "Frontend (Vite)" "http://localhost:5173" "DOWN" "HTTP $FE_CODE"
fi

# 5. Widget Static Server
WG_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 "http://localhost:5174/widget.js" 2>/dev/null || echo "000")
if [[ "$WG_CODE" == "200" ]]; then
  print_row "Widget Script" "http://localhost:5174/widget.js" "UP" "HTTP $WG_CODE"
else
  print_row "Widget Script" "http://localhost:5174/widget.js" "DOWN" "HTTP $WG_CODE"
fi

# 6. Demo Site Storefront
DM_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 "http://localhost:5175" 2>/dev/null || echo "000")
if [[ "$DM_CODE" == "200" ]]; then
  print_row "Demo Site" "http://localhost:5175" "UP" "HTTP $DM_CODE"
else
  print_row "Demo Site" "http://localhost:5175" "DOWN" "HTTP $DM_CODE"
fi

echo "  --------------------------------------------------------------------------"
echo ""

if [[ $FAIL -eq 0 ]]; then
  echo -e "  ${GREEN}${BOLD}All RoundRobin services are healthy and reachable.${RESET}"
else
  echo -e "  ${RED}${BOLD}One or more services are unavailable. Run ./scripts/dev-up.sh to start them.${RESET}"
fi
echo ""
exit $FAIL
