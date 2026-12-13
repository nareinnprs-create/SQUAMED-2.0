-- V156: H2.5 India statutory registers.
-- Five registers the hospital is legally required to keep, plus the drug schedule that makes the
-- Schedule H register derivable from dispensations.
-- Rollback note: additive only - drop schema statutory and pharmacy.stock.schedule.

CREATE SCHEMA IF NOT EXISTS statutory;

-- Medico-legal case register (MLC): every case the police must be told about.
CREATE TABLE IF NOT EXISTS statutory.mlc_case (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    case_number     VARCHAR(40) NOT NULL,
    police_station  VARCHAR(160),
    fir_number      VARCHAR(60),
    brought_by      VARCHAR(160),
    injury_type     VARCHAR(80),
    informed_police_at TIMESTAMPTZ,
    status          VARCHAR(20) NOT NULL DEFAULT 'open',
    notes           TEXT,
    registered_by   UUID,
    created_by      UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version         BIGINT NOT NULL DEFAULT 0
);

-- Birth register (Registration of Births and Deaths Act).
CREATE TABLE IF NOT EXISTS statutory.birth_register (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    mother_patient_id   UUID NOT NULL,
    registration_number VARCHAR(40) NOT NULL,
    baby_sex            VARCHAR(10) NOT NULL,
    birth_at            TIMESTAMPTZ NOT NULL,
    weight_grams        INTEGER,
    delivery_type       VARCHAR(40),
    informant           VARCHAR(160),
    registered_by       UUID,
    created_by          UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0
);

-- Death register.
CREATE TABLE IF NOT EXISTS statutory.death_register (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    registration_number VARCHAR(40) NOT NULL,
    death_at            TIMESTAMPTZ NOT NULL,
    immediate_cause     VARCHAR(255) NOT NULL,
    antecedent_cause    VARCHAR(255),
    manner              VARCHAR(40),
    informant           VARCHAR(160),
    registered_by       UUID,
    created_by          UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0
);

-- Bio-medical waste log (BMW Management Rules 2016): colour category, weight, handover.
CREATE TABLE IF NOT EXISTS statutory.bmw_log (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    category        VARCHAR(20) NOT NULL,
    weight_kg       NUMERIC(10, 3) NOT NULL,
    manifest_number VARCHAR(60),
    handed_to       VARCHAR(160),
    collected_at    TIMESTAMPTZ NOT NULL,
    recorded_by     UUID,
    created_by      UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version         BIGINT NOT NULL DEFAULT 0
);

-- IDSP notification (Integrated Disease Surveillance Programme).
CREATE TABLE IF NOT EXISTS statutory.idsp_notification (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    disease_code  VARCHAR(40) NOT NULL,
    notified_at   TIMESTAMPTZ NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'notified',
    notes         TEXT,
    registered_by UUID,
    created_by    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS mlc_case_hospital_idx ON statutory.mlc_case (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS birth_register_hospital_idx ON statutory.birth_register (hospital_id, birth_at DESC);
CREATE INDEX IF NOT EXISTS death_register_hospital_idx ON statutory.death_register (hospital_id, death_at DESC);
CREATE INDEX IF NOT EXISTS bmw_log_hospital_idx ON statutory.bmw_log (hospital_id, collected_at DESC);
CREATE INDEX IF NOT EXISTS idsp_notification_hospital_idx ON statutory.idsp_notification (hospital_id, notified_at DESC);

-- Schedule H / H1 / X drives the statutory dispensing register.
ALTER TABLE pharmacy.pharmacy_stock
    ADD COLUMN IF NOT EXISTS schedule VARCHAR(10) NOT NULL DEFAULT 'OTC';
