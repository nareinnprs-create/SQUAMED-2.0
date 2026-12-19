# Platform operations runbook (G10, M28, M29, H5-H7, E10, E14)

Backend packages: `com.squamed.core.platformops`, `com.squamed.core.dataplatform`.
Migrations: `V257__platform_ops.sql`, `V258__data_platform.sql`.
UI: `/platform-ops` (tabs gated by `platform-ops:*` and `data-platform:*` permissions).

## G10 — Observability and delivery

- **Trace/metric hooks**: `POST /api/v1/platform-ops/observability/traces` records an OpenTelemetry span
  (when the OTel SDK is active) plus Micrometer counter/timer `squamed.ops.trace.hook` and
  `squamed.ops.trace.duration`. `GET /observability/metrics` returns registered counters/gauges;
  `/actuator/prometheus` remains the scrape endpoint.
- **Error tracking**: `POST /api/v1/platform-ops/observability/errors` stores source, severity, message,
  fingerprint, stack trace and JSON context. `GET /errors?status=OPEN` lists events and
  `POST /errors/{id}/status` moves them through OPEN / ACKNOWLEDGED / RESOLVED / IGNORED.
- **SLOs and alert definitions**: CRUD-style upserts at `GET/POST /observability/slos` and
  `GET/POST /observability/alert-rules`. Default SLO target is 99.9% over 30 days (43m error budget).
- **Release metadata / canary / rollback**: `GET/POST /observability/releases`,
  `POST /releases/{id}/canary`, `POST /releases/{id}/rollback`, and
  `GET /observability/health-metadata` (service version, environment, deployment mode, latest release
  and canary state).
- **CI quality gate checklist**:
  1. Backend: ktlint, unit tests, coverage threshold, Flyway migration smoke on fresh Postgres.
  2. Frontend: typecheck, lint, unit tests, route smoke for changed screens.
  3. Security: secret scan, dependency audit, permission grant review for new domains.
  4. Release: record a `DEPLOYED` release, canary at 10% → 50% → 100%, rollback version pre-filled.
  5. Post-deploy: `/health`, `/api/v1/platform-ops/observability/health-metadata`, error rate and p95 latency.

## M28 — Tenant onboarding and commercial metering

- Onboarding records: `GET/POST /api/v1/platform-ops/onboarding/tenants`.
- Feature flags: `GET/POST /onboarding/feature-flags`, evaluate at
  `GET /onboarding/feature-flags/{key}/evaluate` (tenant override wins over global; effective when
  `enabled=true` and `rolloutPercent > 0`).
- Usage metering: `POST /onboarding/usage`, `GET /onboarding/usage`, `GET /onboarding/usage/summary?metricKey=`.
- Subscription records: `GET/POST /onboarding/subscriptions` (new ACTIVE/TRIAL supersedes prior ACTIVE).
- Data export/deletion requests: `GET/POST /onboarding/data-requests`,
  `POST /onboarding/data-requests/{id}/status` (REQUESTED → PROCESSING → COMPLETED/REJECTED).

## M29 — Reporting warehouse, data quality, retention, search

- Warehouse datasets and sync runs: `GET/POST /api/v1/data-platform/warehouse/datasets`,
  `POST /warehouse/datasets/{id}/sync`, `GET /warehouse/sync-runs`. Sync counts allow-listed source
  tables (`patient.patient_record`, `clinical.encounter`, `audit.audit_log`) for the tenant scope.
- Data quality checks: `GET/POST /quality/checks`, `POST /quality/checks/{id}/run`,
  `POST /quality/run-all`, `GET /quality/results`. Supported types: NOT_NULL, UNIQUE, ROW_COUNT,
  FRESHNESS, ORPHAN. Table and column names are allow-listed / validated against
  `information_schema.columns` before SQL is built.
- Retention/archival rules: `GET/POST /retention/archival-rules`,
  `POST /retention/archival-rules/{id}/run` (metadata dry-run: records eligible row count and
  `last_run_at`; never deletes rows).
- Search index config: `GET/POST /search/indices`, `POST /search/indices/{id}/reindex`.
- Search query: `GET /search/query?q=&index=&from=&size=` and `GET /search/counts`, tenant-filtered by
  `hospitalId` when the caller is hospital-bound.

## H5 — Security controls (G1-G4 held)

- Break-glass: `GET/POST /api/v1/platform-ops/security/break-glass`,
  `POST /break-glass/{id}/approve` and `/reject` (`platform-ops:approve:security`, self-approval
  blocked), `POST /break-glass/{id}/revoke`. Approved requests expire (default 4h).
- KMS rotation records: `GET/POST /security/kms-rotations` (previous ACTIVE row for the alias is
  marked ROTATED; next rotation defaults to +90 days).
- WORM metadata check: `GET /security/worm-check` verifies hash-chained audit rows, chain heads,
  export cursor timestamp and 10-year retention metadata.
- Tenant isolation verification: `GET /security/tenant-isolation-check` checks hospital scope plus
  scoped reads of patient, encounter and audit tables report zero cross-tenant rows.
- SSO/SCIM, VAPT and India hosting (G1-G4) remain out of scope for this change.

## H6 — HA/DR and queue reliability

- DR config / RTO-RPO / backup schedule: `GET/POST /api/v1/platform-ops/reliability/dr-config`
  (RTO/RPO minutes, backup cron/type, retention days).
- Backup-restore drills: `GET/POST /reliability/backup-drills`,
  `POST /reliability/backup-drills/{id}/complete`.
- Failover checklist: `GET /reliability/checklists?type=FAILOVER` (seeded steps), `POST /checklists`,
  `PATCH /checklists/{id}`. Tenant updates to platform template rows copy the row into tenant scope.
- Queue retry / DLQ / idempotency: `GET /reliability/queue?status=`, `GET /reliability/dlq`,
  `POST /queue/{id}/dead-letter`, `POST /queue/{id}/retry`, `POST /reliability/idempotency/check`.

## H7 — Commercial and support readiness

- Support tickets with SLA: `GET/POST /api/v1/platform-ops/commercial/support-tickets`,
  `PATCH /support-tickets/{id}`. SLA clocks: P1 15m/4h, P2 1h/8h, P3 4h/24h, P4 1d/72h;
  response/resolve breach flags are computed on read.
- Onboarding/training checklist: `GET/POST /commercial/training`, `PATCH /training/{id}`.
- Sandbox config: `GET/POST /commercial/sandbox-config`.
- Partner portal data: `GET/POST /commercial/partners`, `POST /partners/{id}/onboarding`.
- Marketplace billing: `GET/POST /commercial/marketplace-billing`,
  `PATCH /marketplace-billing/{id}/status` (platform fee and net payout computed from rev share).

## E10 — Developer platform metadata

- Scoped API keys: `GET/POST /api/v1/platform-ops/developer/api-keys`,
  `POST /api-keys/{id}/revoke`. Raw secret is returned once; only SHA-256 hash and prefix are stored.
  `environment=SANDBOX|PRODUCTION`; scopes are validated non-empty.
- Listing versions: `GET/POST /developer/listing-versions`, `PATCH /listing-versions/{id}/status`
  (publish requires security gate passed).
- API versions: `GET/POST /developer/api-versions` (setting CURRENT deprecates prior CURRENT).
- API docs metadata: `GET /developer/api-docs/metadata` (OpenAPI/Swagger/FHIR URLs, supported
  versions, auth methods, scopes, rate-limit policy, versioning policy).

## E14 — Ops automation

- Alert runbooks: `GET/POST /api/v1/platform-ops/automation/runbooks`.
- Cost visibility: `GET/POST /automation/costs`, `GET /automation/costs/summary`.
- Load/chaos checklist: `GET/POST /automation/load-chaos`, `PATCH /load-chaos/{id}` (seeded scenarios).
- Backup-restore drill scheduling: stored on DR config (`backupCron`, `nextRunAt`) with drill records
  in `/reliability/backup-drills`.

## Permissions seeded (V257/V258)

`platform-ops:{read,manage}:{observability,onboarding,security,reliability,commercial,developer,automation}`,
`platform-ops:approve:security`, and
`data-platform:{read,manage}:{warehouse,quality,retention,search}` plus `data-platform:query:search`.
Granted to `SYSTEM_ADMIN` and `HOSPITAL_ADMIN`; read (and search query) granted to `READ_ONLY_VIEWER`.
