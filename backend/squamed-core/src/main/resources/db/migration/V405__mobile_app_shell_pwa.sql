-- V405: Mobile App Shell - PWA Staff/Patient App
-- Shell configs, navigation, offline cache manifests, install prompts, push registrations and themes.
CREATE SCHEMA IF NOT EXISTS mobileshell;

CREATE TABLE IF NOT EXISTS mobileshell.app_shell_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    app_name VARCHAR(160) NOT NULL,
    audience VARCHAR(20) NOT NULL CHECK (audience IN ('STAFF', 'PATIENT')),
    theme_color VARCHAR(20),
    offline_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_config_hospital
    ON mobileshell.app_shell_config (hospital_id, status, audience);

CREATE TABLE IF NOT EXISTS mobileshell.mobile_nav_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    shell_id UUID REFERENCES mobileshell.app_shell_config (id) ON DELETE SET NULL,
    label VARCHAR(120) NOT NULL,
    route_path VARCHAR(240) NOT NULL,
    icon VARCHAR(80),
    position INT NOT NULL DEFAULT 0 CHECK (position >= 0),
    role_scope VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_nav_hospital
    ON mobileshell.mobile_nav_item (hospital_id, status, position);
CREATE INDEX IF NOT EXISTS idx_mobileshell_nav_shell
    ON mobileshell.mobile_nav_item (hospital_id, shell_id);

CREATE TABLE IF NOT EXISTS mobileshell.offline_cache_manifest (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    shell_id UUID REFERENCES mobileshell.app_shell_config (id) ON DELETE SET NULL,
    resource_path VARCHAR(240) NOT NULL,
    cache_strategy VARCHAR(20) NOT NULL CHECK (cache_strategy IN ('CACHE_FIRST', 'NETWORK_FIRST')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_cache_hospital
    ON mobileshell.offline_cache_manifest (hospital_id, status, cache_strategy);
CREATE INDEX IF NOT EXISTS idx_mobileshell_cache_shell
    ON mobileshell.offline_cache_manifest (hospital_id, shell_id);

CREATE TABLE IF NOT EXISTS mobileshell.install_prompt (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    platform VARCHAR(20) NOT NULL,
    prompt_text VARCHAR(400),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_prompt_hospital
    ON mobileshell.install_prompt (hospital_id, status, platform);

CREATE TABLE IF NOT EXISTS mobileshell.push_registration (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    platform VARCHAR(20) NOT NULL,
    endpoint_ref VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' CHECK (status IN ('REGISTERED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_push_hospital
    ON mobileshell.push_registration (hospital_id, status, platform);
CREATE INDEX IF NOT EXISTS idx_mobileshell_push_user
    ON mobileshell.push_registration (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS mobileshell.mobile_theme (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    theme_code VARCHAR(60) NOT NULL,
    primary_color VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileshell_theme_hospital
    ON mobileshell.mobile_theme (hospital_id, status, theme_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'mobileshell', 'read', 'shell', 'Read mobile app shell configs, navigation, offline cache manifests, install prompts, push registrations and themes'),
    (gen_random_uuid(), 'mobileshell', 'write', 'shell', 'Manage mobile app shell navigation, offline cache manifests, install prompts, push registrations and themes'),
    (gen_random_uuid(), 'mobileshell', 'manage', 'config', 'Manage and activate mobile app shell configurations')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'mobileshell:read:shell'),
        ('SYSTEM_ADMIN', 'mobileshell:write:shell'),
        ('SYSTEM_ADMIN', 'mobileshell:manage:config'),
        ('HOSPITAL_ADMIN', 'mobileshell:read:shell'),
        ('HOSPITAL_ADMIN', 'mobileshell:write:shell'),
        ('HOSPITAL_ADMIN', 'mobileshell:manage:config'),
        ('RECEPTIONIST', 'mobileshell:read:shell'),
        ('RECEPTIONIST', 'mobileshell:write:shell'),
        ('FRONT_DESK', 'mobileshell:read:shell'),
        ('FRONT_DESK', 'mobileshell:write:shell'),
        ('PATIENT_EXPERIENCE_OFFICER', 'mobileshell:read:shell'),
        ('PATIENT_EXPERIENCE_OFFICER', 'mobileshell:write:shell'),
        ('DOCTOR', 'mobileshell:read:shell'),
        ('DOCTOR', 'mobileshell:write:shell'),
        ('NURSE', 'mobileshell:read:shell'),
        ('NURSE', 'mobileshell:write:shell'),
        ('DPO', 'mobileshell:read:shell'),
        ('DPO', 'mobileshell:write:shell')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
