-- V274: finance audit depth - FY Apr-Mar reporting support, accounting adapter configs/live push,
-- statutory portal submission hooks (GST/TDS/E-WAY/IRP), asset disposal metadata and bank import batch.
-- Additive and idempotent. Rollback: drop the new tables/columns and delete the new permission grants.

ALTER TABLE finance.accounting_export
    ADD COLUMN IF NOT EXISTS submission_mode VARCHAR(20),
    ADD COLUMN IF NOT EXISTS external_reference VARCHAR(120),
    ADD COLUMN IF NOT EXISTS response_payload JSONB,
    ADD COLUMN IF NOT EXISTS error_message VARCHAR(400),
    ADD COLUMN IF NOT EXISTS attempted_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS finance.accounting_adapter_config (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    provider      VARCHAR(20) NOT NULL CHECK (provider IN ('TALLY', 'ZOHO', 'SAP')),
    mode          VARCHAR(20) NOT NULL DEFAULT 'SANDBOX' CHECK (mode IN ('SANDBOX', 'LIVE')),
    endpoint_url  VARCHAR(400),
    client_id     VARCHAR(200),
    company_code  VARCHAR(80),
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    notes         VARCHAR(400),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_accounting_adapter_provider
    ON finance.accounting_adapter_config (hospital_id, provider);

CREATE TABLE IF NOT EXISTS finance.statutory_submission (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    submission_type   VARCHAR(20) NOT NULL CHECK (submission_type IN ('GST', 'TDS', 'EWAY', 'IRP')),
    reference_type    VARCHAR(40),
    reference_id      UUID,
    period            VARCHAR(20),
    mode              VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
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

CREATE INDEX IF NOT EXISTS idx_statutory_submission_hospital
    ON finance.statutory_submission (hospital_id, submission_type, submitted_at DESC);

ALTER TABLE finance.fixed_asset
    ADD COLUMN IF NOT EXISTS cost_centre VARCHAR(40),
    ADD COLUMN IF NOT EXISTS disposal_date DATE,
    ADD COLUMN IF NOT EXISTS disposal_proceeds_qar NUMERIC(14, 2),
    ADD COLUMN IF NOT EXISTS disposal_note VARCHAR(400),
    ADD COLUMN IF NOT EXISTS disposed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS disposed_by UUID;

ALTER TABLE finance.bank_statement_line
    ADD COLUMN IF NOT EXISTS import_batch VARCHAR(60);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'finance', 'manage', 'reporting', 'Manage FY/cost-centre/payer-margin reporting and statutory portal hooks')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'finance:manage:reporting'),
        ('HOSPITAL_ADMIN', 'finance:manage:reporting'),
        ('CFO', 'finance:manage:reporting'),
        ('FINANCE_MANAGER', 'finance:manage:reporting'),
        ('BILLING_SUPERVISOR', 'finance:manage:reporting')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
