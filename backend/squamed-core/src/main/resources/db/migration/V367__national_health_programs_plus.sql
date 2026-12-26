-- V367: National Health Programs Plus (programsplus)
-- HIV/ICTC, vector-borne, rabies, hepatitis, STI, AEFI, NPPCD, rare disease,
-- HWC visits, Nikshay submissions, Tele-MANAS follow-ups and outbreak alerts.
CREATE SCHEMA IF NOT EXISTS programsplus;

CREATE TABLE IF NOT EXISTS programsplus.hiv_ictc_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    test_type VARCHAR(60) NOT NULL,
    result VARCHAR(20) NOT NULL CHECK (result IN ('REACTIVE', 'NON_REACTIVE')),
    linkage_status VARCHAR(40),
    status VARCHAR(30) NOT NULL DEFAULT 'TESTED' CHECK (status IN ('TESTED', 'REACTIVE', 'LINKED_TO_CARE', 'NON_REACTIVE')),
    tested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_hiv_hospital
    ON programsplus.hiv_ictc_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_programsplus_hiv_patient
    ON programsplus.hiv_ictc_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.vector_borne_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    disease VARCHAR(30) NOT NULL CHECK (disease IN ('MALARIA', 'DENGUE', 'CHIKUNGUNYA', 'SCRUB_TYPHUS', 'LEPTOSPIROSIS')),
    confirmation VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'SUSPECTED' CHECK (status IN ('SUSPECTED', 'CONFIRMED', 'TREATED', 'REPORTED')),
    reported_to_idsp BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_vector_hospital
    ON programsplus.vector_borne_case (hospital_id, status, disease);
CREATE INDEX IF NOT EXISTS idx_programsplus_vector_patient
    ON programsplus.vector_borne_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.rabies_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    exposure_category VARCHAR(20) NOT NULL,
    asv_given BOOLEAN NOT NULL DEFAULT FALSE,
    arv_given BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'TREATING' CHECK (status IN ('TREATING', 'COMPLETED', 'REFERRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_rabies_hospital
    ON programsplus.rabies_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_programsplus_rabies_patient
    ON programsplus.rabies_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.hepatitis_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    hepatitis_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('CONFIRMED', 'TREATED', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_hepatitis_hospital
    ON programsplus.hepatitis_case (hospital_id, status, hepatitis_type);
CREATE INDEX IF NOT EXISTS idx_programsplus_hepatitis_patient
    ON programsplus.hepatitis_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.sti_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    syndrome VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'TREATED' CHECK (status IN ('TREATED', 'FOLLOW_UP', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_sti_hospital
    ON programsplus.sti_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_programsplus_sti_patient
    ON programsplus.sti_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.aefi_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    vaccine_code VARCHAR(40) NOT NULL,
    reaction TEXT,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REPORTED' CHECK (status IN ('REPORTED', 'UNDER_REVIEW', 'CLOSED')),
    reviewed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_aefi_hospital
    ON programsplus.aefi_record (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_programsplus_aefi_patient
    ON programsplus.aefi_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.nppcd_screening (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    hearing_screening VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'SCREENED' CHECK (status IN ('SCREENED', 'REFERRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_nppcd_hospital
    ON programsplus.nppcd_screening (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_programsplus_nppcd_patient
    ON programsplus.nppcd_screening (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.rare_disease_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    disease_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_rare_hospital
    ON programsplus.rare_disease_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_programsplus_rare_patient
    ON programsplus.rare_disease_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.hwc_visit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    hwc_code VARCHAR(60) NOT NULL,
    services TEXT,
    visit_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'REFERRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_hwc_hospital
    ON programsplus.hwc_visit (hospital_id, status, visit_date);
CREATE INDEX IF NOT EXISTS idx_programsplus_hwc_patient
    ON programsplus.hwc_visit (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.nikshay_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    nikshay_ref VARCHAR(80),
    period VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUBMITTED', 'ACCEPTED', 'REJECTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_nikshay_hospital
    ON programsplus.nikshay_submission (hospital_id, status, period);
CREATE INDEX IF NOT EXISTS idx_programsplus_nikshay_patient
    ON programsplus.nikshay_submission (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.telemanas_followup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    contact_date DATE NOT NULL,
    outcome VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'CONTACTED', 'COMPLETED', 'LOST')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_telemanas_hospital
    ON programsplus.telemanas_followup (hospital_id, status, contact_date);
CREATE INDEX IF NOT EXISTS idx_programsplus_telemanas_patient
    ON programsplus.telemanas_followup (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS programsplus.outbreak_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    disease VARCHAR(80) NOT NULL,
    location VARCHAR(160),
    cases_count INT NOT NULL CHECK (cases_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CONTAINED', 'CLOSED')),
    reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_programsplus_outbreak_hospital
    ON programsplus.outbreak_alert (hospital_id, status, disease);
CREATE INDEX IF NOT EXISTS idx_programsplus_outbreak_reported
    ON programsplus.outbreak_alert (hospital_id, reported_at);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'programsplus', 'read', 'case', 'Read national health program cases, screenings, submissions, follow-ups and outbreak alerts'),
    (gen_random_uuid(), 'programsplus', 'write', 'case', 'Manage national health program cases, screenings, submissions and follow-ups'),
    (gen_random_uuid(), 'programsplus', 'manage', 'reporting', 'Manage IDSP, AEFI and outbreak reporting')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'programsplus:read:case'),
        ('SYSTEM_ADMIN', 'programsplus:write:case'),
        ('SYSTEM_ADMIN', 'programsplus:manage:reporting'),
        ('HOSPITAL_ADMIN', 'programsplus:read:case'),
        ('HOSPITAL_ADMIN', 'programsplus:write:case'),
        ('HOSPITAL_ADMIN', 'programsplus:manage:reporting'),
        ('RECEPTIONIST', 'programsplus:read:case'),
        ('RECEPTIONIST', 'programsplus:write:case'),
        ('RECEPTIONIST', 'programsplus:manage:reporting'),
        ('FRONT_DESK', 'programsplus:read:case'),
        ('FRONT_DESK', 'programsplus:write:case'),
        ('FRONT_DESK', 'programsplus:manage:reporting'),
        ('PATIENT_EXPERIENCE_OFFICER', 'programsplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'programsplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'programsplus:manage:reporting'),
        ('DOCTOR', 'programsplus:read:case'),
        ('DOCTOR', 'programsplus:write:case'),
        ('DOCTOR', 'programsplus:manage:reporting'),
        ('NURSE', 'programsplus:read:case'),
        ('NURSE', 'programsplus:write:case'),
        ('NURSE', 'programsplus:manage:reporting'),
        ('DPO', 'programsplus:read:case'),
        ('DPO', 'programsplus:write:case'),
        ('DPO', 'programsplus:manage:reporting')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
