-- V348: Specialty Clinics & Chronic Care module.
-- Schema specialtyops: specialty clinics, referrals, protocols, visits, chronic care plans and registries.
-- Additive and idempotent. Rollback note: drop schema specialtyops cascade and delete the specialtyops:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS specialtyops;

CREATE TABLE IF NOT EXISTS specialtyops.specialty_clinic (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    code             VARCHAR(60) NOT NULL,
    name             VARCHAR(200) NOT NULL,
    department       VARCHAR(120) NOT NULL,
    head_doctor      VARCHAR(160),
    room             VARCHAR(80),
    schedule_summary VARCHAR(200),
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_clinic_hospital_active
    ON specialtyops.specialty_clinic (hospital_id, active);
CREATE UNIQUE INDEX IF NOT EXISTS uq_specialtyops_clinic_hospital_code
    ON specialtyops.specialty_clinic (hospital_id, code);

CREATE TABLE IF NOT EXISTS specialtyops.specialty_referral (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    from_department VARCHAR(120),
    to_specialty    VARCHAR(120) NOT NULL,
    reason          TEXT,
    priority        VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status          VARCHAR(20) NOT NULL DEFAULT 'REFERRED',
    referred_by     UUID,
    referred_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_by     UUID,
    accepted_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_specialtyops_referral_status CHECK (status IN ('REFERRED', 'ACCEPTED', 'SCHEDULED', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_referral_hospital_status
    ON specialtyops.specialty_referral (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_specialtyops_referral_patient
    ON specialtyops.specialty_referral (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specialtyops.specialty_protocol (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL REFERENCES hospital_config.hospital(id),
    specialty_code VARCHAR(60) NOT NULL,
    protocol_code  VARCHAR(80) NOT NULL,
    title          VARCHAR(200) NOT NULL,
    protocol_version VARCHAR(40) NOT NULL,
    summary        TEXT,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    approved_by    UUID,
    approved_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_specialtyops_protocol_status CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED'))
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_protocol_hospital_status
    ON specialtyops.specialty_protocol (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_specialtyops_protocol_hospital_specialty
    ON specialtyops.specialty_protocol (hospital_id, specialty_code);

CREATE TABLE IF NOT EXISTS specialtyops.specialty_visit (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    clinic_id       UUID REFERENCES specialtyops.specialty_clinic(id),
    specialty_code  VARCHAR(60) NOT NULL,
    visit_date      DATE NOT NULL,
    chief_complaint TEXT,
    assessment      TEXT,
    plan            TEXT,
    follow_up_date  DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    doctor_id       UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_specialtyops_visit_status CHECK (status IN ('COMPLETED', 'FOLLOW_UP', 'REFERRED'))
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_visit_hospital_status
    ON specialtyops.specialty_visit (hospital_id, status, visit_date);
CREATE INDEX IF NOT EXISTS idx_specialtyops_visit_patient
    ON specialtyops.specialty_visit (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_specialtyops_visit_clinic
    ON specialtyops.specialty_visit (hospital_id, clinic_id);

CREATE TABLE IF NOT EXISTS specialtyops.chronic_care_plan (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    condition_name  VARCHAR(160) NOT NULL,
    goals           TEXT,
    medications     TEXT,
    monitoring_plan TEXT,
    next_review_date DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_specialtyops_care_plan_status CHECK (status IN ('ACTIVE', 'ON_HOLD', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_care_plan_hospital_status
    ON specialtyops.chronic_care_plan (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_specialtyops_care_plan_patient
    ON specialtyops.chronic_care_plan (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specialtyops.registry_entry (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    registry_code   VARCHAR(80) NOT NULL,
    specialty_code  VARCHAR(60),
    enrollment_date DATE NOT NULL,
    data_summary    TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'ENROLLED',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_specialtyops_registry_status CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_specialtyops_registry_hospital_status
    ON specialtyops.registry_entry (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_specialtyops_registry_hospital_code
    ON specialtyops.registry_entry (hospital_id, registry_code);
CREATE INDEX IF NOT EXISTS idx_specialtyops_registry_patient
    ON specialtyops.registry_entry (hospital_id, patient_id);

-- Seed common Indian specialty clinics for the demo hospital.
INSERT INTO specialtyops.specialty_clinic
    (hospital_id, code, name, department, head_doctor, room, schedule_summary, active)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'CARDIOLOGY', 'Cardiology Clinic', 'Cardiology', 'Dr. A. Deshmukh', 'OPD-101', 'Mon/Wed/Fri 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'NEUROLOGY', 'Neurology Clinic', 'Neurology', 'Dr. S. Iyer', 'OPD-102', 'Tue/Thu 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ORTHOPAEDICS', 'Orthopaedics Clinic', 'Orthopaedics', 'Dr. R. Patil', 'OPD-103', 'Mon-Sat 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ENT', 'ENT Clinic', 'ENT', 'Dr. M. Kulkarni', 'OPD-104', 'Mon/Wed/Fri 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'OPHTHALMOLOGY', 'Ophthalmology Clinic', 'Ophthalmology', 'Dr. P. Joshi', 'OPD-105', 'Tue/Thu/Sat 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'DENTAL', 'Dental Clinic', 'Dental', 'Dr. N. Shah', 'OPD-106', 'Mon-Sat 10:00-16:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'DERMATOLOGY', 'Dermatology Clinic', 'Dermatology', 'Dr. K. Rao', 'OPD-107', 'Wed/Fri 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'PSYCHIATRY', 'Psychiatry Clinic', 'Psychiatry', 'Dr. V. Menon', 'OPD-108', 'Mon/Thu 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'PULMONOLOGY', 'Pulmonology Clinic', 'Pulmonology', 'Dr. H. Sharma', 'OPD-109', 'Tue/Fri 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'GASTROENTEROLOGY', 'Gastroenterology Clinic', 'Gastroenterology', 'Dr. D. Bose', 'OPD-110', 'Mon/Wed 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'NEPHROLOGY', 'Nephrology Clinic', 'Nephrology', 'Dr. G. Nair', 'OPD-111', 'Tue/Thu 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'UROLOGY', 'Urology Clinic', 'Urology', 'Dr. T. Bhat', 'OPD-112', 'Wed/Fri 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ENDOCRINOLOGY', 'Endocrinology Clinic', 'Endocrinology', 'Dr. A. Krishnan', 'OPD-113', 'Mon/Thu 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'RHEUMATOLOGY', 'Rheumatology Clinic', 'Rheumatology', 'Dr. L. Fernandes', 'OPD-114', 'Tue/Fri 10:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ONCOLOGY', 'Oncology Clinic', 'Oncology', 'Dr. S. Banerjee', 'OPD-115', 'Mon-Sat 09:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'PAEDIATRICS', 'Paediatrics Clinic', 'Paediatrics', 'Dr. R. Chavan', 'OPD-116', 'Mon-Sat 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'OBSTETRICS_GYNAECOLOGY', 'Obstetrics & Gynaecology Clinic', 'Obstetrics & Gynaecology', 'Dr. S. Kulkarni', 'OPD-117', 'Mon-Sat 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'GENERAL_MEDICINE', 'General Medicine Clinic', 'General Medicine', 'Dr. P. Mehta', 'OPD-118', 'Mon-Sat 08:00-14:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'GENERAL_SURGERY', 'General Surgery Clinic', 'General Surgery', 'Dr. U. Gokhale', 'OPD-119', 'Mon-Sat 09:00-13:00', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'PALLIATIVE_CARE', 'Palliative Care Clinic', 'Palliative Care', 'Dr. M. D''Souza', 'OPD-120', 'Mon/Wed/Fri 10:00-14:00', TRUE)
ON CONFLICT DO NOTHING;

-- Permissions (domain:action:resource => specialtyops:read:case, specialtyops:write:case, specialtyops:manage:protocol).
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'specialtyops', 'read', 'case', 'Read specialty clinics, referrals, protocols, visits, care plans and registries'),
    (gen_random_uuid(), 'specialtyops', 'write', 'case', 'Manage specialty referrals, visits, care plans and registry entries'),
    (gen_random_uuid(), 'specialtyops', 'manage', 'protocol', 'Manage and approve specialty clinical protocols')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'specialtyops:read:case'),
        ('SYSTEM_ADMIN', 'specialtyops:write:case'),
        ('SYSTEM_ADMIN', 'specialtyops:manage:protocol'),
        ('HOSPITAL_ADMIN', 'specialtyops:read:case'),
        ('HOSPITAL_ADMIN', 'specialtyops:write:case'),
        ('HOSPITAL_ADMIN', 'specialtyops:manage:protocol'),
        ('DOCTOR', 'specialtyops:read:case'),
        ('DOCTOR', 'specialtyops:write:case'),
        ('DOCTOR', 'specialtyops:manage:protocol'),
        ('NURSE', 'specialtyops:read:case'),
        ('NURSE', 'specialtyops:write:case'),
        ('RECEPTIONIST', 'specialtyops:read:case'),
        ('RECEPTIONIST', 'specialtyops:write:case'),
        ('FRONT_DESK', 'specialtyops:read:case'),
        ('FRONT_DESK', 'specialtyops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

