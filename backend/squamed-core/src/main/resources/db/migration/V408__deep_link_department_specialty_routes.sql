-- V408: Deep-Link Department & Specialty Route Pages
-- Route registry, specialty page views and department shortcuts.
CREATE SCHEMA IF NOT EXISTS deeplinks;

CREATE TABLE IF NOT EXISTS deeplinks.deep_link_route (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    route_path VARCHAR(300) NOT NULL,
    target_path VARCHAR(300) NOT NULL,
    route_group VARCHAR(20) NOT NULL CHECK (route_group IN ('SPECIALTY', 'DEPARTMENT', 'PATIENT')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deeplinks_route_hospital
    ON deeplinks.deep_link_route (hospital_id, route_group, status);
CREATE INDEX IF NOT EXISTS idx_deeplinks_route_path
    ON deeplinks.deep_link_route (hospital_id, route_path);

CREATE TABLE IF NOT EXISTS deeplinks.specialty_page_view (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    specialty_code VARCHAR(80) NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    viewed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    viewed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'VIEWED' CHECK (status IN ('VIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deeplinks_specialty_view_hospital
    ON deeplinks.specialty_page_view (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_deeplinks_specialty_view_patient
    ON deeplinks.specialty_page_view (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS deeplinks.department_shortcut (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    shortcut_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    target_path VARCHAR(300) NOT NULL,
    role_scope VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deeplinks_shortcut_hospital
    ON deeplinks.department_shortcut (hospital_id, status, role_scope);
CREATE INDEX IF NOT EXISTS idx_deeplinks_shortcut_code
    ON deeplinks.department_shortcut (hospital_id, shortcut_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'deeplinks', 'read', 'route', 'Read deep-link routes, specialty page views and department shortcuts'),
    (gen_random_uuid(), 'deeplinks', 'write', 'route', 'Create and update deep-link routes, specialty page views and department shortcuts'),
    (gen_random_uuid(), 'deeplinks', 'manage', 'route', 'Manage deep-link route activation and status changes')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'deeplinks:read:route'),
        ('SYSTEM_ADMIN', 'deeplinks:write:route'),
        ('SYSTEM_ADMIN', 'deeplinks:manage:route'),
        ('HOSPITAL_ADMIN', 'deeplinks:read:route'),
        ('HOSPITAL_ADMIN', 'deeplinks:write:route'),
        ('HOSPITAL_ADMIN', 'deeplinks:manage:route'),
        ('RECEPTIONIST', 'deeplinks:read:route'),
        ('RECEPTIONIST', 'deeplinks:write:route'),
        ('RECEPTIONIST', 'deeplinks:manage:route'),
        ('FRONT_DESK', 'deeplinks:read:route'),
        ('FRONT_DESK', 'deeplinks:write:route'),
        ('FRONT_DESK', 'deeplinks:manage:route'),
        ('PATIENT_EXPERIENCE_OFFICER', 'deeplinks:read:route'),
        ('PATIENT_EXPERIENCE_OFFICER', 'deeplinks:write:route'),
        ('PATIENT_EXPERIENCE_OFFICER', 'deeplinks:manage:route'),
        ('DOCTOR', 'deeplinks:read:route'),
        ('DOCTOR', 'deeplinks:write:route'),
        ('DOCTOR', 'deeplinks:manage:route'),
        ('NURSE', 'deeplinks:read:route'),
        ('NURSE', 'deeplinks:write:route'),
        ('NURSE', 'deeplinks:manage:route'),
        ('DPO', 'deeplinks:read:route'),
        ('DPO', 'deeplinks:write:route'),
        ('DPO', 'deeplinks:manage:route')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
