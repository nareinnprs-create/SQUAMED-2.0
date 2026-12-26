-- V410: Telehealth Video, Telephony & Remote Monitoring (CLINICALTELE)
CREATE SCHEMA IF NOT EXISTS clinicaltele;

CREATE TABLE IF NOT EXISTS clinicaltele.video_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    doctor_id UUID,
    session_type VARCHAR(30) NOT NULL CHECK (session_type IN ('TELECONSULT', 'FOLLOW_UP', 'REMOTE_REVIEW')),
    room_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    scheduled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_video_session_hospital
    ON clinicaltele.video_session (hospital_id, status, scheduled_at DESC);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_video_session_patient
    ON clinicaltele.video_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicaltele.telephony_call (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    phone VARCHAR(30) NOT NULL,
    call_type VARCHAR(30) NOT NULL CHECK (call_type IN ('APPOINTMENT', 'REMINDER', 'RESULT', 'EMERGENCY')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    provider_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'CALLED', 'COMPLETED', 'FAILED')),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_call_hospital
    ON clinicaltele.telephony_call (hospital_id, status, call_type);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_call_patient
    ON clinicaltele.telephony_call (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicaltele.remote_monitoring_enrollment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    condition_name VARCHAR(160) NOT NULL,
    device_type VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED', 'ENDED')),
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_enrollment_hospital
    ON clinicaltele.remote_monitoring_enrollment (hospital_id, status, condition_name);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_enrollment_patient
    ON clinicaltele.remote_monitoring_enrollment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicaltele.remote_monitoring_reading (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    enrollment_id UUID REFERENCES clinicaltele.remote_monitoring_enrollment(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    metric_name VARCHAR(80) NOT NULL,
    metric_value NUMERIC(12, 3) NOT NULL,
    unit VARCHAR(30),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'FLAGGED', 'REVIEWED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_reading_hospital
    ON clinicaltele.remote_monitoring_reading (hospital_id, status, metric_name);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_reading_enrollment
    ON clinicaltele.remote_monitoring_reading (hospital_id, enrollment_id);

CREATE TABLE IF NOT EXISTS clinicaltele.video_recording (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    session_id UUID REFERENCES clinicaltele.video_session(id) ON DELETE SET NULL,
    recording_ref VARCHAR(200),
    consent_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'DELETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_recording_hospital
    ON clinicaltele.video_recording (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_recording_session
    ON clinicaltele.video_recording (hospital_id, session_id);

CREATE TABLE IF NOT EXISTS clinicaltele.call_callback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    call_id UUID REFERENCES clinicaltele.telephony_call(id) ON DELETE SET NULL,
    callback_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'RECEIVED', 'FAILED')),
    received_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_callback_hospital
    ON clinicaltele.call_callback (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_callback_call
    ON clinicaltele.call_callback (hospital_id, call_id);

CREATE TABLE IF NOT EXISTS clinicaltele.telehealth_consent (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    session_id UUID REFERENCES clinicaltele.video_session(id) ON DELETE SET NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'CAPTURED' CHECK (status IN ('CAPTURED', 'VERIFIED')),
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicaltele_consent_hospital
    ON clinicaltele.telehealth_consent (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicaltele_consent_session
    ON clinicaltele.telehealth_consent (hospital_id, session_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'clinicaltele', 'read', 'tele', 'Read telehealth video sessions, calls, remote monitoring, recordings, callbacks and consents'),
    (gen_random_uuid(), 'clinicaltele', 'write', 'tele', 'Create and update telehealth video sessions, calls, remote monitoring, recordings, callbacks and consents'),
    (gen_random_uuid(), 'clinicaltele', 'manage', 'session', 'Manage telehealth session lifecycle and consent')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clinicaltele:read:tele'),
        ('SYSTEM_ADMIN', 'clinicaltele:write:tele'),
        ('SYSTEM_ADMIN', 'clinicaltele:manage:session'),
        ('HOSPITAL_ADMIN', 'clinicaltele:read:tele'),
        ('HOSPITAL_ADMIN', 'clinicaltele:write:tele'),
        ('HOSPITAL_ADMIN', 'clinicaltele:manage:session'),
        ('DOCTOR', 'clinicaltele:read:tele'),
        ('DOCTOR', 'clinicaltele:write:tele'),
        ('DOCTOR', 'clinicaltele:manage:session'),
        ('NURSE', 'clinicaltele:read:tele'),
        ('NURSE', 'clinicaltele:write:tele'),
        ('NURSE', 'clinicaltele:manage:session'),
        ('RECEPTIONIST', 'clinicaltele:read:tele'),
        ('RECEPTIONIST', 'clinicaltele:write:tele'),
        ('FRONT_DESK', 'clinicaltele:read:tele'),
        ('FRONT_DESK', 'clinicaltele:write:tele'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicaltele:read:tele'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicaltele:write:tele')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
