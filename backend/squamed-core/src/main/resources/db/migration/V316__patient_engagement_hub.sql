-- V316: India Patient Engagement & Communication Hub (IND-21 / PAT-02 / PAT-07 / PAT-10)
-- Templates, campaigns, outbound messages, channel preferences and feedback.
CREATE SCHEMA IF NOT EXISTS patientengage;

CREATE TABLE IF NOT EXISTS patientengage.message_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_key VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('WHATSAPP', 'SMS', 'IVR', 'EMAIL')),
    category VARCHAR(30) NOT NULL CHECK (category IN ('APPOINTMENT', 'REMINDER', 'PAYMENT', 'REPORT', 'FEEDBACK', 'EDUCATION')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    dlt_template_id VARCHAR(80),
    body TEXT NOT NULL,
    variables JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_patientengage_template UNIQUE (hospital_id, template_key, language_code)
);

CREATE INDEX IF NOT EXISTS idx_patientengage_template_hospital
    ON patientengage.message_template (hospital_id, channel, category);

CREATE TABLE IF NOT EXISTS patientengage.engagement_campaign (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    name VARCHAR(200) NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('WHATSAPP', 'SMS', 'IVR', 'EMAIL')),
    category VARCHAR(30) NOT NULL CHECK (category IN ('APPOINTMENT', 'REMINDER', 'PAYMENT', 'REPORT', 'FEEDBACK', 'EDUCATION')),
    template_key VARCHAR(80) NOT NULL,
    target_filter JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SCHEDULED', 'RUNNING', 'COMPLETED', 'CANCELLED')),
    scheduled_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    total_recipients INT NOT NULL DEFAULT 0,
    sent_count INT NOT NULL DEFAULT 0,
    failed_count INT NOT NULL DEFAULT 0,
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientengage_campaign_hospital
    ON patientengage.engagement_campaign (hospital_id, status);

CREATE TABLE IF NOT EXISTS patientengage.engagement_message (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    campaign_id UUID,
    patient_id UUID NOT NULL,
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('WHATSAPP', 'SMS', 'IVR', 'EMAIL')),
    recipient_address VARCHAR(200),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    template_key VARCHAR(80),
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'FAILED', 'DELIVERED', 'READ', 'OPTED_OUT')),
    provider_reference VARCHAR(120),
    scheduled_at TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    error_message VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientengage_message_hospital
    ON patientengage.engagement_message (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_patientengage_message_campaign
    ON patientengage.engagement_message (hospital_id, campaign_id);
CREATE INDEX IF NOT EXISTS idx_patientengage_message_patient
    ON patientengage.engagement_message (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientengage.patient_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    preferred_language VARCHAR(12) NOT NULL DEFAULT 'en',
    preferred_channel VARCHAR(20) NOT NULL DEFAULT 'WHATSAPP' CHECK (preferred_channel IN ('WHATSAPP', 'SMS', 'IVR', 'EMAIL')),
    whatsapp_opt_in BOOLEAN NOT NULL DEFAULT TRUE,
    sms_opt_in BOOLEAN NOT NULL DEFAULT TRUE,
    ivr_opt_in BOOLEAN NOT NULL DEFAULT TRUE,
    dnd BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_patientengage_preference UNIQUE (hospital_id, patient_id)
);

CREATE TABLE IF NOT EXISTS patientengage.feedback_response (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    encounter_id UUID,
    nps_score INT CHECK (nps_score IS NULL OR (nps_score BETWEEN 0 AND 10)),
    rating INT CHECK (rating IS NULL OR (rating BETWEEN 1 AND 5)),
    comments TEXT,
    category VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'ACKNOWLEDGED', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientengage_feedback_hospital
    ON patientengage.feedback_response (hospital_id, status, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patientengage', 'read', 'campaign', 'Read patient engagement templates, campaigns, messages and summary'),
    (gen_random_uuid(), 'patientengage', 'write', 'campaign', 'Create and manage templates, campaigns, preferences and feedback'),
    (gen_random_uuid(), 'patientengage', 'send', 'message', 'Send patient engagement messages and update delivery status'),
    (gen_random_uuid(), 'patientengage', 'read', 'feedback', 'Read patient feedback responses')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patientengage:read:campaign'),
        ('SYSTEM_ADMIN', 'patientengage:write:campaign'),
        ('SYSTEM_ADMIN', 'patientengage:send:message'),
        ('SYSTEM_ADMIN', 'patientengage:read:feedback'),
        ('HOSPITAL_ADMIN', 'patientengage:read:campaign'),
        ('HOSPITAL_ADMIN', 'patientengage:write:campaign'),
        ('HOSPITAL_ADMIN', 'patientengage:send:message'),
        ('HOSPITAL_ADMIN', 'patientengage:read:feedback'),
        ('RECEPTIONIST', 'patientengage:read:campaign'),
        ('RECEPTIONIST', 'patientengage:write:campaign'),
        ('RECEPTIONIST', 'patientengage:send:message'),
        ('RECEPTIONIST', 'patientengage:read:feedback'),
        ('FRONT_DESK', 'patientengage:read:campaign'),
        ('FRONT_DESK', 'patientengage:write:campaign'),
        ('FRONT_DESK', 'patientengage:send:message'),
        ('FRONT_DESK', 'patientengage:read:feedback'),
        ('CONTACT_CENTRE_AGENT', 'patientengage:read:campaign'),
        ('CONTACT_CENTRE_AGENT', 'patientengage:write:campaign'),
        ('CONTACT_CENTRE_AGENT', 'patientengage:send:message'),
        ('CONTACT_CENTRE_AGENT', 'patientengage:read:feedback'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientengage:read:campaign'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientengage:write:campaign'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientengage:send:message'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientengage:read:feedback'),
        ('CUSTOMER_CARE', 'patientengage:read:campaign'),
        ('CUSTOMER_CARE', 'patientengage:write:campaign'),
        ('CUSTOMER_CARE', 'patientengage:send:message'),
        ('CUSTOMER_CARE', 'patientengage:read:feedback'),
        ('DOCTOR', 'patientengage:read:campaign'),
        ('DOCTOR', 'patientengage:read:feedback')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
