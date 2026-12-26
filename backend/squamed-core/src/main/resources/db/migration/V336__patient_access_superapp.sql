-- V336: India Patient Access & Super-App (PAT-01/02/03/04/05/06/09/11/12/IND-21)
-- ABHA links, patient appointments, UPI payments, caregiver access, grievances,
-- document access and consent/language preferences.
CREATE SCHEMA IF NOT EXISTS patientaccess;

CREATE TABLE IF NOT EXISTS patientaccess.abha_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    abha_number VARCHAR(20) NOT NULL,
    abha_address VARCHAR(100),
    link_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (link_status IN ('LINKED', 'UNLINKED', 'PENDING', 'FAILED')),
    verified_at TIMESTAMPTZ,
    linked_at TIMESTAMPTZ,
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_abha_hospital
    ON patientaccess.abha_link (hospital_id, link_status);
CREATE INDEX IF NOT EXISTS idx_patientaccess_abha_patient
    ON patientaccess.abha_link (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.patient_appointment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    department VARCHAR(120) NOT NULL,
    doctor_name VARCHAR(160),
    appointment_date DATE NOT NULL,
    slot VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'CONFIRMED', 'CANCELLED', 'COMPLETED')),
    source VARCHAR(20) NOT NULL DEFAULT 'APP' CHECK (source IN ('APP', 'WHATSAPP', 'IVR', 'CALL_CENTRE')),
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_appointment_hospital
    ON patientaccess.patient_appointment (hospital_id, status, appointment_date);
CREATE INDEX IF NOT EXISTS idx_patientaccess_appointment_patient
    ON patientaccess.patient_appointment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.patient_payment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    invoice_id UUID,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    method VARCHAR(20) NOT NULL CHECK (method IN ('UPI', 'CARD', 'NETBANKING', 'CASH')),
    upi_intent_reference VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')),
    paid_at TIMESTAMPTZ,
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_payment_hospital
    ON patientaccess.patient_payment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientaccess_payment_patient
    ON patientaccess.patient_payment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.caregiver_access (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    caregiver_name VARCHAR(160) NOT NULL,
    relation VARCHAR(60) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    access_level VARCHAR(20) NOT NULL DEFAULT 'VIEW' CHECK (access_level IN ('VIEW', 'PAY', 'BOOK')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'REVOKED')),
    consent_recorded BOOLEAN NOT NULL DEFAULT FALSE,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at TIMESTAMPTZ,
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_caregiver_hospital
    ON patientaccess.caregiver_access (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patientaccess_caregiver_patient
    ON patientaccess.caregiver_access (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.patient_grievance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    category VARCHAR(20) NOT NULL CHECK (category IN ('CLINICAL', 'BILLING', 'INFRA', 'STAFF', 'OTHER')),
    subject VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    assigned_to UUID,
    resolved_at TIMESTAMPTZ,
    resolution_notes VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_grievance_hospital
    ON patientaccess.patient_grievance (hospital_id, status, category);
CREATE INDEX IF NOT EXISTS idx_patientaccess_grievance_patient
    ON patientaccess.patient_grievance (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.patient_document_access (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    document_type VARCHAR(20) NOT NULL CHECK (document_type IN ('DISCHARGE', 'REPORT', 'BILL', 'CONSENT', 'CERTIFICATE')),
    document_reference VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('AVAILABLE', 'REQUESTED', 'DELIVERED', 'EXPIRED')),
    requested_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    notes VARCHAR(600),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_document_hospital
    ON patientaccess.patient_document_access (hospital_id, status, document_type);
CREATE INDEX IF NOT EXISTS idx_patientaccess_document_patient
    ON patientaccess.patient_document_access (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patientaccess.patient_consent_pref (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    channel_pref VARCHAR(20) NOT NULL DEFAULT 'WHATSAPP' CHECK (channel_pref IN ('WHATSAPP', 'SMS', 'IVR', 'APP')),
    data_sharing_consent BOOLEAN NOT NULL DEFAULT FALSE,
    marketing_consent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_patientaccess_consent_pref UNIQUE (hospital_id, patient_id)
);

CREATE INDEX IF NOT EXISTS idx_patientaccess_consent_pref_hospital
    ON patientaccess.patient_consent_pref (hospital_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patientaccess', 'read', 'case', 'Read patient access ABHA, appointments, payments, caregivers, grievances, documents and preferences'),
    (gen_random_uuid(), 'patientaccess', 'write', 'case', 'Manage patient access ABHA links, appointments, payments, caregivers, documents and preferences'),
    (gen_random_uuid(), 'patientaccess', 'manage', 'grievance', 'Manage and resolve patient grievances')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patientaccess:read:case'),
        ('SYSTEM_ADMIN', 'patientaccess:write:case'),
        ('SYSTEM_ADMIN', 'patientaccess:manage:grievance'),
        ('HOSPITAL_ADMIN', 'patientaccess:read:case'),
        ('HOSPITAL_ADMIN', 'patientaccess:write:case'),
        ('HOSPITAL_ADMIN', 'patientaccess:manage:grievance'),
        ('RECEPTIONIST', 'patientaccess:read:case'),
        ('RECEPTIONIST', 'patientaccess:write:case'),
        ('RECEPTIONIST', 'patientaccess:manage:grievance'),
        ('FRONT_DESK', 'patientaccess:read:case'),
        ('FRONT_DESK', 'patientaccess:write:case'),
        ('FRONT_DESK', 'patientaccess:manage:grievance'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientaccess:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientaccess:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patientaccess:manage:grievance'),
        ('DOCTOR', 'patientaccess:read:case'),
        ('DOCTOR', 'patientaccess:write:case'),
        ('DOCTOR', 'patientaccess:manage:grievance'),
        ('NURSE', 'patientaccess:read:case'),
        ('NURSE', 'patientaccess:write:case'),
        ('NURSE', 'patientaccess:manage:grievance'),
        ('DPO', 'patientaccess:read:case'),
        ('DPO', 'patientaccess:write:case'),
        ('DPO', 'patientaccess:manage:grievance')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
