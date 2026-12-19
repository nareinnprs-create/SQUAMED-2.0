-- V293: G4 security assurance - VAPT tracking, incident response, alert evaluation,
-- KMS hook metadata, real warehouse staging/archive tables and archival job history.
-- Additive and idempotent. Rollback note: drop new tables/columns and seeded permissions.

ALTER TABLE platform_ops.ops_kms_rotation
    ADD COLUMN IF NOT EXISTS kms_key_id VARCHAR(200),
    ADD COLUMN IF NOT EXISTS rotation_mechanism VARCHAR(60) NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN IF NOT EXISTS last_verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS external_ref VARCHAR(200);

CREATE TABLE IF NOT EXISTS platform_ops.ops_incident (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID,
    incident_ref     VARCHAR(60) NOT NULL,
    title            VARCHAR(240) NOT NULL,
    severity         VARCHAR(10) NOT NULL DEFAULT 'SEV3',
    status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    category         VARCHAR(60) NOT NULL DEFAULT 'SECURITY',
    detected_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at  TIMESTAMPTZ,
    mitigated_at     TIMESTAMPTZ,
    resolved_at      TIMESTAMPTZ,
    commander        VARCHAR(160),
    summary          TEXT,
    root_cause       TEXT,
    actions          TEXT,
    linked_alert_code VARCHAR(80),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ops_incident_status ON platform_ops.ops_incident (status, severity);

CREATE TABLE IF NOT EXISTS platform_ops.ops_incident_event (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID,
    incident_id UUID NOT NULL,
    event_type  VARCHAR(40) NOT NULL DEFAULT 'UPDATE',
    message     TEXT NOT NULL,
    actor_id    UUID,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ops_incident_event_incident ON platform_ops.ops_incident_event (incident_id, occurred_at);

CREATE TABLE IF NOT EXISTS platform_ops.ops_alert_eval (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    rule_id        UUID NOT NULL,
    rule_code      VARCHAR(80) NOT NULL,
    metric         VARCHAR(160) NOT NULL,
    observed_value NUMERIC(18, 4) NOT NULL DEFAULT 0,
    threshold      NUMERIC(14, 4) NOT NULL DEFAULT 0,
    comparison     VARCHAR(8) NOT NULL DEFAULT 'GT',
    status         VARCHAR(20) NOT NULL DEFAULT 'OK',
    severity       VARCHAR(20) NOT NULL DEFAULT 'WARNING',
    detail         TEXT,
    evaluated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ops_alert_eval_rule ON platform_ops.ops_alert_eval (rule_id, evaluated_at DESC);

CREATE TABLE IF NOT EXISTS platform_ops.ops_vapt_finding (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID,
    scan_type     VARCHAR(20) NOT NULL DEFAULT 'VAPT',
    title         VARCHAR(240) NOT NULL,
    severity      VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    cvss          NUMERIC(4, 1),
    component     VARCHAR(200),
    description   TEXT,
    evidence      TEXT,
    remediation   TEXT,
    owner         VARCHAR(160),
    due_date      DATE,
    closed_at     TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ops_vapt_status ON platform_ops.ops_vapt_finding (status, severity);

ALTER TABLE data_platform.dp_archival_rule
    ADD COLUMN IF NOT EXISTS archive_mode VARCHAR(20) NOT NULL DEFAULT 'DRY_RUN',
    ADD COLUMN IF NOT EXISTS deleted_count BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS data_platform.dp_warehouse_row (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    dataset_id   UUID NOT NULL,
    source_table VARCHAR(120) NOT NULL,
    source_id    UUID NOT NULL,
    payload      JSONB NOT NULL,
    synced_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_dp_warehouse_row_source
    ON data_platform.dp_warehouse_row (dataset_id, source_table, source_id);

CREATE TABLE IF NOT EXISTS data_platform.dp_archive_record (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    rule_id      UUID,
    entity_type  VARCHAR(80) NOT NULL,
    table_name   VARCHAR(120) NOT NULL,
    source_id    UUID NOT NULL,
    payload      JSONB NOT NULL,
    archived_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dp_archive_record_scope ON data_platform.dp_archive_record (table_name, source_id);

CREATE TABLE IF NOT EXISTS data_platform.dp_archival_run (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    rule_id        UUID NOT NULL,
    entity_type    VARCHAR(80) NOT NULL,
    table_name     VARCHAR(120) NOT NULL,
    archive_mode   VARCHAR(20) NOT NULL DEFAULT 'DRY_RUN',
    candidates     BIGINT NOT NULL DEFAULT 0,
    archived_count BIGINT NOT NULL DEFAULT 0,
    deleted_count  BIGINT NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    detail         TEXT,
    run_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    triggered_by   UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

WITH seeds(item_key, title, description, sort_order, category) AS (
    VALUES
        ('VAPT_SCOPE', 'Define VAPT scope and rules of engagement', 'In-scope hosts, APIs, tenant boundaries, test windows and emergency contacts.', 1, 'SCOPE'),
        ('VAPT_AUTHZ', 'Verify tenant isolation and object-level authorization', 'Cross-tenant IDOR/BOLA probes on patient, encounter, billing, audit and identity endpoints.', 2, 'API'),
        ('VAPT_AUTH', 'Authentication, MFA and session security', 'Password policy, MFA enforcement, recovery codes, session revocation and break-glass controls.', 3, 'IDENTITY'),
        ('VAPT_INJECTION', 'Injection and input validation', 'SQLi, NoSQLi, command injection, SSRF and file upload handling.', 4, 'APP'),
        ('VAPT_CRYPTO', 'TLS, secrets and encryption at rest', 'TLS versions/ciphers, key rotation, KMS integration and no secrets in logs/source.', 5, 'CRYPTO'),
        ('VAPT_AUDIT', 'Audit trail, WORM and tamper evidence', 'Hash chain verification, export immutability and retention controls.', 6, 'AUDIT'),
        ('VAPT_DEPENDENCY', 'Dependency, SBOM and container scan', 'Dependency CVEs, CycloneDX SBOM, base image scan and license review.', 7, 'SUPPLY_CHAIN'),
        ('VAPT_DAST', 'Authenticated DAST sweep', 'OWASP ZAP active/passive scan against staging with test tenants.', 8, 'DAST'),
        ('VAPT_RETEST', 'Remediation verification and sign-off', 'Retest all high/critical findings and record closure evidence.', 9, 'REPORT')
)
INSERT INTO platform_ops.ops_checklist_item (hospital_id, checklist_type, item_key, title, description, status, sort_order, category)
SELECT NULL, 'VAPT', s.item_key, s.title, s.description, 'PENDING', s.sort_order, s.category
FROM seeds s
WHERE NOT EXISTS (
    SELECT 1 FROM platform_ops.ops_checklist_item c
    WHERE c.hospital_id IS NULL AND c.checklist_type = 'VAPT' AND c.item_key = s.item_key
);

WITH seeds(item_key, title, description, sort_order, category) AS (
    VALUES
        ('IR_DETECT', 'Detect and declare incident', 'Confirm alert, assign severity SEV1-SEV4 and declare incident commander.', 1, 'RESPONSE'),
        ('IR_CONTAIN', 'Contain the incident', 'Isolate affected tenant/credential, revoke sessions/tokens and block egress if needed.', 2, 'RESPONSE'),
        ('IR_ERADICATE', 'Eradicate root cause', 'Patch or rotate compromised keys, verify audit chain and remove persistence.', 3, 'RESPONSE'),
        ('IR_RECOVER', 'Recover and verify', 'Restore service from backup/DR if needed, run smoke and isolation checks.', 4, 'RECOVERY'),
        ('IR_NOTIFY', 'Notify per DPDP/CERT-In obligations', 'Assess breach notification timeline and notify DPO/hospital/regulator as required.', 5, 'COMPLIANCE'),
        ('IR_REVIEW', 'Post-incident review', 'Record root cause, timeline, corrective actions and owner/due dates.', 6, 'REVIEW')
)
INSERT INTO platform_ops.ops_checklist_item (hospital_id, checklist_type, item_key, title, description, status, sort_order, category)
SELECT NULL, 'INCIDENT_RESPONSE', s.item_key, s.title, s.description, 'PENDING', s.sort_order, s.category
FROM seeds s
WHERE NOT EXISTS (
    SELECT 1 FROM platform_ops.ops_checklist_item c
    WHERE c.hospital_id IS NULL AND c.checklist_type = 'INCIDENT_RESPONSE' AND c.item_key = s.item_key
);

INSERT INTO data_platform.dp_archival_rule (hospital_id, entity_type, table_name, archive_after_days, archive_target, archive_mode, enabled, notes)
SELECT NULL, v.entity_type, v.table_name, 3650, 'COLD_STORAGE', 'DRY_RUN', TRUE, v.notes
FROM (
    VALUES
        ('CLINICAL_ENCOUNTER', 'clinical.encounter', 'Default 10-year clinical retention; dry-run until hospital policy confirms archival/deletion.'),
        ('PATIENT_RECORD', 'patient.patient_record', 'Default 10-year patient retention; dry-run until hospital policy confirms archival/deletion.')
) AS v(entity_type, table_name, notes)
WHERE NOT EXISTS (
    SELECT 1 FROM data_platform.dp_archival_rule r
    WHERE r.hospital_id IS NULL AND r.entity_type = v.entity_type
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'platform-ops', 'read',   'assurance', 'Read VAPT findings, assurance controls, encryption status and incident response'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'assurance', 'Manage VAPT findings, assurance controls and incident response'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'incident',  'Create, update and resolve security incidents')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'platform-ops' AND p.resource IN ('assurance', 'incident')
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'platform-ops' AND p.action = 'read' AND p.resource = 'assurance'
WHERE r.name IN ('READ_ONLY_VIEWER', 'QMS_OFFICER', 'CMO', 'GROUP_AUDITOR')
ON CONFLICT DO NOTHING;
