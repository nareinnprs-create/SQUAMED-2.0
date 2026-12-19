-- V262: Analytics / BI expansion (E3) - scheduled exports, persisted board packs, twin forecasts.
-- Additive and idempotent. Rollback note: drop new tables and delete new permissions/grants.

CREATE SCHEMA IF NOT EXISTS bi;
CREATE SCHEMA IF NOT EXISTS twin;

CREATE TABLE IF NOT EXISTS bi.export_schedule (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    name           VARCHAR(160) NOT NULL,
    export_type    VARCHAR(40) NOT NULL DEFAULT 'KPI_CSV',
    period         VARCHAR(7),
    cadence        VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    recipients     VARCHAR(500),
    enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    last_run_at    TIMESTAMPTZ,
    next_run_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bi_export_schedule_hospital ON bi.export_schedule (hospital_id, enabled, next_run_at);

CREATE TABLE IF NOT EXISTS bi.export_run (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    schedule_id    UUID,
    hospital_id    UUID NOT NULL,
    export_type    VARCHAR(40) NOT NULL,
    period         VARCHAR(7),
    status         VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    row_count      INTEGER NOT NULL DEFAULT 0,
    content        TEXT,
    generated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bi_export_run_hospital ON bi.export_run (hospital_id, generated_at DESC);

CREATE TABLE IF NOT EXISTS bi.board_pack (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    period         VARCHAR(7) NOT NULL,
    title          VARCHAR(200) NOT NULL,
    html           TEXT NOT NULL,
    generated_by   UUID,
    generated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bi_board_pack_hospital ON bi.board_pack (hospital_id, period, generated_at DESC);

CREATE TABLE IF NOT EXISTS twin.forecast_run (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    horizon_hours  INTEGER NOT NULL DEFAULT 24,
    generated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    summary        TEXT,
    forecast_json  TEXT NOT NULL,
    basis_json     TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_twin_forecast_run_hospital ON twin.forecast_run (hospital_id, generated_at DESC);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'bi', 'manage', 'export', 'Create and run scheduled BI exports'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'bi' AND action = 'manage' AND resource = 'export');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'twin', 'write', 'forecast', 'Generate operational twin forecasts'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'twin' AND action = 'write' AND resource = 'forecast');

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'bi:manage:export'),
        ('HOSPITAL_ADMIN', 'bi:manage:export'),
        ('CEO', 'bi:manage:export'),
        ('CFO', 'bi:manage:export'),
        ('COO', 'bi:manage:export'),
        ('GROUP_ADMIN', 'bi:manage:export'),
        ('SYSTEM_ADMIN', 'twin:write:forecast'),
        ('HOSPITAL_ADMIN', 'twin:write:forecast'),
        ('COO', 'twin:write:forecast'),
        ('AI_AGENT', 'twin:write:forecast'),
        ('SYSTEM_ADMIN', 'report:read:report'),
        ('HOSPITAL_ADMIN', 'report:read:report'),
        ('CEO', 'report:read:report'),
        ('CFO', 'report:read:report'),
        ('CMO', 'report:read:report'),
        ('COO', 'report:read:report'),
        ('GROUP_ADMIN', 'report:read:report'),
        ('GROUP_AUDITOR', 'report:read:report'),
        ('QMS_OFFICER', 'report:read:report'),
        ('READ_ONLY_VIEWER', 'report:read:report'),
        ('QMS_OFFICER', 'bi:read:bi'),
        ('SYSTEM_ADMIN', 'twin:read:twin'),
        ('HOSPITAL_ADMIN', 'twin:read:twin'),
        ('COO', 'twin:read:twin'),
        ('CEO', 'twin:read:twin'),
        ('CFO', 'twin:read:twin'),
        ('CMO', 'twin:read:twin'),
        ('GROUP_ADMIN', 'twin:read:twin'),
        ('QMS_OFFICER', 'twin:read:twin')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
