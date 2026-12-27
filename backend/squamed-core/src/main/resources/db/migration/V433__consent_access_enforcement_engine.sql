-- V433: Consent-Aware Access Enforcement Engine
-- Purpose policies, access decisions, field redaction rules, consent evidence checks,
-- breach workflow and breach actions.
CREATE SCHEMA IF NOT EXISTS consentengine;

CREATE TABLE IF NOT EXISTS consentengine.purpose_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    purpose_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    consent_required BOOLEAN NOT NULL DEFAULT TRUE,
    allowed_roles VARCHAR(600),
    retention_days INT CHECK (retention_days IS NULL OR retention_days >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_policy_hospital
    ON consentengine.purpose_policy (hospital_id, status, purpose_code);

CREATE TABLE IF NOT EXISTS consentengine.access_decision (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    actor_id UUID,
    purpose_code VARCHAR(60) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    decision VARCHAR(10) NOT NULL CHECK (decision IN ('ALLOW', 'DENY')),
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'LOGGED' CHECK (status IN ('LOGGED')),
    decided_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_decision_hospital
    ON consentengine.access_decision (hospital_id, decision, decided_at);
CREATE INDEX IF NOT EXISTS idx_consentengine_decision_patient
    ON consentengine.access_decision (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS consentengine.field_redaction_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    purpose_code VARCHAR(60) NOT NULL,
    field_pattern VARCHAR(160) NOT NULL,
    action VARCHAR(20) NOT NULL CHECK (action IN ('MASK', 'REDACT')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_redaction_hospital
    ON consentengine.field_redaction_rule (hospital_id, status, purpose_code);

CREATE TABLE IF NOT EXISTS consentengine.consent_evidence_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    consent_ref VARCHAR(120) NOT NULL,
    evidence_type VARCHAR(60) NOT NULL,
    result VARCHAR(20) NOT NULL CHECK (result IN ('VERIFIED', 'FAILED')),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED')),
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_evidence_hospital
    ON consentengine.consent_evidence_check (hospital_id, result, checked_at);

CREATE TABLE IF NOT EXISTS consentengine.breach_workflow (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    incident_ref VARCHAR(120) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    authority_notified BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'NOTIFIED', 'CLOSED')),
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_breach_hospital
    ON consentengine.breach_workflow (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS consentengine.breach_action (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    breach_id UUID REFERENCES consentengine.breach_workflow(id),
    action_type VARCHAR(80) NOT NULL,
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentengine_breach_action_hospital
    ON consentengine.breach_action (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_consentengine_breach_action_breach
    ON consentengine.breach_action (hospital_id, breach_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'consentengine', 'read', 'consent', 'Read consent purpose policies, access decisions, redaction rules, evidence checks and breaches'),
    (gen_random_uuid(), 'consentengine', 'write', 'consent', 'Manage consent purpose policies, access decisions, redaction rules and evidence checks'),
    (gen_random_uuid(), 'consentengine', 'manage', 'breach', 'Manage breach workflows and breach actions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'consentengine:read:consent'),
        ('SYSTEM_ADMIN', 'consentengine:write:consent'),
        ('SYSTEM_ADMIN', 'consentengine:manage:breach'),
        ('HOSPITAL_ADMIN', 'consentengine:read:consent'),
        ('HOSPITAL_ADMIN', 'consentengine:write:consent'),
        ('HOSPITAL_ADMIN', 'consentengine:manage:breach'),
        ('DPO', 'consentengine:read:consent'),
        ('DPO', 'consentengine:write:consent'),
        ('DPO', 'consentengine:manage:breach'),
        ('DOCTOR', 'consentengine:read:consent'),
        ('DOCTOR', 'consentengine:write:consent'),
        ('NURSE', 'consentengine:read:consent'),
        ('NURSE', 'consentengine:write:consent'),
        ('RECEPTIONIST', 'consentengine:read:consent'),
        ('RECEPTIONIST', 'consentengine:write:consent'),
        ('FRONT_DESK', 'consentengine:read:consent'),
        ('PATIENT_EXPERIENCE_OFFICER', 'consentengine:read:consent')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
