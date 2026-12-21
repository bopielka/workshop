#!/usr/bin/env sh
# Loads 15 sample cars (13 published, 2 drafts) with generated photos into the local database.
#
# Usage:
#   ./seed.sh          (re)load the sample cars – sample cars loaded earlier are replaced
#   ./seed.sh --clean  remove the sample cars
#
# Needs: the carshop-db container running (./start.sh, with any options), the schema created
# by the backend (start it once), python3. Cars added by hand are never touched.
set -eu

SEED_DIR=$(cd "$(dirname "$0")" && pwd)
ROOT_DIR=$(dirname "$SEED_DIR")
ENV_FILE="$ROOT_DIR/.env"

usage() {
  sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'
}

env_value() {
  sed -n "s/^$1=//p" "$ENV_FILE" | tail -n 1
}

compose() {
  docker compose --project-directory "$ROOT_DIR" -f "$ROOT_DIR/docker-compose.yml" "$@"
}

db() {
  compose exec -T carshop-db psql -v ON_ERROR_STOP=1 -q -U "$DB_USER" -d "$DB_NAME" "$@"
}

case "${1:-}" in
  "" | --clean) ;;
  -h | --help) usage; exit 0 ;;
  *) usage >&2; exit 1 ;;
esac

[ -f "$ENV_FILE" ] || { echo "Missing $ENV_FILE – create it from sample.env first (see docs/DEVELOPMENT.md)." >&2; exit 1; }
command -v python3 >/dev/null || { echo "python3 is required." >&2; exit 1; }

DB_USER=$(env_value POSTGRES_USER)
DB_NAME=$(env_value POSTGRES_DB)
SCHEMA=$(env_value APP_SCHEMA)
SCHEMA=${SCHEMA:-car_shop}

if ! compose ps --status running --services 2>/dev/null | grep -qx carshop-db; then
  echo "The database is not running. Start it with ./start.sh (--keep-data keeps the data)." >&2
  exit 1
fi
if [ "$(db -tAc "SELECT to_regclass('$SCHEMA.car') IS NOT NULL")" != "t" ]; then
  echo "Table $SCHEMA.car does not exist yet – start the backend once so that Flyway creates it." >&2
  exit 1
fi

if [ "${1:-}" = "--clean" ]; then
  python3 "$SEED_DIR/generate_seed_sql.py" --schema "$SCHEMA" --clean-only | db
  echo "Sample cars removed."
else
  python3 "$SEED_DIR/generate_seed_sql.py" --schema "$SCHEMA" | db
  COUNT=$(db -tAc "SELECT count(DISTINCT car_id) FROM $SCHEMA.car_image WHERE filename LIKE 'seed-%'")
  echo "Loaded $COUNT sample cars. Drafts are visible only in the management view after logging in."
fi
