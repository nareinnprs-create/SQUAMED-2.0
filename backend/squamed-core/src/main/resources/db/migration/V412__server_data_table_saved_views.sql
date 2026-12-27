-- V412: Server Data Table - Saved Views, Bulk Actions, Export
CREATE SCHEMA IF NOT EXISTS tableops;

CREATE TABLE IF NOT EXISTS tableops.table_view (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    table_code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    filters_json TEXT,
    sort_json TEXT,
    columns_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tableops_view_hospital
    ON tableops.table_view (hospital_id, table_code, status);
CREATE INDEX IF NOT EXISTS idx_tableops_view_user
    ON tableops.table_view (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS tableops.table_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    table_code VARCHAR(80) NOT NULL,
    density VARCHAR(20) NOT NULL DEFAULT 'comfortable' CHECK (density IN ('comfortable', 'compact', 'spacious')),
    page_size INT NOT NULL DEFAULT 25 CHECK (page_size > 0 AND page_size <= 500),
    columns_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tableops_pref_hospital
    ON tableops.table_preference (hospital_id, table_code, status);
CREATE INDEX IF NOT EXISTS idx_tableops_pref_user
    ON tableops.table_preference (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS tableops.bulk_action_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    table_code VARCHAR(80) NOT NULL,
    action_code VARCHAR(80) NOT NULL,
    record_ids_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    requested_by UUID REFERENCES identity.user(id),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    result_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tableops_bulk_hospital
    ON tableops.bulk_action_job (hospital_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_tableops_bulk_table
    ON tableops.bulk_action_job (hospital_id, table_code);

CREATE TABLE IF NOT EXISTS tableops.export_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    table_code VARCHAR(80) NOT NULL,
    format VARCHAR(10) NOT NULL CHECK (format IN ('CSV', 'XLSX', 'PDF')),
    filters_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    requested_by UUID REFERENCES identity.user(id),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    file_ref VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tableops_export_hospital
    ON tableops.export_job (hospital_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_tableops_export_table
    ON tableops.export_job (hospital_id, table_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'tableops', 'read', 'table', 'Read server data table saved views, preferences, bulk jobs and export jobs'),
    (gen_random_uuid(), 'tableops', 'write', 'table', 'Manage saved views, table preferences and bulk action jobs'),
    (gen_random_uuid(), 'tableops', 'export', 'table', 'Request and manage data table export jobs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'tableops:read:table'),
        ('SYSTEM_ADMIN', 'tableops:write:table'),
        ('SYSTEM_ADMIN', 'tableops:export:table'),
        ('HOSPITAL_ADMIN', 'tableops:read:table'),
        ('HOSPITAL_ADMIN', 'tableops:write:table'),
        ('HOSPITAL_ADMIN', 'tableops:export:table'),
        ('RECEPTIONIST', 'tableops:read:table'),
        ('RECEPTIONIST', 'tableops:write:table'),
        ('RECEPTIONIST', 'tableops:export:table'),
        ('FRONT_DESK', 'tableops:read:table'),
        ('FRONT_DESK', 'tableops:write:table'),
        ('FRONT_DESK', 'tableops:export:table'),
        ('PATIENT_EXPERIENCE_OFFICER', 'tableops:read:table'),
        ('PATIENT_EXPERIENCE_OFFICER', 'tableops:write:table'),
        ('PATIENT_EXPERIENCE_OFFICER', 'tableops:export:table'),
        ('DOCTOR', 'tableops:read:table'),
        ('DOCTOR', 'tableops:write:table'),
        ('NURSE', 'tableops:read:table'),
        ('NURSE', 'tableops:write:table'),
        ('DPO', 'tableops:read:table'),
        ('DPO', 'tableops:write:table'),
        ('DPO', 'tableops:export:table')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
