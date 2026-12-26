-- V361: AI 2027 Clinical & Automation.
-- Deterministic rule-based suggestions for ambient scribe, copilot, handover, triage, sepsis,
-- letters, patient engagement, trial matching and imaging routing; all require human review/approval.
-- Additive and idempotent. Rollback note: drop schema ai2027 cascade and the ai2027:*:* permissions/grants below.
CREATE SCHEMA IF NOT EXISTS ai2027;

CREATE TABLE IF NOT EXISTS ai2027.ambient_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    encounter_id UUID REFERENCES clinical.encounter(id),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDING' CHECK (status IN ('RECORDING', 'TRANSCRIBED', 'ATTESTED', 'REJECTED')),
    transcript TEXT,
    clinician_attested BOOLEAN NOT NULL DEFAULT FALSE,
    attested_by UUID,
    attested_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_ambient_session_hospital
    ON ai2027.ambient_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ai2027_ambient_session_patient
    ON ai2027.ambient_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.copilot_query (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    question TEXT NOT NULL,
    answer TEXT,
    citations TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ANSWERED' CHECK (status IN ('ANSWERED', 'ESCALATED')),
    asked_by UUID,
    asked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_copilot_query_hospital
    ON ai2027.copilot_query (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ai2027_copilot_query_patient
    ON ai2027.copilot_query (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.handover_summary (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    ward VARCHAR(80),
    shift VARCHAR(40),
    summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'REJECTED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_handover_summary_hospital
    ON ai2027.handover_summary (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ai2027_handover_summary_patient
    ON ai2027.handover_summary (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.triage_prediction (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    input_summary TEXT,
    predicted_level VARCHAR(20) NOT NULL CHECK (predicted_level IN ('EMERGENCY', 'URGENT', 'STANDARD', 'LOW')),
    confidence NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'SUGGESTED' CHECK (status IN ('SUGGESTED', 'ACCEPTED', 'OVERRIDDEN')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_triage_prediction_hospital
    ON ai2027.triage_prediction (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ai2027_triage_prediction_patient
    ON ai2027.triage_prediction (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.sepsis_score (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    score NUMERIC(5, 2) NOT NULL CHECK (score >= 0),
    risk VARCHAR(20) NOT NULL CHECK (risk IN ('LOW', 'MODERATE', 'HIGH')),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPUTED' CHECK (status IN ('COMPUTED', 'REVIEWED', 'ESCALATED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_sepsis_score_hospital
    ON ai2027.sepsis_score (hospital_id, status, risk);
CREATE INDEX IF NOT EXISTS idx_ai2027_sepsis_score_patient
    ON ai2027.sepsis_score (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.clinical_letter_draft (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    letter_type VARCHAR(20) NOT NULL CHECK (letter_type IN ('DISCHARGE', 'REFERRAL')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'REJECTED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_clinical_letter_draft_hospital
    ON ai2027.clinical_letter_draft (hospital_id, status, letter_type);
CREATE INDEX IF NOT EXISTS idx_ai2027_clinical_letter_draft_patient
    ON ai2027.clinical_letter_draft (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.patient_engagement_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    campaign_type VARCHAR(40) NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('WHATSAPP', 'SMS', 'IVR', 'APP')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'FAILED')),
    scheduled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_engagement_run_hospital
    ON ai2027.patient_engagement_run (hospital_id, status, campaign_type);
CREATE INDEX IF NOT EXISTS idx_ai2027_engagement_run_patient
    ON ai2027.patient_engagement_run (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.trial_match (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    trial_code VARCHAR(60) NOT NULL,
    criteria_summary TEXT,
    match_score NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'SUGGESTED' CHECK (status IN ('SUGGESTED', 'ENROLLED', 'REJECTED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_trial_match_hospital
    ON ai2027.trial_match (hospital_id, status, trial_code);
CREATE INDEX IF NOT EXISTS idx_ai2027_trial_match_patient
    ON ai2027.trial_match (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ai2027.imaging_ai_route (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    study_uid VARCHAR(120),
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    model_code VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'ROUTED', 'REPORTED')),
    routed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai2027_imaging_route_hospital
    ON ai2027.imaging_ai_route (hospital_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_ai2027_imaging_route_patient
    ON ai2027.imaging_ai_route (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'ai2027', 'read', 'ai', 'Read AI 2027 ambient sessions, copilot queries, handovers, triage, sepsis, letters, engagement, trial matches and imaging routes'),
    (gen_random_uuid(), 'ai2027', 'write', 'ai', 'Create AI 2027 clinical and automation records'),
    (gen_random_uuid(), 'ai2027', 'approve', 'ai', 'Attest, approve, review and escalate AI 2027 clinical suggestions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ai2027:read:ai'),
        ('SYSTEM_ADMIN', 'ai2027:write:ai'),
        ('SYSTEM_ADMIN', 'ai2027:approve:ai'),
        ('HOSPITAL_ADMIN', 'ai2027:read:ai'),
        ('HOSPITAL_ADMIN', 'ai2027:write:ai'),
        ('HOSPITAL_ADMIN', 'ai2027:approve:ai'),
        ('DOCTOR', 'ai2027:read:ai'),
        ('DOCTOR', 'ai2027:write:ai'),
        ('DOCTOR', 'ai2027:approve:ai'),
        ('CMO', 'ai2027:read:ai'),
        ('CMO', 'ai2027:write:ai'),
        ('CMO', 'ai2027:approve:ai'),
        ('NURSE', 'ai2027:read:ai'),
        ('NURSE', 'ai2027:write:ai'),
        ('NURSE', 'ai2027:approve:ai'),
        ('QMS_OFFICER', 'ai2027:read:ai'),
        ('QMS_OFFICER', 'ai2027:write:ai'),
        ('DPO', 'ai2027:read:ai'),
        ('DPO', 'ai2027:write:ai')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
