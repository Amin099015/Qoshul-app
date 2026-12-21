# Self-hosted Supabase

This folder runs the backend of Qoshul.az on the project's own server: the
database, authentication, the data API, file storage and the gateway that
exposes them under one address. The production installation serves
`https://supabase.qoshul.com`. The Android app and the Rust service (`service/`)
both connect to it; the service reaches it through the same gateway.

The setup is a reduced copy of the official Supabase Docker Compose file
(see "Files in this folder" at the end).

## Topology

```
Internet
   |  ports 80 and 443, TLS certificate from Let's Encrypt
   v
caddy ---> api-gw (Envoy, published on 127.0.0.1:8000 only)
              |-- /auth/v1/       -> auth      (GoTrue, port 9999)
              |-- /rest/v1/       -> rest      (PostgREST, port 3000)
              |-- /storage/v1/    -> storage   (port 5000) with imgproxy (port 5001)
              |-- /m4/            -> qoshul-m4 (Rust service, port 8080)
              |-- /realtime/v1/   -> realtime  (port 4000)
              |-- /functions/v1/  -> functions (port 9000)
              |-- /pg/            -> meta      (port 8080)
              |-- /graphql/v1     -> rest
              `-- /               -> studio    (port 3000, dashboard)
                    |
                    | Docker network (the database port is not published)
                    v
                 db (PostgreSQL 17, port 5432, PostGIS installed)
```

Only ports 80 and 443 are reachable from outside. The gateway listens on
`127.0.0.1:8000` on the server, and the database has no published port at all.
Migrations are applied with `docker compose exec`, and the Rust service joins
the Docker network directly.

## Services

| Compose service | Container | Profile | Runs in production | Purpose |
|---|---|---|---|---|
| `db` | `supabase-db` | core (always) | yes | PostgreSQL 17 with PostGIS |
| `auth` | `supabase-auth` | core (always) | yes | Sign-up, sign-in, sessions (GoTrue) |
| `rest` | `supabase-rest` | core (always) | yes | Data API over HTTP (PostgREST) |
| `api-gw` | `supabase-envoy` | core (always) | yes | Routes the paths shown above |
| `caddy` | `supabase-caddy` | `edge` | yes | TLS termination for the domain |
| `storage`, `imgproxy` | `supabase-storage`, `supabase-imgproxy` | `storage` | yes | Profile and cover images |
| `studio`, `meta` | `supabase-studio`, `supabase-meta` | `dashboard` | yes | Database dashboard at `/dashboard` |
| `realtime` | `supabase-realtime` | `realtime` | no | Live subscriptions |
| `functions` | `supabase-edge-functions` | `functions` | no | Server-side TypeScript functions |
| `supavisor` | `supabase-pooler` | `pooler` | no | Database connection pooler |

The "Runs in production" column reflects the server on 2026-12-06. The Compose
file is `docker-compose.yml`; the Rust service has its own file,
`docker-compose.m4.yml`, because it is built from `service/` and shares the
network of the main stack.

## Settings

### Secrets created by a script

`cp .env.example .env` creates the settings file, and
`sh generate-keys.sh --update-env` fills in the secrets:

| Variable | Used by |
|---|---|
| `POSTGRES_PASSWORD` | All services that connect to the database |
| `JWT_SECRET` | Signing of session tokens and API keys |
| `ANON_KEY`, `SERVICE_ROLE_KEY` | Public key of the app and secret key of the service |
| `DASHBOARD_USERNAME`, `DASHBOARD_PASSWORD` | Dashboard login |
| `SECRET_KEY_BASE`, `REALTIME_DB_ENC_KEY`, `VAULT_ENC_KEY`, `PG_META_CRYPTO_KEY` | Realtime, pooler and dashboard |
| `S3_PROTOCOL_ACCESS_KEY_ID`, `S3_PROTOCOL_ACCESS_KEY_SECRET` | Storage |

The script prints the secrets to the terminal while it writes them. Run it in
a private terminal and do not copy its output anywhere.

### Values entered by hand

| Variable | Purpose |
|---|---|
| `SUPABASE_PUBLIC_URL` | Public address of the backend, for example `https://supabase.example.com` |
| `API_EXTERNAL_URL` | Address of the authentication service, normally the public address plus `/auth/v1` |
| `PROXY_DOMAIN` | Domain for which Caddy requests the TLS certificate |
| `SITE_URL` | Address of the app that sign-in links return to |
| `GOTRUE_EXTERNAL_GOOGLE_CLIENT_ID`, `GOTRUE_EXTERNAL_GOOGLE_CLIENT_SECRET`, `GOTRUE_EXTERNAL_GOOGLE_REDIRECT_URLS` | Google sign-in |
| `SMTP_ADMIN_EMAIL`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `SMTP_SENDER_NAME` | Mail server, needed when e-mail confirmation is switched on |

`SITE_URL` defaults to `https://qoshul.com` in the template and can stay as it
is. The template lists every variable with a short comment.

Two settings are deliberate for the current stage and are described in
`.env.example`:

- E-mail addresses are confirmed automatically (`ENABLE_EMAIL_AUTOCONFIRM=true`)
  because no mail server is configured yet.
- Anonymous users and phone sign-in are disabled.

### Settings of the Rust service

The service reads its settings from the file given to
`docker compose --env-file`. The names are listed in
[`service/.env.example`](../../service/.env.example). Three names are not
covered by that file yet; see `docs/AGENT_STATE.md`, items INF-004 and INF-005:

- `BREVO_API_KEY` and `JOBS_INTERVAL_SECS` are read by the service but not
  passed into the container by `docker-compose.m4.yml`.
- `GOTRUE_ADMIN_URL` is optional and defaults to `http://supabase-auth:9999`.

## First installation

### Preparing the server

1. A server with 2 vCPUs, 12 GB of memory and an ARM64 or x86-64 processor.
   Production runs on an ARM64 server with 2 CPUs and 12 GB.
2. A current Ubuntu installation with Docker Engine and the Compose plugin.
3. Two DNS records pointing to the server: the backend domain and the app
   domain.
4. Ports 80 and 443 open in the host firewall. Ports 5432 and 8000 stay closed.

The previous version of this guide described two extra steps for Oracle Cloud
instances: opening the ports in the virtual network rules as well as in
`iptables`, and adding a swap file. They are recorded in
[`docs/decisions.md`](../../docs/decisions.md) under D-087 and were not
checked again on 2026-12-06.

### Starting the stack

```bash
git clone https://github.com/Amin099015/Qoshul-app.git
cd Qoshul.az/infra/selfhost

cp .env.example .env
sh generate-keys.sh --update-env
# then set the domain values listed above in .env

docker compose --profile edge --profile storage --profile dashboard up -d
docker compose ps
```

`docker compose up -d` without profiles starts only the four core services and
is useful for a server that is reached only from the local network. Production
uses the three profiles in the command above. Omit `--profile dashboard` when
the database dashboard is not needed.

### Creating the database

```bash
cd ../..
scripts/migrate_selfhost.sh
```

The script applies every migration file that is not applied yet, in file-name
order, and records each one in the table `_qoshul_migrations`. It stops at the
first error. `DRY_RUN=1 scripts/migrate_selfhost.sh` shows what would be
applied. The migration files are described in
[`supabase/README.md`](../../supabase/README.md).

`scripts/reset_selfhost.sh` rebuilds a database from zero. It removes the schema
`public`, the user accounts and the file list of the Storage service, then applies
every migration file in order, starting with `0000_extensions.sql`, and records
them in the registry. It works on a database of the image `supabase/postgres` that
was used before. On an empty database of that image the files 0031 to 0033 stop with a
message, because the role `postgres` is not a member of `supabase_admin` there. The
migration runner and the reset script therefore connect as `supabase_admin` (2026-12-08). Before a migration is applied to production, run
this script against a separate test database that was started from the same image,
so that the whole chain is checked. The script is meant for test servers only and
must not be run against production.

### Checking the installation

The gateway accepts requests to the API paths only when they carry the
public key in the header `apikey`. The commands below read the key from `.env`
into a shell variable; it is not printed.

```bash
cd infra/selfhost
ANON_KEY="$(sed -n 's/^ANON_KEY=//p' .env)"

curl -s -H "apikey: $ANON_KEY" https://supabase.example.com/auth/v1/health
# expected: {"version":"...","name":"GoTrue",...}

curl -s -o /dev/null -w '%{http_code}\n' -H "apikey: $ANON_KEY" "https://supabase.example.com/rest/v1/venues?select=id"
# expected: 200 (the table of venues, which every client may read)
```

A request without the header is rejected with `401` or `403`.

## Starting the Rust service

The service is built from the `service/` folder. Its settings file is not part
of the repository.

```bash
cd infra/selfhost
cp ../../service/.env.example ../../service/.env.m4
# fill in the values described in service/.env.example

docker compose -f docker-compose.m4.yml --env-file ../../service/.env.m4 up -d --build
curl -s -H "apikey: $ANON_KEY" https://supabase.example.com/m4/health
# expected: {"ok":true,"service":"qoshul-m4","version":"...",...}
```

Always pass `--env-file ../../service/.env.m4`. Without it the service starts
with empty values: scheduled jobs then fail with `401`, and the assistant
answers that no AI key is configured. The main stack must be running before the
service starts, because the Compose file joins its network. The service is then
reachable under `/m4/` through the gateway; the app derives this address from
its `SUPABASE_URL`.

The endpoints of the service are listed in the
[root README](../../README.md#service).

## Settings of the Android app

The app reads its connection values from `android-app/local.properties` at
build time. The file is ignored by Git.

```properties
SUPABASE_URL=https://supabase.example.com
SUPABASE_ANON_KEY=<value of ANON_KEY in infra/selfhost/.env>
GOOGLE_WEB_CLIENT_ID=<client ID of the Google web application>
```

`ANON_KEY` is the public key of the backend. The secret key
(`SERVICE_ROLE_KEY`) belongs only in the settings of the Rust service and must
never be written into the app or into the repository. The other optional build
settings are described in the root README.

## Daily operations

All commands are run from `infra/selfhost`.

```bash
# status of the containers
docker compose --profile edge --profile storage --profile dashboard ps

# log of one service
docker compose logs --tail 200 auth

# load new image versions after a change of docker-compose.yml
git pull
docker compose --profile edge --profile storage --profile dashboard up -d

# apply new migration files (take a database copy first, see below)
cd ../.. && DRY_RUN=1 scripts/migrate_selfhost.sh && scripts/migrate_selfhost.sh && cd infra/selfhost

# rebuild the Rust service after a change in service/
docker compose -f docker-compose.m4.yml --env-file ../../service/.env.m4 up -d --build
```

Changing image versions is a change to the repository and goes through the
normal commit and push.

## Backup and restore

```bash
# copy of the whole database, stored on the same server
docker compose exec -T db pg_dumpall -U postgres | gzip > backup-$(date +%F).sql.gz
```

The command stores the copy on the server itself. A second copy kept on another
machine does not exist yet (`docs/AGENT_STATE.md`, item INF-002).

Restoring a copy overwrites the current database. It counts as a destructive
action: it needs the written approval of the owner and is first tried out on a
test server.

A copy taken by hand before a change is made in the database uses the same
command with its own name, and is not removed by the 14-day rule of the daily
script:

```bash
docker compose exec -T db pg_dumpall -U postgres --clean --if-exists | gzip > backup-before-change-$(date +%F-%H%M).sql.gz
gzip -t backup-before-change-*.sql.gz
```

## Security notes

- Only ports 80 and 443 are open. The database port is never published, and the
  gateway is bound to `127.0.0.1`.
- The gateway passes requests to the API paths only when they carry the public
  key or the secret key in the header `apikey`.
- `.env` is listed in `.gitignore`. It is never committed.
- The secret key is used only by the Rust service and by the Supabase services
  themselves. The app receives the public key only.
- Access to the data is controlled by row-level security in the database. The
  rules are in `supabase/migrations/0002_rls.sql` and the later migration files.
- The app's database roles can read tables and call functions; they cannot write
  tables directly (`supabase/migrations/0031_least_privilege_grants.sql`).
  Anonymous callers can read the public places and offers and nothing else, and
  cannot call a function. Private columns of the profiles, such as the precise
  position, are not returned to the app
  (`supabase/migrations/0033_profile_private_columns.sql`).
- The dashboard is protected by the login from `.env`.
- Caddy sends the `Strict-Transport-Security` header.

## Checks

`scripts/validate_selfhost.sh` checks this folder. CI runs it whenever a file
under `infra/selfhost/` or `scripts/` changes:

1. The shell syntax of `scripts/migrate_selfhost.sh`, `generate-keys.sh` and
   `volumes/api/envoy/docker-entrypoint.sh`.
2. `docker compose config` for the core stack, for each profile separately and
   for `docker-compose.m4.yml`. This part is skipped when Docker is absent.
3. The signature and the role of the keys that `generate-keys.sh` creates.

## Files in this folder

| File | Content |
|---|---|
| `docker-compose.yml` | The Supabase services and profiles |
| `docker-compose.m4.yml` | The Rust service |
| `.env.example` | Settings template with variable names and comments |
| `generate-keys.sh` | Creates the secrets and writes them to `.env` |
| `volumes/api/envoy/` | Gateway configuration |
| `volumes/api/caddy/Caddyfile` | TLS and security headers |
| `volumes/db/*.sql` | Start-up scripts of the database image (roles, JWT settings, schemas for realtime, webhooks, logs and the pooler) |
| `volumes/pooler/pooler.exs` | Settings of the pooler |

## Origin of the copied files

The gateway configuration, the database start-up scripts, the pooler settings
and `generate-keys.sh` are copies from the official Supabase repository, which
is licensed under Apache-2.0. The previous version of this guide recorded the
source revision `396358c` for them. `docker-compose.yml` is a reduced version of
the official Compose file with the service profiles reorganised. `Caddyfile`
and `docker-compose.m4.yml` were written for Qoshul.az.
