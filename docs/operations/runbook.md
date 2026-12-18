# Cloudflare demo operations runbook

Scope: the Cloudflare deployment of Squamed 2.0 (`squamed-api` Worker + `SquamedApi` container,
`squamed-web` Worker, R2 buckets `squamed-db-snapshots` and `squamed-audit-worm`). For the
on-prem/Kubernetes deployment use `docs/runbooks/oncall.md` and `docs/runbooks/dr-drill.md`.

## Architecture and durability

| Piece | Where | Notes |
|---|---|---|
| API Worker | `wrangler.api.jsonc` (`squamed-api`) | Routes `api.squamed-2.opraiz.com`; owns internal storage routes and container lifecycle |
| Container | `Dockerfile.api` + `docker/api-entrypoint.sh` | PostgreSQL 14 + Redis + rclone S3 + Spring Boot API, single instance (`max_instances: 1`), ephemeral disk |
| DB snapshots | R2 `squamed-db-snapshots` (`DB_SNAPSHOTS`) | `db/latest.dump` + `db/previous.dump`, APAC location, default jurisdiction |
| Audit archive | R2 `squamed-audit-worm` (`AUDIT_WORM`) | `audit/<chain>/<day>/...jsonl`, APAC location, bucket lock rule `audit-worm-30d` |
| Web | `apps/web/wrangler.jsonc` (`squamed-web`) | Next 15 via OpenNext; security headers in `apps/web/next.config.mjs` |

**RPO / RTO (demo appliance):**
- Snapshot cadence: every 5 minutes from the container entrypoint (`pg_dump -Fc` -> `PUT /internal/db/snapshot`).
  RPO is therefore up to ~5 minutes of writes plus the last dump upload; anything after the last
  successful upload is lost if the container is replaced.
- Retention: each `PUT` copies the current `db/latest.dump` to `db/previous.dump` before overwriting
  `db/latest.dump`. The bucket keeps current + previous (no unbounded history).
- Restore: on container start the entrypoint pulls `GET /internal/db/snapshot` (latest) and runs
  `pg_restore`; if there is no snapshot (or restore fails) it runs Flyway + the seed scripts fresh.
- Audit archive: every 10 minutes the container logs in as the demo admin and calls
  `POST /api/v1/audit/export`; the app pushes JSONL slices to `PUT /internal/audit/archive`, which
  writes them to `AUDIT_WORM` with SHA-256 metadata and `retentionUntil` (10 years).

## Internal endpoints (Worker)

All `/internal/*` routes require header `x-squamed-internal: $INTERNAL_TOKEN`; anything else
(including missing/wrong token) returns **404** so the surface stays invisible. They never touch the
container and work while it is cold.

| Method + path | Purpose |
|---|---|
| `GET /internal/health` | JSON: `snapshot` presence/size/uploaded/sha256 + `previous`, `audit` object count/bytes/latest/truncated |
| `GET /internal/db/snapshot` | Download `db/latest.dump`; add `?which=previous` for `db/previous.dump` |
| `GET /internal/db/snapshot/meta` | Latest snapshot metadata plus `previous` (404 when no snapshot) |
| `PUT /internal/db/snapshot` | Upload a new dump (>= 1 KiB), rotates latest -> previous |
| `POST /internal/db/reset` | Delete **all** objects in `squamed-db-snapshots`; returns `{ ok, deleted, count, at }` |
| `PUT /internal/audit/archive?day=YYYY-MM-DD&key=...` | Write an audit JSONL slice to `AUDIT_WORM` |
| `GET /internal/audit/verify/<key>` | Recompute SHA-256 and compare with recorded metadata |

Live check (read-only, never calls reset):

```powershell
$env:SQUAMED_INTERNAL_TOKEN = '<from Worker secret / local docker/internal.env>'
node scripts/ops-health.mjs https://api.squamed-2.opraiz.com
```

Manual health call:

```bash
curl -sS -H "x-squamed-internal: $SQUAMED_INTERNAL_TOKEN" \
  https://api.squamed-2.opraiz.com/internal/health | jq
```

## Reset procedure (fresh seed)

`POST /internal/db/reset` only clears the R2 snapshot objects. The currently running container keeps
its in-memory PostgreSQL data; the fresh seed happens on the **next container start** because
restore finds no snapshot (`RESTORED=0`).

```bash
curl -sS -X POST -H "x-squamed-internal: $SQUAMED_INTERNAL_TOKEN" \
  https://api.squamed-2.opraiz.com/internal/db/reset
# {"ok":true,"deleted":["db/latest.dump","db/previous.dump"],"count":2,"at":"..."}

# Confirm the bucket is empty:
curl -sS -H "x-squamed-internal: $SQUAMED_INTERNAL_TOKEN" \
  https://api.squamed-2.opraiz.com/internal/health
```

Then restart the container (a Worker redeploy, container instance recycle/stop from the Cloudflare
dashboard or Containers API, or wait for the inactivity timeout). Do not expect existing browser
sessions to see the reset until the container restarts. If the container is restarted while the
entrypoint snapshot loop is still running, its next `PUT` recreates `db/latest.dump`; run reset and
restart promptly, or stop the container first if an exact empty bucket is required.

## Restore drill (quarterly / before demo)

Safe drill using a local copy (does not disturb the running container):

```bash
TOKEN="$SQUAMED_INTERNAL_TOKEN"
BASE=https://api.squamed-2.opraiz.com

# 1. Metadata + health
curl -sS -H "x-squamed-internal: $TOKEN" "$BASE/internal/health" | jq
curl -sS -H "x-squamed-internal: $TOKEN" "$BASE/internal/db/snapshot/meta" | jq

# 2. Download latest and verify its SHA-256 against metadata
curl -sS -H "x-squamed-internal: $TOKEN" "$BASE/internal/db/snapshot" -o latest.dump
sha256sum latest.dump   # must equal snapshot.sha256 from /internal/health

# 3. Optional previous restore point
curl -sS -H "x-squamed-internal: $TOKEN" "$BASE/internal/db/snapshot?which=previous" -o previous.dump
sha256sum previous.dump # must equal snapshot.previous.sha256

# 4. Prove the dump is readable (no production impact)
docker run --rm -v "$PWD/latest.dump:/tmp/latest.dump:ro" postgres:14 \
  pg_restore --list /tmp/latest.dump | head -30
```

Full restore rehearsal (optional, isolated): start a disposable Postgres, `pg_restore -d squamed
--clean --if-exists latest.dump`, run `SELECT count(*) FROM patient.patient;` and compare with the
demo counts. Record date, snapshot timestamps, sha256 match, and restore duration in the ops log.

To restore the previous snapshot on the live appliance: download `?which=previous` as
`db/latest.dump`? The Worker has no direct "promote previous" endpoint; either use the Cloudflare
dashboard/API to copy `db/previous.dump` over `db/latest.dump`, or temporarily restore by running
the container with a mounted snapshot. If the latest is corrupt, the entrypoint already falls back
to a fresh seed when `pg_restore` fails; promote previous only when you need the earlier data.

## Secrets management

Secrets live only in Worker secrets and are passed to the container at start via
`container.start({ env })` in `backend/src/index.ts`. **No token values are baked into the image**
(`.dockerignore` excludes `docker/*.env`, `Dockerfile.api` no longer copies `docker/`, and the
entrypoint no longer sources `/app/docker/*.env`).

| Worker secret | Used for |
|---|---|
| `INTERNAL_TOKEN` | Guard on `/internal/*`; passed to container as `SQUAMED_INTERNAL_TOKEN` |
| `CLOUDFLARE_AI_TOKEN` | Optional Workers AI token; passed to container for `ai.model_config` |
| `CLOUDFLARE_ACCOUNT_ID` | Optional account id paired with the AI token (can be a plain `vars` entry instead) |
| `ALERT_WEBHOOK_URL` | Optional JSON webhook POSTed by the cron on warm/snapshot failure |

Set/rotate:

```powershell
$env:CLOUDFLARE_API_TOKEN = '<account API token with Workers Scripts Write>'
npx wrangler secret put INTERNAL_TOKEN --config wrangler.api.jsonc
npx wrangler secret put CLOUDFLARE_AI_TOKEN --config wrangler.api.jsonc
npx wrangler secret put CLOUDFLARE_ACCOUNT_ID --config wrangler.api.jsonc
npx wrangler secret put ALERT_WEBHOOK_URL --config wrangler.api.jsonc   # optional
```

Notes:
- A running container keeps its startup environment. After changing `INTERNAL_TOKEN`, redeploy or
  restart the container so it picks up the new token; until then its snapshot/audit uploads get 404
  (the entrypoint loops retry next beat; data in memory is unaffected, snapshot RPO may widen).
- After rotating `CLOUDFLARE_AI_TOKEN`, restart the container; the entrypoint refreshes
  `ai.model_config` on every boot (including restored snapshots).
- Rotate immediately if a token leaks: update Worker secret, restart container, and if the AI token
  leaked revoke it in the Cloudflare dashboard. The leaked token must be treated as compromised even
  after rotation.
- For local `docker run`, pass secrets at runtime instead of files:
  `docker run --env-file docker/internal.env --env-file docker/ai.env -p 8080:8080 squamed-api:latest`.
  The gitignored `docker/*.env` files are only local convenience and must never be committed.

## Observability and alerting

- `wrangler.api.jsonc` enables Worker observability (`observability.enabled: true`) and container
  logs (`containers[0].observability: { enabled: true, logs: { enabled: true } }`).
- Worker structured logs are single-line JSON on stdout: `internal.db.reset`,
  `internal.db.snapshot`, `cron.health`, `cron.warm_failed`, `cron.snapshot_check_failed`,
  `cron.alert_failed`. No token values are logged.
- Cron `*/10 * * * *`: warms the container through the Durable Object (same as before), checks
  `db/latest.dump` head age, logs `cron.health`, and if `ALERT_WEBHOOK_URL` is set POSTs
  `{ event, at, warmOk, snapshotPresent, snapshotAgeMinutes, alert: "squamed-api-health" }` when
  warm-up fails or the snapshot is missing/stale (> 30 minutes).
- Tail logs: `npx wrangler tail squamed-api --config wrangler.api.jsonc` (token needs Workers Tail
  Read; the ops account token has it). Container stdout/stderr is available through the Cloudflare
  dashboard/Containers logs or `wrangler tail` when container observability is enabled.
- Health: `GET /actuator/health` is public (through the Worker) and used by the readiness probe;
  all other `/actuator/*` paths are blocked with 404 by the Worker and the entrypoint exposes only
  `health` (`MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health`). Use `scripts/ops-health.mjs` for
  internal health + auth/actuator checks.

## Data residency and placement

- **Container placement:** `wrangler.api.jsonc` sets `containers[0].constraints.regions: ["APAC"]`.
  Cloudflare has no India container region; APAC (closest supported) is the best available. This
  constraint requires the default (legacy) container scheduling policy; wrangler prints a
  deprecation warning for legacy scheduling, and the `durable_object` policy does not support
  application-level regional constraints (it uses the Durable Object jurisdiction instead).
- **R2:** both buckets report `location: "APAC"`, `jurisdiction: "default"`. R2 jurisdictional
  restrictions only offer `eu` / `fedramp` / `default`; there is no India jurisdiction. APAC is a
  location hint/region, not a contractual India-only guarantee. For strict India-only residency use
  the on-prem/Kubernetes deployment (`infrastructure/k8s/overlays/on-prem`) or a managed Postgres
  in an Indian region (e.g., Neon Mumbai) instead of the Cloudflare demo.
- **Audit lock:** `squamed-audit-worm` has bucket lock rule `audit-worm-30d` (prefix `audit/`,
  `Age` 30 days = 2592000 s). Verify with:
  `curl -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN" https://api.cloudflare.com/client/v4/accounts/<account_id>/r2/buckets/squamed-audit-worm/lock`
  or `npx wrangler r2 bucket lock list squamed-audit-worm`. `squamed-db-snapshots` is intentionally
  unlocked so `/internal/db/reset` can delete snapshots. The app records a 10-year `retentionUntil`
  in metadata; the 30-day lock is a floor, raise `maxAgeSeconds` (e.g. 315360000 for 10 years) if
  the demo should enforce the full retention period.
- **Access:** Cloudflare Access is not enabled on the account (API returns 403 code 9999
  `access.api.error.not_enabled`). See `docs/operations/cloudflare-access.md` for exact payloads
  and enablement steps; the API token already has `Access: Apps and Policies Write/Read` and
  `Access: Organizations Write`.

## Security posture / known limits

- Internal routes require the shared token and answer 404 otherwise. Reset is POST-only and guarded.
- Public actuator surface is restricted to health; `/actuator/loggers`, `/metrics`, `/prometheus`,
  `/env`, etc. return 404 at the Worker and are not exposed by the container.
- `/api-docs` and `/swagger-ui.html` remain reachable on the public API hostname (used by the
  container warm probe and demo convenience). Disable/block them in the Worker if the API contract
  must not be public; the warm probe can use `/actuator/health` instead.
- No Cloudflare WAF rate-limiting rule has been applied by this change; configure a zone rate
  limit / WAF rule for `api.squamed-2.opraiz.com` if the demo is public. The account token has
  zone WAF permissions, but applying rules was left out to avoid changing live traffic policy.
- The demo container runs `SPRING_PROFILES_ACTIVE=dev` with the dev JWT fallback secret and seeded
  demo accounts (`Admin@12345` etc.). This is a demo appliance, not a production PHI deployment;
  for production set `JWT_SECRET`, use the `prod` profile, and remove demo credentials.
- CORS in the Worker and container is restricted to `https://squamed-2.opraiz.com`,
  `https://www.squamed-2.opraiz.com`, and `http://localhost:3000`.
- Web security headers are added in `apps/web/next.config.mjs` (nosniff, frame options,
  referrer policy, permissions policy, HSTS, minimal CSP `frame-ancestors/base-uri/object-src`).
- Container image is single-instance (`max_instances: 1`); it is not HA. Cold start is ~2-4 min
  (Postgres init + Flyway + seeds), which is why the cron keeps it warm.

## Incident steps

1. **Users see 503 `{"warming":true}` / cold start:** wait for warm loop (up to 300 s); check
   `wrangler tail` for container boot logs; if it crash-loops, check the container logs for
   Postgres init / Flyway / seed failures. If the last snapshot is corrupt, the entrypoint logs
   `restore failed; falling back to a fresh demo` and reseeds; otherwise restore from previous or
   reset (`POST /internal/db/reset` + restart) to reseed.
2. **Snapshot missing/stale alert:** check `GET /internal/health`; confirm container is running and
   the entrypoint snapshot loop has `SQUAMED_INTERNAL_TOKEN` (restart container if token was just
   rotated); verify R2 bucket `squamed-db-snapshots` exists and Worker binding `DB_SNAPSHOTS` is
   present; check `wrangler tail` for `internal.db.snapshot` or failed PUTs.
3. **Audit archive not growing:** check container logs for the 10-minute export loop; check
   `GET /internal/audit/verify/<key>`; verify `AUDIT_WORM` binding and that the app has
   `-Dsquamed.audit-worm.enabled=true` (only set when `INTERNAL_TOKEN` is present at start). Note
   bucket lock blocks overwrites/deletes of existing audit objects for 30 days; write new keys
   instead of replacing.
4. **Reset requested / bad data in demo:** call `POST /internal/db/reset`, confirm `GET
   /internal/health` shows `snapshot.present:false`, restart the container, wait for fresh seed,
   then verify login and counts. Audit archive is not deleted by reset.
5. **Suspected secret leak:** rotate `INTERNAL_TOKEN` and `CLOUDFLARE_AI_TOKEN` (above), restart
   container, revoke leaked Cloudflare API/AI token in dashboard, review `wrangler tail` and
   Cloudflare audit logs. Do not commit `docker/*.env`; rotate any local file values.
6. **Rollback deploy:** `git checkout <previous> -- wrangler.api.jsonc Dockerfile.api docker/api-entrypoint.sh backend/src/index.ts apps/web/next.config.mjs` (or deploy previous commit) after rebuilding jar/image; existing R2 snapshot format (`pg_dump -Fc`) is unchanged, so rollback restores normally. Previous-snapshot key is additive.
7. **Do not** delete objects in `squamed-audit-worm` (locked + compliance evidence) or remove the
   bucket lock rule during an incident unless explicitly approved by the compliance owner.

## Deploy notes (after this change)

1. Build the jar: `backend/squamed-core/gradlew.bat bootJar -x test`.
2. Build the image: `docker build -f Dockerfile.api -t squamed-api:latest .` (no Gradle in image).
3. Ensure Worker secrets exist: `INTERNAL_TOKEN` (already set), optional `CLOUDFLARE_AI_TOKEN`,
   `CLOUDFLARE_ACCOUNT_ID`, `ALERT_WEBHOOK_URL`.
4. Deploy: `npx wrangler deploy --config wrangler.api.jsonc` (validated with `--dry-run`; prints
   the legacy container scheduling deprecation warning because `constraints.regions` needs the
   default policy).
5. Post-deploy checks: `node scripts/ops-health.mjs`, `curl https://api.squamed-2.opraiz.com/actuator/health`,
   `curl -H "x-squamed-internal: ..." https://api.squamed-2.opraiz.com/internal/health`, and
   confirm `curl https://api.squamed-2.opraiz.com/actuator/loggers` returns 404.
6. Web headers deploy with the normal `apps/web` OpenNext build + `wrangler deploy`.
