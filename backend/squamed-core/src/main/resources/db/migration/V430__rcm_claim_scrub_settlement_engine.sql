-- V430: RCM Claim Scrub, Payer Rules & Settlement Engine
-- Payer rule sets, scrub runs, denial predictions, settlement records and claim reconciliation items.
CREATE SCHEMA IF NOT EXISTS rcmengine;

CREATE TABLE IF NOT EXISTS rcmengine.payer_rule_set (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    payer_code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_rule_set_hospital
    ON rcmengine.payer_rule_set (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmengine_rule_set_payer
    ON rcmengine.payer_rule_set (hospital_id, payer_code);

CREATE TABLE IF NOT EXISTS rcmengine.payer_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    set_id UUID REFERENCES rcmengine.payer_rule_set (id) ON DELETE SET NULL,
    rule_code VARCHAR(60) NOT NULL,
    condition_summary TEXT,
    action VARCHAR(20) NOT NULL CHECK (action IN ('WARN', 'REJECT', 'ADJUST')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_rule_hospital
    ON rcmengine.payer_rule (hospital_id, status, action);
CREATE INDEX IF NOT EXISTS idx_rcmengine_rule_set
    ON rcmengine.payer_rule (hospital_id, set_id);

CREATE TABLE IF NOT EXISTS rcmengine.claim_scrub_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    claim_ref VARCHAR(80) NOT NULL,
    payer_code VARCHAR(40),
    score NUMERIC(5, 2) CHECK (score IS NULL OR (score >= 0 AND score <= 100)),
    findings_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_scrub_hospital
    ON rcmengine.claim_scrub_run (hospital_id, status, ran_at DESC);
CREATE INDEX IF NOT EXISTS idx_rcmengine_scrub_claim
    ON rcmengine.claim_scrub_run (hospital_id, claim_ref);

CREATE TABLE IF NOT EXISTS rcmengine.denial_prediction (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    claim_ref VARCHAR(80) NOT NULL,
    probability NUMERIC(5, 2) NOT NULL CHECK (probability >= 0 AND probability <= 100),
    risk_level VARCHAR(20) NOT NULL CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(20) NOT NULL DEFAULT 'PREDICTED' CHECK (status IN ('PREDICTED', 'REVIEWED')),
    predicted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_denial_hospital
    ON rcmengine.denial_prediction (hospital_id, status, risk_level);
CREATE INDEX IF NOT EXISTS idx_rcmengine_denial_claim
    ON rcmengine.denial_prediction (hospital_id, claim_ref);

CREATE TABLE IF NOT EXISTS rcmengine.settlement_engine_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    claim_ref VARCHAR(80) NOT NULL,
    claimed_inr NUMERIC(14, 2) NOT NULL CHECK (claimed_inr >= 0),
    settled_inr NUMERIC(14, 2) NOT NULL CHECK (settled_inr >= 0),
    shortfall_inr NUMERIC(14, 2) NOT NULL CHECK (shortfall_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PARTIAL', 'SETTLED')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_settlement_hospital
    ON rcmengine.settlement_engine_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmengine_settlement_claim
    ON rcmengine.settlement_engine_record (hospital_id, claim_ref);

CREATE TABLE IF NOT EXISTS rcmengine.claim_recon_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    claim_ref VARCHAR(80) NOT NULL,
    item_ref VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'MATCHED' CHECK (status IN ('MATCHED', 'MISMATCH')),
    variance_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmengine_recon_hospital
    ON rcmengine.claim_recon_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmengine_recon_claim
    ON rcmengine.claim_recon_item (hospital_id, claim_ref);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'rcmengine', 'read', 'rcm', 'Read RCM payer rule sets, scrub runs, denial predictions, settlements and reconciliation'),
    (gen_random_uuid(), 'rcmengine', 'write', 'rcm', 'Manage RCM scrub runs, denial predictions, settlements and reconciliation'),
    (gen_random_uuid(), 'rcmengine', 'manage', 'payer', 'Manage RCM payer rule sets and payer rules')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'rcmengine:read:rcm'),
        ('SYSTEM_ADMIN', 'rcmengine:write:rcm'),
        ('SYSTEM_ADMIN', 'rcmengine:manage:payer'),
        ('HOSPITAL_ADMIN', 'rcmengine:read:rcm'),
        ('HOSPITAL_ADMIN', 'rcmengine:write:rcm'),
        ('HOSPITAL_ADMIN', 'rcmengine:manage:payer'),
        ('RECEPTIONIST', 'rcmengine:read:rcm'),
        ('RECEPTIONIST', 'rcmengine:write:rcm'),
        ('RECEPTIONIST', 'rcmengine:manage:payer'),
        ('FRONT_DESK', 'rcmengine:read:rcm'),
        ('FRONT_DESK', 'rcmengine:write:rcm'),
        ('FRONT_DESK', 'rcmengine:manage:payer'),
        ('PATIENT_EXPERIENCE_OFFICER', 'rcmengine:read:rcm'),
        ('PATIENT_EXPERIENCE_OFFICER', 'rcmengine:write:rcm'),
        ('PATIENT_EXPERIENCE_OFFICER', 'rcmengine:manage:payer'),
        ('DOCTOR', 'rcmengine:read:rcm'),
        ('DOCTOR', 'rcmengine:write:rcm'),
        ('DOCTOR', 'rcmengine:manage:payer'),
        ('NURSE', 'rcmengine:read:rcm'),
        ('NURSE', 'rcmengine:write:rcm'),
        ('NURSE', 'rcmengine:manage:payer'),
        ('DPO', 'rcmengine:read:rcm'),
        ('DPO', 'rcmengine:write:rcm'),
        ('DPO', 'rcmengine:manage:payer')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
