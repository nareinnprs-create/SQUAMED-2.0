-- V351: Indian Payer, Scheme & Price Operations (payerops).
-- Payer schemes, scheme packages, preauth requests, claims, denials, settlements and price estimates.
-- Additive and idempotent. Rollback note: drop schema payerops cascade and delete payerops:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS payerops;

CREATE TABLE IF NOT EXISTS payerops.payer_scheme (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL REFERENCES hospital_config.hospital(id),
    payer_code        VARCHAR(40) NOT NULL,
    payer_name        VARCHAR(200) NOT NULL,
    payer_type        VARCHAR(20) NOT NULL CHECK (payer_type IN ('PMJAY', 'STATE', 'CGHS', 'ESIC', 'ECHS', 'RAILWAYS', 'DEFENCE', 'CORPORATE', 'TPA', 'INTERNATIONAL')),
    empanelment_no    VARCHAR(80),
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_payerops_scheme_hospital_code UNIQUE (hospital_id, payer_code)
);

CREATE INDEX IF NOT EXISTS idx_payerops_scheme_hospital_active
    ON payerops.payer_scheme (hospital_id, active, payer_type);

CREATE TABLE IF NOT EXISTS payerops.scheme_package (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL REFERENCES hospital_config.hospital(id),
    payer_scheme_id      UUID REFERENCES payerops.payer_scheme(id),
    package_code         VARCHAR(60) NOT NULL,
    package_name         VARCHAR(200) NOT NULL,
    ceiling_amount_inr   NUMERIC(14, 2),
    package_rate_inr     NUMERIC(14, 2),
    preauth_required     BOOLEAN NOT NULL DEFAULT TRUE,
    active               BOOLEAN NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_payerops_package_ceiling CHECK (ceiling_amount_inr IS NULL OR ceiling_amount_inr >= 0),
    CONSTRAINT chk_payerops_package_rate CHECK (package_rate_inr IS NULL OR package_rate_inr >= 0),
    CONSTRAINT chk_payerops_package_ceiling_limit CHECK (ceiling_amount_inr IS NULL OR package_rate_inr IS NULL OR package_rate_inr <= ceiling_amount_inr)
);

CREATE INDEX IF NOT EXISTS idx_payerops_package_hospital_active
    ON payerops.scheme_package (hospital_id, active, payer_scheme_id);
CREATE INDEX IF NOT EXISTS idx_payerops_package_hospital_code
    ON payerops.scheme_package (hospital_id, package_code);

CREATE TABLE IF NOT EXISTS payerops.preauth_request (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id            UUID NOT NULL REFERENCES patient.patient_record(id),
    payer_scheme_id       UUID REFERENCES payerops.payer_scheme(id),
    package_id            UUID REFERENCES payerops.scheme_package(id),
    diagnosis             TEXT,
    estimated_cost_inr    NUMERIC(14, 2) NOT NULL CHECK (estimated_cost_inr >= 0),
    status                VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'PARTIAL', 'REJECTED')),
    reference_no          VARCHAR(80),
    submitted_at          TIMESTAMPTZ,
    decided_at            TIMESTAMPTZ,
    approved_amount_inr   NUMERIC(14, 2),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_payerops_preauth_hospital_status
    ON payerops.preauth_request (hospital_id, status, patient_id);
CREATE INDEX IF NOT EXISTS idx_payerops_preauth_scheme
    ON payerops.preauth_request (hospital_id, payer_scheme_id);

CREATE TABLE IF NOT EXISTS payerops.claim_submission (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id            UUID NOT NULL REFERENCES patient.patient_record(id),
    payer_scheme_id       UUID REFERENCES payerops.payer_scheme(id),
    preauth_id            UUID REFERENCES payerops.preauth_request(id),
    claim_no              VARCHAR(80),
    claimed_amount_inr    NUMERIC(14, 2) NOT NULL CHECK (claimed_amount_inr >= 0),
    status                VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'QUERY', 'APPROVED', 'PARTIAL', 'SETTLED', 'REJECTED')),
    submitted_at          TIMESTAMPTZ,
    settled_amount_inr    NUMERIC(14, 2),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_payerops_claim_hospital_status
    ON payerops.claim_submission (hospital_id, status, patient_id);
CREATE INDEX IF NOT EXISTS idx_payerops_claim_scheme
    ON payerops.claim_submission (hospital_id, payer_scheme_id);

CREATE TABLE IF NOT EXISTS payerops.denial_record (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL REFERENCES hospital_config.hospital(id),
    claim_id              UUID REFERENCES payerops.claim_submission(id),
    denial_code           VARCHAR(60) NOT NULL,
    denial_reason         TEXT,
    denied_amount_inr     NUMERIC(14, 2) NOT NULL CHECK (denied_amount_inr >= 0),
    status                VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'APPEALED', 'RESOLVED', 'UPHELD')),
    appeal_notes          TEXT,
    resolved_at           TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_payerops_denial_hospital_status
    ON payerops.denial_record (hospital_id, status, claim_id);

CREATE TABLE IF NOT EXISTS payerops.settlement_record (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL REFERENCES hospital_config.hospital(id),
    claim_id              UUID REFERENCES payerops.claim_submission(id),
    settlement_ref        VARCHAR(80),
    settled_amount_inr    NUMERIC(14, 2) NOT NULL CHECK (settled_amount_inr >= 0),
    tds_inr               NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tds_inr >= 0),
    status                VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PARTIAL', 'SETTLED')),
    settled_at            TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_payerops_settlement_hospital_status
    ON payerops.settlement_record (hospital_id, status, claim_id);

CREATE TABLE IF NOT EXISTS payerops.price_estimate (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id            UUID REFERENCES patient.patient_record(id),
    package_id            UUID REFERENCES payerops.scheme_package(id),
    estimate_amount_inr   NUMERIC(14, 2) NOT NULL CHECK (estimate_amount_inr >= 0),
    valid_until           DATE,
    status                VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'ACCEPTED', 'EXPIRED')),
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_payerops_estimate_hospital_status
    ON payerops.price_estimate (hospital_id, status, patient_id);

INSERT INTO payerops.payer_scheme (hospital_id, payer_code, payer_name, payer_type, empanelment_no, active)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'PMJAY', 'Ayushman Bharat PM-JAY', 'PMJAY', 'PMJAY-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'CGHS', 'Central Government Health Scheme', 'CGHS', 'CGHS-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ESIC', 'Employees State Insurance Corporation', 'ESIC', 'ESIC-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ECHS', 'Ex-Servicemen Contributory Health Scheme', 'ECHS', 'ECHS-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'RAILWAYS', 'Indian Railways Health Scheme', 'RAILWAYS', 'RLY-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'DEFENCE', 'Armed Forces Defence Scheme', 'DEFENCE', 'DEF-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'CORPORATE', 'Corporate Empanelment', 'CORPORATE', 'CORP-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'TPA', 'Third Party Administrator', 'TPA', 'TPA-EMP-001', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'INTERNATIONAL', 'International Patient Desk', 'INTERNATIONAL', 'INTL-EMP-001', TRUE)
ON CONFLICT (hospital_id, payer_code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'payerops', 'read', 'case', 'Read payer schemes, packages, preauths, claims, denials, settlements and price estimates'),
    (gen_random_uuid(), 'payerops', 'write', 'case', 'Manage preauths, claims, denials, settlements and price estimates'),
    (gen_random_uuid(), 'payerops', 'manage', 'scheme', 'Manage payer schemes and scheme packages')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'payerops:read:case'),
        ('SYSTEM_ADMIN', 'payerops:write:case'),
        ('SYSTEM_ADMIN', 'payerops:manage:scheme'),
        ('HOSPITAL_ADMIN', 'payerops:read:case'),
        ('HOSPITAL_ADMIN', 'payerops:write:case'),
        ('HOSPITAL_ADMIN', 'payerops:manage:scheme'),
        ('BILLING_STAFF', 'payerops:read:case'),
        ('BILLING_STAFF', 'payerops:write:case'),
        ('BILLING_STAFF', 'payerops:manage:scheme'),
        ('BILLING_SUPERVISOR', 'payerops:read:case'),
        ('BILLING_SUPERVISOR', 'payerops:write:case'),
        ('BILLING_SUPERVISOR', 'payerops:manage:scheme'),
        ('RECEPTIONIST', 'payerops:read:case'),
        ('RECEPTIONIST', 'payerops:write:case'),
        ('FRONT_DESK', 'payerops:read:case'),
        ('FRONT_DESK', 'payerops:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'payerops:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'payerops:write:case'),
        ('DOCTOR', 'payerops:read:case'),
        ('NURSE', 'payerops:read:case'),
        ('FINANCE_MANAGER', 'payerops:read:case'),
        ('FINANCE_MANAGER', 'payerops:write:case'),
        ('FINANCE_MANAGER', 'payerops:manage:scheme')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
