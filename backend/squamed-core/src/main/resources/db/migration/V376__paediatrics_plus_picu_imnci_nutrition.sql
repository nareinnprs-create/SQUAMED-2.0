-- V376: Paediatrics Plus - PICU, IMNCI, SAM/MAM, ORS-zinc, Vitamin A/deworming,
-- UIP immunization, AEFI, growth monitoring, paediatric dose orders and school screening.
CREATE SCHEMA IF NOT EXISTS paedplus;

CREATE TABLE IF NOT EXISTS paedplus.picu_admission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    weight_kg NUMERIC(5, 2),
    picu_level VARCHAR(10) NOT NULL CHECK (picu_level IN ('PICU', 'HDU', 'NICU')),
    status VARCHAR(20) NOT NULL DEFAULT 'ADMITTED' CHECK (status IN ('ADMITTED', 'DISCHARGED', 'TRANSFERRED')),
    admitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    discharged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_picu_hospital
    ON paedplus.picu_admission (hospital_id, status, picu_level);
CREATE INDEX IF NOT EXISTS idx_paedplus_picu_patient
    ON paedplus.picu_admission (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.imnci_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    age_months INT NOT NULL CHECK (age_months >= 0),
    danger_signs TEXT,
    classification VARCHAR(160),
    treatment TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'REFERRED')),
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_imnci_hospital
    ON paedplus.imnci_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_paedplus_imnci_patient
    ON paedplus.imnci_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.sam_mam_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    weight_for_height VARCHAR(80),
    grade VARCHAR(10) NOT NULL CHECK (grade IN ('SAM', 'MAM')),
    appetite_test VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'DISCHARGED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_sam_hospital
    ON paedplus.sam_mam_case (hospital_id, status, grade);
CREATE INDEX IF NOT EXISTS idx_paedplus_sam_patient
    ON paedplus.sam_mam_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.ors_zinc_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    dehydration VARCHAR(80),
    ors_given BOOLEAN NOT NULL DEFAULT TRUE,
    zinc_given BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'GIVEN' CHECK (status IN ('GIVEN', 'REFERRED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_ors_hospital
    ON paedplus.ors_zinc_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_paedplus_ors_patient
    ON paedplus.ors_zinc_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.vitamin_a_deworming (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    dose_type VARCHAR(20) NOT NULL CHECK (dose_type IN ('VITAMIN_A', 'ALBENDAZOLE')),
    dose VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'ADMINISTERED')),
    administered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_vita_hospital
    ON paedplus.vitamin_a_deworming (hospital_id, status, dose_type);
CREATE INDEX IF NOT EXISTS idx_paedplus_vita_patient
    ON paedplus.vitamin_a_deworming (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.uip_schedule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    vaccine_code VARCHAR(60) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'ADMINISTERED', 'MISSED')),
    administered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_uip_hospital
    ON paedplus.uip_schedule (hospital_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_paedplus_uip_patient
    ON paedplus.uip_schedule (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.aefi_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    vaccine_code VARCHAR(60) NOT NULL,
    reaction TEXT,
    severity VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REPORTED' CHECK (status IN ('REPORTED', 'UNDER_REVIEW', 'CLOSED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_aefi_hospital
    ON paedplus.aefi_report (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_paedplus_aefi_patient
    ON paedplus.aefi_report (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.growth_measurement (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    age_months INT NOT NULL CHECK (age_months >= 0),
    weight_kg NUMERIC(5, 2) NOT NULL CHECK (weight_kg > 0),
    height_cm NUMERIC(5, 2),
    muac_cm NUMERIC(4, 1),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_growth_hospital
    ON paedplus.growth_measurement (hospital_id, status, recorded_at);
CREATE INDEX IF NOT EXISTS idx_paedplus_growth_patient
    ON paedplus.growth_measurement (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.paediatric_dose_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_name VARCHAR(200) NOT NULL,
    weight_kg NUMERIC(5, 2) NOT NULL CHECK (weight_kg > 0),
    calculated_dose VARCHAR(120),
    max_dose VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'CHECKED' CHECK (status IN ('CHECKED', 'OVERRIDDEN')),
    checked_by UUID,
    checked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_dose_hospital
    ON paedplus.paediatric_dose_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_paedplus_dose_patient
    ON paedplus.paediatric_dose_order (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS paedplus.school_health_screening (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    school_name VARCHAR(200),
    screening_type VARCHAR(80) NOT NULL,
    result VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'SCREENED' CHECK (status IN ('SCREENED', 'REFERRED')),
    screened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paedplus_school_hospital
    ON paedplus.school_health_screening (hospital_id, status, screening_type);
CREATE INDEX IF NOT EXISTS idx_paedplus_school_patient
    ON paedplus.school_health_screening (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'paedplus', 'read', 'case', 'Read paediatrics plus PICU, IMNCI, nutrition, ORS-zinc, vitamin A, UIP, AEFI, growth, dose orders and school screening records'),
    (gen_random_uuid(), 'paedplus', 'write', 'case', 'Manage paediatrics plus PICU, IMNCI, nutrition, ORS-zinc, vitamin A, AEFI, growth, dose orders and school screening records'),
    (gen_random_uuid(), 'paedplus', 'manage', 'uip', 'Manage UIP immunization schedules, administration and missed doses')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'paedplus:read:case'),
        ('SYSTEM_ADMIN', 'paedplus:write:case'),
        ('SYSTEM_ADMIN', 'paedplus:manage:uip'),
        ('HOSPITAL_ADMIN', 'paedplus:read:case'),
        ('HOSPITAL_ADMIN', 'paedplus:write:case'),
        ('HOSPITAL_ADMIN', 'paedplus:manage:uip'),
        ('RECEPTIONIST', 'paedplus:read:case'),
        ('RECEPTIONIST', 'paedplus:write:case'),
        ('RECEPTIONIST', 'paedplus:manage:uip'),
        ('FRONT_DESK', 'paedplus:read:case'),
        ('FRONT_DESK', 'paedplus:write:case'),
        ('FRONT_DESK', 'paedplus:manage:uip'),
        ('PATIENT_EXPERIENCE_OFFICER', 'paedplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'paedplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'paedplus:manage:uip'),
        ('DOCTOR', 'paedplus:read:case'),
        ('DOCTOR', 'paedplus:write:case'),
        ('DOCTOR', 'paedplus:manage:uip'),
        ('NURSE', 'paedplus:read:case'),
        ('NURSE', 'paedplus:write:case'),
        ('NURSE', 'paedplus:manage:uip'),
        ('DPO', 'paedplus:read:case'),
        ('DPO', 'paedplus:write:case'),
        ('DPO', 'paedplus:manage:uip')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
