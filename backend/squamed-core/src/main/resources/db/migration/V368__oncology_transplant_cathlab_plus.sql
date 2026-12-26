-- V368: Oncology, Transplant & Cath Lab Plus
-- Radiotherapy, nuclear medicine, tumour board, cancer registry, survivorship, clinical trials,
-- onco nutrition, chemo cycles, transplant workup, NOTTO, brain death, immunosuppression,
-- STEMI activation and cath lab recovery.
CREATE SCHEMA IF NOT EXISTS oncoplus;

CREATE TABLE IF NOT EXISTS oncoplus.radiotherapy_plan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    site VARCHAR(160) NOT NULL,
    dose_gy NUMERIC(8, 2) NOT NULL CHECK (dose_gy >= 0),
    fractions INT NOT NULL CHECK (fractions > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'APPROVED', 'IN_PROGRESS', 'COMPLETED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_rt_hospital
    ON oncoplus.radiotherapy_plan (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_rt_patient
    ON oncoplus.radiotherapy_plan (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.nuclear_medicine_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    isotope VARCHAR(60) NOT NULL,
    scan_type VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED' CHECK (status IN ('ORDERED', 'PERFORMED', 'REPORTED')),
    reported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_nm_hospital
    ON oncoplus.nuclear_medicine_scan (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_nm_patient
    ON oncoplus.nuclear_medicine_scan (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.tumour_board_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    diagnosis VARCHAR(240) NOT NULL,
    recommendation TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'HELD', 'ADJOURNED')),
    held_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_tb_hospital
    ON oncoplus.tumour_board_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_tb_patient
    ON oncoplus.tumour_board_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.cancer_registry_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    registry_type VARCHAR(10) NOT NULL CHECK (registry_type IN ('HBCR', 'NCRP')),
    period VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUBMITTED', 'ACCEPTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_registry_hospital
    ON oncoplus.cancer_registry_submission (hospital_id, status, registry_type);
CREATE INDEX IF NOT EXISTS idx_oncoplus_registry_patient
    ON oncoplus.cancer_registry_submission (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.survivorship_followup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    visit_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'LOST')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_survivorship_hospital
    ON oncoplus.survivorship_followup (hospital_id, status, visit_date);
CREATE INDEX IF NOT EXISTS idx_oncoplus_survivorship_patient
    ON oncoplus.survivorship_followup (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.clinical_trial_patient (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    trial_code VARCHAR(80) NOT NULL,
    phase VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'SCREENING' CHECK (status IN ('SCREENING', 'ENROLLED', 'ON_TREATMENT', 'COMPLETED', 'WITHDRAWN')),
    enrolled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_trial_hospital
    ON oncoplus.clinical_trial_patient (hospital_id, status, trial_code);
CREATE INDEX IF NOT EXISTS idx_oncoplus_trial_patient
    ON oncoplus.clinical_trial_patient (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.onco_nutrition_plan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    plan_summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_nutrition_hospital
    ON oncoplus.onco_nutrition_plan (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_nutrition_patient
    ON oncoplus.onco_nutrition_plan (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.chemo_cycle (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    regimen VARCHAR(160) NOT NULL,
    cycle_no INT NOT NULL CHECK (cycle_no > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'STARTED', 'COMPLETED', 'DELAYED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_chemo_hospital
    ON oncoplus.chemo_cycle (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_chemo_patient
    ON oncoplus.chemo_cycle (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.transplant_workup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    organ VARCHAR(60) NOT NULL,
    donor_name VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CLEARED', 'ON_HOLD')),
    cleared_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_workup_hospital
    ON oncoplus.transplant_workup (hospital_id, status, organ);
CREATE INDEX IF NOT EXISTS idx_oncoplus_workup_patient
    ON oncoplus.transplant_workup (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.notto_approval (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    donor_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_notto_hospital
    ON oncoplus.notto_approval (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_notto_patient
    ON oncoplus.notto_approval (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.brain_death_certification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    panel_members VARCHAR(400),
    certified_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_braindeath_hospital
    ON oncoplus.brain_death_certification (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_braindeath_patient
    ON oncoplus.brain_death_certification (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.immunosuppression_followup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_level VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'COMPLETED', 'OVERDUE')),
    visit_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_immuno_hospital
    ON oncoplus.immunosuppression_followup (hospital_id, status, visit_date);
CREATE INDEX IF NOT EXISTS idx_oncoplus_immuno_patient
    ON oncoplus.immunosuppression_followup (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.cath_stemi_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    door_to_balloon_min INT CHECK (door_to_balloon_min IS NULL OR door_to_balloon_min >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ARRIVED' CHECK (status IN ('ARRIVED', 'ACTIVATED', 'CATH_LAB', 'COMPLETED')),
    activated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_stemi_hospital
    ON oncoplus.cath_stemi_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_stemi_patient
    ON oncoplus.cath_stemi_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncoplus.cath_post_recovery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    sheath_removed BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'OBSERVATION' CHECK (status IN ('OBSERVATION', 'DISCHARGED', 'TRANSFERRED')),
    discharged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncoplus_recovery_hospital
    ON oncoplus.cath_post_recovery (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncoplus_recovery_patient
    ON oncoplus.cath_post_recovery (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'oncoplus', 'read', 'case', 'Read oncology, transplant and cath lab plus records'),
    (gen_random_uuid(), 'oncoplus', 'write', 'case', 'Manage oncology, transplant and cath lab plus records'),
    (gen_random_uuid(), 'oncoplus', 'manage', 'transplant', 'Manage transplant workup, NOTTO approval, brain death and immunosuppression')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'oncoplus:read:case'),
        ('SYSTEM_ADMIN', 'oncoplus:write:case'),
        ('SYSTEM_ADMIN', 'oncoplus:manage:transplant'),
        ('HOSPITAL_ADMIN', 'oncoplus:read:case'),
        ('HOSPITAL_ADMIN', 'oncoplus:write:case'),
        ('HOSPITAL_ADMIN', 'oncoplus:manage:transplant'),
        ('RECEPTIONIST', 'oncoplus:read:case'),
        ('RECEPTIONIST', 'oncoplus:write:case'),
        ('RECEPTIONIST', 'oncoplus:manage:transplant'),
        ('FRONT_DESK', 'oncoplus:read:case'),
        ('FRONT_DESK', 'oncoplus:write:case'),
        ('FRONT_DESK', 'oncoplus:manage:transplant'),
        ('PATIENT_EXPERIENCE_OFFICER', 'oncoplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'oncoplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'oncoplus:manage:transplant'),
        ('DOCTOR', 'oncoplus:read:case'),
        ('DOCTOR', 'oncoplus:write:case'),
        ('DOCTOR', 'oncoplus:manage:transplant'),
        ('NURSE', 'oncoplus:read:case'),
        ('NURSE', 'oncoplus:write:case'),
        ('NURSE', 'oncoplus:manage:transplant'),
        ('DPO', 'oncoplus:read:case'),
        ('DPO', 'oncoplus:write:case'),
        ('DPO', 'oncoplus:manage:transplant')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
