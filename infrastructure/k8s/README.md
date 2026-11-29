# Deployment modes (08.04)

Six modes, one base. An overlay changes **three things only**: `SQUAMED_DEPLOYMENT_MODE`, the
replica count, and the endpoints the app talks to. Nothing about the application changes between
modes — that is what "productized" means.

| Overlay | Mode | Replicas | What differs |
|---|---|---|---|
| `cloud` | `CLOUD` | 3 | Managed dependencies; `DB_URL`/Redis/Kafka point at the provider through the Secret |
| `private-cloud` | `PRIVATE_CLOUD` | 2 | Same topology as cloud, dedicated account and network |
| `hybrid` | `HYBRID` | 2 | Clinical data on-prem; the analytics endpoint points at the cloud |
| `on-prem` | `ON_PREM` | 1 | Every dependency runs beside the app (see `infrastructure/docker`) |
| `sovereign` | `SOVEREIGN` | 1 | `OPENAI_BASE_URL` must be local; an external endpoint is refused at dispatch |
| `edge` | `EDGE` | 1 | Store-and-forward site with an intermittent link to the parent hospital |

## Render and apply

```bash
kubectl kustomize infrastructure/k8s/overlays/sovereign   # render, no cluster needed
kubectl apply -k infrastructure/k8s/overlays/on-prem
```

The Secret is **not** in the overlay: create it out of band from `base/secret.example.yaml`. A
secret in a rendered manifest is a secret in someone's terminal scrollback.

## Sovereign is enforced, not documented

`SOVEREIGN` refuses to dispatch to any model endpoint that is not local
(`SOVEREIGN_EGRESS_BLOCKED`), and `GET /api/v1/platform/deployment/egress-audit` reports `FAIL` if
one is configured. The audit is a **configuration** audit: it lists what the platform is set up to
call, not packets captured off the wire. A wire-level proof needs the sovereign drill.

## What is still owed here

- **Bundled on-prem dependencies** as statefulsets — `infrastructure/docker/docker-compose.yml`
  covers them today; the k8s equivalents are not written.
- **DR-tested topologies** — the same second region that 06.09 waits on.
- **Image digest pinning** — the base uses a tag; production should pin a digest.

## Bundled on-prem data (part of it)

`overlays/on-prem` includes `components/onprem-data`, which deploys **PostgreSQL** (20 Gi PVC, single
primary) and **Redis** (2 Gi PVC, append-only). Both read credentials from the same Secret the app
does.

**Kafka, OpenSearch, MinIO, ClickHouse and HAPI are deliberately not bundled.** Running those as plain
StatefulSets without their operators is how an on-prem deployment acquires a data-loss story nobody
tested. Use the operator for each — Strimzi for Kafka, the OpenSearch operator, the MinIO operator,
Altinity for ClickHouse, and a HAPI chart — or the compose stack on a single box. The component's own
comment says the same thing so the decision travels with the file.

**Not HA.** One Postgres primary, one Redis. A hospital that wants failover is buying a database
cluster, not a YAML file.

**Digest pinning is still owed.** The base uses a tag; a release must set an image digest, and I will
not invent one.