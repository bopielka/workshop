# Carshop

A car listings app: a public list of cars plus a management panel for a logged-in user with the
`manage-cars` role.

| Part          | Technology                               | Directory          |
| ------------- | ---------------------------------------- | ------------------ |
| Frontend      | Angular 21, ng-zorro-antd 21, Tailwind 4 | `carshopFE/`       |
| Backend       | Spring Boot 4.2, Java 21, Flyway         | `carshopBE/`       |
| Database      | PostgreSQL 16                            | (Docker)           |
| Login         | Keycloak 26 (OIDC, PKCE)                 | `keycloak/`        |
| Reverse proxy | nginx (HTTPS, part of the frontend image) | `carshopFE/nginx/` |
| Sample data   | shell + Python 3 (standard library)      | `carshopSeed/`     |

## How it fits together

```
browser ── https://localhost:8443 ──> nginx (carshop-frontend container)
                                        ├─ /        → built Angular app
                                        ├─ /api/... → carshop-backend:8080  (the /api prefix is stripped)
                                        └─ /auth/.. → keycloak:8080

carshop-backend ─┐
keycloak ────────┴──> carshop-db (PostgreSQL: app data in schema car_shop, Keycloak in public)
```

- Reading cars is public. Creating, editing and deleting cars, the management list and draft
  listings require a Keycloak access token with the `manage-cars` role. The frontend sends the
  token with every `/api` call; the backend verifies it with the realm's public keys.
- On startup Keycloak imports the realm from `keycloak/realm-export.json.tpl`, filled in with values
  from `.env` (script `keycloak/start-kc.sh`). This creates the realm, the `manage-cars` role, a public
  OIDC client and one user with that role, which you use to log in to the app.
- The database schema is created and migrated by Flyway when the backend starts.

| Host port | Service                                                        |
| --------- | -------------------------------------------------------------- |
| 8443      | frontend (nginx, HTTPS) or `npm start`                         |
| 8080      | backend started locally (in Docker it is only reachable via nginx) |
| 8081      | Keycloak                                                       |
| 5432      | PostgreSQL                                                     |

## Requirements

- Docker Desktop (Docker Compose v2)
- [mkcert](https://github.com/FiloSottile/mkcert) for local HTTPS certificates
- For working without Docker (hot reload):
  - Node.js `^20.19`, `^22.12` or `>=24` with npm
  - JDK 21 or newer
  - Maven 3.9 (there is no `mvnw` in the repo; IntelliJ's bundled Maven works too)

## 1. The `.env` file

All services in `docker-compose.yml` read their configuration from `.env` in the repository root.
The file is git-ignored. Create it from the template:

```bash
cp sample.env .env
```

Values marked `<SAMPLE_VALUE_INSERT_YOUR_OWN>` are yours to choose – this is a local environment,
nothing has to be obtained from anywhere. Keep the defaults for everything else.

| Variable                                       | What to put there                                                                  |
| ---------------------------------------------- | ---------------------------------------------------------------------------------- |
| `POSTGRES_USER`, `POSTGRES_PASSWORD`           | any database user and password (used by the backend and Keycloak)                 |
| `POSTGRES_DB`                                  | database name, e.g. `carshop`                                                      |
| `Backend / Spring` and `Flyway` sections       | keep the defaults                                                                  |
| `KC_ADMIN`, `KC_ADMIN_PASSWORD`                | login and password for the Keycloak admin console                                  |
| `KC_REALM_ID`                                  | realm name used in URLs, e.g. `workshop`                                           |
| `KC_REALM_NAME`                                | realm display name, e.g. `Workshop`                                                |
| `KC_ROLE_MANAGE_CARS`                          | keep `manage-cars` – the frontend and the backend expect exactly this role name    |
| `KC_USERNAME`, `KC_USER_*`, `KC_USER_PASSWORD` | the user you will log in to the app with                                           |
| `KC_CLIENT_ID`                                 | OIDC client id, e.g. `workshop-client`                                             |
| `KC_REDIRECT_URIS_JSON`                        | JSON array of app URLs: `["https://localhost:8443/*","http://localhost:4200/*"]`  |
| `KC_POST_LOGOUT_URIS`                          | `+` (same as the redirect URIs) or space-separated URLs                            |
| `KC_WEB_ORIGINS`                               | `+` (origins of the redirect URIs)                                                 |
| `KC_FORCE_REIMPORT`                            | `false`; set to `true` once after changing realm settings (resets the users)       |
| `Keycloak server` section                      | keep the defaults                                                                  |

Example values for local development (change the passwords):

```dotenv
POSTGRES_USER=carshop
POSTGRES_PASSWORD=change-me
POSTGRES_DB=carshop

KC_ADMIN=admin
KC_ADMIN_PASSWORD=change-me
KC_REALM_ID=workshop
KC_REALM_NAME=Workshop
KC_ROLE_MANAGE_CARS=manage-cars
KC_USERNAME=manager
KC_USER_FIRST=John
KC_USER_LAST=Doe
KC_USER_EMAIL=manager@example.com
KC_USER_PASSWORD=change-me
KC_CLIENT_ID=workshop-client
KC_REDIRECT_URIS_JSON=["https://localhost:8443/*","http://localhost:4200/*"]
KC_POST_LOGOUT_URIS=+
KC_WEB_ORIGINS=+
```

> If your Keycloak database already contains a realm imported by an older version of the template
> (where the realm name came from `KC_REALM_NAME`), delete that realm in the admin console or reset
> everything with `docker compose down -v` before starting.

## 2. HTTPS certificates

nginx in Docker and `npm start` serve the app over HTTPS, so they need a local certificate. mkcert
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
docker compose up --build -d
```

Keycloak needs about half a minute to start and import the realm. Then:

- app: <https://localhost:8443> – log in with the "Zaloguj się" button using `KC_USERNAME` /
  `KC_USER_PASSWORD`
- Keycloak admin console: <https://localhost:8443/auth/admin> (`KC_ADMIN` / `KC_ADMIN_PASSWORD`)

Useful commands:

```bash
docker compose logs -f carshop-backend   # logs of a single service
docker compose down                      # stop; data stays in the pg_data volume
docker compose down -v                   # stop and delete all data (database + Keycloak)
```

## 3b. Local development (hot reload)

In this mode only the database and Keycloak run in Docker; the backend and the frontend run locally.

### Database and Keycloak

```bash
./dev.sh
```

The script starts `carshop-db` and `keycloak` with `KC_HOSTNAME_URL` cleared, so Keycloak answers at
<http://localhost:8081/auth> (admin console: <http://localhost:8081/auth/admin>). It needs the `.env`
file from step 1.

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
   - the realm in `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` to `KC_REALM_ID` (the
     sample uses `workshop`)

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

```bash
cd carshopFE
npm ci
```

Make sure `realm` and `clientId` in `src/assets/keycloak.json` match `KC_REALM_ID` and
`KC_CLIENT_ID` from `.env`. In Docker this file is generated by `docker-entrypoint.sh`; locally you
keep it in sync yourself.

Then run one of:

```bash
npm start              # https://localhost:8443, uses the certificates from ../certs
npm run start:local    # http://localhost:4200, no certificates needed
```

Both proxy `/api` → `localhost:8080` and `/auth` → `localhost:8081` (`proxy.conf*.json`).
`npm start` uses port 8443, so do not run it together with the `carshop-frontend` container.

## Sample data

`carshopSeed/` loads 15 sample cars (13 published, 2 drafts) with generated photos straight into the
database:

```bash
./carshopSeed/seed.sh          # (re)load the sample cars
./carshopSeed/seed.sh --clean  # remove them
```

It needs the database container running (`./dev.sh -d` or `docker compose up -d`), the backend
started at least once (Flyway creates the tables) and `python3`. Sample cars are recognised by their
photo file names (`seed-*.png`), so cars added by hand are never touched. The data lives in
`carshopSeed/cars.json`; `python3 carshopSeed/generate_seed_sql.py --dump-images <dir>` writes the
generated photos to a directory for a preview.

## Code quality

Frontend (`carshopFE/`):

```bash
npm run lint           # ESLint
npm run format:check   # Prettier (npm run format fixes the files)
npm run build          # production build
```

Backend (`carshopBE/`):

```bash
mvn spotless:apply                       # formatting (Eclipse formatter)
SPRING_PROFILES_ACTIVE=local mvn verify  # tests + spotless:check + Checkstyle
```

`CarControllerSecurityTest` runs without a database. `CarshopApplicationTests` starts the whole
application, so it needs the database from `./dev.sh` and the `local` profile.
