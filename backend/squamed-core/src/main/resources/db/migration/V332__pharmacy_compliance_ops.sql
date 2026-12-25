-- V332: India pharmacy compliance operations (IND-11).
-- PvPI ADR reporting, drug recalls, near-expiry quarantine, NDPS/Schedule H audits,
-- Jan Aushadhi/generic substitution tracking and pharmacy cold-chain logs. Additive and idempotent.
-- Rollback note: drop schema pharmacyops cascade and the pharmacyops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS pharmacyops;

CREATE TABLE IF NOT EXISTS pharmacyops.adr_report (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    drug_name            VARCHAR(255) NOT NULL,
    batch_number         VARCHAR(100),
    reaction_description TEXT NOT NULL,
    severity             VARCHAR(20) NOT NULL,
    seriousness          VARCHAR(20) NOT NULL,
    reporter_name        VARCHAR(200) NOT NULL,
    status               VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    pvpi_reference       VARCHAR(120),
    reported_at          TIMESTAMPTZ,
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_adr_report_severity CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE')),
    CONSTRAINT chk_adr_report_seriousness CHECK (seriousness IN ('NON_SERIOUS', 'SERIOUS')),
    CONSTRAINT chk_adr_report_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'PVPI_ACKNOWLEDGED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_adr_report_lookup
    ON pharmacyops.adr_report (hospital_id, status, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyops.drug_recall (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    drug_name          VARCHAR(255) NOT NULL,
    batch_number       VARCHAR(100),
    manufacturer       VARCHAR(200),
    recall_class       VARCHAR(20) NOT NULL,
    reason             TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    initiated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at          TIMESTAMPTZ,
    affected_quantity  NUMERIC(14,2) NOT NULL DEFAULT 0,
    recovered_quantity NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_drug_recall_class CHECK (recall_class IN ('CLASS_I', 'CLASS_II', 'CLASS_III')),
    CONSTRAINT chk_drug_recall_status CHECK (status IN ('OPEN', 'QUARANTINED', 'RETURNED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_drug_recall_lookup
    ON pharmacyops.drug_recall (hospital_id, status, drug_name);

CREATE TABLE IF NOT EXISTS pharmacyops.expiry_quarantine (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    stock_id     UUID,
    drug_name    VARCHAR(255) NOT NULL,
    batch_number VARCHAR(100),
    expiry_date  DATE,
    quantity     NUMERIC(14,2) NOT NULL DEFAULT 0,
    location     VARCHAR(120),
    status       VARCHAR(30) NOT NULL DEFAULT 'QUARANTINED',
    action_date  DATE,
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_expiry_quarantine_status
        CHECK (status IN ('QUARANTINED', 'DESTROYED', 'RETURNED_TO_VENDOR'))
);
CREATE INDEX IF NOT EXISTS idx_expiry_quarantine_lookup
    ON pharmacyops.expiry_quarantine (hospital_id, status, drug_name);

CREATE TABLE IF NOT EXISTS pharmacyops.controlled_substance_audit (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    register_type   VARCHAR(20) NOT NULL,
    audit_date      DATE NOT NULL,
    opening_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    received_qty    NUMERIC(14,2) NOT NULL DEFAULT 0,
    dispensed_qty   NUMERIC(14,2) NOT NULL DEFAULT 0,
    closing_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    variance        NUMERIC(14,2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'BALANCED',
    audited_by      UUID,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_controlled_audit_register
        CHECK (register_type IN ('SCHEDULE_H', 'SCHEDULE_H1', 'SCHEDULE_X', 'NDPS')),
    CONSTRAINT chk_controlled_audit_status CHECK (status IN ('BALANCED', 'VARIANCE', 'UNDER_REVIEW'))
);
CREATE INDEX IF NOT EXISTS idx_controlled_audit_lookup
    ON pharmacyops.controlled_substance_audit (hospital_id, status, register_type);

CREATE TABLE IF NOT EXISTS pharmacyops.generic_substitution (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID,
    prescribed_drug  VARCHAR(255) NOT NULL,
    substituted_drug VARCHAR(255) NOT NULL,
    jan_aushadhi     BOOLEAN NOT NULL DEFAULT FALSE,
    price_saved_inr  NUMERIC(14,2) NOT NULL DEFAULT 0,
    doctor_approval  BOOLEAN NOT NULL DEFAULT FALSE,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_generic_substitution_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DISPENSED'))
);
CREATE INDEX IF NOT EXISTS idx_generic_substitution_lookup
    ON pharmacyops.generic_substitution (hospital_id, status, jan_aushadhi);

CREATE TABLE IF NOT EXISTS pharmacyops.cold_chain_log (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    location         VARCHAR(120) NOT NULL,
    equipment_name   VARCHAR(200) NOT NULL,
    temperature_c    NUMERIC(6,2) NOT NULL,
    min_c            NUMERIC(6,2) NOT NULL DEFAULT 2.00,
    max_c            NUMERIC(6,2) NOT NULL DEFAULT 8.00,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status           VARCHAR(20) NOT NULL DEFAULT 'OK',
    corrective_action TEXT,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cold_chain_log_status CHECK (status IN ('OK', 'EXCURSION'))
);
CREATE INDEX IF NOT EXISTS idx_cold_chain_log_lookup
    ON pharmacyops.cold_chain_log (hospital_id, status, location);

-- Permissions (domain:action:resource => pharmacyops:read:case, pharmacyops:write:case, pharmacyops:manage:regulatory).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('pharmacyops', 'read', 'case', 'Read pharmacy compliance cases (ADR, recalls, quarantine, controlled audits, substitutions, cold chain)'),
    ('pharmacyops', 'write', 'case', 'Create and progress pharmacy compliance cases'),
    ('pharmacyops', 'manage', 'regulatory', 'Manage regulatory submissions and sign-off for pharmacy compliance cases')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'pharmacyops:read:case'),
        ('SYSTEM_ADMIN', 'pharmacyops:write:case'),
        ('SYSTEM_ADMIN', 'pharmacyops:manage:regulatory'),
        ('HOSPITAL_ADMIN', 'pharmacyops:read:case'),
        ('HOSPITAL_ADMIN', 'pharmacyops:write:case'),
        ('HOSPITAL_ADMIN', 'pharmacyops:manage:regulatory'),
        ('PHARMACIST', 'pharmacyops:read:case'),
        ('PHARMACIST', 'pharmacyops:write:case'),
        ('PHARMACIST', 'pharmacyops:manage:regulatory'),
        ('PHARMACY_ASSISTANT', 'pharmacyops:read:case'),
        ('PHARMACY_ASSISTANT', 'pharmacyops:write:case'),
        ('QMS_OFFICER', 'pharmacyops:read:case'),
        ('QMS_OFFICER', 'pharmacyops:write:case'),
        ('QMS_OFFICER', 'pharmacyops:manage:regulatory'),
        ('DOCTOR', 'pharmacyops:read:case'),
        ('DOCTOR', 'pharmacyops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
