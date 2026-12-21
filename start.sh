#!/usr/bin/env sh
# Starts the app locally in Docker, from scratch: containers left from an earlier start are stopped
# and removed together with their images and volumes (the database too), then everything is built
# and started again. It stays in the foreground with the containers' logs; Ctrl+C stops them.
#
# Usage: ./start.sh [--backend-dev] [--frontend-dev] [--keep-data] [--seed-cars]
#   --backend-dev   no backend container: you run the backend (IntelliJ or mvn, Spring profile
#                   "local") on port 8080; the proxy sends /api there, the database is on
#                   127.0.0.1:5432
#   --frontend-dev  no frontend and no proxy container: you run `npm start` in carshopFE
#                   (https://localhost:8443, /api goes to the backend on 127.0.0.1:8080)
#   --keep-data     keep the database volume, so the cars stay
#   --seed-cars     load the sample cars (carshopSeed/seed.sh) as soon as the backend answers,
#                   with --backend-dev once you have started it
#
# Single containers can then be rebuilt with ./restart.sh.
set -eu
cd "$(dirname "$0")"

usage() {
  sed -n '6,16p' "$0" | sed 's/^# \{0,1\}//'
}

backend_dev=false
frontend_dev=false
keep_data=false
seed_cars=false
for arg in "$@"; do
  case "$arg" in
    --backend-dev) backend_dev=true ;;
    --frontend-dev) frontend_dev=true ;;
    --keep-data) keep_data=true ;;
    --seed-cars) seed_cars=true ;;
    -h | --help) usage; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; usage >&2; exit 2 ;;
  esac
done

if [ ! -f .env ]; then
  echo "No .env file: cp sample.env .env and fill it in (docs/DEVELOPMENT.md, step 1)." >&2
  exit 1
fi
if [ ! -f certs/localhost-cert.pem ] || [ ! -f certs/localhost-key.pem ]; then
  echo "No HTTPS certificate in certs/ (docs/DEVELOPMENT.md, step 2)." >&2
  exit 1
fi
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running." >&2
  exit 1
fi

compose() {
  docker compose -f docker-compose.yml -f docker-compose.dev.yml "$@"
}
project=$(compose config | sed -n 's/^name: //p')

# The backend answers once Flyway has migrated the database; the container is published on the same
# port as a backend started on this machine (docker-compose.dev.yml)
backend_ready() {
  curl --fail --silent --output /dev/null --max-time 2 http://127.0.0.1:8080/auth/me
}

# 1. Remove what an earlier start left behind. Images built from the Dockerfiles go; pulled ones
#    (postgres, caddy) stay, downloading them again would only be slower.
if [ -n "$(compose ps --all --quiet)" ]; then
  echo "==> Stopping and removing the running containers"
fi
if $keep_data; then
  compose down --rmi local --remove-orphans
  for volume in $(compose config --volumes); do
    if [ "$volume" != postgres_data ]; then
      docker volume rm "${project}_${volume}" >/dev/null 2>&1 || true
    fi
  done
else
  compose down --rmi local --volumes --remove-orphans
fi

# 2. Build and start the containers this mode needs
services=carshop-db
if ! $backend_dev; then
  services="$services carshop-backend"
fi
if ! $frontend_dev; then
  services="$services carshop-frontend reverse-proxy"
fi
if $backend_dev; then
  export BACKEND_UPSTREAM=host.docker.internal:8080
fi

# 3. What to do next (printed before the logs start)
echo
echo "==> Starting in Docker: $services"
if $backend_dev; then
  echo "Start the backend with the Spring profile \"local\" (IntelliJ: \"Backend (local)\"; or"
  echo "  cd carshopBE && mvn spring-boot:run -Dspring-boot.run.profiles=local). Database: 127.0.0.1:5432."
fi
if $frontend_dev; then
  echo "Start the frontend: cd carshopFE && npm start"
fi
if $seed_cars; then
  echo "The sample cars are loaded as soon as the backend answers."
elif $keep_data; then
  echo "The database keeps its data."
else
  echo "The database is new and empty. Sample cars: ./start.sh --seed-cars, or ./carshopSeed/seed.sh"
fi
echo "Open https://localhost:8443 once it is up. Below: the logs; Ctrl+C stops the containers."
echo

# 4. The sample cars, in the background while the logs run
if $seed_cars; then
  (
    waited=0
    until backend_ready; do
      if [ "$waited" -ge 600 ]; then
        echo "==> The backend did not answer within 10 minutes; load the sample cars later: ./carshopSeed/seed.sh" >&2
        exit 1
      fi
      sleep 3
      waited=$((waited + 3))
    done
    echo "==> Loading the sample cars"
    ./carshopSeed/seed.sh
  ) &
  seeder=$!
  trap 'kill "$seeder" 2>/dev/null || true' EXIT INT TERM
fi

# 5. Build and start, in the foreground with the logs
# shellcheck disable=SC2086 # the service names are meant to be split
compose up --build $services
