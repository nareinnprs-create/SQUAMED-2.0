-- V308: India public health & national programs (IND-01/IND-02/IND-03).
-- Notifiable disease register, outbreak alerts and national program enrollments.
-- Additive and idempotent. Rollback note: drop schema publichealth and delete the added permissions/grants.

CREATE SCHEMA IF NOT EXISTS publichealth;

CREATE TABLE IF NOT EXISTS publichealth.notifiable_disease_master (
    code        VARCHAR(60) PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    category    VARCHAR(80),
    authority   VARCHAR(200),
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

INSERT INTO publichealth.notifiable_disease_master (code, name, category, authority, is_active, sort_order)
VALUES
    ('DENGUE', 'Dengue', 'VECTOR_BORNE', 'IDSP / NVBDCP', TRUE, 1),
    ('MALARIA', 'Malaria', 'VECTOR_BORNE', 'IDSP / NVBDCP', TRUE, 2),
    ('CHOLERA', 'Cholera', 'WATER_BORNE', 'IDSP / State Health', TRUE, 3),
    ('TYPHOID', 'Typhoid Fever', 'WATER_BORNE', 'IDSP / State Health', TRUE, 4),
    ('MEASLES', 'Measles', 'VACCINE_PREVENTABLE', 'IDSP / UIP', TRUE, 5),
    ('DIPHTHERIA', 'Diphtheria', 'VACCINE_PREVENTABLE', 'IDSP / UIP', TRUE, 6),
    ('PERTUSSIS', 'Pertussis', 'VACCINE_PREVENTABLE', 'IDSP / UIP', TRUE, 7),
    ('TETANUS', 'Tetanus', 'VACCINE_PREVENTABLE', 'IDSP / UIP', TRUE, 8),
    ('POLIO', 'Poliomyelitis', 'VACCINE_PREVENTABLE', 'IDSP / UIP', TRUE, 9),
    ('RABIES', 'Rabies', 'ZOONOTIC', 'IDSP / State Health', TRUE, 10),
    ('H1N1', 'H1N1 Influenza', 'RESPIRATORY', 'IDSP / NCDC', TRUE, 11),
    ('COVID19', 'COVID-19', 'RESPIRATORY', 'IDSP / NCDC', TRUE, 12),
    ('TB', 'Tuberculosis', 'NOTIFIABLE_INFECTION', 'NTEP / RNTCP', TRUE, 13),
    ('HIV', 'HIV Infection', 'BLOOD_BORNE', 'NACO / HIV_ICTC', TRUE, 14),
    ('LEPTOSPIROSIS', 'Leptospirosis', 'ZOONOTIC', 'IDSP / State Health', TRUE, 15),
    ('SCRUB_TYPHUS', 'Scrub Typhus', 'ZOONOTIC', 'IDSP / State Health', TRUE, 16),
    ('CHIKUNGUNYA', 'Chikungunya', 'VECTOR_BORNE', 'IDSP / NVBDCP', TRUE, 17),
    ('FOOD_POISONING', 'Food Poisoning', 'WATER_BORNE', 'IDSP / Food Safety', TRUE, 18),
    ('AES', 'Acute Encephalitis Syndrome', 'VECTOR_BORNE', 'IDSP / State Health', TRUE, 19),
    ('SNAKE_BITE', 'Snake Bite', 'ENVENOMATION', 'IDSP / State Health', TRUE, 20),
    ('MATERNAL_DEATH', 'Maternal Death', 'MATERNAL', 'IDSP / Maternal Health', TRUE, 21),
    ('NEONATAL_DEATH', 'Neonatal Death', 'NEONATAL', 'IDSP / Child Health', TRUE, 22)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS publichealth.notifiable_case (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    encounter_id        UUID,
    disease_code        VARCHAR(60) NOT NULL,
    disease_name        VARCHAR(200) NOT NULL,
    severity            VARCHAR(40),
    status              VARCHAR(30) NOT NULL DEFAULT 'REPORTED',
    notification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    notified_at         TIMESTAMPTZ,
    authority           VARCHAR(200),
    idsp_reference      VARCHAR(120),
    ihihp_reference     VARCHAR(120),
    outcome             VARCHAR(200),
    notes               TEXT,
    reported_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_notifiable_case_hospital ON publichealth.notifiable_case (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifiable_case_disease ON publichealth.notifiable_case (hospital_id, disease_code, status);

CREATE TABLE IF NOT EXISTS publichealth.outbreak_alert (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    disease_code    VARCHAR(60) NOT NULL,
    title           VARCHAR(200) NOT NULL,
    area            VARCHAR(200),
    cases_count     INTEGER NOT NULL DEFAULT 0,
    status          VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    detected_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at       TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_outbreak_alert_hospital ON publichealth.outbreak_alert (hospital_id, detected_at DESC);

CREATE TABLE IF NOT EXISTS publichealth.national_program_master (
    code        VARCHAR(60) PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    authority   VARCHAR(200),
    description TEXT,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

INSERT INTO publichealth.national_program_master (code, name, authority, description, is_active, sort_order)
VALUES
    ('NTEP', 'National Tuberculosis Elimination Programme', 'MoHFW / NTEP', 'TB notification, DOTS treatment, Nikshay reporting and outcome tracking.', TRUE, 1),
    ('HIV_ICTC', 'HIV Integrated Counselling and Testing Centre', 'NACO', 'HIV counselling, testing, referral and antiretroviral therapy linkage.', TRUE, 2),
    ('NP_NCD', 'National Programme for Prevention and Control of Non-Communicable Diseases', 'MoHFW / NP-NCD', 'Population screening and follow-up for diabetes, hypertension and cancers.', TRUE, 3),
    ('NPPCD', 'National Programme for Prevention and Control of Deafness', 'MoHFW / NPPCD', 'Screening, treatment and rehabilitation for hearing impairment.', TRUE, 4),
    ('NMHP_TELE_MANAS', 'National Mental Health Programme / Tele-MANAS', 'MoHFW / Tele-MANAS', 'Mental health counselling, teleconsultation and follow-up.', TRUE, 5),
    ('PMNDP_DIALYSIS', 'Pradhan Mantri National Dialysis Programme', 'MoHFW / PMNDP', 'Free dialysis services and session tracking for eligible patients.', TRUE, 6),
    ('SICKLE_CELL', 'National Sickle Cell Anaemia Elimination Mission', 'MoHFW / Sickle Cell Mission', 'Sickle cell screening, counselling and longitudinal care.', TRUE, 7),
    ('THALASSEMIA', 'Thalassemia Control Programme', 'MoHFW / State Health', 'Thalassemia screening, transfusion support and chelation follow-up.', TRUE, 8),
    ('RARE_DISEASE', 'National Rare Disease Policy', 'MoHFW / Rare Disease Registry', 'Rare disease registry, diagnosis support and treatment assistance.', TRUE, 9),
    ('UIP', 'Universal Immunization Programme', 'MoHFW / UIP', 'Routine immunization, cold chain and coverage monitoring.', TRUE, 10)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS publichealth.program_enrollment (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    program_code      VARCHAR(60) NOT NULL,
    program_name      VARCHAR(200) NOT NULL,
    enrollment_number VARCHAR(120),
    status            VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    start_date        DATE,
    next_review_date  DATE,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_program_enrollment_hospital ON publichealth.program_enrollment (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_program_enrollment_program ON publichealth.program_enrollment (hospital_id, program_code, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'publichealth', 'read', 'case', 'Read notifiable disease cases, outbreaks, programs and enrollments'),
    (gen_random_uuid(), 'publichealth', 'write', 'case', 'Report, notify and update notifiable disease cases and outbreaks'),
    (gen_random_uuid(), 'publichealth', 'manage', 'program', 'Enroll patients into national programs and update enrollment status')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'publichealth:read:case'),
        ('SYSTEM_ADMIN', 'publichealth:write:case'),
        ('SYSTEM_ADMIN', 'publichealth:manage:program'),
        ('HOSPITAL_ADMIN', 'publichealth:read:case'),
        ('HOSPITAL_ADMIN', 'publichealth:write:case'),
        ('HOSPITAL_ADMIN', 'publichealth:manage:program'),
        ('DOCTOR', 'publichealth:read:case'),
        ('DOCTOR', 'publichealth:write:case'),
        ('DOCTOR', 'publichealth:manage:program'),
        ('NURSE', 'publichealth:read:case'),
        ('NURSE', 'publichealth:write:case'),
        ('NURSE', 'publichealth:manage:program'),
        ('QMS_OFFICER', 'publichealth:read:case'),
        ('QMS_OFFICER', 'publichealth:write:case'),
        ('QMS_OFFICER', 'publichealth:manage:program'),
        ('DPO', 'publichealth:read:case'),
        ('DPO', 'publichealth:write:case'),
        ('DPO', 'publichealth:manage:program'),
        ('CMO', 'publichealth:read:case'),
        ('CMO', 'publichealth:write:case'),
        ('CMO', 'publichealth:manage:program'),
        ('INFECTION_CONTROL_NURSE', 'publichealth:read:case'),
        ('INFECTION_CONTROL_NURSE', 'publichealth:write:case'),
        ('NABH_COORDINATOR', 'publichealth:read:case'),
        ('RESIDENT_DOCTOR', 'publichealth:read:case'),
        ('RESIDENT_DOCTOR', 'publichealth:write:case'),
        ('RMO', 'publichealth:read:case'),
        ('RMO', 'publichealth:write:case'),
        ('MRD_OFFICER', 'publichealth:read:case'),
        ('GROUP_ADMIN', 'publichealth:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
