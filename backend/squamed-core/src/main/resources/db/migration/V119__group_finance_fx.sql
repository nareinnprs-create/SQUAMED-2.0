-- V119: group finance consolidation + FX (chunk-08 section 08.06)
-- FX rates per pair per day, intercompany transactions inside a group, and the consolidation that
-- converts each hospital's ledger into a reporting currency and eliminates intercompany balances.
-- Rollback note: additive only - drop the two tables; delete the two permissions.

CREATE TABLE IF NOT EXISTS finance.fx_rate (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    base_currency   VARCHAR(10) NOT NULL,
    quote_currency  VARCHAR(10) NOT NULL,
    rate            NUMERIC(18, 8) NOT NULL,
    as_of           DATE NOT NULL,
    source          VARCHAR(60),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_finance_fx_pair_day ON finance.fx_rate (base_currency, quote_currency, as_of);

CREATE TABLE IF NOT EXISTS finance.intercompany_transaction (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id          UUID NOT NULL,
    from_hospital_id  UUID NOT NULL,
    to_hospital_id    UUID NOT NULL,
    amount            NUMERIC(14, 2) NOT NULL,
    currency          VARCHAR(10) NOT NULL,
    description       VARCHAR(300),
    status            VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_finance_intercompany_group ON finance.intercompany_transaction (group_id, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'finance', 'read', 'consolidation', 'Read FX rates and group consolidation'),
    (gen_random_uuid(), 'finance', 'manage', 'consolidation', 'Set FX rates and record intercompany transactions')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'finance' AND p.resource = 'consolidation'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;
