## Why

The user asked for **staging convenience**: push to a branch → staging updates itself. The pipeline for that already exists (`deploy-staging.yml`, trigger `push: [develop]`), but it has never run, and three things would have made it fail or lie once it did.

## What this fixes

**1. Staging would have run the production profile.** Both workflows export `SQUAMED_ENV` (`staging` / `production`), but `docker-compose.prod.yml` hardcoded `SPRING_PROFILES_ACTIVE: prod` and never read it. A staging deploy would have silently started with prod settings, and `application-staging.yml` would never load.

Now `SPRING_PROFILES_ACTIVE: ${SQUAMED_ENV:-prod}`, and the production workflow exports `prod` (matching the profile file) instead of `production` (which matches nothing).

Verified with `docker compose config`:
| `SQUAMED_ENV` | Resolved profile |
|---|---|
| `staging` | `staging` |
| `prod` | `prod` |
| unset | `prod` |

**2. A private GHCR package could not be pulled on the host.** The deploy step ran `docker compose pull backend` with no registry login. For a private repository the package is private, so the pull fails. Added `docker login ghcr.io` using the run's `GITHUB_TOKEN` (via stdin) and `packages: read` on the deploy job.

**3. Missing configuration failed slowly and vaguely.** Added a preflight step that lists exactly which secrets are absent and exits in seconds, instead of an SSH attempt against an empty host.

## What is still needed before a push can deploy

Nothing here can be set from the repository. Until these exist, the preflight fails with the list:

**Secrets** — `STAGING_HOST`, `STAGING_USER`, `STAGING_SSH_KEY`, `STAGING_JWT_SECRET`, `STAGING_DB_PASSWORD`, `STAGING_ADMIN_PASSWORD`, `SMOKE_PASSWORD`
**Variables** — `STAGING_URL`, `STAGING_ADMIN_EMAIL`, `SMOKE_USERNAME`
**Host** — Docker + compose at `/opt/squamed`, reachable over SSH
**Branch** — `develop` does not exist yet, so the trigger cannot fire

I have not created `develop`: the first push would immediately fire a deploy that cannot succeed, and a red run is a poor way to announce "not configured".

## What this does not cover

**The web app is not deployed by this pipeline.** Only `backend/squamed-core` has a Dockerfile, and `docker-compose.prod.yml` has no web service. A staging environment from this pipeline is API-only. Adding a web image is a separate piece of work and is not smuggled in here.

## Risk

Both workflows now honour `SQUAMED_ENV`. Production behaviour is unchanged (it resolved to `prod` before and still does); the difference is that it is now explicit instead of accidental.
