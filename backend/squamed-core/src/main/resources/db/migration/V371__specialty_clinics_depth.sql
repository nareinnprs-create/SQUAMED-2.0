-- V371: Specialty Clinics Depth (visits, scores, screenings, procedures, follow-ups, registries, clinic pages)
CREATE SCHEMA IF NOT EXISTS specclinic;

CREATE TABLE IF NOT EXISTS specclinic.specialty_clinic_visit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    clinic_code VARCHAR(60),
    visit_date DATE NOT NULL,
    chief_complaint TEXT,
    structured_notes TEXT,
    assessment TEXT,
    plan TEXT,
    follow_up_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FOLLOW_UP', 'REFERRED')),
    doctor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_visit_hospital
    ON specclinic.specialty_clinic_visit (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_visit_patient
    ON specclinic.specialty_clinic_visit (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_score (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    score_type VARCHAR(30) NOT NULL CHECK (score_type IN ('NIHSS', 'CHA2DS2_VASC', 'GRACE', 'MMSE', 'PHQ9', 'OSA', 'EDSS', 'GCS', 'APGAR', 'BMI')),
    score_value NUMERIC(8, 2) NOT NULL,
    risk_level VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    recorded_by UUID,
    recorded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_score_hospital
    ON specclinic.specialty_score (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_score_patient
    ON specclinic.specialty_score (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_screening (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    screening_type VARCHAR(30) NOT NULL CHECK (screening_type IN ('VISION', 'HEARING', 'DENTAL', 'DERM', 'SLEEP', 'NUTRITION', 'WOUND', 'DIABETIC_FOOT')),
    result VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'SCREENED' CHECK (status IN ('SCREENED', 'REFERRED')),
    screened_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_screening_hospital
    ON specclinic.specialty_screening (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_screening_patient
    ON specclinic.specialty_screening (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_procedure (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    procedure_name VARCHAR(200) NOT NULL,
    procedure_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'CANCELLED')),
    performed_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_procedure_hospital
    ON specclinic.specialty_procedure (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_procedure_patient
    ON specclinic.specialty_procedure (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_followup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'LOST')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_followup_hospital
    ON specclinic.specialty_followup (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_followup_patient
    ON specclinic.specialty_followup (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_registry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    registry_code VARCHAR(80) NOT NULL,
    patient_id UUID,
    enrolled_on DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_specclinic_registry_hospital
    ON specclinic.specialty_registry (hospital_id, specialty_code, status);
CREATE INDEX IF NOT EXISTS idx_specclinic_registry_patient
    ON specclinic.specialty_registry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS specclinic.specialty_clinic_page (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    specialty_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    sections TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_specclinic_page_hospital_code UNIQUE (hospital_id, specialty_code)
);

CREATE INDEX IF NOT EXISTS idx_specclinic_page_hospital
    ON specclinic.specialty_clinic_page (hospital_id, active);

INSERT INTO specclinic.specialty_clinic_page
    (hospital_id, specialty_code, title, description, sections, active)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'cardiology', 'Cardiology Clinic', 'Heart failure, hypertension, arrhythmia and post-MI follow-up.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'neurology', 'Neurology Clinic', 'Stroke, epilepsy, headache and movement disorder care.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'neurosurgery', 'Neurosurgery Clinic', 'Cranial, spine and neuro-trauma surgical evaluation.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'orthopaedics', 'Orthopaedics Clinic', 'Joint replacement, trauma, sports injury and spine care.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'general-surgery', 'General Surgery Clinic', 'Hernia, gallstone, thyroid and laparoscopic surgery.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ent', 'ENT Clinic', 'Ear, nose, throat, sinus and voice disorders.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'ophthalmology', 'Ophthalmology Clinic', 'Cataract, glaucoma, retina and refractive services.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'dental', 'Dental Clinic', 'Preventive dentistry, restorative, orthodontics and oral surgery.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'dermatology', 'Dermatology Clinic', 'Acne, psoriasis, eczema, pigmentation and dermatosurgery.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'psychiatry', 'Psychiatry Clinic', 'Depression, anxiety, addiction and neurodevelopmental care.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'pulmonology', 'Pulmonology Clinic', 'Asthma, COPD, ILD, sleep apnoea and bronchoscopy.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'gastroenterology', 'Gastroenterology Clinic', 'Liver, IBD, endoscopy and functional GI disorders.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'nephrology', 'Nephrology Clinic', 'CKD, dialysis, transplant follow-up and hypertension.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'urology', 'Urology Clinic', 'Stones, prostate, incontinence and uro-oncology.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'endocrinology', 'Endocrinology Clinic', 'Diabetes, thyroid, obesity and hormonal disorders.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'rheumatology', 'Rheumatology Clinic', 'RA, lupus, spondyloarthritis and autoimmune disease.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'haematology', 'Haematology Clinic', 'Anaemia, thalassaemia, bleeding disorders and blood cancers.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'geriatrics', 'Geriatrics Clinic', 'Frailty, falls, dementia and polypharmacy review.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'palliative-care', 'Palliative Care Clinic', 'Pain and symptom management, end-of-life support.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'pain-clinic', 'Pain Clinic', 'Chronic pain, interventional pain and nerve blocks.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'burns-plastics', 'Burns & Plastics Clinic', 'Burns rehabilitation, scar management and reconstructive surgery.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'fertility', 'Fertility Clinic', 'Infertility evaluation, IUI and IVF counselling.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'radiotherapy', 'Radiotherapy Clinic', 'Radiation oncology planning and follow-up.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'nuclear-medicine', 'Nuclear Medicine Clinic', 'PET-CT, bone scan, thyroid and therapy services.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'sleep-medicine', 'Sleep Medicine Clinic', 'Insomnia, sleep apnoea and polysomnography.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'audiology-speech', 'Audiology & Speech Clinic', 'Hearing assessment, hearing aids and speech therapy.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'occupational-therapy', 'Occupational Therapy Clinic', 'Rehabilitation, ADL training and hand therapy.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'clinical-nutrition', 'Clinical Nutrition Clinic', 'Medical nutrition therapy, diabetes and renal diets.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'wound-stoma', 'Wound & Stoma Clinic', 'Chronic wound care, ostomy and continence support.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'diabetic-foot', 'Diabetic Foot Clinic', 'Foot screening, ulcer care and offloading.', 'Services|Conditions|Tests|Team', TRUE),
    ('d0000000-0000-4000-8000-000000000001', 'travel-vaccination', 'Travel Vaccination Clinic', 'Pre-travel consultation, vaccination and prophylaxis.', 'Services|Conditions|Tests|Team', TRUE)
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'specclinic', 'read', 'case', 'Read specialty clinic visits, scores, screenings, procedures, follow-ups, registry and clinic pages'),
    (gen_random_uuid(), 'specclinic', 'write', 'case', 'Manage specialty clinic visits, scores, screenings, procedures, follow-ups and clinic pages'),
    (gen_random_uuid(), 'specclinic', 'manage', 'registry', 'Manage specialty clinic registry enrollment')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'specclinic:read:case'),
        ('SYSTEM_ADMIN', 'specclinic:write:case'),
        ('SYSTEM_ADMIN', 'specclinic:manage:registry'),
        ('HOSPITAL_ADMIN', 'specclinic:read:case'),
        ('HOSPITAL_ADMIN', 'specclinic:write:case'),
        ('HOSPITAL_ADMIN', 'specclinic:manage:registry'),
        ('DOCTOR', 'specclinic:read:case'),
        ('DOCTOR', 'specclinic:write:case'),
        ('DOCTOR', 'specclinic:manage:registry'),
        ('NURSE', 'specclinic:read:case'),
        ('NURSE', 'specclinic:write:case'),
        ('NURSE', 'specclinic:manage:registry'),
        ('RECEPTIONIST', 'specclinic:read:case'),
        ('RECEPTIONIST', 'specclinic:write:case'),
        ('RECEPTIONIST', 'specclinic:manage:registry'),
        ('FRONT_DESK', 'specclinic:read:case'),
        ('FRONT_DESK', 'specclinic:write:case'),
        ('FRONT_DESK', 'specclinic:manage:registry')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
