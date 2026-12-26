-- V393: Patient Mobile App Backend - sessions, push tokens, biometric login, deep links,
-- consent capture, offline records, notifications and language preferences.
CREATE SCHEMA IF NOT EXISTS patientmobile;

CREATE TABLE IF NOT EXISTS patientmobile.mobile_app_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    device_id VARCHAR(120),
    platform VARCHAR(20) NOT NULL CHECK (platform IN ('ANDROID', 'IOS', 'WEB')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_session_hospital
    ON patientmobile.mobile_app_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_session_patient
    ON patientmobile.mobile_app_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.patient_push_token (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    platform VARCHAR(20) NOT NULL CHECK (platform IN ('ANDROID', 'IOS', 'WEB')),
    token_ref VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_push_hospital
    ON patientmobile.patient_push_token (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_push_patient
    ON patientmobile.patient_push_token (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.biometric_login (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    method VARCHAR(20) NOT NULL CHECK (method IN ('FINGERPRINT', 'FACE')),
    device_id VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'REVOKED')),
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_biometric_hospital
    ON patientmobile.biometric_login (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_biometric_patient
    ON patientmobile.biometric_login (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.mobile_deep_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    link_code VARCHAR(80) NOT NULL,
    target_path VARCHAR(240) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_deeplink_hospital
    ON patientmobile.mobile_deep_link (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_deeplink_code
    ON patientmobile.mobile_deep_link (hospital_id, link_code);

CREATE TABLE IF NOT EXISTS patientmobile.mobile_consent_capture (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    consent_type VARCHAR(80) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'CAPTURED' CHECK (status IN ('CAPTURED', 'VERIFIED')),
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_consent_hospital
    ON patientmobile.mobile_consent_capture (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_consent_patient
    ON patientmobile.mobile_consent_capture (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.mobile_offline_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    record_type VARCHAR(80) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SYNCED', 'FAILED')),
    synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_offline_hospital
    ON patientmobile.mobile_offline_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_offline_patient
    ON patientmobile.mobile_offline_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.mobile_notification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    title VARCHAR(200) NOT NULL,
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'FAILED')),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_notification_hospital
    ON patientmobile.mobile_notification (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_notification_patient
    ON patientmobile.mobile_notification (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientmobile.mobile_language_pref (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    locale_code VARCHAR(12) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientmobile_language_hospital
    ON patientmobile.mobile_language_pref (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientmobile_language_patient
    ON patientmobile.mobile_language_pref (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patientmobile', 'read', 'app', 'Read patient mobile sessions, push tokens, biometric logins, deep links, consent captures, offline records, notifications and language preferences'),
    (gen_random_uuid(), 'patientmobile', 'write', 'app', 'Manage patient mobile sessions, biometric logins, deep links, consent captures, offline records, notifications and language preferences'),
    (gen_random_uuid(), 'patientmobile', 'manage', 'push', 'Manage patient mobile push token registration and revocation')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patientmobile:read:app'),
        ('SYSTEM_ADMIN', 'patientmobile:write:app'),
        ('SYSTEM_ADMIN', 'patientmobile:manage:push'),
        ('HOSPITAL_ADMIN', 'patientmobile:read:app'),
        ('HOSPITAL_ADMIN', 'patientmobile:write:app'),
        ('HOSPITAL_ADMIN', 'patientmobile:manage:push'),
        ('RECEPTIONIST', 'patientmobile:read:app'),
        ('RECEPTIONIST', 'patientmobile:write:app'),
        ('RECEPTIONIST', 'patientmobile:manage:push'),
        ('FRONT_DESK', 'patientmobile:read:app'),
        ('FRONT_DESK', 'patientmobile:write:app'),
        ('FRONT_DESK', 'patientmobile:manage:push'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientmobile:read:app'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientmobile:write:app'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientmobile:manage:push'),
        ('DOCTOR', 'patientmobile:read:app'),
        ('DOCTOR', 'patientmobile:write:app'),
        ('DOCTOR', 'patientmobile:manage:push'),
        ('NURSE', 'patientmobile:read:app'),
        ('NURSE', 'patientmobile:write:app'),
        ('NURSE', 'patientmobile:manage:push'),
        ('DPO', 'patientmobile:read:app'),
        ('DPO', 'patientmobile:write:app'),
        ('DPO', 'patientmobile:manage:push')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
