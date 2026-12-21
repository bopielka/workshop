# Server access: accounts and SSH keys

How to set the server up in the first place: [Deployment](DEPLOYMENT.md).

The server has two accounts, each opened by one key:

| Account  | Who uses it    | Key (private half)                      | For                                     |
|----------|----------------|-----------------------------------------|-----------------------------------------|
| `root`   | you            | on your computer                        | administering the server                |
| `deploy` | GitHub Actions | in the repository secret `VPS_SSH_KEY`  | the app: owns `~/carshop`, runs Docker  |

```
your computer ── your key ──────────► root ── su - deploy ──► deploy
GitHub Actions ─ the Actions key ───────────────────────────► deploy ──► ~/carshop, docker compose
```

## How a login works

A key has two halves. The private one stays with whoever logs in; the public one is a line in
`~/.ssh/authorized_keys` of the account it opens (`/root/.ssh/…` or `/home/deploy/.ssh/…`). The
server lets in whoever proves they hold the private half, without it ever being sent. Passwords do
not work over SSH (`PasswordAuthentication no`); the password of `deploy` is only for `sudo`.

The check goes both ways: the server has a key of its own, so the client knows it is not talking to
an impostor. Your computer remembers it in `~/.ssh/known_hosts` after the first login. A GitHub
runner starts empty every time, so it gets the server's key from `VPS_KNOWN_HOSTS` and refuses any
other.

## Why two accounts

The two keys are independent: the Actions key can be replaced or removed without touching your
access, and the app's files do not belong to `root`. The Actions key also has the `restrict` option:
it runs commands, but gets no terminal and no port or agent forwarding.

This is not a wall, though. `deploy` is in the `docker` group, and whoever controls Docker can become
`root`. Treat `VPS_SSH_KEY` as a key to the whole server.

## What a deploy does over SSH

The runner writes the key from the secret to a file, connects as `deploy` twice (it sends `.env`,
then runs the update script), and deletes the file at the end. The server fetches the code from
GitHub over HTTPS; a public repository needs no key for that.

## Logging in yourself

In `~/.ssh/config` on your computer:

```
Host vps-root vps-deploy
  HostName your-domain
  User root
  IdentityFile ~/.ssh/id_ed25519

Host vps-deploy
  RequestTTY yes
  RemoteCommand su - deploy
```

- `ssh vps-root`: a `root` terminal; also for single commands (`ssh vps-root 'docker ps'`) and `scp`.
- `ssh vps-deploy`: logs in as `root` and switches to `deploy`. Use it for anything in `~/carshop`,
  so the files keep belonging to `deploy`. It only opens a terminal, it takes no command.
- `ssh deploy@your-domain` answers `Permission denied (publickey)`. That is correct: your key is not
  on that account.

## When something changes

- *Replacing the Actions key* (e.g. it leaked): delete its line (it ends with `github-actions`) from
  `/home/deploy/.ssh/authorized_keys`, then repeat step 1 of
  [Deploying from GitHub Actions](DEPLOYMENT.md#deploying-from-github-actions) and update `VPS_SSH_KEY`.
- *New domain*: update `VPS_HOST` and `VPS_KNOWN_HOSTS` (the server's key stays the same, but it is
  stored under the domain's name) and `HostName` above.
- *New server or reinstalled system*: its key is new, so also update `VPS_KNOWN_HOSTS`, and run
  `ssh-keygen -R your-domain` on your computer.
- *You lost your own key*: SSH will not let you in. Log in through the console in the provider's
  panel and add a new public key to `/root/.ssh/authorized_keys`.
