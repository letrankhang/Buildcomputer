#!/usr/bin/env bash
# Runs the end-to-end tests of one feature, or all of them, on a throwaway stack with its own ports and data.
set -uo pipefail
cd "$(dirname "$0")"

feature="${1:-}"
known=$(grep -oE '^\| `[a-z0-9-]+`' ../docs/feature-map.md | tr -d '|` ')
if [ -n "$feature" ] && ! grep -qx -- "$feature" <<<"$known"; then
  echo "Unknown feature '$feature'. FIX: use one of these from docs/feature-map.md:"
  echo "$known"
  exit 2
fi

export COMPOSE_PROJECT_NAME=buildpc-e2e HTTP_PORT=8088 DB_PORT=5455 REDIS_PORT=6390 S3_PORT=8343 APP_PROFILE=dev
export DB_PASSWORD=e2e-only ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD=e2e-only-password
export E2E_BASE_URL=http://localhost:8088
export PAYMENT_FAKE=true INVOICE_FAKE=true SHIPPING_FAKE=true
export S3_ACCESS_KEY=e2e S3_SECRET_KEY=e2e-only
# Codes must reach the log, and no real mail may be sent.
export BACKUP_DIR=./backups/e2e
export MAIL_HOST= MAIL_FROM= SITE_URL= WEB_ORIGINS=

log=$(mktemp)
trap 'docker compose -p buildpc-e2e --profile ops down -v >/dev/null 2>&1; rm -rf "$log" ./backups/e2e' EXIT
if ! docker compose up -d --build --wait >"$log" 2>&1; then
  tail -n 30 "$log"
  docker compose logs --tail 60
  exit 1
fi

(cd ../frontend && npx playwright test ${feature:+--grep "@$feature(\s|$)"})
result=$?
if [ $result -eq 0 ] && [[ -z "$feature" || "$feature" == van-hanh ]]; then
  docker compose --profile ops run --rm --build backup check
  result=$?
fi
if [ $result -ne 0 ]; then
  echo "Screenshots:"
  find ../frontend/test-results -name '*.png' 2>/dev/null
  docker compose logs api --tail 40
  echo "Requests that took over 3 seconds or were given up:"
  docker compose logs nginx | grep -E '"seconds":([3-9]|[1-9][0-9]+)\.|\[error\]'
fi
exit $result
