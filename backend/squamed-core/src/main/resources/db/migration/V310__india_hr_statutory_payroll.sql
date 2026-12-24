-- V310: India HR statutory payroll pack (IND-18).
-- Statutory payroll calculation runs, monthly PF/ESI/PT/TDS return generation and filing,
-- and the dedicated hr:read/write/file:statutory permissions. Additive and idempotent.
-- Rollback note: drop the two hr tables and the hr:*:statutory grants/permissions below.

CREATE TABLE IF NOT EXISTS hr.statutory_payroll_run (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    period_month            INTEGER NOT NULL,
    period_year             INTEGER NOT NULL,
    employee_id             UUID,
    employee_name           VARCHAR(200),
    gross_inr               NUMERIC(12,2) NOT NULL DEFAULT 0,
    pf_wages_inr            NUMERIC(12,2) NOT NULL DEFAULT 0,
    pf_employee_inr         NUMERIC(12,2) NOT NULL DEFAULT 0,
    pf_employer_inr         NUMERIC(12,2) NOT NULL DEFAULT 0,
    esi_employee_inr        NUMERIC(12,2) NOT NULL DEFAULT 0,
    esi_employer_inr        NUMERIC(12,2) NOT NULL DEFAULT 0,
    pt_inr                  NUMERIC(12,2) NOT NULL DEFAULT 0,
    tds_inr                 NUMERIC(12,2) NOT NULL DEFAULT 0,
    gratuity_provision_inr  NUMERIC(12,2) NOT NULL DEFAULT 0,
    bonus_inr               NUMERIC(12,2) NOT NULL DEFAULT 0,
    net_pay_inr             NUMERIC(12,2) NOT NULL DEFAULT 0,
    status                  VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    computed_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                   VARCHAR(600),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_statutory_payroll_month CHECK (period_month BETWEEN 1 AND 12),
    CONSTRAINT chk_statutory_payroll_status CHECK (status IN ('DRAFT', 'FINALIZED'))
);
CREATE INDEX IF NOT EXISTS idx_statutory_payroll_period
    ON hr.statutory_payroll_run (hospital_id, period_year, period_month, status);

CREATE TABLE IF NOT EXISTS hr.statutory_return (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    return_type         VARCHAR(20) NOT NULL,
    period_month        INTEGER NOT NULL,
    period_year         INTEGER NOT NULL,
    employee_count      INTEGER NOT NULL DEFAULT 0,
    total_employee_inr  NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_employer_inr  NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_tax_inr       NUMERIC(14,2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    file_reference      VARCHAR(200),
    payload             JSONB,
    generated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    filed_at            TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_statutory_return_type CHECK (return_type IN ('PF', 'ESI', 'PT', 'TDS')),
    CONSTRAINT chk_statutory_return_month CHECK (period_month BETWEEN 1 AND 12),
    CONSTRAINT chk_statutory_return_status CHECK (status IN ('GENERATED', 'FILED'))
);
CREATE INDEX IF NOT EXISTS idx_statutory_return_lookup
    ON hr.statutory_return (hospital_id, return_type, period_year, period_month, status);

-- Permissions (domain:action:resource => hr:read:statutory, hr:write:statutory, hr:file:statutory).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('hr', 'read', 'statutory', 'Read India statutory payroll runs and PF/ESI/PT/TDS returns'),
    ('hr', 'write', 'statutory', 'Calculate and finalize India statutory payroll runs and generate returns'),
    ('hr', 'file', 'statutory', 'Mark generated statutory returns as filed with a filing reference')
ON CONFLICT (domain, action, resource) DO NOTHING;

-- HR_MANAGER is not a seeded role in this schema; grant the seeded finance/HR/admin roles.
WITH grants(role_name, perm) AS (
  VALUES
    ('SYSTEM_ADMIN', 'hr:read:statutory'),
    ('SYSTEM_ADMIN', 'hr:write:statutory'),
    ('SYSTEM_ADMIN', 'hr:file:statutory'),
    ('HOSPITAL_ADMIN', 'hr:read:statutory'),
    ('HOSPITAL_ADMIN', 'hr:write:statutory'),
    ('HOSPITAL_ADMIN', 'hr:file:statutory'),
    ('HR_ADMIN', 'hr:read:statutory'),
    ('HR_ADMIN', 'hr:write:statutory'),
    ('HR_ADMIN', 'hr:file:statutory'),
    ('FINANCE_MANAGER', 'hr:read:statutory'),
    ('FINANCE_MANAGER', 'hr:write:statutory'),
    ('FINANCE_MANAGER', 'hr:file:statutory')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
