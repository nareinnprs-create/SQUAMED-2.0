-- V380: Patient Engagement Plus - ABHA, WhatsApp/IVR, UPI, Pass Gate, Education, Queue, Feedback, Home Care
CREATE SCHEMA IF NOT EXISTS patengplus;

CREATE TABLE IF NOT EXISTS patengplus.abha_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    abha_address VARCHAR(100),
    session_type VARCHAR(20) NOT NULL CHECK (session_type IN ('LOGIN', 'LINK', 'CONSENT')),
    status VARCHAR(20) NOT NULL DEFAULT 'INITIATED' CHECK (status IN ('INITIATED', 'LINKED', 'FAILED')),
    initiated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_abha_hospital
    ON patengplus.abha_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_abha_patient
    ON patengplus.abha_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.whatsapp_message (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    phone VARCHAR(20) NOT NULL,
    template_code VARCHAR(80),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'DELIVERED', 'FAILED')),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_whatsapp_hospital
    ON patengplus.whatsapp_message (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_whatsapp_patient
    ON patengplus.whatsapp_message (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.ivr_call (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    phone VARCHAR(20) NOT NULL,
    call_type VARCHAR(20) NOT NULL CHECK (call_type IN ('APPOINTMENT', 'REMINDER', 'RESULT')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'CALLED', 'COMPLETED')),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_ivr_hospital
    ON patengplus.ivr_call (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_ivr_patient
    ON patengplus.ivr_call (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.upi_payment_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    invoice_ref VARCHAR(120),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    link_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'PAID', 'EXPIRED')),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_upi_hospital
    ON patengplus.upi_payment_link (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_upi_patient
    ON patengplus.upi_payment_link (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.pass_gate_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    pass_code VARCHAR(80) NOT NULL,
    gate VARCHAR(80) NOT NULL,
    scan_result VARCHAR(20) NOT NULL CHECK (scan_result IN ('ALLOWED', 'DENIED')),
    status VARCHAR(20) NOT NULL DEFAULT 'SCANNED',
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_gate_hospital
    ON patengplus.pass_gate_scan (hospital_id, scan_result);
CREATE INDEX IF NOT EXISTS idx_patengplus_gate_pass
    ON patengplus.pass_gate_scan (hospital_id, pass_code);

CREATE TABLE IF NOT EXISTS patengplus.education_content (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic VARCHAR(200) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_edu_content_hospital
    ON patengplus.education_content (hospital_id, status);

CREATE TABLE IF NOT EXISTS patengplus.education_delivery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    content_id UUID REFERENCES patengplus.education_content(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'DELIVERED', 'FAILED')),
    delivered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_edu_delivery_hospital
    ON patengplus.education_delivery (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_edu_delivery_patient
    ON patengplus.education_delivery (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.queue_wait_update (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    token_no VARCHAR(40),
    department VARCHAR(120) NOT NULL,
    estimated_wait_minutes INT NOT NULL CHECK (estimated_wait_minutes >= 0),
    channel VARCHAR(20) NOT NULL DEFAULT 'DISPLAY',
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'NOTIFIED', 'CALLED', 'COMPLETED')),
    notified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_queue_hospital
    ON patengplus.queue_wait_update (hospital_id, status, department);
CREATE INDEX IF NOT EXISTS idx_patengplus_queue_patient
    ON patengplus.queue_wait_update (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.feedback_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comments TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_feedback_hospital
    ON patengplus.feedback_entry (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_feedback_patient
    ON patengplus.feedback_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patengplus.home_care_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    service_type VARCHAR(120) NOT NULL,
    address TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'ASSIGNED', 'COMPLETED', 'CANCELLED')),
    assigned_to UUID,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patengplus_homecare_hospital
    ON patengplus.home_care_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patengplus_homecare_patient
    ON patengplus.home_care_order (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patengplus', 'read', 'case', 'Read patient engagement ABHA sessions, WhatsApp/IVR outreach, UPI links, gate scans, education, queue, feedback and home care'),
    (gen_random_uuid(), 'patengplus', 'write', 'case', 'Manage patient engagement ABHA sessions, WhatsApp/IVR outreach, UPI links, education, queue, feedback and home care'),
    (gen_random_uuid(), 'patengplus', 'manage', 'gate', 'Manage pass gate scans and access decisions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patengplus:read:case'),
        ('SYSTEM_ADMIN', 'patengplus:write:case'),
        ('SYSTEM_ADMIN', 'patengplus:manage:gate'),
        ('HOSPITAL_ADMIN', 'patengplus:read:case'),
        ('HOSPITAL_ADMIN', 'patengplus:write:case'),
        ('HOSPITAL_ADMIN', 'patengplus:manage:gate'),
        ('RECEPTIONIST', 'patengplus:read:case'),
        ('RECEPTIONIST', 'patengplus:write:case'),
        ('RECEPTIONIST', 'patengplus:manage:gate'),
        ('FRONT_DESK', 'patengplus:read:case'),
        ('FRONT_DESK', 'patengplus:write:case'),
        ('FRONT_DESK', 'patengplus:manage:gate'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patengplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patengplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patengplus:manage:gate'),
        ('DOCTOR', 'patengplus:read:case'),
        ('DOCTOR', 'patengplus:write:case'),
        ('DOCTOR', 'patengplus:manage:gate'),
        ('NURSE', 'patengplus:read:case'),
        ('NURSE', 'patengplus:write:case'),
        ('NURSE', 'patengplus:manage:gate'),
        ('DPO', 'patengplus:read:case'),
        ('DPO', 'patengplus:write:case'),
        ('DPO', 'patengplus:manage:gate')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
