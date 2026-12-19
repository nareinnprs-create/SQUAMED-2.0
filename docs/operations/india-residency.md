# India data residency (G3)

Squamed stores and processes Indian hospital data under an India-first residency policy
(`integration_hub.ih_residency_policy`, migration `V292__integrationhub_residency.sql`).
The policy is enforceable through deployment configuration and is reported live at:

- `GET /api/v1/integration-hub/residency/status` (also `/api/v1/platform-ops/residency/status`)
- `GET|POST /api/v1/integration-hub/residency/policies`
- `GET|POST /api/v1/integration-hub/residency/routes`
- `DELETE /api/v1/integration-hub/residency/routes/{id}`

UI: `/integrations` → **India integration hub & residency** tab; `/platform-ops` → **Residency** tab.

## Controls

| Control | Storage / configuration |
|---|---|
| Jurisdiction | `ih_residency_policy.jurisdiction = IN` |
| Primary region | `ih_residency_policy.region` (default `ap-south-1` Mumbai) |
| Runtime region override | `SQUAMED_DEPLOY_REGION` / `SQUAMED_DB_REGION` |
| Deployment mode | `SQUAMED_DEPLOYMENT_MODE` = `CLOUD`, `NEON_MUMBAI`, `ON_PREM`, `HYBRID`, `SOVEREIGN` |
| Hosting provider | `SQUAMED_HOSTING_PROVIDER` (default `cloudflare`) |
| Cross-border transfer | `ih_residency_policy.cross_border_allowed = false` |
| Data routes | `ih_data_route` per data class (`CLINICAL`, `IDENTITY`, `AUDIT`, `BILLING`, `DOCUMENTS`, `ANALYTICS`, `AI_EXTERNAL`, `TELEMETRY`) |
| Retention | `ih_residency_policy.retention_days` (default 3650 = 10 years); archival rules in `/data-platform/retention` |
| Encryption | `encryption_at_rest` (AES-256), TLS 1.3 in transit, KMS hook in `platform-ops` security |
| Backups | `backup_region` in India; DR restore drill via `/api/v1/platform-ops/reliability/backup-drills/restore-drill` |
| Telemetry | `OTEL_EXPORTER_OTLP_ENDPOINT` must point at an in-region/self-hosted collector (`SQUAMED_TELEMETRY_IN_REGION=true` if collector is in India) |

The status endpoint evaluates these checks and returns `PASS`, `PARTIAL`, or `FAIL`, plus
`externalConstraints` and per-check details. A `FAIL` blocks jurisdiction/region/route violations.

## Deployment manifests / configuration

Ready-to-copy profiles: `docs/operations/india-residency-neon-mumbai.env.example`,
`docs/operations/india-residency-on-prem.env.example` and
`docs/operations/india-residency-k8s-overlay.yaml`.

### Option A — Managed Neon Mumbai (recommended cloud path)

```env
SQUAMED_DEPLOYMENT_MODE=NEON_MUMBAI
SQUAMED_DEPLOY_REGION=ap-south-1
SQUAMED_DB_REGION=ap-south-1
SQUAMED_STORAGE_REGION=ap-south-1
SQUAMED_HOSTING_PROVIDER=neon-aws-mumbai
DB_URL=jdbc:postgresql://<endpoint>.ap-south-1.aws.neon.tech/squamed?sslmode=require
```

Run the API container/VM in an India region (AWS `ap-south-1` Mumbai, Azure Central India,
GCP `asia-south1` Mumbai) and point object storage + OTLP collector at the same region.
Do **not** send telemetry or backups outside India.

### Option B — On-prem / sovereign hospital deployment

Use `docker/docker-compose*.yml` (or the hardened on-prem overlay) on hospital hardware:

```env
SQUAMED_DEPLOYMENT_MODE=ON_PREM
SQUAMED_DEPLOY_REGION=ap-south-1
SQUAMED_DB_REGION=ap-south-1
SQUAMED_STORAGE_REGION=ap-south-1
SQUAMED_HOSTING_PROVIDER=on-prem
DB_URL=jdbc:postgresql://postgres:5432/squamed
OTEL_EXPORTER_OTLP_ENDPOINT=http://otel-collector:4317
SQUAMED_TELEMETRY_IN_REGION=true
```

The compose stack runs Postgres, Redis, MinIO, OpenSearch, Kafka and OTLP collector locally; no
external network egress is required for core clinical operation.

### Kubernetes (India region)

Set `nodeSelector` / `topologySpreadConstraints` to India zones, pin the Postgres/object storage
endpoints to Mumbai, and set the environment variables above on the `squamed-core` deployment.
Example overlay fragment:

```yaml
env:
  - name: SQUAMED_DEPLOYMENT_MODE
    value: NEON_MUMBAI
  - name: SQUAMED_DEPLOY_REGION
    value: ap-south-1
  - name: SQUAMED_DB_REGION
    value: ap-south-1
  - name: SQUAMED_STORAGE_REGION
    value: ap-south-1
  - name: SQUAMED_HOSTING_PROVIDER
    value: aws-ap-south-1
  - name: OTEL_EXPORTER_OTLP_ENDPOINT
    value: http://otel-collector.observability.svc:4317
nodeSelector:
  topology.kubernetes.io/region: ap-south-1
```

## External hosting constraint (honest limit)

The current hosted demo runs on **Cloudflare Containers/R2 in APAC (Incheon)** because Cloudflare
does not offer an India container or R2 region. The residency endpoint therefore reports
`PARTIAL` on that deployment and lists the constraint:

> Cloudflare has no India container/R2 region (APAC only). Strict India residency requires Neon
> Mumbai, on-prem, or another India-region host.

Code, schema and controls are complete; strict residency is an infrastructure/account action
(deploy on Neon Mumbai / on-prem / an India-region VM and set the environment variables above).
ABDM/NHCX/eSanjeevani/IRP/UPI/SMS/WhatsApp/email are external Indian or provider endpoints
governed by their own registration and DPDP consent rules; they are registered as data routes
and disabled (`AI_EXTERNAL`) where cross-border transfer is not permitted.

## Data routing and retention

- Every data class has an explicit route (`destination`, `region`, `provider`, `allowed`,
  `encryption`) editable per hospital; tenant overrides win over global routes.
- `AI_EXTERNAL` is seeded `allowed = false`; sovereign mode requires local AI providers only.
- Retention: `data_platform.dp_archival_rule` defaults to 10-year clinical retention in `DRY_RUN`
  mode. `MOVE` archives rows to `data_platform.dp_archive_record` before deleting them from the
  source table; `DELETE` requires `archiveTarget = PURGE`. `audit.audit_log` is WORM-protected
  and cannot be moved or deleted.
- Scheduled warehouse sync + archival runs every 5 minutes (`squamed.dataplatform.jobs-enabled`),
  and can be triggered manually with `POST /api/v1/data-platform/jobs/run`.
