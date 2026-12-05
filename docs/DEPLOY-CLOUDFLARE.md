# Deploying the demo to Cloudflare

Everything runs on the Cloudflare account: the web app as a Worker, the API as a Container.

## The web app

| Piece | Where |
|---|---|
| Worker | `squamed-web` (Next 15 via OpenNext) |
| URL | **https://www.squamed-2.opraiz.com** → 301 → https://squamed-2.opraiz.com |
| Build | `apps/web`: `NEXT_PUBLIC_API_BASE_URL=https://api.squamed-2.opraiz.com/api/v1 npx opennextjs-cloudflare build`, then `npx wrangler deploy` |
| Config | `apps/web/open-next.config.ts`, `apps/web/wrangler.jsonc` |

The zone redirects `www.*` to the apex, so both names are attached to the Worker.

## The API: one container, the whole stack inside

| Piece | Detail |
|---|---|
| Image | `Dockerfile.api`: JRE 21 + PostgreSQL 14 + Redis + rclone (S3) + PowerShell |
| Entrypoint | `docker/api-entrypoint.sh`: start PostgreSQL and Redis, serve S3 on :9000, start the API, then run the **same seed scripts** the local demo uses |
| Worker | `wrangler.api.jsonc`: container `SquamedApi`, Durable Object binding, custom domain `api.squamed-2.opraiz.com` |
| Deploy | build the jar first, then `npx wrangler deploy --config wrangler.api.jsonc` |
| Size | `standard-2` (1 vCPU, 6 GiB, 12 GB disk) |

### Keeping the demo warm

A cold start is PostgreSQL init + Flyway + seeds, roughly **two to four minutes**. Two things keep a
click from landing in that window:

- the Worker holds a request for up to 300 seconds while the app boots, then answers
  `503 {"warming":true}` with CORS headers so the login page can say so;
- a Cron Trigger (`*/10 * * * *` in `wrangler.api.jsonc`) pings the container every ten minutes.

The container also gets a three-hour inactivity timeout, re-armed whenever the Durable Object
restarts (a deploy or an eviction loses it otherwise).

The cron keeps the container billed continuously. To stop paying for idle time, delete the
`triggers` block and accept a cold first request; to halve the cost, set `instance_type` back to
`standard-1` and accept a slower boot.

### Build the jar before deploying

The image does not run Gradle: an in-container build spent 50 minutes downloading dependencies and
never finished. Build the bootable jar on the machine instead, then the image copies it.

```powershell
backend/squamed-core/gradlew.bat bootJar -x test
npx wrangler deploy --config wrangler.api.jsonc
```

### Why the image carries the whole stack

The app fails at startup when a dependency is missing, so each one lives in the image:

| Dependency | Why it cannot be skipped | In the image |
|---|---|---|
| PostgreSQL | Flyway migrations, `jsonb` | `postgresql` package, `initdb` on first start |
| Redis | `realtimeListenerContainer` refuses to start | `redis-server` on :6380 |
| S3 | photos, documents, lab reports and the audit store all connect in `@PostConstruct` | `rclone serve s3` on :9000 |
| PowerShell | runs the existing seed scripts unchanged | `powershell_7.4.6-1.deb` |

MinIO was the original S3 choice, but its public binary download now answers **410 Gone**;
`rclone serve s3` is the smallest S3 server that still ships.

### The trade-off you must know

A Cloudflare container's disk is **ephemeral** (Cloudflare docs: "All disk is ephemeral by default").
This appliance therefore **rebuilds and reseeds the demo on every start**: the first request after a
sleep waits for PostgreSQL init + Flyway + seeds (about two minutes), then the hospital is fully
populated again. The Worker holds the request for up to 180 seconds and answers `503 {"warming":true}`
after that.

Data created during a session does not survive a restart. For durable data, point `DB_URL` at a
managed Postgres (Neon free tier) and drop the database from the entrypoint — no app change needed.

### Two features are off in the container

| Feature | Why | Effect |
|---|---|---|
| Audit WORM archive | needs S3 Object Lock, which `rclone serve s3` does not implement (501) | the audit log stays in PostgreSQL; the immutable-archive export is disabled (`-Dsquamed.audit-worm.enabled=false`) |
| — | — | photos, documents and lab-report files work through rclone |

## Environment inside the container

| Variable | Value |
|---|---|
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5432/squamed` |
| `DB_USERNAME` / `DB_PASSWORD` | `squamed` / `squamed` |
| `SPRING_PROFILES_ACTIVE` | `dev` (bootstraps the platform admin) |
| `CORS_ALLOWED_ORIGINS` | the two public hostnames and `http://localhost:3000` |
| `MANAGEMENT_OTLP_TRACING_EXPORT_ENABLED` | `false` (no collector in the container) |

Note the name: the app reads `CORS_ALLOWED_ORIGINS`, not a `SQUAMED_`-prefixed variant. The wrong
name silently falls back to localhost and blocks every browser login.

## Verified

| Check | Result |
|---|---|
| `https://api.squamed-2.opraiz.com/api-docs` | 200 |
| `POST /api/v1/auth/login` (admin, doctor) | `SUCCESS`, doctor has 55 permissions |
| CORS preflight from `https://squamed-2.opraiz.com` | allow-origin returned |
| Seed data on the public container | 60 patients, 4 hospitals |
