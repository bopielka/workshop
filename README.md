# Carshop

A car listings website: visitors browse the cars for sale, the owner manages the listings after
logging in. In Polish and English.

## What it does

- **For visitors:** the recommended cars on the home page (those marked as promoted, or the five
  most expensive ones), under them the full list with search that loads more while scrolling, and a
  page for every car with its details and a photo gallery. The seller's contact details are on every
  page. No account is needed.
- **For the administrator** (a single account, set in `.env`): adding cars with up to 8 photos,
  editing and deleting them. A listing can be saved as a draft, published and hidden again; drafts
  are visible only in the management panel.
- The layout works on phones; the interface switches between Polish and English.

## Technology

| Part          | Technology                               | Directory          |
| ------------- | ---------------------------------------- | ------------------ |
| Frontend      | Angular 22, ng-zorro-antd 22, Tailwind 4 | `carshopFE/`       |
| Backend       | Spring Boot 4.2, Java 25, Flyway         | `carshopBE/`       |
| Database      | PostgreSQL 18                            | (Docker)           |
| Reverse proxy | Caddy 2 (HTTPS, Let's Encrypt on a server) | `reverse-proxy/` |
| Sample data   | shell + Python 3 (standard library)      | `carshopSeed/`     |

## How it fits together

```
browser ── https://localhost:8443 (a server: https://your-domain) ──> reverse-proxy (Caddy)
                                         ├─ /api/... → carshop-backend:8080  (the /api prefix is stripped)
                                         └─ /...     → carshop-frontend:80   (nginx with the built Angular app)

carshop-backend ──> carshop-db (PostgreSQL, schema car_shop)
```

- **Only the reverse proxy is published.** The other containers are reachable only inside two
  Docker networks: `web` (proxy, frontend, backend) and `database` (backend, database), so not even
  the proxy can reach the database.
- **Reading cars is public.** Creating, editing and deleting cars, the management list and draft
  listings with their photos need the administrator's login. A new address of the backend is closed
  until `SecurityConfig` lists it as public.
- **Photos are made smaller when they are added:** a JPEG of at most 1920 px, turned the right way,
  without the data the phone adds (the place it was taken in).
- **There is one account**, the administrator from `ADMIN_USERNAME` / `ADMIN_PASSWORD` in `.env`
  (locally: admin / admin; on a server the deploy writes them there from the GitHub secrets).
  Visitors do not register or log in. After 5 failed logins from one address the next ones are
  refused for 15 minutes. The login is a Spring Security session:
  - the session lives in the HttpOnly cookie `JSESSIONID` (`Secure` behind HTTPS, `SameSite=Strict`);
  - changing requests also need the CSRF token: the backend sets the `XSRF-TOKEN` cookie and
    Angular's HttpClient sends it back in the `X-XSRF-TOKEN` header.
- **The database schema** is created and migrated by Flyway when the backend starts.

Locally everything is reachable at <https://localhost:8443>; on a server the proxy listens on ports
80 and 443 of your domain.

## Repository

| Path                        | What is there                                                        |
| --------------------------- | -------------------------------------------------------------------- |
| `carshopFE/`                | the Angular frontend                                                 |
| `carshopBE/`                | the Spring Boot backend; database migrations in `src/main/resources/db/migration` |
| `carshopSeed/`              | sample cars with generated photos                                    |
| `reverse-proxy/`            | the Caddy configuration                                              |
| `docker-compose*.yml`       | the containers: shared, local development, server                    |
| `start.sh`, `restart.sh`    | start the whole stack locally, rebuild single containers             |
| `.github/workflows/`        | CI on every push, the deploy started by hand                         |
| `docs/`                     | the guides: development, deployment, access to the server            |

## Quick start

With Docker and [mkcert](https://github.com/FiloSottile/mkcert) installed:

```bash
cp sample.env .env    # then replace the <SAMPLE_VALUE_INSERT_YOUR_OWN> values
mkcert -install
mkcert -key-file ./certs/localhost-key.pem -cert-file ./certs/localhost-cert.pem localhost 127.0.0.1 ::1
./start.sh --seed-cars
```

Open <https://localhost:8443> and log in as **admin** with the password **admin**
(from `.env`; a server refuses such a short password).

More in `docs/`:

- **[Development guide](docs/DEVELOPMENT.md)**: local development with hot reload, tests, CI;
- **[Deployment](docs/DEPLOYMENT.md)**: setting up a server, deploying and updating;
- **[Server access](docs/SERVER_ACCESS.md)**: the server's accounts and SSH keys.
