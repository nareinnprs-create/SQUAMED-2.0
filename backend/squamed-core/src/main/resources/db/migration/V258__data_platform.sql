-- V258: Reporting data platform (M29).
-- Warehouse datasets/sync runs, data-quality checks/results, retention/archival rules and
-- search index configuration.
-- Rollback note: additive only - drop schema data_platform cascade and the seeded permissions.

CREATE SCHEMA IF NOT EXISTS data_platform;

CREATE TABLE IF NOT EXISTS data_platform.dp_warehouse_dataset (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID,
    name               VARCHAR(160) NOT NULL,
    source_tables      TEXT,
    target_schema      VARCHAR(80) NOT NULL DEFAULT 'analytics',
    refresh_cron       VARCHAR(80) NOT NULL DEFAULT '0 0 * * * *',
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_refreshed_at  TIMESTAMPTZ,
    row_count          BIGINT NOT NULL DEFAULT 0,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS data_platform.dp_sync_run (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    dataset_id     UUID NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'RUNNING',
    started_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at   TIMESTAMPTZ,
    rows_loaded    BIGINT NOT NULL DEFAULT 0,
    error_message  TEXT,
    triggered_by   UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS data_platform.dp_quality_check (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID,
    code          VARCHAR(80) NOT NULL,
    name          VARCHAR(200) NOT NULL,
    dataset_name  VARCHAR(160) NOT NULL,
    check_type    VARCHAR(30) NOT NULL,
    table_name    VARCHAR(120) NOT NULL,
    column_name   VARCHAR(120),
    threshold     NUMERIC(14, 4),
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS data_platform.dp_quality_result (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    check_id        UUID NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PASS',
    observed_value  NUMERIC(18, 4),
    detail          TEXT,
    run_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS data_platform.dp_archival_rule (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID,
    entity_type        VARCHAR(80) NOT NULL,
    table_name         VARCHAR(120) NOT NULL,
    archive_after_days INTEGER NOT NULL DEFAULT 365,
    archive_target     VARCHAR(80) NOT NULL DEFAULT 'COLD_STORAGE',
    enabled            BOOLEAN NOT NULL DEFAULT TRUE,
    last_run_at        TIMESTAMPTZ,
    archived_count     BIGINT NOT NULL DEFAULT 0,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS data_platform.dp_search_index_config (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID,
    index_name         VARCHAR(120) NOT NULL,
    display_name       VARCHAR(160) NOT NULL,
    searchable_fields  TEXT NOT NULL,
    tenant_field       VARCHAR(80) NOT NULL DEFAULT 'hospitalId',
    enabled            BOOLEAN NOT NULL DEFAULT TRUE,
    refresh_interval   VARCHAR(20) NOT NULL DEFAULT '1s',
    last_reindexed_at  TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

-- Default search index configuration rows (platform-wide).
INSERT INTO data_platform.dp_search_index_config (hospital_id, index_name, display_name, searchable_fields, tenant_field, enabled)
SELECT NULL, v.index_name, v.display_name, v.fields, 'hospitalId', TRUE
FROM (
    VALUES
        ('patients', 'Patients', 'mrn,firstName,lastName,phone,qid,fullName'),
        ('encounters', 'Encounters', 'reason,chiefComplaint,encounterType,status')
) AS v(index_name, display_name, fields)
WHERE NOT EXISTS (
    SELECT 1 FROM data_platform.dp_search_index_config c
    WHERE c.hospital_id IS NULL AND c.index_name = v.index_name
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'data-platform', 'read',   'warehouse', 'Read reporting warehouse datasets and sync runs'),
    (gen_random_uuid(), 'data-platform', 'manage', 'warehouse', 'Manage reporting warehouse datasets and sync runs'),
    (gen_random_uuid(), 'data-platform', 'read',   'quality',   'Read data-quality checks and results'),
    (gen_random_uuid(), 'data-platform', 'manage', 'quality',   'Manage and run data-quality checks'),
    (gen_random_uuid(), 'data-platform', 'read',   'retention', 'Read retention and archival rules'),
    (gen_random_uuid(), 'data-platform', 'manage', 'retention', 'Manage and run retention/archival rules'),
    (gen_random_uuid(), 'data-platform', 'read',   'search',    'Read search index configuration'),
    (gen_random_uuid(), 'data-platform', 'manage', 'search',    'Manage search index configuration and reindex metadata'),
    (gen_random_uuid(), 'data-platform', 'query',  'search',    'Query tenant-scoped search indices')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'data-platform'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'data-platform'
 AND (p.action = 'read' OR (p.action = 'query' AND p.resource = 'search'))
WHERE r.name = 'READ_ONLY_VIEWER'
ON CONFLICT DO NOTHING;
