08.04's remaining packaging item: the on-prem topology had a base and overlays but no data layer.

## What this adds

`components/onprem-data`, included by `overlays/on-prem`:

| Component | Shape |
|---|---|
| PostgreSQL | StatefulSet, 20 Gi PVC, `max_connections=300`, `pg_isready` readiness, credentials from the app's Secret |
| Redis | StatefulSet, 2 Gi PVC, `--appendonly yes`, `redis-cli ping` readiness |

Both render inside the on-prem overlay and nowhere else — cloud, private-cloud, hybrid, sovereign and edge still render **0 StatefulSets**, because in those modes the data layer is someone else's.

## What I deliberately did not bundle

**Kafka, OpenSearch, MinIO, ClickHouse and HAPI.** Running those as plain StatefulSets without their operators is how an on-prem deployment acquires a data-loss story nobody tested. The component's comment and the README both name the operator for each (Strimzi, the OpenSearch operator, the MinIO operator, Altinity, a HAPI chart) and point at the compose stack for a single box.

That is a judgement, not a shortcut: a YAML file that *looks* like a Kafka cluster and is not one is worse than an honest pointer to the operator.

## Also not claimed

- **No HA.** One Postgres primary, one Redis. Failover is a database cluster purchase, not a manifest.
- **Digest pinning is still owed.** The base uses a tag; a release must set a digest, and I will not invent one.

## Verification

All six overlays render with `kubectl kustomize`; on-prem renders exactly two StatefulSets with their PVCs (`storage: 20Gi`, `2Gi`), the other five render none.
