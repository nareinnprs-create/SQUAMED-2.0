-- V263: G9 migration and go-live workspace.
-- Legacy import jobs (patients, masters, tariffs, stock, vendors), validation/reconciliation,
-- onboarding wizard state, training checklist and cutover checklist.
-- Rollback note: additive only - drop schema onboarding and its permissions/grants.

CREATE SCHEMA IF NOT EXISTS onboarding;

CREATE TABLE IF NOT EXISTS onboarding.import_job (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    entity_type    VARCHAR(30) NOT NULL,
    source_name    VARCHAR(160),
    status         VARCHAR(20) NOT NULL DEFAULT 'VALIDATED',
    total_rows     INTEGER NOT NULL DEFAULT 0,
    valid_rows     INTEGER NOT NULL DEFAULT 0,
    error_rows     INTEGER NOT NULL DEFAULT 0,
    imported_rows  INTEGER NOT NULL DEFAULT 0,
    imported_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_onboarding_import_job_hospital
    ON onboarding.import_job (hospital_id, created_at DESC);

CREATE TABLE IF NOT EXISTS onboarding.import_row (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    job_id        UUID NOT NULL REFERENCES onboarding.import_job(id) ON DELETE CASCADE,
    row_no        INTEGER NOT NULL,
    payload       JSONB NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'VALID',
    error_message VARCHAR(400),
    target_id     UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    UNIQUE (job_id, row_no)
);

CREATE INDEX IF NOT EXISTS idx_onboarding_import_row_job ON onboarding.import_row (job_id);

CREATE TABLE IF NOT EXISTS onboarding.wizard_state (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL UNIQUE,
    current_step    VARCHAR(60) NOT NULL DEFAULT 'imports',
    completed_steps TEXT NOT NULL DEFAULT '',
    go_live_date    DATE,
    owner           VARCHAR(160),
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS onboarding.training_checklist (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    role_name    VARCHAR(80) NOT NULL,
    title        VARCHAR(200) NOT NULL,
    description  VARCHAR(600),
    required     BOOLEAN NOT NULL DEFAULT TRUE,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    completed_by UUID,
    completed_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, role_name, title)
);

CREATE INDEX IF NOT EXISTS idx_onboarding_training_hospital ON onboarding.training_checklist (hospital_id, role_name);

CREATE TABLE IF NOT EXISTS onboarding.cutover_checklist (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    phase        VARCHAR(40) NOT NULL,
    title        VARCHAR(200) NOT NULL,
    owner        VARCHAR(160),
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    sort_order   INTEGER NOT NULL DEFAULT 0,
    due_at       TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    notes        VARCHAR(600),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, phase, title)
);

CREATE INDEX IF NOT EXISTS idx_onboarding_cutover_hospital ON onboarding.cutover_checklist (hospital_id, sort_order);

-- Seed the standard go-live checklist for every configured hospital (idempotent).
INSERT INTO onboarding.training_checklist (hospital_id, role_name, title, description, required)
SELECT h.id, s.role_name, s.title, s.description, TRUE
FROM hospital_config.hospital h
CROSS JOIN (
    VALUES
        ('RECEPTIONIST', 'Patient registration and visit workflow', 'Walk through walk-in registration, queue token, visitor pass and receipts.'),
        ('RECEPTIONIST', 'ABHA verification and linking', 'Verify and link ABHA number/address at the front desk.'),
        ('DOCTOR', 'OPD documentation and orders', 'Complete a consultation note, diagnosis, order and prescription.'),
        ('NURSE', 'Vitals and medication administration', 'Record vitals and administer medication with the five rights.'),
        ('BILLING_STAFF', 'Billing, payments and receipts', 'Raise an invoice, collect payment and print a receipt.'),
        ('PHARMACIST', 'Dispensing and stock', 'Verify a prescription, dispense stock and check reorder levels.'),
        ('HOSPITAL_ADMIN', 'Reports and administration', 'Review dashboards, users, roles and hospital configuration.')
) AS s(role_name, title, description)
ON CONFLICT DO NOTHING;

INSERT INTO onboarding.cutover_checklist (hospital_id, phase, title, owner, sort_order)
SELECT h.id, c.phase, c.title, c.owner, c.sort_order
FROM hospital_config.hospital h
CROSS JOIN (
    VALUES
        ('T-7', 'Legacy data extract received and validated', 'Data migration lead', 10),
        ('T-7', 'Import templates completed for patients, masters, tariffs, stock and vendors', 'Data migration lead', 20),
        ('T-3', 'Reconciliation report reviewed and signed off', 'Hospital administrator', 30),
        ('T-3', 'Staff training checklist completed', 'Department heads', 40),
        ('T-1', 'Final incremental import and duplicate check', 'Data migration lead', 50),
        ('T-1', 'Downtime kit and offline forms distributed', 'IT lead', 60),
        ('GO-LIVE', 'Go-live command centre active', 'Hospital administrator', 70),
        ('GO-LIVE', 'First live patient registered end-to-end', 'Front office lead', 80),
        ('T+1', 'Day-one issues triaged and resolved', 'IT lead', 90),
        ('T+1', 'Legacy system set read-only', 'IT lead', 100)
) AS c(phase, title, owner, sort_order)
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'onboarding', 'read',  'onboarding', 'Read migration jobs, reconciliation, onboarding wizard and checklists'),
    (gen_random_uuid(), 'onboarding', 'write', 'onboarding', 'Run imports and manage onboarding wizard and checklists')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'onboarding:read:onboarding'),
        ('SYSTEM_ADMIN', 'onboarding:write:onboarding'),
        ('HOSPITAL_ADMIN', 'onboarding:read:onboarding'),
        ('HOSPITAL_ADMIN', 'onboarding:write:onboarding'),
        ('DEPARTMENT_ADMIN', 'onboarding:read:onboarding'),
        ('DEPARTMENT_ADMIN', 'onboarding:write:onboarding'),
        ('CEO', 'onboarding:read:onboarding'),
        ('COO', 'onboarding:read:onboarding'),
        ('READ_ONLY_VIEWER', 'onboarding:read:onboarding')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
