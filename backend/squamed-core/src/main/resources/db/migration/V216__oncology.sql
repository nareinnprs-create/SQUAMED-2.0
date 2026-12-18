-- V216: Oncology / Day-care / Chemotherapy schema
-- Module: oncology (cancer diagnosis/staging, regimen cycle orders with BSA/dose calculation,
-- pre-chemo checklist, day-care chair/bed admission, infusion administration, supportive meds,
-- follow-up).

CREATE SCHEMA IF NOT EXISTS oncology;

CREATE TABLE IF NOT EXISTS oncology.diagnosis (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    cancer_type     VARCHAR(255) NOT NULL,
    primary_site    VARCHAR(150),
    histology       VARCHAR(150),
    icd_code        VARCHAR(20),
    staging_system  VARCHAR(30),
    tnm_t           VARCHAR(20),
    tnm_n           VARCHAR(20),
    tnm_m           VARCHAR(20),
    overall_stage   VARCHAR(30),
    grade           VARCHAR(20),
    diagnosis_date  DATE,
    oncologist_name VARCHAR(255),
    status          VARCHAR(20) NOT NULL DEFAULT 'active',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_diagnosis_patient ON oncology.diagnosis (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncology.chemo_order (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    diagnosis_id    UUID,
    regimen_name    VARCHAR(255) NOT NULL,
    regimen_code    VARCHAR(50),
    cycle_number    INT NOT NULL DEFAULT 1,
    total_cycles    INT,
    height_cm       DOUBLE PRECISION NOT NULL,
    weight_kg       DOUBLE PRECISION NOT NULL,
    bsa_m2          NUMERIC(6, 4) NOT NULL,
    planned_date    DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'planned',
    ordered_by_name VARCHAR(255),
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_order_patient ON oncology.chemo_order (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_oncology_order_status ON oncology.chemo_order (hospital_id, status);

CREATE TABLE IF NOT EXISTS oncology.chemo_order_drug (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    order_id             UUID NOT NULL,
    drug_name            VARCHAR(255) NOT NULL,
    dose_per_m2          NUMERIC(12, 2),
    dose_mg              NUMERIC(12, 2),
    dose_unit            VARCHAR(20) NOT NULL DEFAULT 'mg',
    route                VARCHAR(30) NOT NULL DEFAULT 'IV',
    infusion_duration_min INT,
    day_number           INT NOT NULL DEFAULT 1,
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_order_drug_order ON oncology.chemo_order_drug (order_id);

CREATE TABLE IF NOT EXISTS oncology.pre_chemo_checklist (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    order_id     UUID NOT NULL,
    item_code    VARCHAR(50) NOT NULL,
    item_name    VARCHAR(255) NOT NULL,
    category     VARCHAR(30) NOT NULL DEFAULT 'lab',
    required     BOOLEAN NOT NULL DEFAULT TRUE,
    checked      BOOLEAN NOT NULL DEFAULT FALSE,
    result_value VARCHAR(255),
    notes        TEXT,
    checked_by   UUID,
    checked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_checklist_order ON oncology.pre_chemo_checklist (order_id);

CREATE TABLE IF NOT EXISTS oncology.daycare_admission (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    chemo_order_id   UUID,
    admission_number VARCHAR(40),
    unit_name        VARCHAR(100) NOT NULL DEFAULT 'Day Care',
    resource_type    VARCHAR(20),
    resource_label   VARCHAR(50),
    attending_doctor VARCHAR(255),
    status           VARCHAR(20) NOT NULL DEFAULT 'admitted',
    admitted_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    discharged_at    TIMESTAMPTZ,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_daycare_patient ON oncology.daycare_admission (hospital_id, patient_id, status);

CREATE TABLE IF NOT EXISTS oncology.infusion_record (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    chemo_order_id       UUID,
    daycare_admission_id UUID,
    drug_name            VARCHAR(255) NOT NULL,
    dose                 VARCHAR(100),
    dose_mg              NUMERIC(12, 2),
    rate_ml_per_hr       DOUBLE PRECISION,
    route                VARCHAR(30) NOT NULL DEFAULT 'IV',
    start_time           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    end_time             TIMESTAMPTZ,
    status               VARCHAR(20) NOT NULL DEFAULT 'running',
    adverse_reaction     TEXT,
    reaction_severity    VARCHAR(20),
    reaction_action      TEXT,
    administered_by      UUID,
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_infusion_order ON oncology.infusion_record (hospital_id, chemo_order_id, start_time);
CREATE INDEX IF NOT EXISTS idx_oncology_infusion_patient ON oncology.infusion_record (hospital_id, patient_id, start_time);

CREATE TABLE IF NOT EXISTS oncology.supportive_medication (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    chemo_order_id UUID,
    drug_name     VARCHAR(255) NOT NULL,
    dose          VARCHAR(100),
    route         VARCHAR(30),
    frequency     VARCHAR(100),
    status        VARCHAR(20) NOT NULL DEFAULT 'planned',
    given_at      TIMESTAMPTZ,
    given_by      UUID,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_supportive_patient ON oncology.supportive_medication (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncology.follow_up (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    diagnosis_id   UUID,
    chemo_order_id UUID,
    follow_up_date DATE NOT NULL,
    purpose        VARCHAR(255),
    clinician_name VARCHAR(255),
    status         VARCHAR(20) NOT NULL DEFAULT 'scheduled',
    outcome        TEXT,
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_oncology_followup_patient ON oncology.follow_up (hospital_id, patient_id, follow_up_date);
