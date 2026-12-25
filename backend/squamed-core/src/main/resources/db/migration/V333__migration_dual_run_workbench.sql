-- V333: Legacy migration & dual-run workbench (PRD-03 / IND-24 / MISS-09).
-- Source field mappings, migration batches, row errors, dual-run comparisons, cutover checklist and rollback plans.
-- Additive and idempotent. Rollback note: drop schema migrationops cascade and the migrationops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS migrationops;

CREATE TABLE IF NOT EXISTS migrationops.source_mapping (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    source_system  VARCHAR(120) NOT NULL,
    entity_type    VARCHAR(20) NOT NULL,
    source_field   VARCHAR(200) NOT NULL,
    target_field   VARCHAR(200) NOT NULL,
    transform_rule TEXT,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_source_mapping_entity_type
        CHECK (entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'PRICE', 'PAYER', 'ENCOUNTER', 'CHARGE')),
    CONSTRAINT chk_source_mapping_status
        CHECK (status IN ('DRAFT', 'APPROVED', 'ACTIVE'))
);
CREATE INDEX IF NOT EXISTS idx_source_mapping_lookup
    ON migrationops.source_mapping (hospital_id, entity_type, status);

CREATE TABLE IF NOT EXISTS migrationops.migration_batch (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    batch_number   VARCHAR(120) NOT NULL,
    source_system  VARCHAR(120) NOT NULL,
    entity_type    VARCHAR(20) NOT NULL,
    total_rows     INT NOT NULL DEFAULT 0,
    processed_rows INT NOT NULL DEFAULT 0,
    succeeded_rows INT NOT NULL DEFAULT 0,
    failed_rows    INT NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    started_at     TIMESTAMPTZ,
    completed_at   TIMESTAMPTZ,
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_migration_batch_entity_type
        CHECK (entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'PRICE', 'PAYER', 'ENCOUNTER', 'CHARGE')),
    CONSTRAINT chk_migration_batch_status
        CHECK (status IN ('CREATED', 'RUNNING', 'COMPLETED', 'FAILED', 'RECONCILED'))
);
CREATE INDEX IF NOT EXISTS idx_migration_batch_lookup
    ON migrationops.migration_batch (hospital_id, status, entity_type);

CREATE TABLE IF NOT EXISTS migrationops.migration_row_error (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    batch_id      UUID NOT NULL,
    row_number    INT NOT NULL,
    source_key    VARCHAR(200),
    error_message TEXT NOT NULL,
    payload       JSONB,
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolved_by   UUID,
    resolved_at   TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_migration_row_error_status
        CHECK (status IN ('OPEN', 'RESOLVED', 'IGNORED'))
);
CREATE INDEX IF NOT EXISTS idx_migration_row_error_lookup
    ON migrationops.migration_row_error (hospital_id, batch_id, status);

CREATE TABLE IF NOT EXISTS migrationops.dual_run_comparison (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    comparison_date DATE NOT NULL,
    module          VARCHAR(120) NOT NULL,
    source_total    INT NOT NULL DEFAULT 0,
    target_total    INT NOT NULL DEFAULT 0,
    variance        INT NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'MATCH',
    reviewed_by     UUID,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dual_run_comparison_status
        CHECK (status IN ('MATCH', 'VARIANCE', 'REVIEW'))
);
CREATE INDEX IF NOT EXISTS idx_dual_run_comparison_lookup
    ON migrationops.dual_run_comparison (hospital_id, module, status);

CREATE TABLE IF NOT EXISTS migrationops.cutover_checklist (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    go_live_date       DATE,
    item_code          VARCHAR(120) NOT NULL,
    item_name          VARCHAR(200) NOT NULL,
    category           VARCHAR(20) NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    owner              VARCHAR(200),
    due_date           DATE,
    evidence_reference VARCHAR(255),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cutover_checklist_category
        CHECK (category IN ('DATA', 'CLINICAL', 'BILLING', 'INFRA', 'TRAINING')),
    CONSTRAINT chk_cutover_checklist_status
        CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'BLOCKED'))
);
CREATE INDEX IF NOT EXISTS idx_cutover_checklist_lookup
    ON migrationops.cutover_checklist (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS migrationops.rollback_plan (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    plan_name         VARCHAR(200) NOT NULL,
    trigger_condition TEXT,
    rollback_steps    JSONB,
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    tested_at         TIMESTAMPTZ,
    approved_by       UUID,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_rollback_plan_status
        CHECK (status IN ('DRAFT', 'APPROVED', 'TESTED'))
);
CREATE INDEX IF NOT EXISTS idx_rollback_plan_lookup
    ON migrationops.rollback_plan (hospital_id, status);

-- Permissions (domain:action:resource => migrationops:read:batch, migrationops:write:batch, migrationops:approve:cutover).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('migrationops', 'read', 'batch', 'Read migration mappings, batches, row errors, dual-run comparisons, cutover checklist and rollback plans'),
    ('migrationops', 'write', 'batch', 'Manage migration mappings, batches, row errors, dual-run comparisons, cutover checklist and rollback plans'),
    ('migrationops', 'approve', 'cutover', 'Approve cutover checklist items and rollback plans')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'migrationops:read:batch'),
        ('SYSTEM_ADMIN', 'migrationops:write:batch'),
        ('SYSTEM_ADMIN', 'migrationops:approve:cutover'),
        ('HOSPITAL_ADMIN', 'migrationops:read:batch'),
        ('HOSPITAL_ADMIN', 'migrationops:write:batch'),
        ('HOSPITAL_ADMIN', 'migrationops:approve:cutover'),
        ('ONBOARDING', 'migrationops:read:batch'),
        ('ONBOARDING', 'migrationops:write:batch'),
        ('FINANCE_MANAGER', 'migrationops:read:batch'),
        ('FINANCE_MANAGER', 'migrationops:write:batch'),
        ('CMO', 'migrationops:read:batch'),
        ('CMO', 'migrationops:write:batch'),
        ('CMO', 'migrationops:approve:cutover'),
        ('QMS_OFFICER', 'migrationops:read:batch'),
        ('QMS_OFFICER', 'migrationops:write:batch')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
