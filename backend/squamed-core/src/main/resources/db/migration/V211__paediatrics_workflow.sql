-- V211: Paediatrics OPD, immunisation schedule/administration, paediatric admission and newborn follow-up.
-- Additive only. Rollback note: drop schema paediatrics cascade; delete paediatrics permissions and grants.

CREATE SCHEMA IF NOT EXISTS paediatrics;

CREATE TABLE IF NOT EXISTS paediatrics.opd_visit (
    id                           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                  UUID NOT NULL,
    patient_id                   UUID NOT NULL,
    encounter_id                 UUID,
    visit_date                   DATE NOT NULL DEFAULT CURRENT_DATE,
    age_months                   INTEGER,
    weight_kg                    DOUBLE PRECISION,
    height_cm                    DOUBLE PRECISION,
    head_circumference_cm        DOUBLE PRECISION,
    bmi                          DOUBLE PRECISION,
    weight_for_age_percentile    DOUBLE PRECISION,
    height_for_age_percentile    DOUBLE PRECISION,
    bmi_percentile               DOUBLE PRECISION,
    growth_status                VARCHAR(30),
    immunisation_summary         TEXT,
    chief_complaint              TEXT,
    diagnosis                    TEXT,
    treatment_plan               TEXT,
    notes                        TEXT,
    recorded_by                  UUID,
    created_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                   UUID,
    updated_by                   UUID,
    version                      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paediatric_opd_patient ON paediatrics.opd_visit (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_paediatric_opd_visit_date ON paediatrics.opd_visit (hospital_id, visit_date);

CREATE TABLE IF NOT EXISTS paediatrics.immunisation_record (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    vaccine_code       VARCHAR(40) NOT NULL,
    vaccine_name       VARCHAR(120) NOT NULL,
    schedule_type      VARCHAR(10) NOT NULL DEFAULT 'IAP',
    dose_number        INTEGER NOT NULL DEFAULT 1,
    due_date           DATE NOT NULL,
    administered_date  DATE,
    batch_number       VARCHAR(60),
    site               VARCHAR(40),
    route              VARCHAR(30),
    administered_by    UUID,
    status             VARCHAR(20) NOT NULL DEFAULT 'due',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_immunisation_patient_vaccine_dose
    ON paediatrics.immunisation_record (patient_id, schedule_type, vaccine_code, dose_number);
CREATE INDEX IF NOT EXISTS idx_immunisation_patient_due ON paediatrics.immunisation_record (hospital_id, patient_id, due_date);
CREATE INDEX IF NOT EXISTS idx_immunisation_due ON paediatrics.immunisation_record (hospital_id, administered_date, due_date);

CREATE TABLE IF NOT EXISTS paediatrics.admission (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    admission_id    UUID,
    ward_id         UUID,
    bed_id          UUID,
    admitted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reason          TEXT,
    diagnosis       TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'admitted',
    discharged_at   TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_paediatric_admission_patient ON paediatrics.admission (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_paediatric_admission_status ON paediatrics.admission (hospital_id, status);

CREATE TABLE IF NOT EXISTS paediatrics.newborn_followup (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    mother_patient_id   UUID,
    newborn_record_id   UUID,
    followup_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    age_days            INTEGER,
    weight_kg           DOUBLE PRECISION,
    feeding             VARCHAR(60),
    jaundice            VARCHAR(60),
    temperature         DOUBLE PRECISION,
    complications       TEXT,
    immunisation_notes  TEXT,
    next_followup_date  DATE,
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_newborn_followup_patient ON paediatrics.newborn_followup (hospital_id, patient_id);
