#!/usr/bin/env bash
# Restores a PostgreSQL dump (.sql or .sql.gz) into a throw-away postgres:16-alpine
# container and runs basic sanity checks. Always removes the container on exit.
#
# Usage: scripts/restore-check.sh <path-to-dump.sql.gz|dump.sql>
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 <dump.sql.gz|dump.sql>" >&2
  exit 1
fi

DUMP_FILE="$1"

if [[ ! -f "$DUMP_FILE" || ! -s "$DUMP_FILE" ]]; then
  echo "FAIL: dump file not found or empty: $DUMP_FILE" >&2
  exit 1
fi

IMAGE="postgres:16-alpine"
DB_USER="restore_check"
DB_NAME="restore_check"
DB_PASSWORD="restore_check_local_only"
CONTAINER="griote-restore-check-$$-$(date +%s)"

cleanup() {
  docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

fail() {
  echo "FAIL: $1" >&2
  exit 1
}

echo "Starting temporary container ($IMAGE)..."
docker run -d --name "$CONTAINER" \
  -e "POSTGRES_USER=$DB_USER" \
  -e "POSTGRES_PASSWORD=$DB_PASSWORD" \
  -e "POSTGRES_DB=$DB_NAME" \
  "$IMAGE" >/dev/null || fail "could not start $IMAGE container"

echo "Waiting for PostgreSQL..."
ready=0
for _ in $(seq 1 30); do
  if docker exec "$CONTAINER" pg_isready -U "$DB_USER" -d "$DB_NAME" >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 1
done
[[ "$ready" -eq 1 ]] || fail "PostgreSQL did not become ready within 30 seconds"

echo "Restoring $DUMP_FILE..."
case "$DUMP_FILE" in
  *.gz)
    gzip -t "$DUMP_FILE" || fail "corrupt gzip archive: $DUMP_FILE"
    gzip -dc "$DUMP_FILE" | docker exec -i "$CONTAINER" \
      psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d "$DB_NAME" >/dev/null \
      || fail "psql restore failed"
    ;;
  *.sql)
    docker exec -i "$CONTAINER" \
      psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d "$DB_NAME" < "$DUMP_FILE" >/dev/null \
      || fail "psql restore failed"
    ;;
  *)
    fail "unsupported file extension (expected .sql or .sql.gz): $DUMP_FILE"
    ;;
esac

echo "Running sanity checks..."
query() {
  docker exec "$CONTAINER" psql -tAc "$1" -U "$DB_USER" -d "$DB_NAME"
}

for table in accounts depots documents flyway_schema_history; do
  exists="$(query "SELECT to_regclass('public.${table}') IS NOT NULL;")"
  [[ "$exists" == "t" ]] || fail "missing table: $table"
done

accounts_count="$(query "SELECT count(*) FROM accounts;")"
depots_count="$(query "SELECT count(*) FROM depots;")"
[[ "$accounts_count" =~ ^[0-9]+$ ]] || fail "invalid accounts row count: $accounts_count"
[[ "$depots_count" =~ ^[0-9]+$ ]] || fail "invalid depots row count: $depots_count"

flyway_total="$(query "SELECT count(*) FROM flyway_schema_history;")"
flyway_failed="$(query "SELECT count(*) FROM flyway_schema_history WHERE success = false;")"
[[ "$flyway_total" =~ ^[1-9][0-9]*$ ]] || fail "flyway_schema_history is empty"
[[ "$flyway_failed" == "0" ]] || fail "flyway_schema_history has $flyway_failed failed migration(s)"

echo "OK: restore verified (accounts=$accounts_count, depots=$depots_count, migrations=$flyway_total)"
