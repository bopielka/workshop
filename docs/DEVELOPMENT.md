# Development guide

How to run, change and test Carshop. What the project is: [README](../README.md). Putting it on a
server: [Deployment](DEPLOYMENT.md).

- [Requirements](#requirements)
- [1. The `.env` file](#1-the-env-file)
- [2. HTTPS certificates](#2-https-certificates)
- [3a. Running everything in Docker](#3a-running-everything-in-docker)
- [3b. Local development (hot reload)](#3b-local-development-hot-reload)
- [Sample data](#sample-data)
- [Code quality](#code-quality)

## Requirements

- Docker Desktop (Docker Compose v2.24 or newer)
- [mkcert](https://github.com/FiloSottile/mkcert) for local HTTPS certificates
- For local development without Docker (hot reload):
  - Node.js `^22.22.3`, `^24.15` or `>=26` with npm
  - JDK 25 (IntelliJ: *Project Structure → SDK*)
  - Maven 3.9 or newer (there is no `mvnw` in the repo; IntelliJ's bundled Maven works too)

## 1. The `.env` file

`docker-compose.yml` reads its configuration from `.env` in the repository root. The file is
git-ignored. Create it from the template:

```bash
cp sample.env .env
```

Replace the `<SAMPLE_VALUE_INSERT_YOUR_OWN>` values; keep the defaults for everything else.
This is a local environment, so you do not need to get these values from anywhere: choose them
yourself.

| Variable                             | What to put there                                                     |
| ------------------------------------ | --------------------------------------------------------------------- |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | any database user and password (the backend uses the same account)    |
| `POSTGRES_DB`                        | database name, e.g. `carshop`                                         |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD`   | the login to the management; keep `admin` / `admin` locally            |
| `Backend / Spring`, `Flyway`         | keep the defaults                                                     |
| `COMPOSE_FILE`, `SITE_ADDRESS`       | leave commented out locally; only for a server                         |

Random passwords: `openssl rand -base64 24`.

## 2. HTTPS certificates

The reverse proxy and `npm start` serve the app over HTTPS, so they need a local certificate. mkcert
creates one and adds its CA to the trusted ones, so the browser does not show warnings.

Install mkcert (once):

```bash
# macOS
brew install mkcert nss        # nss is only needed for Firefox
mkcert -install

# Ubuntu / WSL
sudo apt update
sudo apt install -y mkcert libnss3-tools
mkcert -install
```

Generate the certificate (in the repository root):

```bash
mkcert -key-file ./certs/localhost-key.pem -cert-file ./certs/localhost-cert.pem localhost 127.0.0.1 ::1
```

**The file names must be exactly** `certs/localhost-cert.pem` and `certs/localhost-key.pem`. Both
files are git-ignored.

## 3a. Running everything in Docker

```bash
./start.sh                # everything from scratch: the database is empty afterwards
./start.sh --seed-cars    # the same, then the sample cars are loaded
./start.sh --keep-data    # the database keeps its data
```

Then open <https://localhost:8443>. "Zaloguj się" opens the login page; log in with
**admin** / **admin** (from `.env`). Sample cars: [Sample data](#sample-data).

`./start.sh` always starts from scratch: it stops and removes the containers of an earlier start,
the images built from the Dockerfiles and the volumes (without `--keep-data` also the database),
then builds and starts everything again. Pulled images (PostgreSQL, Caddy) and Docker's build cache
stay, so it takes well under a minute after the first time. It needs the `.env` file and the
certificates from steps 1 and 2.

It stays in the foreground and shows the logs of all containers. **Ctrl+C stops them**; they are
not removed, and the data stays until the next `./start.sh` without `--keep-data`.

After a change, rebuild only what changed, in a second terminal; the other containers keep running
and the rebuilt one's logs appear in the `./start.sh` terminal again:

```bash
./restart.sh --backend                 # one or more of these options
./restart.sh --frontend
./restart.sh --database-keep-data      # a new database container, the data stays
./restart.sh --database                # a new, empty database; the backend restarts with it
./restart.sh --backend --frontend      # several at once
```

Useful commands (in another terminal):

```bash
docker compose ps                        # what runs, and which ports are published
docker compose logs -f carshop-backend   # logs of a single service
docker compose down                      # stop; the data stays in the postgres_data volume
```

| Host port | Service                                                                 |
| --------- | ----------------------------------------------------------------------- |
| 8443      | the reverse proxy, or `npm start` with `./start.sh --frontend-dev`      |
| 8080      | the backend, on `127.0.0.1`: started locally, or its container          |
| 5432      | PostgreSQL, on `127.0.0.1`                                              |

Locally (`./start.sh`) only `8443` is open to other machines; `8080` and `5432` are bound to
`127.0.0.1`. A plain `docker compose up` publishes only `8443`.

On a server the proxy uses ports 80 and 443 instead, see [Deployment](DEPLOYMENT.md).

## 3b. Local development (hot reload)

`./start.sh` leaves out what you run yourself; the URL stays <https://localhost:8443>:

| Command                                   | In Docker                                             | You run                |
| ----------------------------------------- | ----------------------------------------------------- | ---------------------- |
| `./start.sh --backend-dev`                | database, frontend, proxy (`/api` → `localhost:8080`) | the backend            |
| `./start.sh --frontend-dev`               | database, backend on `127.0.0.1:8080`                 | the frontend           |
| `./start.sh --backend-dev --frontend-dev` | the database only                                     | the backend + frontend |

Run the backend and the frontend in other terminals (or IntelliJ) while `./start.sh` shows the
logs of the containers. Add `--keep-data` to keep the database's data. The database is always on
`127.0.0.1:5432`, so
IntelliJ's *Database* tool window can use it too. `./restart.sh` works on the containers that run
(e.g. `./restart.sh --database-keep-data`); restart what runs locally in the IDE or terminal.

### Backend

1. Create the local configuration (git-ignored):

   ```bash
   cp carshopBE/src/main/resources/application-local.sample.properties \
      carshopBE/src/main/resources/application-local.properties
   ```

   In that file set:

   - `spring.datasource.url` to `jdbc:postgresql://localhost:5432/<POSTGRES_DB>`
   - `spring.datasource.username` / `spring.datasource.password` to `POSTGRES_USER` /
     `POSTGRES_PASSWORD` from `.env`
   - keep the rest: the administrator's login comes from `.env`, the same as with `./start.sh`

2. Start the application with the `local` profile:

   - IntelliJ: run configuration `CarshopApplication` → *Active profiles*: `local`
   - terminal:

     ```bash
     cd carshopBE
     mvn spring-boot:run -Dspring-boot.run.profiles=local
     ```

The backend listens on <http://localhost:8080> (without the `/api` prefix; the frontend proxy adds
it).

### Frontend

With `./start.sh --frontend-dev` (no proxy container, port 8443 is free):

```bash
cd carshopFE
npm ci
npm start              # https://localhost:8443, uses the certificates from ../certs
npm run start:local    # or: http://localhost:4200, no certificates needed
```

Both proxy `/api` → `localhost:8080` (`proxy.conf.json`): your local backend, or the backend
container, which `./start.sh` publishes there.

Locally the session cookie has no `Secure` flag, because the dev server talks to the backend over
plain HTTP. Behind the reverse proxy it has it.

## Sample data

`carshopSeed/` loads 28 sample cars (26 published, 2 drafts) with generated photos straight into the
database. `./start.sh --seed-cars` runs it as soon as the backend answers, the container or, with
`--backend-dev`, the one you start (Flyway has created the tables by then). By hand:

```bash
./carshopSeed/seed.sh          # (re)load the sample cars
./carshopSeed/seed.sh --clean  # remove them
```

It needs:

- the database container running (`./start.sh`, with any options);
- the backend started at least once, so that Flyway has created the tables;
- `python3`.

Sample cars are recognised by their photo file names (`seed-*.png`), so cars added by hand are never
touched. The data lives in `carshopSeed/cars.json`. To preview the generated photos, run
`python3 carshopSeed/generate_seed_sql.py --dump-images <dir>`.

## Code quality

Frontend (`carshopFE/`):

```bash
npm run lint           # ESLint
npm run format:check   # Prettier (npm run format fixes the files)
npm test               # unit tests (Vitest)
npm run build          # production build
```

Backend (`carshopBE/`):

```bash
mvn spotless:apply                       # formatting (Eclipse formatter)
SPRING_PROFILES_ACTIVE=local mvn verify  # tests + spotless:check + Checkstyle
```

Tests check whole workflows, not single small behaviours (see [CLAUDE.md](../CLAUDE.md)). The controller
tests (login, who may change listings) run without a database. `CarServiceTest` (a listing from draft
to published and found by visitors, its photos) starts the whole application against the database from
`./start.sh` with the `local` profile; its changes are rolled back.

GitHub Actions checks both apps on every push: the backend with `mvn verify` (tests with a throwaway
PostgreSQL for `CarServiceTest`, Spotless, Checkstyle), the frontend with `npm run lint`,
`npm run format:check`, `npm test` and `npm run build`.

- `.github/workflows/ci.yml` (CI): every push to any branch, `main` included; the checks only.
- `.github/workflows/deploy.yml` (Deploy): started by hand, never by a push. It does not repeat the
  checks: it deploys the newest commit of `main` only if CI passed for it, then tags it as the next
  patch, minor or major version, or deploys it `silent` without a new version. Another branch can be
  deployed to try it out, with its name as the version (see
  [Deploying from GitHub Actions](DEPLOYMENT.md#deploying-from-github-actions)).
