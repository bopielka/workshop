# Development guide

How to run, change, test and deploy Carshop. What the project is: [README](README.md).

- [Requirements](#requirements)
- [1. The `.env` file](#1-the-env-file)
- [2. HTTPS certificates](#2-https-certificates)
- [3a. Running everything in Docker](#3a-running-everything-in-docker)
- [3b. Local development (hot reload)](#3b-local-development-hot-reload)
- [Sample data](#sample-data)
- [Code quality](#code-quality)
- [Deployment](#deployment)
  - [Deploying from GitHub Actions](#deploying-from-github-actions)
  - [Day-to-day](#day-to-day)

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
| `ADMIN_USERNAME`, `ADMIN_PASSWORD`   | the administrator's login; the password needs at least 12 characters  |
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
`ADMIN_USERNAME` / `ADMIN_PASSWORD`. Sample cars: [Sample data](#sample-data).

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

On a server the proxy uses ports 80 and 443 instead, see [Deployment](#deployment).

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
   - `app.admin.username` / `app.admin.password` to the login you want to use locally (password: at
     least 12 characters)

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

Both proxy `/api` → `localhost:8080` (`proxy.conf*.json`): your local backend, or the backend
container, which `./start.sh` publishes there.

Locally the session cookie has no `Secure` flag, because the dev server talks to the backend over
plain HTTP. Behind the reverse proxy it has it.

## Sample data

`carshopSeed/` loads 15 sample cars (13 published, 2 drafts) with generated photos straight into the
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

Tests check whole workflows, not single small behaviours (see [CLAUDE.md](CLAUDE.md)). The controller
tests (login, who may change listings) run without a database. `CarServiceTest` (a listing from draft
to published and found by visitors) starts the whole application against the database from
`./start.sh` with the `local` profile; its changes are rolled back.

GitHub Actions checks both apps on every push: the backend with `mvn verify` (tests with a throwaway
PostgreSQL for `CarServiceTest`, Spotless, Checkstyle), the frontend with `npm run lint`,
`npm run format:check`, `npm test` and `npm run build`.

- `.github/workflows/ci.yml` (CI): every push to any branch, `main` included; the checks only.
- `.github/workflows/deploy.yml` (Deploy): started by hand, never by a push. It does not repeat the
  checks: it deploys the newest commit of `main` only if CI passed for it, then tags it as the next
  patch, minor or major version, or deploys it `silent` without a new version (see
  [Deploying from GitHub Actions](#deploying-from-github-actions)).

## Deployment

The app runs on any Linux server with Docker, with the same `docker compose` setup as locally:

- `docker-compose.prod.yml` publishes the reverse proxy on ports 80 and 443 instead of 8443;
- Caddy gets a free Let's Encrypt certificate for your domain and renews it by itself;
- the database, the backend and the frontend stay unreachable from the internet.

### What you need

- **A server (VPS)** with Ubuntu 24.04, a public IPv4 address and at least 2 GB RAM. 4 GB makes
  building the images on the server faster. Any provider works, e.g. Hetzner Cloud, OVH or
  DigitalOcean; most bill by the hour, so a short test costs little.
- **A domain** pointing to the server. A free subdomain from [DuckDNS](https://www.duckdns.org) is
  enough, or your own domain with a DNS `A` record set to the server's IP. Let's Encrypt needs the
  domain.
- **An SSH key** on your computer (`ls ~/.ssh/id_ed25519.pub`; if missing:
  `ssh-keygen -t ed25519`).

### 1. Create the server

When you create the server in the provider's console:

- choose **Ubuntu 24.04** and add your **public SSH key** (`cat ~/.ssh/id_ed25519.pub`);
- if the provider has a **firewall**, allow only incoming TCP **22, 80, 443** (and UDP 443 for
  HTTP/3).

Then point the domain to the server's IP (DuckDNS: enter the IP; own domain: `A` record for `@`, and
for `www` if you want it too). A new domain often comes with records pointing to the registrar's
parking page: replace those, and delete any `AAAA` record unless it holds the server's IPv6 address.
Let's Encrypt checks the domain over IPv6 when there is an `AAAA` record, so a wrong one blocks the
certificate. Check it from your computer:

```bash
dig +short your-domain         # must print the server's IP before you start the app
dig +short AAAA your-domain    # empty, or the server's IPv6 address
```

### 2. Secure the server

```bash
ssh root@SERVER_IP

apt update && apt upgrade -y
adduser deploy                      # choose a password, sudo asks for it
usermod -aG sudo deploy
rsync -a --chown=deploy:deploy ~/.ssh /home/deploy

# SSH only with a key, no root login
printf 'PermitRootLogin no\nPasswordAuthentication no\n' > /etc/ssh/sshd_config.d/00-hardening.conf
systemctl restart ssh

# 2 GB swap, so building the frontend does not run out of memory
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab
```

**Keep this session open** until `ssh deploy@SERVER_IP` works from a new terminal. Ubuntu installs
security updates automatically (`unattended-upgrades`).

Docker publishes ports past the system firewall (`ufw`). That is why this setup publishes nothing
but the proxy, and why the provider's firewall from step 1 is the one that counts.

### 3. Install Docker and get the code

```bash
ssh deploy@SERVER_IP

curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker deploy
exit                                # log in again so the docker group applies
```

```bash
ssh deploy@SERVER_IP
git clone https://github.com/<owner>/<repository>.git ~/carshop
cd ~/carshop
```

If the repository is private, use a deploy key:

1. On the server, run `ssh-keygen -t ed25519` and copy `~/.ssh/id_ed25519.pub`.
2. On GitHub, add it under the repository's *Settings → Deploy keys* (read-only).
3. Clone with the `git@github.com:...` URL.

### 4. Configure

```bash
cp sample.env .env
chmod 600 .env
nano .env
```

- Set **new** passwords (`openssl rand -base64 24`), not the ones from your local `.env`.
- Uncomment the two server lines at the end and set your domain:

  ```dotenv
  COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml
  SITE_ADDRESS=your-domain, www.your-domain
  ```

  List every name that points to the server, separated by `, `; Caddy gets a certificate for each.

  With `COMPOSE_FILE` set, every `docker compose` command in this directory uses the server
  settings automatically.

### 5. Start

```bash
docker compose up -d --build --wait # the first build takes a few minutes; waits until healthy
docker compose ps                   # only carshop-proxy publishes ports (80, 443)
docker compose logs -f reverse-proxy   # "certificate obtained successfully", Ctrl+C to leave
./carshopSeed/seed.sh               # optional: the sample cars
```

Open `https://your-domain` and log in with `ADMIN_USERNAME` / `ADMIN_PASSWORD`. From your computer,
`nc -vz SERVER_IP 5432` must fail: the database is not reachable from outside.

### Deploying from GitHub Actions

Once the server runs (steps 1–5), deploys can start from GitHub instead (`.github/workflows/deploy.yml`).
One-time setup:

1. A key only for GitHub, made on your computer:

   ```bash
   ssh-keygen -t ed25519 -N '' -C github-actions -f ~/.ssh/carshop-actions
   # "restrict": the key can run commands, nothing else (no terminal, no port or agent forwarding)
   (printf 'restrict '; cat ~/.ssh/carshop-actions.pub) | ssh deploy@your-domain 'cat >> ~/.ssh/authorized_keys'
   ssh-keyscan -t ed25519 your-domain     # the server's host key, for VPS_KNOWN_HOSTS
   ```

   Put this key on `deploy` only, never on `root`: whoever gets it from the repository's secrets can
   do what its user can.

2. Repository secrets (*Settings → Secrets and variables → Actions*):
   - `VPS_HOST`: your domain;
   - `VPS_SSH_KEY`: the content of `~/.ssh/carshop-actions` (the private key);
   - `VPS_KNOWN_HOSTS`: the output of `ssh-keyscan`;
   - the `.env` values: `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`, `DB_HOST`, `DB_PORT`,
     `SERVER_PORT`, `APP_SCHEMA`, `ADMIN_USERNAME`, `ADMIN_PASSWORD`. Every deploy writes the
     server's `.env` from them, so change values here, not on the server.

3. In `deploy.yml`, the `env` of the deploy job: `DEPLOY_USER` (`deploy`), `DEPLOY_PATH`
   (`/home/deploy/carshop`) and `SITE_ADDRESS` (your domain).

To deploy: push to `main`, wait for CI to pass, then *Actions → Deploy → Run workflow*, branch
`main`, and pick the next version:

| Choice   | Scheme              | From `v1.4.2`                     | When                     |
|----------|---------------------|-----------------------------------|--------------------------|
| `patch`  | `X.Y.(Z+1)`         | `v1.4.3`                          | fixes                    |
| `minor`  | `X.(Y+1).0`         | `v1.5.0`                          | new features             |
| `major`  | `(X+1).0.0`         | `v2.0.0`                          | big or breaking changes  |
| `silent` | `X.Y.Z` stays       | `v1.4.2+abc1234` (no tag)         | deploy without a release |

The number is counted from the newest `vX.Y.Z` tag of the repository (no tag yet: from `v0.0.0`).
`silent` creates no tag and no release; the footer shows the newest tag plus the commit, or just the
tag when the deployed commit is that release (deploying it again). The run:

- checks that CI passed for the newest commit of `main` (it does not build or test again); if CI
  failed or is still running, it stops before touching the server; `patch`, `minor` and `major`
  also refuse a commit already released under a tag (`silent` deploys it again);
- on the server, checks out that commit and runs `docker compose up --build --wait`, which waits
  until the backend (database migrated, API answering) and the frontend report healthy, then reloads
  Caddy, so changes to the `Caddyfile` apply too;
- if the new version does not get healthy, puts back the version that ran before and fails, with
  the backend's logs in the run;
- opens the site and `/api/cars/latest` from the internet;
- only then (not for `silent`) creates the tag and a GitHub release with the changes since the
  previous one. A failed
  deploy creates no tag, so starting it again gets the same number. On the server,
  `grep APP_VERSION .env` shows the version that runs.

Only the newest commit of `main` can be deployed. To undo a release, `git revert` it on `main` and
deploy again.

### Day-to-day

Update by hand on the server (the deploy above does the same, plus the CI check and the rollback):

```bash
cd ~/carshop && git fetch && git checkout --detach origin/main \
  && docker compose up -d --build --wait \
  && docker compose exec reverse-proxy caddy reload --config /etc/caddy/Caddyfile \
  && docker image prune -f
```

Logs:

```bash
docker compose logs -f carshop-backend
```

Backup of the database:

```bash
docker compose exec -T carshop-db pg_dump -U "$(grep ^POSTGRES_USER= .env | cut -d= -f2)" \
  "$(grep ^POSTGRES_DB= .env | cut -d= -f2)" | gzip > backup-$(date +%F).sql.gz
```

To restore a backup, run it through
`docker compose exec -T carshop-db psql -U <user> -d <db>` on an empty database.

To end the test, delete the server (and its IP address) in the provider's console; billing stops
with it.
