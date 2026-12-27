-- V436: Offline Sync & Conflict Resolution Engine
-- Offline packs, pack items, sync queue, conflict resolution, paper fallbacks and sync health checks.
CREATE SCHEMA IF NOT EXISTS offlineengine;

CREATE TABLE IF NOT EXISTS offlineengine.offline_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    pack_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    department VARCHAR(120),
    scope VARCHAR(20) NOT NULL CHECK (scope IN ('WARD', 'OPD', 'ED', 'PHARMACY', 'LAB')),
    version VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version_lock BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_pack_hospital
    ON offlineengine.offline_pack (hospital_id, status, scope);
CREATE UNIQUE INDEX IF NOT EXISTS uq_offlineengine_pack_code
    ON offlineengine.offline_pack (hospital_id, pack_code);

CREATE TABLE IF NOT EXISTS offlineengine.offline_pack_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    pack_id UUID REFERENCES offlineengine.offline_pack (id) ON DELETE SET NULL,
    resource_path VARCHAR(240) NOT NULL,
    cache_policy VARCHAR(20) NOT NULL CHECK (cache_policy IN ('READ', 'WRITE_QUEUE')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_pack_item_hospital
    ON offlineengine.offline_pack_item (hospital_id, status, cache_policy);
CREATE INDEX IF NOT EXISTS idx_offlineengine_pack_item_pack
    ON offlineengine.offline_pack_item (hospital_id, pack_id);

CREATE TABLE IF NOT EXISTS offlineengine.sync_queue_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    user_id UUID,
    device_id VARCHAR(120),
    entity_type VARCHAR(80) NOT NULL,
    entity_ref VARCHAR(160) NOT NULL,
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SYNCED', 'FAILED')),
    queued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_queue_hospital
    ON offlineengine.sync_queue_item (hospital_id, status, queued_at);
CREATE INDEX IF NOT EXISTS idx_offlineengine_queue_device
    ON offlineengine.sync_queue_item (hospital_id, device_id);

CREATE TABLE IF NOT EXISTS offlineengine.sync_conflict (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    queue_id UUID REFERENCES offlineengine.sync_queue_item (id) ON DELETE SET NULL,
    entity_ref VARCHAR(160) NOT NULL,
    local_json TEXT,
    server_json TEXT,
    resolution VARCHAR(20) CHECK (resolution IN ('KEEP_LOCAL', 'KEEP_SERVER', 'MERGED')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolved_by UUID,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_conflict_hospital
    ON offlineengine.sync_conflict (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_offlineengine_conflict_queue
    ON offlineengine.sync_conflict (hospital_id, queue_id);

CREATE TABLE IF NOT EXISTS offlineengine.paper_fallback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    department VARCHAR(120) NOT NULL,
    form_code VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'READY' CHECK (status IN ('READY', 'OUTDATED')),
    last_printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_paper_hospital
    ON offlineengine.paper_fallback (hospital_id, status, department);

CREATE TABLE IF NOT EXISTS offlineengine.sync_health_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    device_id VARCHAR(120),
    result VARCHAR(20) NOT NULL CHECK (result IN ('PASS', 'FAIL')),
    details TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED')),
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_offlineengine_health_hospital
    ON offlineengine.sync_health_check (hospital_id, result, checked_at);
CREATE INDEX IF NOT EXISTS idx_offlineengine_health_device
    ON offlineengine.sync_health_check (hospital_id, device_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'offlineengine', 'read', 'offline', 'Read offline packs, sync queue, conflicts, paper fallbacks and sync health checks'),
    (gen_random_uuid(), 'offlineengine', 'write', 'offline', 'Manage offline sync queue, conflicts, paper fallbacks and sync health checks'),
    (gen_random_uuid(), 'offlineengine', 'manage', 'pack', 'Manage offline packs and pack items')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'offlineengine:read:offline'),
        ('SYSTEM_ADMIN', 'offlineengine:write:offline'),
        ('SYSTEM_ADMIN', 'offlineengine:manage:pack'),
        ('HOSPITAL_ADMIN', 'offlineengine:read:offline'),
        ('HOSPITAL_ADMIN', 'offlineengine:write:offline'),
        ('HOSPITAL_ADMIN', 'offlineengine:manage:pack'),
        ('RECEPTIONIST', 'offlineengine:read:offline'),
        ('RECEPTIONIST', 'offlineengine:write:offline'),
        ('FRONT_DESK', 'offlineengine:read:offline'),
        ('FRONT_DESK', 'offlineengine:write:offline'),
        ('PATIENT_EXPERIENCE_OFFICER', 'offlineengine:read:offline'),
        ('PATIENT_EXPERIENCE_OFFICER', 'offlineengine:write:offline'),
        ('DOCTOR', 'offlineengine:read:offline'),
        ('DOCTOR', 'offlineengine:write:offline'),
        ('NURSE', 'offlineengine:read:offline'),
        ('NURSE', 'offlineengine:write:offline'),
        ('DPO', 'offlineengine:read:offline'),
        ('DPO', 'offlineengine:write:offline'),
        ('DPO', 'offlineengine:manage:pack')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
