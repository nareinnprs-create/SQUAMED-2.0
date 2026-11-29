The section asked for *"Cloud / Private Cloud / Hybrid / On-Prem / Sovereign / Edge as documented, packaging compose/k8s assets hardened since chunk 6"*. The compose assets existed; the Kubernetes ones did not.

## What this adds

`infrastructure/k8s/`:

- **`base/`** — namespace, configmap (non-secret config only), deployment with readiness/liveness probes, service, and a **secret template**. The real Secret is created out of band; nothing sensitive is committed.
- **`overlays/{cloud,private-cloud,hybrid,on-prem,sovereign,edge}`** — each changes exactly three things: `SQUAMED_DEPLOYMENT_MODE`, the replica count, and the endpoints it points at. That is what "productized" means: the application is identical in every mode.
- **`README.md`** — the mode table, how to render/apply, and what is still owed.

## Validated, not assumed

All six overlays were rendered with `kubectl kustomize` (client v1.36.1, kustomize v5.8.1) and the output checked:

| Overlay | Mode in render | Replicas |
|---|---|---|
| cloud | `CLOUD` | 3 |
| private-cloud | `PRIVATE_CLOUD` | 2 |
| hybrid | `HYBRID` | 2 |
| on-prem | `ON_PREM` | 1 |
| sovereign | `SOVEREIGN` + `OPENAI_BASE_URL: http://local-inference:11434/v1` | 1 |
| edge | `EDGE` | 1 |

YAML that has never been rendered is a guess; these render and carry the right values.

## Not claimed

- **Bundled on-prem dependencies as statefulsets** — `infrastructure/docker/docker-compose.yml` covers Postgres/Redis/Kafka/MinIO/ClickHouse/HAPI today; the k8s equivalents are not written.
- **DR-tested topologies** — the same second region 06.09 waits on.
- **Digest pinning** — the base uses a tag; production should pin a digest.

No application code changes; docs and manifests only.
