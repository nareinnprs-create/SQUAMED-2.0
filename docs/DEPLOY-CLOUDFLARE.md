# Deploying the demo to Cloudflare

Everything runs on the account: the web app as a Worker, the API as a Container with PostgreSQL
inside it.

## The web app — live

| Piece | Where |
|---|---|
| Worker | `squamed-web` (Next 15 via OpenNext) |
| URL | **https://www.squamed-2.opraiz.com** → 301 → https://squamed-2.opraiz.com |
| Build | `apps/web`: `npx opennextjs-cloudflare build` then `npx wrangler deploy` |
| Config | `apps/web/open-next.config.ts`, `apps/web/wrangler.jsonc` |
| DNS | proxied `AAAA 100::` records created by the Worker custom domains |

The zone redirects `www.*` to the apex, so both names are attached to the Worker.

## The API — a demo appliance in one container

| Piece | Detail |
|---|---|
| Image | `Dockerfile.api` at the repo root: Gradle build → JRE 21 + PostgreSQL + PowerShell |
| Entrypoint | `docker/api-entrypoint.sh`: initdb, create the `squamed` role and database, start the API, then run the **same seed scripts** the local demo uses |
| Worker | `wrangler.api.jsonc`: container `SquamedApi`, Durable Object binding, custom domain `api.squamed-2.opraiz.com` |
| Deploy | `npx wrangler deploy --config wrangler.api.jsonc` |

### The trade-off you must know

A Cloudflare container's disk is **ephemeral** (Cloudflare docs: "All disk is ephemeral by default…
a fresh disk from the container image"). This appliance therefore **rebuilds and reseeds the demo on
every start**: first request after a sleep pays a cold start (database init + Flyway + seeds, a few
minutes), then the hospital is fully populated again.

What survives: nothing created during a session. What does not break: the demo itself, because the
seeds restore it.

If you later want durable data, two options exist without changing the app:

- a managed Postgres (Neon free tier) and drop the database from the image — two minutes to set up;
- an R2 FUSE mount for the Postgres data directory — persistent, but Postgres on FUSE is slower and
  needs care.

## Environment inside the container

| Variable | Value |
|---|---|
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5432/squamed` |
| `DB_USERNAME` / `DB_PASSWORD` | `squamed` / `squamed` |
| `SPRING_PROFILES_ACTIVE` | `dev` (bootstraps the platform admin) |
| `SQUAMED_CORS_ALLOWED_ORIGINS` | the two public hostnames |

## What the account already proves

- Workers Paid and R2 are active; three container applications already run.
- The API token can deploy Workers, attach custom domains and write DNS (used for this deploy).
