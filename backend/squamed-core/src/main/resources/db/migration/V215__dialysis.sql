-- V215: Dialysis schema
-- Module: dialysis (patient assessment, session scheduling, pre/post vitals, machine/dialyzer,
-- ultrafiltration goal, intradialytic prescription/meds, complications, consumables/billing).

CREATE SCHEMA IF NOT EXISTS dialysis;

CREATE TABLE IF NOT EXISTS dialysis.patient_profile (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    access_type          VARCHAR(30) NOT NULL,
    dry_weight_kg        DOUBLE PRECISION,
    hepatitis_status     VARCHAR(30) NOT NULL DEFAULT 'unknown',
    blood_group          VARCHAR(10),
    dialysis_start_date  DATE,
    frequency            VARCHAR(30),
    target_duration_min  INT,
    nephrologist_name    VARCHAR(255),
    status               VARCHAR(20) NOT NULL DEFAULT 'active',
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_dialysis_patient_profile ON dialysis.patient_profile (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_dialysis_profile_patient ON dialysis.patient_profile (patient_id);

CREATE TABLE IF NOT EXISTS dialysis.session (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    profile_id         UUID,
    scheduled_start_at TIMESTAMPTZ NOT NULL,
    shift              VARCHAR(20),
    machine_no         VARCHAR(50),
    dialyzer_name      VARCHAR(100),
    uf_goal_ml         INT,
    status             VARCHAR(20) NOT NULL DEFAULT 'scheduled',
    started_at         TIMESTAMPTZ,
    completed_at       TIMESTAMPTZ,
    pre_weight_kg      DOUBLE PRECISION,
    post_weight_kg     DOUBLE PRECISION,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysis_session_status ON dialysis.session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dialysis_session_patient ON dialysis.session (patient_id, scheduled_start_at);

CREATE TABLE IF NOT EXISTS dialysis.session_vitals (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    session_id     UUID NOT NULL,
    patient_id     UUID NOT NULL,
    phase          VARCHAR(10) NOT NULL,
    systolic       INT,
    diastolic      INT,
    pulse          INT,
    temperature_c  DOUBLE PRECISION,
    spo2           INT,
    weight_kg      DOUBLE PRECISION,
    notes          TEXT,
    recorded_by    UUID,
    recorded_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysis_vitals_session ON dialysis.session_vitals (session_id, recorded_at);

CREATE TABLE IF NOT EXISTS dialysis.session_prescription (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    session_id             UUID NOT NULL,
    patient_id             UUID NOT NULL,
    blood_flow_ml_min      INT,
    dialysate_flow_ml_min  INT,
    dialysate_temp_c       DOUBLE PRECISION,
    dialysate_concentration VARCHAR(50),
    duration_min           INT,
    uf_goal_ml             INT,
    uf_rate_ml_hr          DOUBLE PRECISION,
    anticoagulation        VARCHAR(50),
    heparin_dose_units     INT,
    dialyzer_name          VARCHAR(100),
    notes                  TEXT,
    prescribed_by          UUID,
    prescribed_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_dialysis_prescription_session ON dialysis.session_prescription (session_id);

CREATE TABLE IF NOT EXISTS dialysis.session_medication (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    session_id      UUID NOT NULL,
    patient_id      UUID NOT NULL,
    drug_name       VARCHAR(255) NOT NULL,
    dose            VARCHAR(100),
    route           VARCHAR(30),
    given_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    administered_by UUID,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysis_med_session ON dialysis.session_medication (session_id, given_at);

CREATE TABLE IF NOT EXISTS dialysis.session_complication (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    session_id        UUID NOT NULL,
    patient_id        UUID NOT NULL,
    complication_type VARCHAR(50) NOT NULL,
    severity          VARCHAR(20) NOT NULL DEFAULT 'mild',
    description       TEXT,
    action_taken      TEXT,
    occurred_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    recorded_by       UUID,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysis_complication_session ON dialysis.session_complication (session_id, occurred_at);

CREATE TABLE IF NOT EXISTS dialysis.session_consumable (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    session_id       UUID NOT NULL,
    patient_id       UUID NOT NULL,
    name             VARCHAR(255) NOT NULL,
    quantity         INT NOT NULL DEFAULT 1,
    unit_price_inr   NUMERIC(12, 2),
    charge_event_id  UUID,
    recorded_by      UUID,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysis_consumable_session ON dialysis.session_consumable (session_id, recorded_at);
