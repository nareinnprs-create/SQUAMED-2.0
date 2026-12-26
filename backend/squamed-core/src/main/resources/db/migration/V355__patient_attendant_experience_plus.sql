-- V355: Patient & Attendant Experience Plus (patientplus)
-- Attendant passes, international desk cases, price transparency, queue wait
-- communication, patient education and home care requests.
CREATE SCHEMA IF NOT EXISTS patientplus;

CREATE TABLE IF NOT EXISTS patientplus.attendant_pass (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    attendant_name VARCHAR(160) NOT NULL,
    relation VARCHAR(60),
    phone VARCHAR(20),
    pass_code VARCHAR(60) NOT NULL,
    ward VARCHAR(120),
    valid_from TIMESTAMPTZ NOT NULL DEFAULT now(),
    valid_until TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'ACTIVE', 'EXPIRED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_pass_hospital
    ON patientplus.attendant_pass (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientplus_pass_patient
    ON patientplus.attendant_pass (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_patientplus_pass_code
    ON patientplus.attendant_pass (hospital_id, pass_code);

CREATE TABLE IF NOT EXISTS patientplus.international_desk_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_name VARCHAR(160) NOT NULL,
    country VARCHAR(80) NOT NULL,
    passport_no VARCHAR(40),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    service_requested VARCHAR(200),
    coordinator_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_intl_hospital
    ON patientplus.international_desk_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientplus_intl_country
    ON patientplus.international_desk_case (hospital_id, country);

CREATE TABLE IF NOT EXISTS patientplus.price_transparency_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_or_package VARCHAR(200) NOT NULL,
    category VARCHAR(80),
    indicative_price_inr NUMERIC(14, 2) NOT NULL CHECK (indicative_price_inr >= 0),
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'UNPUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_price_hospital
    ON patientplus.price_transparency_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientplus_price_category
    ON patientplus.price_transparency_item (hospital_id, category);

CREATE TABLE IF NOT EXISTS patientplus.queue_wait_communication (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    token_no VARCHAR(40),
    department VARCHAR(120) NOT NULL,
    estimated_wait_minutes INT NOT NULL CHECK (estimated_wait_minutes >= 0),
    channel VARCHAR(20) NOT NULL DEFAULT 'DISPLAY' CHECK (channel IN ('DISPLAY', 'SMS', 'WHATSAPP', 'APP', 'IVR')),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'NOTIFIED', 'CALLED', 'COMPLETED')),
    notified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_queue_hospital
    ON patientplus.queue_wait_communication (hospital_id, status, department);
CREATE INDEX IF NOT EXISTS idx_patientplus_queue_patient
    ON patientplus.queue_wait_communication (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientplus.patient_education_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    topic VARCHAR(200) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    channel VARCHAR(20) NOT NULL DEFAULT 'PORTAL' CHECK (channel IN ('PORTAL', 'SMS', 'WHATSAPP', 'EMAIL', 'PRINT')),
    status VARCHAR(20) NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'DELIVERED', 'ACKNOWLEDGED')),
    sent_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_education_hospital
    ON patientplus.patient_education_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientplus_education_patient
    ON patientplus.patient_education_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientplus.home_care_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    service_type VARCHAR(30) NOT NULL CHECK (service_type IN ('HOME_COLLECTION', 'HOME_CARE', 'MEDICINE_DELIVERY', 'AMBULANCE')),
    address TEXT,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'ASSIGNED', 'COMPLETED', 'CANCELLED')),
    assigned_to UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientplus_homecare_hospital
    ON patientplus.home_care_request (hospital_id, status, service_type);
CREATE INDEX IF NOT EXISTS idx_patientplus_homecare_patient
    ON patientplus.home_care_request (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patientplus', 'read', 'case', 'Read patient plus attendant passes, international desk, price transparency, queue waits, education and home care'),
    (gen_random_uuid(), 'patientplus', 'write', 'case', 'Manage patient plus attendant passes, international desk, price transparency, queue waits, education and home care'),
    (gen_random_uuid(), 'patientplus', 'manage', 'desk', 'Manage international desk and home care coordination')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patientplus:read:case'),
        ('SYSTEM_ADMIN', 'patientplus:write:case'),
        ('SYSTEM_ADMIN', 'patientplus:manage:desk'),
        ('HOSPITAL_ADMIN', 'patientplus:read:case'),
        ('HOSPITAL_ADMIN', 'patientplus:write:case'),
        ('HOSPITAL_ADMIN', 'patientplus:manage:desk'),
        ('RECEPTIONIST', 'patientplus:read:case'),
        ('RECEPTIONIST', 'patientplus:write:case'),
        ('RECEPTIONIST', 'patientplus:manage:desk'),
        ('FRONT_DESK', 'patientplus:read:case'),
        ('FRONT_DESK', 'patientplus:write:case'),
        ('FRONT_DESK', 'patientplus:manage:desk'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientplus:manage:desk'),
        ('DOCTOR', 'patientplus:read:case'),
        ('DOCTOR', 'patientplus:write:case'),
        ('DOCTOR', 'patientplus:manage:desk'),
        ('NURSE', 'patientplus:read:case'),
        ('NURSE', 'patientplus:write:case'),
        ('NURSE', 'patientplus:manage:desk'),
        ('DPO', 'patientplus:read:case'),
        ('DPO', 'patientplus:write:case'),
        ('DPO', 'patientplus:manage:desk')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
