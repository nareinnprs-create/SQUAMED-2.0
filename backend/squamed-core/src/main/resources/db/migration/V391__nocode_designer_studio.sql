-- V391: No-Code Designer Studio - Forms, Fields, Rules, Prints, Workflows, Versions, Previews, Publish & Rollback history.
-- Additive and idempotent. Rollback note: drop schema designer cascade and designer:*:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS designer;

CREATE TABLE IF NOT EXISTS designer.form_design (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    form_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    layout_json TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_form_hospital
    ON designer.form_design (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_designer_form_code
    ON designer.form_design (hospital_id, form_code);

CREATE TABLE IF NOT EXISTS designer.form_field (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    form_id UUID REFERENCES designer.form_design(id) ON DELETE SET NULL,
    field_key VARCHAR(80) NOT NULL,
    label VARCHAR(200) NOT NULL,
    field_type VARCHAR(40) NOT NULL,
    required BOOLEAN NOT NULL DEFAULT FALSE,
    position INT NOT NULL DEFAULT 0 CHECK (position >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version INT NOT NULL DEFAULT 1
);
CREATE INDEX IF NOT EXISTS idx_designer_field_hospital
    ON designer.form_field (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_designer_field_form
    ON designer.form_field (hospital_id, form_id, position);

CREATE TABLE IF NOT EXISTS designer.rule_design (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    expression TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_rule_hospital
    ON designer.rule_design (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_designer_rule_code
    ON designer.rule_design (hospital_id, rule_code);

CREATE TABLE IF NOT EXISTS designer.print_layout (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    layout_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    html_template TEXT,
    paper_size VARCHAR(20) NOT NULL DEFAULT 'A4',
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_print_hospital
    ON designer.print_layout (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_designer_print_code
    ON designer.print_layout (hospital_id, layout_code);

CREATE TABLE IF NOT EXISTS designer.workflow_graph (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    graph_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    nodes_json TEXT,
    edges_json TEXT,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_workflow_hospital
    ON designer.workflow_graph (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_designer_workflow_code
    ON designer.workflow_graph (hospital_id, graph_code);

CREATE TABLE IF NOT EXISTS designer.designer_version (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    artifact_type VARCHAR(40) NOT NULL,
    artifact_code VARCHAR(80) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ROLLED_BACK')),
    published_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_version_hospital
    ON designer.designer_version (hospital_id, artifact_type, artifact_code, status);

CREATE TABLE IF NOT EXISTS designer.preview_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    artifact_type VARCHAR(40) NOT NULL,
    artifact_code VARCHAR(80) NOT NULL,
    input_json TEXT,
    output_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version INT NOT NULL DEFAULT 1
);
CREATE INDEX IF NOT EXISTS idx_designer_preview_hospital
    ON designer.preview_run (hospital_id, artifact_type, artifact_code, status);

CREATE TABLE IF NOT EXISTS designer.publish_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    artifact_type VARCHAR(40) NOT NULL,
    artifact_code VARCHAR(80) NOT NULL,
    version INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED')),
    published_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_publish_hospital
    ON designer.publish_history (hospital_id, artifact_type, artifact_code, status);

CREATE TABLE IF NOT EXISTS designer.rollback_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    artifact_type VARCHAR(40) NOT NULL,
    artifact_code VARCHAR(80) NOT NULL,
    from_version INT NOT NULL,
    to_version INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ROLLED_BACK' CHECK (status IN ('ROLLED_BACK')),
    rolled_back_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    rolled_back_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_designer_rollback_hospital
    ON designer.rollback_history (hospital_id, artifact_type, artifact_code, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'designer', 'read', 'studio', 'Read no-code designer studio forms, fields, rules, prints, workflows, versions, previews, publish and rollback history'),
    (gen_random_uuid(), 'designer', 'write', 'studio', 'Manage no-code designer studio forms, fields, rules, prints, workflows, versions, previews, publish and rollback history'),
    (gen_random_uuid(), 'designer', 'publish', 'artifact', 'Publish and roll back no-code designer studio artifacts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'designer:read:studio'),
        ('SYSTEM_ADMIN', 'designer:write:studio'),
        ('SYSTEM_ADMIN', 'designer:publish:artifact'),
        ('HOSPITAL_ADMIN', 'designer:read:studio'),
        ('HOSPITAL_ADMIN', 'designer:write:studio'),
        ('HOSPITAL_ADMIN', 'designer:publish:artifact'),
        ('DEPARTMENT_ADMIN', 'designer:read:studio'),
        ('DEPARTMENT_ADMIN', 'designer:write:studio')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

