-- V399: No-Code Visual Designer Canvas - Projects, Nodes, Edges, Validations, Snapshots & Publishes.
-- Additive and idempotent. Rollback note: drop schema canvasdesign cascade and canvasdesign:*:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS canvasdesign;

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_project (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    artifact_type VARCHAR(20) NOT NULL CHECK (artifact_type IN ('FORM', 'RULE', 'PRINT', 'WORKFLOW')),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'PUBLISHED', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_project_hospital
    ON canvasdesign.canvas_project (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_project_code
    ON canvasdesign.canvas_project (hospital_id, project_code);

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_node (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES canvasdesign.canvas_project(id) ON DELETE SET NULL,
    node_key VARCHAR(80) NOT NULL,
    node_type VARCHAR(40) NOT NULL CHECK (node_type IN ('QUESTION', 'SECTION', 'RULE', 'PRINT_BLOCK', 'APPROVAL', 'STEP')),
    label VARCHAR(200) NOT NULL,
    config_json TEXT,
    x INT NOT NULL DEFAULT 0,
    y INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_node_hospital
    ON canvasdesign.canvas_node (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_node_project
    ON canvasdesign.canvas_node (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_edge (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES canvasdesign.canvas_project(id) ON DELETE SET NULL,
    source_key VARCHAR(80) NOT NULL,
    target_key VARCHAR(80) NOT NULL,
    condition_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_edge_hospital
    ON canvasdesign.canvas_edge (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_edge_project
    ON canvasdesign.canvas_edge (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_validation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES canvasdesign.canvas_project(id) ON DELETE SET NULL,
    result VARCHAR(10) NOT NULL CHECK (result IN ('PASS', 'FAIL')),
    errors_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_validation_hospital
    ON canvasdesign.canvas_validation (hospital_id, result, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_validation_project
    ON canvasdesign.canvas_validation (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_snapshot (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES canvasdesign.canvas_project(id) ON DELETE SET NULL,
    snapshot_json TEXT,
    version INT NOT NULL DEFAULT 1 CHECK (version >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'RESTORED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_snapshot_hospital
    ON canvasdesign.canvas_snapshot (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_snapshot_project
    ON canvasdesign.canvas_snapshot (hospital_id, project_id);

CREATE TABLE IF NOT EXISTS canvasdesign.canvas_publish (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    project_id UUID REFERENCES canvasdesign.canvas_project(id) ON DELETE SET NULL,
    version INT NOT NULL CHECK (version >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'ROLLED_BACK')),
    published_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_publish_hospital
    ON canvasdesign.canvas_publish (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_canvasdesign_publish_project
    ON canvasdesign.canvas_publish (hospital_id, project_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'canvasdesign', 'read', 'canvas', 'Read no-code visual designer canvas projects, nodes, edges, validations, snapshots and publishes'),
    (gen_random_uuid(), 'canvasdesign', 'write', 'canvas', 'Manage no-code visual designer canvas projects, nodes, edges, validations and snapshots'),
    (gen_random_uuid(), 'canvasdesign', 'publish', 'canvas', 'Publish no-code visual designer canvas projects')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'canvasdesign:read:canvas'),
        ('SYSTEM_ADMIN', 'canvasdesign:write:canvas'),
        ('SYSTEM_ADMIN', 'canvasdesign:publish:canvas'),
        ('HOSPITAL_ADMIN', 'canvasdesign:read:canvas'),
        ('HOSPITAL_ADMIN', 'canvasdesign:write:canvas'),
        ('HOSPITAL_ADMIN', 'canvasdesign:publish:canvas'),
        ('DEPARTMENT_ADMIN', 'canvasdesign:read:canvas'),
        ('DEPARTMENT_ADMIN', 'canvasdesign:write:canvas'),
        ('DOCTOR', 'canvasdesign:read:canvas'),
        ('NURSE', 'canvasdesign:read:canvas')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
