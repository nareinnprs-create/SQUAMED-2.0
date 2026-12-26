-- V396: Finance Extension - Double-Entry GL, Cost Centers, Depreciation, Tax & MIS
CREATE SCHEMA IF NOT EXISTS finext;

CREATE TABLE IF NOT EXISTS finext.gl_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    journal_id UUID REFERENCES findepth.gl_journal(id) ON DELETE SET NULL,
    account_code VARCHAR(40) NOT NULL,
    debit_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (debit_inr >= 0),
    credit_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (credit_inr >= 0),
    narration TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('POSTED', 'REVERSED')),
    posted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_gl_line_hospital
    ON finext.gl_line (hospital_id, status, account_code);
CREATE INDEX IF NOT EXISTS idx_finext_gl_line_journal
    ON finext.gl_line (hospital_id, journal_id);

CREATE TABLE IF NOT EXISTS finext.cost_center (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    cost_center_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    department VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_cost_center_hospital
    ON finext.cost_center (hospital_id, status, cost_center_code);

CREATE TABLE IF NOT EXISTS finext.budget_variance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    cost_center_code VARCHAR(60) NOT NULL,
    period VARCHAR(20) NOT NULL,
    budget_inr NUMERIC(14, 2) NOT NULL CHECK (budget_inr >= 0),
    actual_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (actual_inr >= 0),
    variance_inr NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'ACCEPTED')),
    reviewed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_budget_variance_hospital
    ON finext.budget_variance (hospital_id, status, period, cost_center_code);

CREATE TABLE IF NOT EXISTS finext.depreciation_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    asset_code VARCHAR(60) NOT NULL,
    period VARCHAR(20) NOT NULL,
    opening_inr NUMERIC(14, 2) NOT NULL CHECK (opening_inr >= 0),
    depreciation_inr NUMERIC(14, 2) NOT NULL CHECK (depreciation_inr >= 0),
    closing_inr NUMERIC(14, 2) NOT NULL CHECK (closing_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'POSTED')),
    posted_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    posted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_depreciation_entry_hospital
    ON finext.depreciation_entry (hospital_id, status, period, asset_code);

CREATE TABLE IF NOT EXISTS finext.bank_statement_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    bank_account VARCHAR(120) NOT NULL,
    txn_date DATE NOT NULL,
    amount_inr NUMERIC(14, 2) NOT NULL,
    reference_ref VARCHAR(120),
    match_status VARCHAR(20) NOT NULL DEFAULT 'UNMATCHED' CHECK (match_status IN ('UNMATCHED', 'MATCHED')),
    matched_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    matched_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_bank_statement_line_hospital
    ON finext.bank_statement_line (hospital_id, match_status, txn_date);

CREATE TABLE IF NOT EXISTS finext.tax_filing (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    filing_type VARCHAR(10) NOT NULL CHECK (filing_type IN ('GST', 'TDS', 'TCS')),
    period VARCHAR(20) NOT NULL,
    tax_inr NUMERIC(14, 2) NOT NULL CHECK (tax_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'FILED', 'FAILED')),
    filed_at TIMESTAMPTZ,
    reference_no VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_tax_filing_hospital
    ON finext.tax_filing (hospital_id, status, filing_type, period);

CREATE TABLE IF NOT EXISTS finext.tds_return (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    quarter VARCHAR(20) NOT NULL,
    deductee_count INT NOT NULL DEFAULT 0 CHECK (deductee_count >= 0),
    tds_inr NUMERIC(14, 2) NOT NULL CHECK (tds_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'FILED', 'REVISED')),
    filed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_tds_return_hospital
    ON finext.tds_return (hospital_id, status, quarter);

CREATE TABLE IF NOT EXISTS finext.mis_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    period VARCHAR(20) NOT NULL,
    pack_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    published_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finext_mis_pack_hospital
    ON finext.mis_pack (hospital_id, status, period);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'finext', 'read', 'finance', 'Read finance extension GL lines, cost centers, budget variance, depreciation, bank lines, tax filings, TDS returns and MIS packs'),
    (gen_random_uuid(), 'finext', 'write', 'finance', 'Manage finance extension GL lines, cost centers, budget variance, depreciation, bank lines and MIS packs'),
    (gen_random_uuid(), 'finext', 'manage', 'tax', 'File and manage finance extension tax filings and TDS returns')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'finext:read:finance'),
        ('SYSTEM_ADMIN', 'finext:write:finance'),
        ('SYSTEM_ADMIN', 'finext:manage:tax'),
        ('HOSPITAL_ADMIN', 'finext:read:finance'),
        ('HOSPITAL_ADMIN', 'finext:write:finance'),
        ('HOSPITAL_ADMIN', 'finext:manage:tax'),
        ('FINANCE_MANAGER', 'finext:read:finance'),
        ('FINANCE_MANAGER', 'finext:write:finance'),
        ('FINANCE_MANAGER', 'finext:manage:tax'),
        ('CFO', 'finext:read:finance'),
        ('CFO', 'finext:manage:tax')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
