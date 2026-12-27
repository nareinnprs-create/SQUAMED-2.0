-- V425: Insurance Counter Flow - scheme, package, preauth, claim, denial and settlement workflow
CREATE SCHEMA IF NOT EXISTS inscounter;

CREATE TABLE IF NOT EXISTS inscounter.scheme_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    payer_code VARCHAR(60) NOT NULL,
    scheme_package VARCHAR(160),
    estimated_amount_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (estimated_amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'SUBMITTED', 'APPROVED', 'CLOSED')),
    opened_by UUID,
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_case_hospital
    ON inscounter.scheme_case (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inscounter_case_patient
    ON inscounter.scheme_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS inscounter.document_checklist_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES inscounter.scheme_case (id) ON DELETE SET NULL,
    document_name VARCHAR(200) NOT NULL,
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_checklist_hospital
    ON inscounter.document_checklist_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_inscounter_checklist_case
    ON inscounter.document_checklist_item (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS inscounter.preauth_workflow (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES inscounter.scheme_case (id) ON DELETE SET NULL,
    patient_id UUID,
    reference_no VARCHAR(120),
    requested_amount_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (requested_amount_inr >= 0),
    approved_amount_inr NUMERIC(14, 2) CHECK (approved_amount_inr IS NULL OR approved_amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'PARTIAL', 'REJECTED')),
    submitted_at TIMESTAMPTZ,
    decided_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_preauth_hospital
    ON inscounter.preauth_workflow (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inscounter_preauth_case
    ON inscounter.preauth_workflow (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS inscounter.claim_workflow (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES inscounter.scheme_case (id) ON DELETE SET NULL,
    preauth_id UUID REFERENCES inscounter.preauth_workflow (id) ON DELETE SET NULL,
    claim_no VARCHAR(120),
    claimed_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (claimed_inr >= 0),
    settled_inr NUMERIC(14, 2) CHECK (settled_inr IS NULL OR settled_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'SETTLED', 'REJECTED')),
    submitted_at TIMESTAMPTZ,
    settled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_claim_hospital
    ON inscounter.claim_workflow (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inscounter_claim_case
    ON inscounter.claim_workflow (hospital_id, case_id);
CREATE INDEX IF NOT EXISTS idx_inscounter_claim_preauth
    ON inscounter.claim_workflow (hospital_id, preauth_id);

CREATE TABLE IF NOT EXISTS inscounter.denial_query (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    claim_id UUID REFERENCES inscounter.claim_workflow (id) ON DELETE SET NULL,
    denial_code VARCHAR(60),
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'APPEALED', 'RESOLVED', 'UPHELD')),
    appeal_notes TEXT,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_denial_hospital
    ON inscounter.denial_query (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inscounter_denial_claim
    ON inscounter.denial_query (hospital_id, claim_id);

CREATE TABLE IF NOT EXISTS inscounter.settlement_recon (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    claim_id UUID REFERENCES inscounter.claim_workflow (id) ON DELETE SET NULL,
    settlement_ref VARCHAR(120),
    settled_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (settled_inr >= 0),
    tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tds_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PARTIAL', 'SETTLED')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inscounter_settlement_hospital
    ON inscounter.settlement_recon (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_inscounter_settlement_claim
    ON inscounter.settlement_recon (hospital_id, claim_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'inscounter', 'read', 'case', 'Read insurance counter cases, checklists, preauths, claims, denials and settlements'),
    (gen_random_uuid(), 'inscounter', 'write', 'case', 'Manage insurance counter cases, checklists, preauths, claims, denials and settlements'),
    (gen_random_uuid(), 'inscounter', 'manage', 'approval', 'Approve preauths, settle claims, appeal denials and reconcile settlements')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'inscounter:read:case'),
        ('SYSTEM_ADMIN', 'inscounter:write:case'),
        ('SYSTEM_ADMIN', 'inscounter:manage:approval'),
        ('HOSPITAL_ADMIN', 'inscounter:read:case'),
        ('HOSPITAL_ADMIN', 'inscounter:write:case'),
        ('HOSPITAL_ADMIN', 'inscounter:manage:approval'),
        ('RECEPTIONIST', 'inscounter:read:case'),
        ('RECEPTIONIST', 'inscounter:write:case'),
        ('RECEPTIONIST', 'inscounter:manage:approval'),
        ('FRONT_DESK', 'inscounter:read:case'),
        ('FRONT_DESK', 'inscounter:write:case'),
        ('FRONT_DESK', 'inscounter:manage:approval'),
        ('PATIENT_EXPERIENCE_OFFICER', 'inscounter:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'inscounter:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'inscounter:manage:approval'),
        ('DOCTOR', 'inscounter:read:case'),
        ('DOCTOR', 'inscounter:write:case'),
        ('DOCTOR', 'inscounter:manage:approval'),
        ('NURSE', 'inscounter:read:case'),
        ('NURSE', 'inscounter:write:case'),
        ('NURSE', 'inscounter:manage:approval'),
        ('DPO', 'inscounter:read:case'),
        ('DPO', 'inscounter:write:case'),
        ('DPO', 'inscounter:manage:approval')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
