-- V337: India National Program Follow-up & Immunization (IND-01/IND-02/IND-03/IND-05/CLN-10/CLN-12).
-- Schema programops: immunization records, program follow-up tasks, NTEP treatment, NCD screening,
-- Tele-MANAS referrals and sickle cell / thalassemia follow-up. Additive and idempotent.
-- Rollback note: drop schema programops cascade and delete the programops:* permissions and grants below.

CREATE SCHEMA IF NOT EXISTS programops;

CREATE TABLE IF NOT EXISTS programops.immunization_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    vaccine_code      VARCHAR(60) NOT NULL,
    vaccine_name      VARCHAR(160) NOT NULL,
    dose_number       INT NOT NULL DEFAULT 1,
    administered_date DATE,
    batch_number      VARCHAR(120),
    administered_by   UUID,
    next_due_date     DATE,
    status            VARCHAR(20) NOT NULL DEFAULT 'DUE',
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_immunization_status
        CHECK (status IN ('DUE', 'ADMINISTERED', 'OVERDUE', 'REFUSED')),
    CONSTRAINT chk_programops_immunization_dose CHECK (dose_number >= 1)
);
CREATE INDEX IF NOT EXISTS idx_programops_immunization_hospital_status
    ON programops.immunization_record (hospital_id, status, next_due_date);
CREATE INDEX IF NOT EXISTS idx_programops_immunization_patient
    ON programops.immunization_record (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS programops.program_followup_task (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    program_code VARCHAR(30) NOT NULL,
    task_type    VARCHAR(20) NOT NULL,
    due_date     DATE,
    status       VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    assigned_to  UUID,
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_followup_program
        CHECK (program_code IN ('NTEP', 'HIV_ICTC', 'NP_NCD', 'NMHP_TELE_MANAS', 'PMNDP_DIALYSIS', 'SICKLE_CELL', 'THALASSEMIA', 'UIP')),
    CONSTRAINT chk_programops_followup_task_type
        CHECK (task_type IN ('SCREENING', 'REVIEW', 'ADHERENCE', 'COUNSELLING', 'LAB', 'VISIT')),
    CONSTRAINT chk_programops_followup_status
        CHECK (status IN ('OPEN', 'DONE', 'MISSED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_programops_followup_hospital_status
    ON programops.program_followup_task (hospital_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_programops_followup_program
    ON programops.program_followup_task (hospital_id, program_code, status);
CREATE INDEX IF NOT EXISTS idx_programops_followup_patient
    ON programops.program_followup_task (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS programops.ntep_treatment (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    nikshay_reference VARCHAR(120),
    regimen           VARCHAR(20) NOT NULL,
    phase             VARCHAR(20) NOT NULL,
    start_date        DATE NOT NULL DEFAULT CURRENT_DATE,
    planned_end_date  DATE,
    status            VARCHAR(30) NOT NULL DEFAULT 'ON_TREATMENT',
    adherence_pct     INT,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_ntep_regimen
        CHECK (regimen IN ('CATEGORY_I', 'CATEGORY_II', 'MDR')),
    CONSTRAINT chk_programops_ntep_phase
        CHECK (phase IN ('INTENSIVE', 'CONTINUATION')),
    CONSTRAINT chk_programops_ntep_status
        CHECK (status IN ('ON_TREATMENT', 'COMPLETED', 'LOST_TO_FOLLOWUP', 'FAILED')),
    CONSTRAINT chk_programops_ntep_adherence
        CHECK (adherence_pct IS NULL OR (adherence_pct >= 0 AND adherence_pct <= 100))
);
CREATE INDEX IF NOT EXISTS idx_programops_ntep_hospital_status
    ON programops.ntep_treatment (hospital_id, status, start_date DESC);
CREATE INDEX IF NOT EXISTS idx_programops_ntep_patient
    ON programops.ntep_treatment (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS programops.ncd_screening (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    condition          VARCHAR(20) NOT NULL,
    screening_date     DATE NOT NULL DEFAULT CURRENT_DATE,
    bp_sys             INT,
    bp_dia             INT,
    blood_sugar_mg_dl  INT,
    risk_level         VARCHAR(20) NOT NULL DEFAULT 'LOW',
    referred           BOOLEAN NOT NULL DEFAULT FALSE,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_ncd_condition
        CHECK (condition IN ('HYPERTENSION', 'DIABETES', 'ORAL_CANCER', 'BREAST_CANCER', 'CERVICAL_CANCER', 'COPD')),
    CONSTRAINT chk_programops_ncd_risk
        CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_programops_ncd_bp CHECK ((bp_sys IS NULL OR bp_sys > 0) AND (bp_dia IS NULL OR bp_dia > 0)),
    CONSTRAINT chk_programops_ncd_sugar CHECK (blood_sugar_mg_dl IS NULL OR blood_sugar_mg_dl >= 0)
);
CREATE INDEX IF NOT EXISTS idx_programops_ncd_hospital_risk
    ON programops.ncd_screening (hospital_id, risk_level, condition);
CREATE INDEX IF NOT EXISTS idx_programops_ncd_patient
    ON programops.ncd_screening (hospital_id, patient_id, screening_date DESC);

CREATE TABLE IF NOT EXISTS programops.tele_manas_referral (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    reason           TEXT,
    risk_assessment  VARCHAR(20) NOT NULL DEFAULT 'LOW',
    referred_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status           VARCHAR(20) NOT NULL DEFAULT 'REFERRED',
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_tele_risk
        CHECK (risk_assessment IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_programops_tele_status
        CHECK (status IN ('REFERRED', 'ACCEPTED', 'COMPLETED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_programops_tele_hospital_status
    ON programops.tele_manas_referral (hospital_id, status, referred_at DESC);
CREATE INDEX IF NOT EXISTS idx_programops_tele_patient
    ON programops.tele_manas_referral (hospital_id, patient_id, referred_at DESC);

CREATE TABLE IF NOT EXISTS programops.sickle_thalassemia_followup (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    condition            VARCHAR(20) NOT NULL,
    visit_date           DATE NOT NULL DEFAULT CURRENT_DATE,
    hemoglobin_g_dl      DOUBLE PRECISION,
    transfusion_required BOOLEAN NOT NULL DEFAULT FALSE,
    hydroxyurea          BOOLEAN NOT NULL DEFAULT FALSE,
    pain_crisis          BOOLEAN NOT NULL DEFAULT FALSE,
    status               VARCHAR(20) NOT NULL DEFAULT 'STABLE',
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_programops_sickle_condition
        CHECK (condition IN ('SICKLE_CELL', 'THALASSEMIA')),
    CONSTRAINT chk_programops_sickle_status
        CHECK (status IN ('STABLE', 'UNSTABLE', 'FOLLOW_UP')),
    CONSTRAINT chk_programops_sickle_hb CHECK (hemoglobin_g_dl IS NULL OR hemoglobin_g_dl >= 0)
);
CREATE INDEX IF NOT EXISTS idx_programops_sickle_hospital_status
    ON programops.sickle_thalassemia_followup (hospital_id, status, condition);
CREATE INDEX IF NOT EXISTS idx_programops_sickle_patient
    ON programops.sickle_thalassemia_followup (hospital_id, patient_id, visit_date DESC);

-- Permissions (domain:action:resource => programops:read:case, programops:write:case, programops:manage:program).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('programops', 'read', 'case', 'View immunizations, national program follow-up tasks, NTEP, NCD, Tele-MANAS and sickle/thalassemia follow-up'),
    ('programops', 'write', 'case', 'Create and update immunizations, follow-up tasks, NTEP, NCD, Tele-MANAS and sickle/thalassemia follow-up'),
    ('programops', 'manage', 'program', 'Manage national program follow-up protocols and assignments')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'programops:read:case'),
        ('SYSTEM_ADMIN', 'programops:write:case'),
        ('SYSTEM_ADMIN', 'programops:manage:program'),
        ('HOSPITAL_ADMIN', 'programops:read:case'),
        ('HOSPITAL_ADMIN', 'programops:write:case'),
        ('HOSPITAL_ADMIN', 'programops:manage:program'),
        ('DOCTOR', 'programops:read:case'),
        ('DOCTOR', 'programops:write:case'),
        ('DOCTOR', 'programops:manage:program'),
        ('NURSE', 'programops:read:case'),
        ('NURSE', 'programops:write:case'),
        ('NURSE', 'programops:manage:program'),
        ('QMS_OFFICER', 'programops:read:case'),
        ('QMS_OFFICER', 'programops:write:case'),
        ('QMS_OFFICER', 'programops:manage:program'),
        ('DPO', 'programops:read:case'),
        ('DPO', 'programops:write:case'),
        ('DPO', 'programops:manage:program'),
        ('ASHA', 'programops:read:case'),
        ('ASHA', 'programops:write:case'),
        ('COMMUNITY_HEALTH_WORKER', 'programops:read:case'),
        ('COMMUNITY_HEALTH_WORKER', 'programops:write:case'),
        ('HEALTH_WORKER', 'programops:read:case'),
        ('HEALTH_WORKER', 'programops:write:case'),
        ('PROGRAM_MANAGER', 'programops:read:case'),
        ('PROGRAM_MANAGER', 'programops:write:case'),
        ('PROGRAM_MANAGER', 'programops:manage:program'),
        ('PROGRAM_COORDINATOR', 'programops:read:case'),
        ('PROGRAM_COORDINATOR', 'programops:write:case'),
        ('PROGRAM_COORDINATOR', 'programops:manage:program')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
