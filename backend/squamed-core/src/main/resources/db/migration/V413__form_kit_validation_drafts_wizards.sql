-- V413: Form Kit - Pickers, Validation, Drafts, Wizards
-- Shared form drafts, validation rules, wizard definitions/runs, picker registry and unsaved-guard logs.
CREATE SCHEMA IF NOT EXISTS formkit;

CREATE TABLE IF NOT EXISTS formkit.form_draft (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    form_code VARCHAR(80) NOT NULL,
    entity_ref VARCHAR(160),
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ABANDONED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_draft_hospital
    ON formkit.form_draft (hospital_id, status, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_formkit_draft_user
    ON formkit.form_draft (hospital_id, user_id, form_code);

CREATE TABLE IF NOT EXISTS formkit.validation_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    form_code VARCHAR(80) NOT NULL,
    field_key VARCHAR(120) NOT NULL,
    rule_type VARCHAR(20) NOT NULL CHECK (rule_type IN ('REQUIRED', 'REGEX', 'MIN', 'MAX', 'DATE_RANGE')),
    rule_value TEXT,
    message VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_rule_hospital
    ON formkit.validation_rule (hospital_id, form_code, status);

CREATE TABLE IF NOT EXISTS formkit.wizard_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    wizard_code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    steps_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_wizard_hospital
    ON formkit.wizard_definition (hospital_id, wizard_code, status);

CREATE TABLE IF NOT EXISTS formkit.wizard_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    wizard_code VARCHAR(80) NOT NULL,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    entity_ref VARCHAR(160),
    current_step INT NOT NULL DEFAULT 1 CHECK (current_step >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    payload_json TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_wizard_run_hospital
    ON formkit.wizard_run (hospital_id, wizard_code, status);
CREATE INDEX IF NOT EXISTS idx_formkit_wizard_run_user
    ON formkit.wizard_run (hospital_id, user_id, status);

CREATE TABLE IF NOT EXISTS formkit.picker_registry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    picker_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    source_url VARCHAR(240),
    search_fields VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_picker_hospital
    ON formkit.picker_registry (hospital_id, picker_code, status);

CREATE TABLE IF NOT EXISTS formkit.unsaved_guard_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    form_code VARCHAR(80) NOT NULL,
    action VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'LOGGED' CHECK (status IN ('LOGGED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_formkit_guard_hospital
    ON formkit.unsaved_guard_log (hospital_id, form_code, occurred_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'formkit', 'read', 'form', 'Read form drafts, validation rules, wizards, wizard runs, pickers and unsaved-guard logs'),
    (gen_random_uuid(), 'formkit', 'write', 'form', 'Create and update form drafts, validation rules, wizard runs, pickers and unsaved-guard logs'),
    (gen_random_uuid(), 'formkit', 'manage', 'wizard', 'Manage wizard definitions and lifecycle')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'formkit:read:form'),
        ('SYSTEM_ADMIN', 'formkit:write:form'),
        ('SYSTEM_ADMIN', 'formkit:manage:wizard'),
        ('HOSPITAL_ADMIN', 'formkit:read:form'),
        ('HOSPITAL_ADMIN', 'formkit:write:form'),
        ('HOSPITAL_ADMIN', 'formkit:manage:wizard'),
        ('RECEPTIONIST', 'formkit:read:form'),
        ('RECEPTIONIST', 'formkit:write:form'),
        ('RECEPTIONIST', 'formkit:manage:wizard'),
        ('FRONT_DESK', 'formkit:read:form'),
        ('FRONT_DESK', 'formkit:write:form'),
        ('FRONT_DESK', 'formkit:manage:wizard'),
        ('PATIENT_EXPERIENCE_OFFICER', 'formkit:read:form'),
        ('PATIENT_EXPERIENCE_OFFICER', 'formkit:write:form'),
        ('PATIENT_EXPERIENCE_OFFICER', 'formkit:manage:wizard'),
        ('DOCTOR', 'formkit:read:form'),
        ('DOCTOR', 'formkit:write:form'),
        ('DOCTOR', 'formkit:manage:wizard'),
        ('NURSE', 'formkit:read:form'),
        ('NURSE', 'formkit:write:form'),
        ('NURSE', 'formkit:manage:wizard'),
        ('DPO', 'formkit:read:form'),
        ('DPO', 'formkit:write:form'),
        ('DPO', 'formkit:manage:wizard')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
