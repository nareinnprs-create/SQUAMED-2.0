-- V210: Maternity / Labour & Delivery / Newborn / NICU workflow schema.
-- Additive only. Rollback note: drop schema maternity cascade; delete maternity permissions and grants.

CREATE SCHEMA IF NOT EXISTS maternity;

CREATE TABLE IF NOT EXISTS maternity.anc_registration (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    gravida            INTEGER NOT NULL,
    para               INTEGER NOT NULL DEFAULT 0,
    abortions          INTEGER NOT NULL DEFAULT 0,
    living_children    INTEGER NOT NULL DEFAULT 0,
    lmp_date           DATE,
    edd_date           DATE,
    height_cm          DOUBLE PRECISION,
    booking_weight_kg  DOUBLE PRECISION,
    blood_group        VARCHAR(10),
    risk_factors       TEXT,
    high_risk          BOOLEAN NOT NULL DEFAULT FALSE,
    status             VARCHAR(20) NOT NULL DEFAULT 'active',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_anc_registration_hospital_patient ON maternity.anc_registration (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_anc_registration_status ON maternity.anc_registration (hospital_id, status);

CREATE TABLE IF NOT EXISTS maternity.anc_visit (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    registration_id        UUID NOT NULL,
    patient_id             UUID NOT NULL,
    visit_date             DATE NOT NULL DEFAULT CURRENT_DATE,
    gestational_age_weeks  INTEGER,
    weight_kg              DOUBLE PRECISION,
    bp_systolic            INTEGER,
    bp_diastolic           INTEGER,
    urine_albumin          VARCHAR(20),
    urine_sugar            VARCHAR(20),
    hemoglobin             DOUBLE PRECISION,
    fundal_height_cm       DOUBLE PRECISION,
    fetal_heart_rate       INTEGER,
    risk_factors           TEXT,
    notes                  TEXT,
    recorded_by            UUID,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_anc_visit_registration ON maternity.anc_visit (registration_id, visit_date);
CREATE INDEX IF NOT EXISTS idx_anc_visit_patient ON maternity.anc_visit (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternity.labour_admission (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    registration_id         UUID,
    patient_id              UUID NOT NULL,
    admission_id            UUID,
    admitted_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    gestation_weeks         INTEGER,
    cervical_dilation_cm    DOUBLE PRECISION,
    effacement_percent      INTEGER,
    station                 VARCHAR(20),
    membrane_status         VARCHAR(20),
    contractions_per_10min  INTEGER,
    fetal_heart_rate        INTEGER,
    bp_systolic             INTEGER,
    bp_diastolic            INTEGER,
    risk_factors            TEXT,
    status                  VARCHAR(20) NOT NULL DEFAULT 'admitted',
    notes                   TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labour_admission_patient ON maternity.labour_admission (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_labour_admission_status ON maternity.labour_admission (hospital_id, status);

CREATE TABLE IF NOT EXISTS maternity.partogram_entry (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    labour_admission_id      UUID NOT NULL,
    patient_id               UUID NOT NULL,
    recorded_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    cervical_dilation_cm     DOUBLE PRECISION,
    descent_station          VARCHAR(20),
    effacement_percent       INTEGER,
    contractions_per_10min   INTEGER,
    contraction_duration_sec INTEGER,
    fetal_heart_rate         INTEGER,
    bp_systolic              INTEGER,
    bp_diastolic             INTEGER,
    pulse                    INTEGER,
    temperature              DOUBLE PRECISION,
    urine_output_ml          INTEGER,
    amniotic_fluid           VARCHAR(30),
    oxytocin_units           DOUBLE PRECISION,
    recorded_by              UUID,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_partogram_labour ON maternity.partogram_entry (labour_admission_id, recorded_at);

CREATE TABLE IF NOT EXISTS maternity.delivery_record (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    labour_admission_id  UUID,
    registration_id      UUID,
    patient_id           UUID NOT NULL,
    delivered_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    delivery_mode        VARCHAR(20) NOT NULL DEFAULT 'normal',
    presentation         VARCHAR(50),
    outcome              VARCHAR(20) NOT NULL DEFAULT 'live_birth',
    blood_loss_ml        INTEGER,
    episiotomy           BOOLEAN NOT NULL DEFAULT FALSE,
    perineal_tear        VARCHAR(30),
    complications        TEXT,
    apgar_1              INTEGER,
    apgar_5              INTEGER,
    conducted_by         UUID,
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_delivery_record_patient ON maternity.delivery_record (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_delivery_record_labour ON maternity.delivery_record (labour_admission_id);

CREATE TABLE IF NOT EXISTS maternity.newborn_record (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    delivery_record_id      UUID NOT NULL,
    mother_patient_id       UUID NOT NULL,
    baby_patient_id         UUID,
    sex                     VARCHAR(10),
    weight_kg               DOUBLE PRECISION,
    length_cm               DOUBLE PRECISION,
    head_circumference_cm   DOUBLE PRECISION,
    apgar_1                 INTEGER,
    apgar_5                 INTEGER,
    apgar_10                INTEGER,
    resuscitation           VARCHAR(120),
    feeding_type            VARCHAR(30),
    status                  VARCHAR(20) NOT NULL DEFAULT 'stable',
    nicu_admitted           BOOLEAN NOT NULL DEFAULT FALSE,
    notes                   TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_newborn_record_delivery ON maternity.newborn_record (delivery_record_id);
CREATE INDEX IF NOT EXISTS idx_newborn_record_mother ON maternity.newborn_record (hospital_id, mother_patient_id);

CREATE TABLE IF NOT EXISTS maternity.postnatal_care (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    registration_id     UUID,
    delivery_record_id  UUID,
    patient_id          UUID NOT NULL,
    care_date           DATE NOT NULL DEFAULT CURRENT_DATE,
    bp_systolic         INTEGER,
    bp_diastolic        INTEGER,
    pulse               INTEGER,
    temperature         DOUBLE PRECISION,
    uterus_involution   VARCHAR(60),
    lochia              VARCHAR(60),
    perineum            VARCHAR(120),
    breastfeeding       VARCHAR(60),
    pain_score          INTEGER,
    complications       TEXT,
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_postnatal_care_patient ON maternity.postnatal_care (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternity.maternity_discharge (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    registration_id     UUID,
    delivery_record_id  UUID,
    patient_id          UUID NOT NULL,
    admission_id        UUID,
    discharged_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    discharge_type      VARCHAR(30) NOT NULL DEFAULT 'routine',
    mother_condition    TEXT,
    baby_condition      TEXT,
    follow_up_date      DATE,
    follow_up_plan      TEXT,
    medications         TEXT,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_maternity_discharge_patient ON maternity.maternity_discharge (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternity.nicu_admission (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    newborn_record_id   UUID,
    patient_id          UUID,
    mother_patient_id   UUID,
    baby_name           VARCHAR(150),
    admitted_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    indication          TEXT,
    birth_weight_kg     DOUBLE PRECISION,
    current_weight_kg   DOUBLE PRECISION,
    status              VARCHAR(20) NOT NULL DEFAULT 'admitted',
    bed_label           VARCHAR(60),
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nicu_admission_status ON maternity.nicu_admission (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_nicu_admission_newborn ON maternity.nicu_admission (newborn_record_id);

CREATE TABLE IF NOT EXISTS maternity.nicu_vitals (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    nicu_admission_id   UUID NOT NULL,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    temperature         DOUBLE PRECISION,
    heart_rate          INTEGER,
    respiratory_rate    INTEGER,
    spo2                INTEGER,
    bp_systolic         INTEGER,
    bp_diastolic        INTEGER,
    weight_kg           DOUBLE PRECISION,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nicu_vitals_admission ON maternity.nicu_vitals (nicu_admission_id, recorded_at);

CREATE TABLE IF NOT EXISTS maternity.nicu_feed (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    nicu_admission_id   UUID NOT NULL,
    fed_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    feed_type           VARCHAR(30),
    route               VARCHAR(20),
    volume_ml           DOUBLE PRECISION,
    tolerance           VARCHAR(120),
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nicu_feed_admission ON maternity.nicu_feed (nicu_admission_id, fed_at);

CREATE TABLE IF NOT EXISTS maternity.nicu_ventilation (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    nicu_admission_id   UUID NOT NULL,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    mode                VARCHAR(30) NOT NULL DEFAULT 'room_air',
    fio2_percent        INTEGER,
    peep                DOUBLE PRECISION,
    rate                INTEGER,
    status              VARCHAR(20) NOT NULL DEFAULT 'active',
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nicu_ventilation_admission ON maternity.nicu_ventilation (nicu_admission_id, recorded_at);
