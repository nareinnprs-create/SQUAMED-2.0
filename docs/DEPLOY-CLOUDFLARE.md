# Deploying the demo to Cloudflare

## What is already live

| Piece | Where |
|---|---|
| **Web app** (Next 15 via OpenNext) | Worker `squamed-web` |
| URL | **https://www.squamed-2.opraiz.com** → 301 → https://squamed-2.opraiz.com |
| Build | `apps/web`: `npx opennextjs-cloudflare build` then `npx wrangler deploy` |
| Config | `apps/web/open-next.config.ts`, `apps/web/wrangler.jsonc` (custom domains, assets, nodejs_compat) |
| DNS | two proxied `AAAA 100::` records created by the Worker custom domains |

The zone has a "Redirect from WWW to root" rule (`www.*` → apex), so the `www` URL redirects to the apex, which is also attached to the Worker. Both names serve the app.

## What is not live: the API

The UI is built with `NEXT_PUBLIC_API_BASE_URL=https://api.squamed-2.opraiz.com/api/v1`, which does not exist yet. Login fails until the API is hosted.

The API is a Spring Boot JVM with a **PostgreSQL** requirement (Flyway migrations, `jsonb`). Cloudflare Workers cannot run it; Cloudflare **Containers** can, but a container has no persistent disk, so the database must be an external managed Postgres.

### The one input needed

A Postgres connection string. Neon's free tier takes about two minutes:

1. Create a project at neon.tech (or Supabase, or any managed Postgres).
2. Copy the pooled connection string.
3. Set it as `SPRING_DATASOURCE_URL` / `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` for the API container.

With that, the remaining steps are:

```powershell
# build and push the API image, then deploy the container Worker
cd backend
npx wrangler containers build --tag squamed-api:latest .
npx wrangler deploy
```

and point `api.squamed-2.opraiz.com` at the container Worker (a custom domain on that Worker).

### Interim option

If the demo is sooner than a managed database, a **Cloudflare Tunnel** from this machine serves the API at `api.squamed-2.opraiz.com` in about fifteen minutes:

```powershell
cloudflared tunnel --url http://localhost:8080
```

It dies when this machine sleeps — fine for a rehearsed session, not for an unattended link.

## What the account already proves

- Workers Paid and R2 are active.
- The API token can deploy Workers, attach custom domains and write DNS (this deploy used it).
- The account already runs three container applications, so Containers is enabled.
