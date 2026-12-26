-- V372: Consent Center & Evidence Capture
-- Consent templates, consent records, evidence capture (audio/video/OTP/signature/paper scan),
-- withdrawal workflow, procedure consent requirements and audit trail.
CREATE SCHEMA IF NOT EXISTS consentcenter;

CREATE TABLE IF NOT EXISTS consentcenter.consent_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    procedure_or_purpose VARCHAR(200),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    body TEXT,
    version VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_template_hospital
    ON consentcenter.consent_template (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_consentcenter_template_code
    ON consentcenter.consent_template (hospital_id, template_code);

CREATE TABLE IF NOT EXISTS consentcenter.consent_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    template_id UUID REFERENCES consentcenter.consent_template (id),
    consent_type VARCHAR(30) NOT NULL CHECK (consent_type IN ('PROCEDURE', 'TELEMEDICINE', 'DPDP', 'RESEARCH', 'BLOOD_TRANSFUSION', 'ANAESTHESIA')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SIGNED', 'WITHDRAWN', 'EXPIRED')),
    signed_by VARCHAR(200),
    relationship VARCHAR(20) NOT NULL DEFAULT 'SELF' CHECK (relationship IN ('SELF', 'SURROGATE', 'WITNESS', 'MINOR')),
    witness_name VARCHAR(160),
    interpreter_name VARCHAR(160),
    signed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_consent_hospital
    ON consentcenter.consent_record (hospital_id, status, consent_type);
CREATE INDEX IF NOT EXISTS idx_consentcenter_consent_patient
    ON consentcenter.consent_record (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_consentcenter_consent_template
    ON consentcenter.consent_record (template_id);

CREATE TABLE IF NOT EXISTS consentcenter.consent_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    consent_id UUID REFERENCES consentcenter.consent_record (id) ON DELETE CASCADE,
    evidence_type VARCHAR(20) NOT NULL CHECK (evidence_type IN ('AUDIO', 'VIDEO', 'OTP', 'SIGNATURE', 'PAPER_SCAN')),
    evidence_ref VARCHAR(240),
    otp_code VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'CAPTURED' CHECK (status IN ('CAPTURED', 'VERIFIED', 'FAILED')),
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_evidence_hospital
    ON consentcenter.consent_evidence (hospital_id, status, evidence_type);
CREATE INDEX IF NOT EXISTS idx_consentcenter_evidence_consent
    ON consentcenter.consent_evidence (consent_id);

CREATE TABLE IF NOT EXISTS consentcenter.consent_withdrawal (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    consent_id UUID REFERENCES consentcenter.consent_record (id) ON DELETE CASCADE,
    patient_id UUID,
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'PROCESSED', 'REJECTED')),
    processed_by UUID,
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_withdrawal_hospital
    ON consentcenter.consent_withdrawal (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_consentcenter_withdrawal_consent
    ON consentcenter.consent_withdrawal (consent_id);
CREATE INDEX IF NOT EXISTS idx_consentcenter_withdrawal_patient
    ON consentcenter.consent_withdrawal (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS consentcenter.consent_requirement (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    procedure_or_purpose VARCHAR(200) NOT NULL,
    consent_type VARCHAR(30) NOT NULL CHECK (consent_type IN ('PROCEDURE', 'TELEMEDICINE', 'DPDP', 'RESEARCH', 'BLOOD_TRANSFUSION', 'ANAESTHESIA')),
    template_code VARCHAR(60),
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_requirement_hospital
    ON consentcenter.consent_requirement (hospital_id, status, consent_type);

CREATE TABLE IF NOT EXISTS consentcenter.consent_audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    consent_id UUID REFERENCES consentcenter.consent_record (id) ON DELETE SET NULL,
    action VARCHAR(60) NOT NULL,
    actor_id UUID,
    notes TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consentcenter_audit_hospital
    ON consentcenter.consent_audit_log (hospital_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_consentcenter_audit_consent
    ON consentcenter.consent_audit_log (consent_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'consentcenter', 'read', 'consent', 'Read consent templates, consent records, evidence, withdrawals, requirements and audit trail'),
    (gen_random_uuid(), 'consentcenter', 'write', 'consent', 'Capture and manage consent records, evidence, withdrawals and requirements'),
    (gen_random_uuid(), 'consentcenter', 'manage', 'template', 'Create and manage consent templates and their lifecycle')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'consentcenter:read:consent'),
        ('SYSTEM_ADMIN', 'consentcenter:write:consent'),
        ('SYSTEM_ADMIN', 'consentcenter:manage:template'),
        ('HOSPITAL_ADMIN', 'consentcenter:read:consent'),
        ('HOSPITAL_ADMIN', 'consentcenter:write:consent'),
        ('HOSPITAL_ADMIN', 'consentcenter:manage:template'),
        ('RECEPTIONIST', 'consentcenter:read:consent'),
        ('RECEPTIONIST', 'consentcenter:write:consent'),
        ('RECEPTIONIST', 'consentcenter:manage:template'),
        ('FRONT_DESK', 'consentcenter:read:consent'),
        ('FRONT_DESK', 'consentcenter:write:consent'),
        ('FRONT_DESK', 'consentcenter:manage:template'),
        ('PATIENT_EXPERIENCE_OFFICER', 'consentcenter:read:consent'),
        ('PATIENT_EXPERIENCE_OFFICER', 'consentcenter:write:consent'),
        ('PATIENT_EXPERIENCE_OFFICER', 'consentcenter:manage:template'),
        ('DOCTOR', 'consentcenter:read:consent'),
        ('DOCTOR', 'consentcenter:write:consent'),
        ('DOCTOR', 'consentcenter:manage:template'),
        ('NURSE', 'consentcenter:read:consent'),
        ('NURSE', 'consentcenter:write:consent'),
        ('NURSE', 'consentcenter:manage:template'),
        ('DPO', 'consentcenter:read:consent'),
        ('DPO', 'consentcenter:write:consent'),
        ('DPO', 'consentcenter:manage:template')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
