-- V426: Admin Setup Wizard - Masters, Roles, Print and Go-Live Checklist
CREATE SCHEMA IF NOT EXISTS setupwizard;

CREATE TABLE IF NOT EXISTS setupwizard.setup_project (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_PROGRESS', 'COMPLETED')),
    current_step INT NOT NULL DEFAULT 1 CHECK (current_step >= 1),
    started_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_project_hospital
    ON setupwizard.setup_project (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_setupwizard_project_code
    ON setupwizard.setup_project (hospital_id, project_code);

CREATE TABLE IF NOT EXISTS setupwizard.setup_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES setupwizard.setup_project(id) ON DELETE SET NULL,
    step_order INT NOT NULL DEFAULT 1 CHECK (step_order >= 1),
    step_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    route_path VARCHAR(240),
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'BLOCKED')),
    completed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_step_hospital
    ON setupwizard.setup_step (hospital_id, status, step_order);
CREATE INDEX IF NOT EXISTS idx_setupwizard_step_project
    ON setupwizard.setup_step (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS setupwizard.setup_checklist_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES setupwizard.setup_project(id) ON DELETE SET NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('MASTER', 'ROLE', 'PRINT', 'INTEGRATION', 'TRAINING')),
    item_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    evidence_ref VARCHAR(240),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_checklist_hospital
    ON setupwizard.setup_checklist_item (hospital_id, status, category);
CREATE INDEX IF NOT EXISTS idx_setupwizard_checklist_project
    ON setupwizard.setup_checklist_item (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS setupwizard.role_setup_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES setupwizard.setup_project(id) ON DELETE SET NULL,
    role_code VARCHAR(60) NOT NULL,
    task_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    assigned_to UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_role_task_hospital
    ON setupwizard.role_setup_task (hospital_id, status, role_code);
CREATE INDEX IF NOT EXISTS idx_setupwizard_role_task_project
    ON setupwizard.role_setup_task (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS setupwizard.print_setup_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES setupwizard.setup_project(id) ON DELETE SET NULL,
    template_code VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    configured_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    configured_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_print_task_hospital
    ON setupwizard.print_setup_task (hospital_id, status, template_code);
CREATE INDEX IF NOT EXISTS idx_setupwizard_print_task_project
    ON setupwizard.print_setup_task (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS setupwizard.golive_readiness (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES setupwizard.setup_project(id) ON DELETE SET NULL,
    readiness_pct NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (readiness_pct >= 0 AND readiness_pct <= 100),
    blockers_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_READY' CHECK (status IN ('NOT_READY', 'READY', 'BLOCKED')),
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_setupwizard_readiness_hospital
    ON setupwizard.golive_readiness (hospital_id, status, assessed_at DESC);
CREATE INDEX IF NOT EXISTS idx_setupwizard_readiness_project
    ON setupwizard.golive_readiness (hospital_id, project_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'setupwizard', 'read', 'setup', 'Read hospital setup wizard projects, steps, checklist, role tasks, print tasks and go-live readiness'),
    (gen_random_uuid(), 'setupwizard', 'write', 'setup', 'Manage hospital setup wizard projects, steps, checklist, role tasks and print tasks'),
    (gen_random_uuid(), 'setupwizard', 'manage', 'golive', 'Assess and manage hospital go-live readiness')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'setupwizard:read:setup'),
        ('SYSTEM_ADMIN', 'setupwizard:write:setup'),
        ('SYSTEM_ADMIN', 'setupwizard:manage:golive'),
        ('HOSPITAL_ADMIN', 'setupwizard:read:setup'),
        ('HOSPITAL_ADMIN', 'setupwizard:write:setup'),
        ('HOSPITAL_ADMIN', 'setupwizard:manage:golive'),
        ('DEPARTMENT_ADMIN', 'setupwizard:read:setup'),
        ('DEPARTMENT_ADMIN', 'setupwizard:write:setup')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
