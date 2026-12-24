-- V311: Configuration Studio (FND-12 / PRD-01 / MISS-15)
-- Versioned config templates for forms, order sets, rules, print layouts and workflows.
CREATE SCHEMA IF NOT EXISTS config;

CREATE TABLE IF NOT EXISTS config.template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_key VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL CHECK (category IN ('FORM', 'ORDER_SET', 'RULE', 'PRINT', 'WORKFLOW')),
    template_version INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    definition JSONB NOT NULL DEFAULT '{}'::jsonb,
    description VARCHAR(400),
    published_at TIMESTAMPTZ,
    published_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_config_template_hospital_key_version UNIQUE (hospital_id, template_key, template_version)
);

CREATE INDEX IF NOT EXISTS idx_config_template_hospital_key_status
    ON config.template (hospital_id, template_key, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'config', 'read', 'studio', 'Read configuration studio templates and history'),
    (gen_random_uuid(), 'config', 'write', 'studio', 'Create and edit draft configuration studio templates'),
    (gen_random_uuid(), 'config', 'publish', 'studio', 'Publish configuration studio templates')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'config:read:studio'),
        ('SYSTEM_ADMIN', 'config:write:studio'),
        ('SYSTEM_ADMIN', 'config:publish:studio'),
        ('HOSPITAL_ADMIN', 'config:read:studio'),
        ('HOSPITAL_ADMIN', 'config:write:studio'),
        ('HOSPITAL_ADMIN', 'config:publish:studio'),
        ('DEPARTMENT_ADMIN', 'config:read:studio'),
        ('DEPARTMENT_ADMIN', 'config:write:studio'),
        ('DEPARTMENT_ADMIN', 'config:publish:studio')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
