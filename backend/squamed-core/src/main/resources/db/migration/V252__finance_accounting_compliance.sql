-- V252: finance accounting integration records, TDS records and bank reconciliation enhancements
-- (M19, H4). Tally/Zoho/SAP export records, TDS ledger with challan deposit, GST return type,
-- bank statement manual match metadata, and the finance compliance permission.
-- Rollback note: additive only - drop the new tables/columns and delete the new permission row.

ALTER TABLE finance.gst_return
    ADD COLUMN IF NOT EXISTS return_type VARCHAR(20) NOT NULL DEFAULT 'GSTR3B';

ALTER TABLE finance.bank_statement_line
    ADD COLUMN IF NOT EXISTS matched_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS matched_by UUID;

CREATE TABLE IF NOT EXISTS finance.accounting_export (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    provider           VARCHAR(20) NOT NULL CHECK (provider IN ('TALLY', 'ZOHO', 'SAP')),
    period             VARCHAR(7) NOT NULL,
    format             VARCHAR(20) NOT NULL DEFAULT 'JSON',
    status             VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    record_count       INTEGER NOT NULL DEFAULT 0,
    total_debit_qar    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total_credit_qar   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    payload            JSONB NOT NULL,
    generated_by       UUID,
    generated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    exported_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_accounting_export_hospital ON finance.accounting_export (hospital_id, period, provider);

CREATE TABLE IF NOT EXISTS finance.tds_record (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    section          VARCHAR(20) NOT NULL,
    deductee_name    VARCHAR(200) NOT NULL,
    deductee_pan     VARCHAR(20),
    deductee_type    VARCHAR(20) NOT NULL DEFAULT 'VENDOR',
    gross_amount_qar NUMERIC(14, 2) NOT NULL,
    rate_pct         NUMERIC(5, 2) NOT NULL DEFAULT 0,
    tds_amount_qar   NUMERIC(14, 2) NOT NULL,
    period           VARCHAR(7) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'RECORDED',
    challan_no       VARCHAR(60),
    deposited_on     DATE,
    ap_invoice_id    UUID,
    notes            VARCHAR(400),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tds_record_hospital ON finance.tds_record (hospital_id, period, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'finance', 'manage', 'compliance', 'Manage accounting exports, TDS records and compliance summaries')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'finance:manage:compliance'),
        ('HOSPITAL_ADMIN', 'finance:manage:compliance'),
        ('CFO', 'finance:manage:compliance'),
        ('FINANCE_MANAGER', 'finance:manage:compliance')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
