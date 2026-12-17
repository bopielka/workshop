#!/usr/bin/env sh
# Rebuilds single containers of the stack started by ./start.sh. Each chosen container is stopped
# and removed together with its image, then built and started again; the others keep running.
#
# Usage: ./restart.sh <option>...   (at least one)
#   --backend              the backend
#   --frontend             the frontend
#   --database             the database, empty: its volume is deleted too, and the backend is
#                          restarted so that Flyway creates the schema again
#   --database-keep-data   the database container only, the data stays
set -eu
cd "$(dirname "$0")"

usage() {
  sed -n '5,10p' "$0" | sed 's/^# \{0,1\}//'
}

services=
wipe_database=false
keep_database=false
for arg in "$@"; do
  case "$arg" in
    --backend) services="$services carshop-backend" ;;
    --frontend) services="$services carshop-frontend" ;;
    --database) wipe_database=true ;;
    --database-keep-data) keep_database=true ;;
    -h | --help) usage; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; usage >&2; exit 2 ;;
  esac
done
if $wipe_database && $keep_database; then
  echo "Choose either --database or --database-keep-data." >&2
  exit 2
fi
if $wipe_database || $keep_database; then
  # first, so that it is up before a backend restarted together with it
  services="carshop-db $services"
fi
services=$(echo "$services" | xargs) # single spaces, none around
if [ -z "$services" ]; then
  usage >&2
  exit 2
fi

compose() {
  docker compose -f docker-compose.yml -f docker-compose.dev.yml "$@"
}
project=$(compose config | sed -n 's/^name: //p')
existing=$(compose ps --all --format '{{.Service}}')

has_container() {
  echo "$existing" | grep -qx "$1"
}

# Only what start.sh put into Docker: with --backend-dev / --frontend-dev that part runs on this
# machine, and a container next to it would not be used.
for service in $services; do
  if ! has_container "$service"; then
    echo "There is no $service container. Start the stack with ./start.sh; with --backend-dev or" >&2
    echo "--frontend-dev that part runs on this machine, restart it there." >&2
    exit 1
  fi
done

echo "==> Removing: $services"
# shellcheck disable=SC2086 # the service names are meant to be split
compose rm --stop --force $services
for service in $services; do
  case "$service" in
    # built from a Dockerfile; the database image is pulled and stays
    carshop-backend | carshop-frontend) docker image rm "${project}-${service}" >/dev/null 2>&1 || true ;;
  esac
done
if $wipe_database; then
  docker volume rm "${project}_postgres_data" >/dev/null
fi

echo "==> Building and starting: $services"
# shellcheck disable=SC2086
compose up --detach --build --no-deps --wait --wait-timeout 300 $services

# Flyway creates the schema only when the backend starts
if $wipe_database && ! echo "$services" | grep -qw carshop-backend; then
  if has_container carshop-backend; then
    echo "==> Restarting the backend, so that Flyway creates the schema in the new database"
    compose restart carshop-backend
    compose up --detach --no-deps --wait --wait-timeout 300 carshop-backend
  else
    echo "Restart the backend running on this machine: Flyway creates the schema when it starts."
  fi
fi
if $wipe_database; then
  echo "The database is new and empty. Sample cars: ./carshopSeed/seed.sh"
fi
echo "Done."
