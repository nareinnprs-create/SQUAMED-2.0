-- V272: TPA/insurance desk operations + government scheme rules and portal submission hooks.
-- Additive and idempotent. Rollback: drop the new tables/columns and delete the new permission grants.

ALTER TABLE insurance.preauth
    ADD COLUMN IF NOT EXISTS admission_id UUID;

ALTER TABLE insurance.claim
    ADD COLUMN IF NOT EXISTS admission_id UUID;

ALTER TABLE insurance.denial
    ADD COLUMN IF NOT EXISTS invoice_id UUID;

CREATE INDEX IF NOT EXISTS idx_insurance_preauth_admission ON insurance.preauth (hospital_id, admission_id);
CREATE INDEX IF NOT EXISTS idx_insurance_claim_admission ON insurance.claim (hospital_id, admission_id);
CREATE INDEX IF NOT EXISTS idx_insurance_denial_invoice ON insurance.denial (hospital_id, invoice_id);

-- Backfill denial invoice links from the parent claim.
UPDATE insurance.denial d
SET invoice_id = c.invoice_id
FROM insurance.claim c
WHERE d.claim_id = c.id AND d.invoice_id IS NULL;

-- Scheme rate ceilings / state-wise variations per hospital.
CREATE TABLE IF NOT EXISTS insurance.scheme_rule (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    scheme_code        VARCHAR(40) NOT NULL,
    state_code         VARCHAR(4),
    package_code       VARCHAR(80),
    package_id         UUID,
    rate_ceiling_qar   NUMERIC(12, 2) CHECK (rate_ceiling_qar IS NULL OR rate_ceiling_qar >= 0),
    effective_from     DATE,
    effective_to       DATE,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    notes              VARCHAR(400),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_scheme_rule_key
    ON insurance.scheme_rule (hospital_id, scheme_code, COALESCE(state_code, ''), COALESCE(package_code, ''));
CREATE INDEX IF NOT EXISTS idx_scheme_rule_lookup
    ON insurance.scheme_rule (hospital_id, scheme_code, package_code, state_code);

-- Government portal submission log (PM-JAY / CGHS / ESIC / state scheme; sandbox fallback).
CREATE TABLE IF NOT EXISTS insurance.portal_submission (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    scheme_code       VARCHAR(40) NOT NULL,
    state_code        VARCHAR(4),
    submission_type   VARCHAR(20) NOT NULL CHECK (submission_type IN ('PREAUTH', 'CLAIM', 'QUERY', 'APPEAL', 'DISCHARGE', 'OTHER')),
    preauth_id        UUID,
    claim_id          UUID,
    admission_id      UUID,
    mode              VARCHAR(20) NOT NULL DEFAULT 'sandbox',
    status            VARCHAR(30) NOT NULL,
    portal_reference  VARCHAR(120),
    request_payload   JSONB,
    response_payload  JSONB,
    error_message     VARCHAR(400),
    submitted_by      UUID,
    submitted_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_portal_submission_hospital
    ON insurance.portal_submission (hospital_id, submission_type, submitted_at DESC);

-- Package content for the seeded scheme packages so inclusion/exclusion validation has real data.
UPDATE billing.billing_package
SET package_type = COALESCE(NULLIF(package_type, 'GENERAL'), 'SCHEME'),
    description = COALESCE(description, 'Government scheme package ' || code),
    inclusions = COALESCE(
        inclusions,
        CASE code
            WHEN 'PMJAY-HBP-MED-01' THEN 'Room rent (general ward), doctor visits, nursing, routine medicines and diagnostics for 3 days'
            WHEN 'PMJAY-HBP-SUR-01' THEN 'Surgeon fee, anaesthesia, OT charges, implants (as per HBP list), ward stay and follow-up'
            WHEN 'PMJAY-HBP-OBG-01' THEN 'Obstetrician fee, labour room, nursing, routine medicines and newborn care'
            WHEN 'CGHS-OPD-CONSULT' THEN 'Specialist consultation and review as per CGHS OPD rate'
            WHEN 'CGHS-IPD-MED-01' THEN 'Per-day medical management package: ward, nursing, doctor rounds and routine care'
            WHEN 'CGHS-DIAG-CBC' THEN 'Complete blood count sample collection and report'
            ELSE 'As per published scheme package'
        END
    ),
    exclusions = COALESCE(
        exclusions,
        CASE code
            WHEN 'PMJAY-HBP-MED-01' THEN 'Private room, non-listed medicines, cosmetic procedures and attendant food'
            WHEN 'PMJAY-HBP-SUR-01' THEN 'Non-HBP implants, private room upgrade and unrelated procedures'
            WHEN 'PMJAY-HBP-OBG-01' THEN 'Elective caesarean unless medically indicated, private room and non-listed drugs'
            WHEN 'CGHS-OPD-CONSULT' THEN 'Investigations, procedures and medicines not part of consultation'
            WHEN 'CGHS-IPD-MED-01' THEN 'ICU upgrade, surgeries and non-formulary drugs'
            WHEN 'CGHS-DIAG-CBC' THEN 'Additional tests beyond CBC'
            ELSE 'Items outside the published scheme package'
        END
    )
WHERE code IN (
    'PMJAY-HBP-MED-01', 'PMJAY-HBP-SUR-01', 'PMJAY-HBP-OBG-01',
    'CGHS-OPD-CONSULT', 'CGHS-IPD-MED-01', 'CGHS-DIAG-CBC'
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'insurance', 'manage', 'scheme', 'Manage government scheme rules, rate ceilings and portal submissions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'insurance:manage:scheme'),
        ('HOSPITAL_ADMIN', 'insurance:manage:scheme'),
        ('BILLING_SUPERVISOR', 'insurance:manage:scheme'),
        ('BILLING_STAFF', 'insurance:manage:scheme'),
        ('CFO', 'insurance:manage:scheme')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
