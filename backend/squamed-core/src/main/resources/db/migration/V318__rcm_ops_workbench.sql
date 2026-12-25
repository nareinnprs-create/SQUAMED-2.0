-- V318: India payer/scheme RCM & denial/AR workbench (REV-09 / IND-15 / B4 / B7).
-- Additive and idempotent: new rcmops schema, tables, scheme catalogue seed and permissions only.
-- Rollback note: drop schema rcmops cascade and the rcmops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS rcmops;

CREATE TABLE IF NOT EXISTS rcmops.scheme_program (
    code              VARCHAR(40) PRIMARY KEY,
    name              VARCHAR(200) NOT NULL,
    authority         VARCHAR(200),
    package_code      VARCHAR(80),
    package_name      VARCHAR(200),
    ceiling_inr       NUMERIC(14, 2),
    preauth_required  BOOLEAN NOT NULL DEFAULT FALSE,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order        INT NOT NULL DEFAULT 0
);

INSERT INTO rcmops.scheme_program
    (code, name, authority, package_code, package_name, ceiling_inr, preauth_required, is_active, sort_order)
VALUES
    ('PM_JAY', 'Ayushman Bharat PM-JAY', 'National Health Authority', 'PMJAY-HBP-MED-01', 'Medical management package', 50000.00, TRUE, TRUE, 1),
    ('CGHS', 'Central Government Health Scheme', 'Ministry of Health & Family Welfare', 'CGHS-OPD-CONSULT', 'OPD consultation', 1500.00, FALSE, TRUE, 2),
    ('ESIC', 'Employees State Insurance Corporation', 'Ministry of Labour & Employment', 'ESIC-IPD-01', 'IPD package', 40000.00, TRUE, TRUE, 3),
    ('ECHS', 'Ex-servicemen Contributory Health Scheme', 'Ministry of Defence', 'ECHS-IPD-01', 'IPD package', 45000.00, TRUE, TRUE, 4),
    ('STATE_SCHEME', 'State government health scheme', 'State Health Agency', 'STATE-IPD-01', 'State IPD package', 30000.00, TRUE, TRUE, 5),
    ('CORPORATE', 'Corporate empanelment', 'Corporate payer', 'CORP-IPD-01', 'Corporate package', 75000.00, TRUE, TRUE, 6),
    ('TPA', 'Third-party administrator', 'TPA', 'TPA-IPD-01', 'TPA package', 60000.00, TRUE, TRUE, 7)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS rcmops.preauth_request (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    encounter_id         UUID,
    scheme_code          VARCHAR(40) NOT NULL,
    package_code         VARCHAR(80),
    diagnosis            TEXT,
    estimated_cost_inr   NUMERIC(14, 2),
    status               VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'REJECTED', 'EXPIRED')),
    reference_number     VARCHAR(120),
    submitted_at         TIMESTAMPTZ,
    decided_at           TIMESTAMPTZ,
    query_notes          TEXT,
    decision_notes       TEXT,
    approved_amount_inr  NUMERIC(14, 2),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmops_preauth_hospital_status
    ON rcmops.preauth_request (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rcmops_preauth_hospital_patient
    ON rcmops.preauth_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS rcmops.claim_submission (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    encounter_id         UUID,
    invoice_id           UUID,
    scheme_code          VARCHAR(40) NOT NULL,
    claim_number         VARCHAR(80) NOT NULL,
    claim_amount_inr     NUMERIC(14, 2) NOT NULL DEFAULT 0,
    approved_amount_inr  NUMERIC(14, 2),
    status               VARCHAR(24) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'PARTIALLY_APPROVED', 'REJECTED', 'SETTLED')),
    submitted_at         TIMESTAMPTZ,
    settled_at           TIMESTAMPTZ,
    denial_reason        TEXT,
    shortfall_inr        NUMERIC(14, 2),
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmops_claim_hospital_status
    ON rcmops.claim_submission (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rcmops_claim_hospital_patient
    ON rcmops.claim_submission (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS rcmops.denial_appeal (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    claim_id              UUID NOT NULL,
    appeal_number         VARCHAR(80) NOT NULL,
    reason_code           VARCHAR(40) NOT NULL,
    reason                TEXT NOT NULL,
    status                VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'SUBMITTED', 'UPHELD', 'OVERTURNED', 'CLOSED')),
    filed_at              TIMESTAMPTZ,
    decided_at            TIMESTAMPTZ,
    recovered_amount_inr  NUMERIC(14, 2),
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmops_appeal_hospital_status
    ON rcmops.denial_appeal (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rcmops_appeal_hospital_claim
    ON rcmops.denial_appeal (hospital_id, claim_id);

CREATE TABLE IF NOT EXISTS rcmops.ar_followup (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    claim_id           UUID,
    invoice_id         UUID,
    payer_name         VARCHAR(200) NOT NULL,
    outstanding_inr    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    aging_bucket       VARCHAR(10) NOT NULL DEFAULT '0_30'
        CHECK (aging_bucket IN ('0_30', '31_60', '61_90', '90_PLUS')),
    next_action_date   DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'PROMISED', 'ESCALATED', 'RESOLVED')),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmops_ar_hospital_status
    ON rcmops.ar_followup (hospital_id, status, aging_bucket);
CREATE INDEX IF NOT EXISTS idx_rcmops_ar_hospital_claim
    ON rcmops.ar_followup (hospital_id, claim_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'rcmops', 'read', 'case', 'Read payer schemes, preauths, claims, denials/appeals and AR follow-ups'),
    (gen_random_uuid(), 'rcmops', 'write', 'case', 'Create and update RCM preauth, claim, appeal and AR records'),
    (gen_random_uuid(), 'rcmops', 'approve', 'claim', 'Record preauth/claim decisions, settlements and appeal outcomes')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'rcmops:read:case'),
        ('SYSTEM_ADMIN', 'rcmops:write:case'),
        ('SYSTEM_ADMIN', 'rcmops:approve:claim'),
        ('HOSPITAL_ADMIN', 'rcmops:read:case'),
        ('HOSPITAL_ADMIN', 'rcmops:write:case'),
        ('HOSPITAL_ADMIN', 'rcmops:approve:claim'),
        ('BILLING_STAFF', 'rcmops:read:case'),
        ('BILLING_STAFF', 'rcmops:write:case'),
        ('BILLING_SUPERVISOR', 'rcmops:read:case'),
        ('BILLING_SUPERVISOR', 'rcmops:write:case'),
        ('BILLING_SUPERVISOR', 'rcmops:approve:claim'),
        ('CASHIER', 'rcmops:read:case'),
        ('CASHIER', 'rcmops:write:case'),
        ('FINANCE_MANAGER', 'rcmops:read:case'),
        ('FINANCE_MANAGER', 'rcmops:write:case'),
        ('FINANCE_MANAGER', 'rcmops:approve:claim'),
        ('TPA_INSURANCE_DESK', 'rcmops:read:case'),
        ('TPA_INSURANCE_DESK', 'rcmops:write:case'),
        ('TPA_INSURANCE_DESK', 'rcmops:approve:claim')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
