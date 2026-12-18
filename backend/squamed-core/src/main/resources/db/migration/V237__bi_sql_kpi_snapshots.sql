-- V237: BI SQL-backed KPI snapshots.
-- The ClickHouse event mart is optional; Postgres now stores the KPI snapshot so POST /bi/sync works
-- without an external OLAP store, and /bi/kpis, /bi/reconcile and board packs read from it.
-- Rollback note: additive only - drop table bi.kpi_snapshot.

CREATE TABLE IF NOT EXISTS bi.kpi_snapshot (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    period       VARCHAR(7) NOT NULL,
    metric       VARCHAR(60) NOT NULL,
    value        NUMERIC(18, 2) NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, period, metric)
);

CREATE INDEX IF NOT EXISTS idx_bi_kpi_snapshot_lookup ON bi.kpi_snapshot (hospital_id, period);

-- Read-only viewers read the executive view; writes remain gated by bi:write:bi.
WITH grants(role_name, perm) AS (
  VALUES
    ('READ_ONLY_VIEWER', 'bi:read:bi'),
    ('HOSPITAL_ADMIN', 'bi:read:bi'),
    ('HOSPITAL_ADMIN', 'bi:write:bi'),
    ('SYSTEM_ADMIN', 'bi:read:bi'),
    ('SYSTEM_ADMIN', 'bi:write:bi')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
