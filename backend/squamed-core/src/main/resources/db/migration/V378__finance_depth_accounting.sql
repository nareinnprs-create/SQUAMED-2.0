-- V378: Finance Depth - GL, AP, AR, Budget, Assets, Bank Recon, MIS
CREATE SCHEMA IF NOT EXISTS findepth;

CREATE TABLE IF NOT EXISTS findepth.gl_account (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    account_code VARCHAR(40) NOT NULL,
    account_name VARCHAR(160) NOT NULL,
    account_type VARCHAR(20) NOT NULL CHECK (account_type IN ('ASSET', 'LIABILITY', 'INCOME', 'EXPENSE', 'EQUITY')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_gl_account_hospital
    ON findepth.gl_account (hospital_id, status, account_type);

CREATE TABLE IF NOT EXISTS findepth.gl_journal (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    journal_no VARCHAR(60) NOT NULL,
    journal_date DATE NOT NULL,
    narration TEXT,
    total_debit_inr NUMERIC(14, 2) NOT NULL CHECK (total_debit_inr >= 0),
    total_credit_inr NUMERIC(14, 2) NOT NULL CHECK (total_credit_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'POSTED', 'REVERSED')),
    posted_by UUID,
    posted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_gl_journal_hospital
    ON findepth.gl_journal (hospital_id, status, journal_date);

CREATE TABLE IF NOT EXISTS findepth.ap_invoice (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    vendor_name VARCHAR(160) NOT NULL,
    invoice_no VARCHAR(60) NOT NULL,
    invoice_date DATE NOT NULL,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    gst_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (gst_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'PAID', 'DISPUTED')),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_ap_invoice_hospital
    ON findepth.ap_invoice (hospital_id, status, invoice_date);

CREATE TABLE IF NOT EXISTS findepth.ar_invoice (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    customer_name VARCHAR(160) NOT NULL,
    invoice_no VARCHAR(60) NOT NULL,
    invoice_date DATE NOT NULL,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RECEIVED', 'WRITTEN_OFF')),
    received_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_ar_invoice_hospital
    ON findepth.ar_invoice (hospital_id, status, invoice_date);

CREATE TABLE IF NOT EXISTS findepth.budget_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    cost_center VARCHAR(120) NOT NULL,
    period VARCHAR(20) NOT NULL,
    budget_inr NUMERIC(14, 2) NOT NULL CHECK (budget_inr >= 0),
    actual_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (actual_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_budget_line_hospital
    ON findepth.budget_line (hospital_id, status, period, cost_center);

CREATE TABLE IF NOT EXISTS findepth.fixed_asset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    asset_code VARCHAR(60) NOT NULL,
    asset_name VARCHAR(160) NOT NULL,
    category VARCHAR(80),
    purchase_date DATE NOT NULL,
    cost_inr NUMERIC(14, 2) NOT NULL CHECK (cost_inr >= 0),
    depreciation_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (depreciation_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISPOSED', 'IMPAIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_fixed_asset_hospital
    ON findepth.fixed_asset (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS findepth.bank_reconciliation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    bank_account VARCHAR(120) NOT NULL,
    period VARCHAR(20) NOT NULL,
    bank_balance_inr NUMERIC(14, 2) NOT NULL,
    book_balance_inr NUMERIC(14, 2) NOT NULL,
    variance_inr NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RECONCILED', 'VARIANCE')),
    reconciled_by UUID,
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_bank_recon_hospital
    ON findepth.bank_reconciliation (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS findepth.period_close (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    period VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    closed_by UUID,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_period_close_hospital
    ON findepth.period_close (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS findepth.mis_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    report_code VARCHAR(60) NOT NULL,
    period VARCHAR(20) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_findepth_mis_report_hospital
    ON findepth.mis_report (hospital_id, status, period, report_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'findepth', 'read', 'finance', 'Read finance depth GL accounts, journals, AP/AR, budgets, fixed assets, bank reconciliation, period close and MIS reports'),
    (gen_random_uuid(), 'findepth', 'write', 'finance', 'Manage finance depth GL accounts, journals, AP/AR, budgets, fixed assets, bank reconciliation and MIS reports'),
    (gen_random_uuid(), 'findepth', 'close', 'period', 'Close finance depth accounting periods')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'findepth:read:finance'),
        ('SYSTEM_ADMIN', 'findepth:write:finance'),
        ('SYSTEM_ADMIN', 'findepth:close:period'),
        ('HOSPITAL_ADMIN', 'findepth:read:finance'),
        ('HOSPITAL_ADMIN', 'findepth:write:finance'),
        ('HOSPITAL_ADMIN', 'findepth:close:period'),
        ('FINANCE_MANAGER', 'findepth:read:finance'),
        ('FINANCE_MANAGER', 'findepth:write:finance'),
        ('FINANCE_MANAGER', 'findepth:close:period'),
        ('CFO', 'findepth:read:finance'),
        ('CFO', 'findepth:close:period')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
