-- V411: UX Foundation - Navigation Groups, Role Home, Preferences (UXOPS)
CREATE SCHEMA IF NOT EXISTS uxops;

CREATE TABLE IF NOT EXISTS uxops.nav_group (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    group_code VARCHAR(60) NOT NULL,
    label VARCHAR(160) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_uxops_nav_group UNIQUE (hospital_id, group_code)
);

CREATE INDEX IF NOT EXISTS idx_uxops_nav_group_hospital
    ON uxops.nav_group (hospital_id, status, position);

CREATE TABLE IF NOT EXISTS uxops.nav_group_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    group_id UUID REFERENCES uxops.nav_group(id) ON DELETE SET NULL,
    module_id VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    href VARCHAR(240) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_uxops_nav_group_item_hospital
    ON uxops.nav_group_item (hospital_id, status, position);
CREATE INDEX IF NOT EXISTS idx_uxops_nav_group_item_group
    ON uxops.nav_group_item (hospital_id, group_id);

CREATE TABLE IF NOT EXISTS uxops.role_home_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    title VARCHAR(160) NOT NULL,
    subtitle VARCHAR(240),
    primary_action VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_uxops_role_home UNIQUE (hospital_id, role_code)
);

CREATE INDEX IF NOT EXISTS idx_uxops_role_home_hospital
    ON uxops.role_home_config (hospital_id, status);

CREATE TABLE IF NOT EXISTS uxops.role_home_widget (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    home_id UUID REFERENCES uxops.role_home_config(id) ON DELETE SET NULL,
    widget_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    route_path VARCHAR(240),
    position INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_uxops_role_home_widget_hospital
    ON uxops.role_home_widget (hospital_id, status, position);
CREATE INDEX IF NOT EXISTS idx_uxops_role_home_widget_home
    ON uxops.role_home_widget (hospital_id, home_id);

CREATE TABLE IF NOT EXISTS uxops.user_ui_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    locale_code VARCHAR(12) NOT NULL DEFAULT 'en',
    theme VARCHAR(20) NOT NULL DEFAULT 'light' CHECK (theme IN ('light', 'dark', 'system')),
    density VARCHAR(20) NOT NULL DEFAULT 'comfortable' CHECK (density IN ('comfortable', 'compact')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_uxops_user_ui_preference_hospital
    ON uxops.user_ui_preference (hospital_id, status, user_id);

CREATE TABLE IF NOT EXISTS uxops.recent_module (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    module_id VARCHAR(80) NOT NULL,
    href VARCHAR(240) NOT NULL,
    last_used_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_uxops_recent_module_hospital
    ON uxops.recent_module (hospital_id, status, last_used_at DESC);
CREATE INDEX IF NOT EXISTS idx_uxops_recent_module_user
    ON uxops.recent_module (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS uxops.favorite_module (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    module_id VARCHAR(80) NOT NULL,
    href VARCHAR(240) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_uxops_favorite_module_hospital
    ON uxops.favorite_module (hospital_id, status, position);
CREATE INDEX IF NOT EXISTS idx_uxops_favorite_module_user
    ON uxops.favorite_module (hospital_id, user_id);

INSERT INTO uxops.nav_group (hospital_id, group_code, label, position)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'clinical', 'Clinical', 10),
    ('d0000000-0000-4000-8000-000000000001', 'operations', 'Operations', 20),
    ('d0000000-0000-4000-8000-000000000001', 'diagnostics', 'Diagnostics', 30),
    ('d0000000-0000-4000-8000-000000000001', 'revenue', 'Revenue', 40),
    ('d0000000-0000-4000-8000-000000000001', 'patient', 'Patient', 50),
    ('d0000000-0000-4000-8000-000000000001', 'quality', 'Quality', 60),
    ('d0000000-0000-4000-8000-000000000001', 'enterprise', 'Enterprise', 70),
    ('d0000000-0000-4000-8000-000000000001', 'admin', 'Admin', 80)
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'uxops', 'read', 'ux', 'Read UX foundation navigation groups, role homes, widgets, preferences, recents and favorites'),
    (gen_random_uuid(), 'uxops', 'write', 'ux', 'Manage UX preferences, recents, favorites and role home widgets'),
    (gen_random_uuid(), 'uxops', 'manage', 'nav', 'Manage UX navigation groups and navigation items')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'uxops:read:ux'),
        ('SYSTEM_ADMIN', 'uxops:write:ux'),
        ('SYSTEM_ADMIN', 'uxops:manage:nav'),
        ('HOSPITAL_ADMIN', 'uxops:read:ux'),
        ('HOSPITAL_ADMIN', 'uxops:write:ux'),
        ('HOSPITAL_ADMIN', 'uxops:manage:nav'),
        ('RECEPTIONIST', 'uxops:read:ux'),
        ('RECEPTIONIST', 'uxops:write:ux'),
        ('RECEPTIONIST', 'uxops:manage:nav'),
        ('FRONT_DESK', 'uxops:read:ux'),
        ('FRONT_DESK', 'uxops:write:ux'),
        ('FRONT_DESK', 'uxops:manage:nav'),
        ('PATIENT_EXPERIENCE_OFFICER', 'uxops:read:ux'),
        ('PATIENT_EXPERIENCE_OFFICER', 'uxops:write:ux'),
        ('PATIENT_EXPERIENCE_OFFICER', 'uxops:manage:nav'),
        ('DOCTOR', 'uxops:read:ux'),
        ('DOCTOR', 'uxops:write:ux'),
        ('DOCTOR', 'uxops:manage:nav'),
        ('NURSE', 'uxops:read:ux'),
        ('NURSE', 'uxops:write:ux'),
        ('NURSE', 'uxops:manage:nav'),
        ('DPO', 'uxops:read:ux'),
        ('DPO', 'uxops:write:ux'),
        ('DPO', 'uxops:manage:nav')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
