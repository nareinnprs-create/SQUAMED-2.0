-- V434: ABAC - Department/Location/Encounter Scope & Break-Glass Engine
-- Attribute-based access policies, scope assignments, access check log,
-- break-glass grants/reviews and session policies.
CREATE SCHEMA IF NOT EXISTS abacengine;

CREATE TABLE IF NOT EXISTS abacengine.abac_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    policy_code VARCHAR(80) NOT NULL,
    role_code VARCHAR(80) NOT NULL,
    resource_type VARCHAR(120) NOT NULL,
    department_scope VARCHAR(120),
    location_scope VARCHAR(120),
    encounter_scope VARCHAR(120),
    action VARCHAR(20) NOT NULL CHECK (action IN ('ALLOW', 'DENY')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_policy_hospital
    ON abacengine.abac_policy (hospital_id, status, role_code, resource_type);

CREATE TABLE IF NOT EXISTS abacengine.scope_assignment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    role_code VARCHAR(80),
    department VARCHAR(120),
    location VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_assignment_hospital
    ON abacengine.scope_assignment (hospital_id, status, role_code);
CREATE INDEX IF NOT EXISTS idx_abacengine_assignment_user
    ON abacengine.scope_assignment (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS abacengine.access_check_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    role_code VARCHAR(80),
    resource_type VARCHAR(120) NOT NULL,
    resource_id VARCHAR(160),
    department VARCHAR(120),
    location VARCHAR(120),
    encounter_id UUID,
    decision VARCHAR(20) NOT NULL CHECK (decision IN ('ALLOW', 'DENY')),
    reason TEXT,
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'LOGGED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_check_hospital
    ON abacengine.access_check_log (hospital_id, checked_at DESC, decision);
CREATE INDEX IF NOT EXISTS idx_abacengine_check_user
    ON abacengine.access_check_log (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS abacengine.break_glass_grant (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    patient_id UUID,
    reason TEXT,
    approved_by UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'EXPIRED')),
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_break_glass_hospital
    ON abacengine.break_glass_grant (hospital_id, status, expires_at);
CREATE INDEX IF NOT EXISTS idx_abacengine_break_glass_patient
    ON abacengine.break_glass_grant (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS abacengine.break_glass_review (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    grant_id UUID NOT NULL REFERENCES abacengine.break_glass_grant (id) ON DELETE CASCADE,
    reviewer_id UUID,
    outcome VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'ESCALATED')),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_review_hospital
    ON abacengine.break_glass_review (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_abacengine_review_grant
    ON abacengine.break_glass_review (grant_id);

CREATE TABLE IF NOT EXISTS abacengine.session_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(80) NOT NULL,
    max_idle_minutes INT NOT NULL DEFAULT 30,
    mfa_required BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_abacengine_session_policy_hospital
    ON abacengine.session_policy (hospital_id, status, role_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'abacengine', 'read', 'abac', 'Read ABAC policies, scope assignments, access checks, break-glass and session policies'),
    (gen_random_uuid(), 'abacengine', 'write', 'abac', 'Manage ABAC policies, scope assignments, access checks and session policies'),
    (gen_random_uuid(), 'abacengine', 'manage', 'breakglass', 'Manage break-glass grants and reviews')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'abacengine:read:abac'),
        ('SYSTEM_ADMIN', 'abacengine:write:abac'),
        ('SYSTEM_ADMIN', 'abacengine:manage:breakglass'),
        ('HOSPITAL_ADMIN', 'abacengine:read:abac'),
        ('HOSPITAL_ADMIN', 'abacengine:write:abac'),
        ('HOSPITAL_ADMIN', 'abacengine:manage:breakglass'),
        ('DPO', 'abacengine:read:abac'),
        ('DPO', 'abacengine:write:abac'),
        ('DPO', 'abacengine:manage:breakglass'),
        ('DOCTOR', 'abacengine:read:abac'),
        ('DOCTOR', 'abacengine:manage:breakglass'),
        ('NURSE', 'abacengine:read:abac'),
        ('NURSE', 'abacengine:manage:breakglass')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
