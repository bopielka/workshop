# Deployment

How to put Carshop on a server and update it there. Running it locally:
[Development guide](DEVELOPMENT.md). Who logs in to the server and how:
[Server access](SERVER_ACCESS.md).

- [What you need](#what-you-need)
- Setting the server up: [1. Create](#1-create-the-server), [2. Secure](#2-secure-the-server),
  [3. Docker and the code](#3-install-docker-and-get-the-code), [4. Configure](#4-configure),
  [5. Start](#5-start)
- [Deploying from GitHub Actions](#deploying-from-github-actions)
- [Day-to-day](#day-to-day)

The app runs on any Linux server with Docker, with the same `docker compose` setup as locally:

- `docker-compose.prod.yml` publishes the reverse proxy on ports 80 and 443 instead of 8443;
- Caddy gets a free Let's Encrypt certificate for your domain and renews it by itself;
- the database, the backend and the frontend stay unreachable from the internet.

## What you need

- **A server (VPS)** with Ubuntu 24.04, a public IPv4 address and at least 2 GB RAM. 4 GB makes
  building the images on the server faster. Any provider works, e.g. Hetzner Cloud, OVH or
  DigitalOcean; most bill by the hour, so a short test costs little.
- **A domain** pointing to the server. A free subdomain from [DuckDNS](https://www.duckdns.org) is
  enough, or your own domain with a DNS `A` record set to the server's IP. Let's Encrypt needs the
  domain.
- **An SSH key** on your computer (`ls ~/.ssh/id_ed25519.pub`; if missing:
  `ssh-keygen -t ed25519`).

## 1. Create the server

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

## 2. Secure the server

```bash
ssh root@SERVER_IP

apt update && apt upgrade -y
adduser deploy                      # choose a password, sudo asks for it
usermod -aG sudo deploy

# SSH only with a key
echo 'PasswordAuthentication no' > /etc/ssh/sshd_config.d/00-hardening.conf
systemctl restart ssh

# 2 GB swap, so building the frontend does not run out of memory
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab
```

**Keep this session open** until `ssh root@SERVER_IP` works from a new terminal. Ubuntu installs
security updates automatically (`unattended-upgrades`). Who logs in to which account, and why, is in
[Server access](SERVER_ACCESS.md).

Docker publishes ports past the system firewall (`ufw`). That is why this setup publishes nothing
but the proxy, and why the provider's firewall from step 1 is the one that counts.

## 3. Install Docker and get the code

```bash
ssh root@SERVER_IP

curl -fsSL https://get.docker.com | sh
usermod -aG docker deploy
su - deploy                         # from here on as deploy, steps 4 and 5 too
git clone https://github.com/<owner>/<repository>.git ~/carshop
cd ~/carshop
```

If the repository is private, use a deploy key:

1. On the server, run `ssh-keygen -t ed25519` and copy `~/.ssh/id_ed25519.pub`.
2. On GitHub, add it under the repository's *Settings → Deploy keys* (read-only).
3. Clone with the `git@github.com:...` URL.

## 4. Configure

```bash
cp sample.env .env
chmod 600 .env
nano .env
```

- Set **new** passwords (`openssl rand -base64 24`), not the ones from your local `.env`; also
  replace the administrator's `admin` / `admin` (at least 12 characters, or the backend does not
  start).
- Uncomment the two server lines at the end and set your domain:

  ```dotenv
  COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml
  SITE_ADDRESS=your-domain, www.your-domain
  ```

  List every name that points to the server, separated by `, `; Caddy gets a certificate for each.

  With `COMPOSE_FILE` set, every `docker compose` command in this directory uses the server
  settings automatically.

## 5. Start

```bash
docker compose up -d --build --wait # the first build takes a few minutes; waits until healthy
docker compose ps                   # only carshop-proxy publishes ports (80, 443)
docker compose logs -f reverse-proxy   # "certificate obtained successfully", Ctrl+C to leave
./carshopSeed/seed.sh               # optional: the sample cars
```

Open `https://your-domain` and log in with `ADMIN_USERNAME` / `ADMIN_PASSWORD`. From your computer,
`nc -vz SERVER_IP 5432` must fail: the database is not reachable from outside.

## Deploying from GitHub Actions

Once the server runs (steps 1–5), deploys can start from GitHub instead (`.github/workflows/deploy.yml`).
One-time setup:

1. A key only for GitHub, made on your computer:

   ```bash
   ssh-keygen -t ed25519 -N '' -C github-actions -f ~/.ssh/carshop-actions
   # "restrict": the key can run commands, nothing else (no terminal, no port or agent forwarding)
   ssh root@your-domain 'install -d -m 700 -o deploy -g deploy ~deploy/.ssh'
   (printf 'restrict '; cat ~/.ssh/carshop-actions.pub) | ssh root@your-domain 'cat >> ~deploy/.ssh/authorized_keys'
   ssh root@your-domain 'chown deploy: ~deploy/.ssh/authorized_keys'
   ssh-keyscan -t ed25519 your-domain     # the server's host key, for VPS_KNOWN_HOSTS
   ```

   Put this key on `deploy` only, never on `root` (see
   [Server access](SERVER_ACCESS.md)).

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
`silent` creates no tag and no release; `/version.json` on the site has the newest tag plus the
commit, or just the tag when the deployed commit is that release (deploying it again). The footer
always shows only the tag. The run:

- checks that CI passed for the newest commit of the branch (it does not build or test again); if CI
  failed or is still running, it stops before touching the server; `patch`, `minor` and `major`
  also refuse a commit already released under a tag (`silent` deploys it again);
- on the server, checks out that commit and runs `docker compose up --build --wait`, which waits
  until the backend (database migrated, API answering) and the frontend report healthy, then reloads
  Caddy, so changes to the `Caddyfile` apply too;
- if the new version does not get healthy, puts back the version that ran before and fails, with
  the backend's logs in the run;
- removes the replaced images and the oldest build cache (3 GB stay, so the next build is fast), and
  prints the free disk space;
- opens the site and `/api/cars/recommended` from the internet;
- only then (not for `silent` or another branch) creates the tag and a GitHub release with the changes since the
  previous one. A failed
  deploy creates no tag, so starting it again gets the same number. On the server,
  `grep APP_VERSION .env` shows the version that runs.

Only the newest commit of a branch can be deployed. To undo a release, `git revert` it on `main` and
deploy again.

### Trying out another branch

Push the branch, wait for CI and pick it in *Run workflow* instead of `main`. The chosen version is
ignored: there is no tag and no release, the footer shows the name of the branch (`new-look`) and
`/version.json` also the commit (`new-look+abc1234`). The workflow is read from that branch, so the
branch needs this version of `deploy.yml`.

It replaces the site and uses the same database. To go back, deploy `main` with `silent`. Careful
with a branch that adds database migrations: they stay in the database, and `main` may not work
with them.

## Day-to-day

Locked out after 5 failed logins (the page says to wait 15 minutes)? Wait, or restart the backend,
which forgets them: `docker compose restart carshop-backend`.

Update by hand on the server, as `deploy` (the deploy above does the same, plus the CI check and the rollback):

```bash
cd ~/carshop && git fetch && git checkout --detach origin/main \
  && docker compose up -d --build --wait \
  && docker compose exec reverse-proxy caddy reload --config /etc/caddy/Caddyfile \
  && docker image prune -f \
  && docker builder prune -f --max-used-space 3GB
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
