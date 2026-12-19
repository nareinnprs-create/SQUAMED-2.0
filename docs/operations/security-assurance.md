# Security assurance (G4)

Backend packages: `com.squamed.core.platformops`, `com.squamed.core.dataplatform`,
`com.squamed.core.identity`. Migration: `V293__security_assurance_data_jobs.sql`.
UI: `/platform-ops` → **Security**, **Reliability**, **Observability**, **Data platform**,
**Residency** tabs. Docs/scripts are additive under `docs/operations/` and `scripts/security-*`.

## VAPT scope and checklist

- Scope/checklist seeded in `platform_ops.ops_checklist_item` (`checklist_type = 'VAPT'`):
  scope/ROE, tenant isolation/BOLA, auth/MFA/session, injection/SSRF, crypto/secrets/KMS,
  audit WORM, dependency/SBOM/container, authenticated DAST, remediation/retest.
- Read/update: `GET /api/v1/platform-ops/security/vapt/checklist`,
  `PATCH /api/v1/platform-ops/reliability/checklists/{id}`.
- Findings: `GET|POST /api/v1/platform-ops/security/vapt/findings`,
  `PATCH /api/v1/platform-ops/security/vapt/findings/{id}`,
  `GET /api/v1/platform-ops/security/vapt/findings.csv` (CSV export).
- Scope/checklist narrative: `docs/operations/vapt-scope-checklist.md`.
- Scripts:
  - `scripts/security-sast-scan.ps1` — secrets/regex SAST + optional Semgrep/gitleaks.
  - `scripts/security-dast-scan.ps1` — OWASP ZAP baseline/active against a staging URL.
  - `scripts/security-sbom-dependency-scan.ps1` — CycloneDX SBOM, `npm audit`, Gradle
    dependency check/OWASP report, container scan (Trivy if installed).
  - `scripts/security-tenant-isolation-suite.mjs` — live two-tenant API isolation probes.
  - `scripts/security-dr-restore-drill.ps1` — runs backup/restore verification (API + optional
    scratch Postgres restore) and records the drill.

## Tenant isolation suite

- `GET /api/v1/platform-ops/security/tenant-isolation-check` and
  `GET /api/v1/platform-ops/security/tenant-isolation-suite` (`platform-ops:read:security`).
- Checks hospital scope key, patient/encounter/audit plus every discovered table with
  `hospital_id` in core schemas, reports unscoped rows and PostgreSQL RLS status.
- Backend unit tests: `ResidencyServiceTest`, `AlertEvaluationServiceTest`,
  `RecoveryCodeServiceTest`; live probes in `scripts/security-tenant-isolation-suite.mjs`.

## DR restore drill

- `POST /api/v1/platform-ops/reliability/backup-drills/restore-drill`
  (`platform-ops:manage:reliability`) verifies key tables are readable after restore, computes
  RTO/RPO, and records a `PASS`/`FAIL` backup drill + updates DR config `lastDrillAt`.
- `scripts/security-dr-restore-drill.ps1` calls the endpoint and optionally performs a real
  `pg_dump`/`psql` restore into a scratch database when `PG_DUMP`/`PG_RESTORE_URL` are provided.
- Existing backup drill CRUD/complete endpoints remain in `/platform-ops/reliability/backup-drills`.

## Incident response

- Tables: `platform_ops.ops_incident`, `platform_ops.ops_incident_event`; checklist
  `INCIDENT_RESPONSE` (declare, contain, eradicate, recover, notify, review).
- Endpoints: `GET|POST /api/v1/platform-ops/security/incidents`,
  `PATCH /incidents/{id}`, `POST /incidents/{id}/events`,
  `GET /incidents/checklist` (`platform-ops:read:assurance`, writes `platform-ops:manage:incident`).
- Runbook: `docs/operations/incident-response.md`.

## Key rotation and KMS hook

- `GET /api/v1/platform-ops/security/kms-status` shows provider/mode/readiness, active keys and
  keys due within 7 days.
- `POST /api/v1/platform-ops/security/kms-rotations/rotate` calls the KMS hook:
  - LIVE when `SQUAMED_KMS_PROVIDER` is not `LOCAL_KMS`/`SANDBOX` and
    `SQUAMED_KMS_ENDPOINT`, `SQUAMED_KMS_API_KEY`, `SQUAMED_KMS_KEY_ID` are set. The hook POSTs
    `{ "operation": "rotate", "keyAlias": "...", "keyId": "..." }` with bearer auth and records
    the returned `externalRef`.
  - SANDBOX otherwise: rotation is recorded locally with `rotationMechanism=SANDBOX`.
- Manual rotation history remains at `GET|POST /api/v1/platform-ops/security/kms-rotations`.
- Details: `docs/operations/key-rotation.md`.

## Audit WORM and encryption controls

- `GET /api/v1/platform-ops/security/worm-check` verifies hash-chained audit rows, chain heads,
  export cursor and 10-year retention metadata.
- `GET /api/v1/platform-ops/security/encryption-status` reports PostgreSQL SSL, `pgcrypto`,
  KMS hook readiness and WORM retention controls.
- `GET /api/v1/platform-ops/security/assurance-summary` aggregates VAPT, tenant isolation, WORM,
  encryption/KMS and incident response into one verdict.
- `audit.audit_log` is protected from archival move/delete (`AUDIT_TABLE_WORM_PROTECTED`).

## Live observability and alert evaluation

- OpenTelemetry traces export over OTLP gRPC (`OTEL_EXPORTER_OTLP_ENDPOINT`); Micrometer
  Prometheus scrape at `/actuator/prometheus`; APM/collector config documented in
  `docs/operations/observability-apm.md`.
- `AlertEvaluationScheduler` evaluates enabled alert rules every 60s
  (`squamed.ops.alert-evaluation-enabled`, `squamed.ops.alert-evaluation-interval-ms`), persists
  `platform_ops.ops_alert_eval`, opens a deduplicated error event when fired, and exposes:
  - `GET /api/v1/platform-ops/observability/alert-evaluations`
  - `POST /api/v1/platform-ops/observability/alert-rules/evaluate` (manual run, optional ruleId)

## Warehouse sync and archival deletion job

- `DataPlatformService.triggerSync` now materialises rows into
  `data_platform.dp_warehouse_row` (`payload` JSONB, upsert by dataset/table/source id) in
  addition to counting rows.
- `runArchivalRule` supports `archiveMode`:
  - `DRY_RUN` (default) — count only.
  - `MOVE` — copies eligible rows into `data_platform.dp_archive_record` then deletes them from
    the source table (max 1000 rows per run).
  - `DELETE` — purges eligible rows; requires `archiveTarget = PURGE`; refused for
    `audit.audit_log`.
- Runs recorded in `data_platform.dp_archival_run`; history at
  `GET /api/v1/data-platform/retention/archival-runs`; manual job run at
  `POST /api/v1/data-platform/jobs/run`. Scheduler runs every 5 minutes
  (`squamed.dataplatform.jobs-enabled`, `squamed.dataplatform.jobs-interval-ms`).
