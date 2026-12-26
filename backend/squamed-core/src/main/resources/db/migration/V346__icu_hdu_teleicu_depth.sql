-- V346: ICU / HDU / Tele-ICU depth module (Wave 8).
-- Schema icuops: HDU flowsheets, ventilator weaning, infusion pumps, NEWS-MEWS scores,
-- code blue events, tele-ICU consults and device telemetry. Additive and idempotent.
-- Rollback note: drop schema icuops cascade and delete the icuops:* permissions/grants.

CREATE SCHEMA IF NOT EXISTS icuops;

CREATE TABLE IF NOT EXISTS icuops.hdu_flow_sheet (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    admission_id     UUID,
    shift            VARCHAR(20),
    gcs              INTEGER,
    map_mmhg         INTEGER,
    urine_ml         INTEGER,
    fluid_balance_ml INTEGER,
    notes            TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'RECORDED',
    recorded_by      UUID,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_flowsheet_gcs CHECK (gcs IS NULL OR gcs BETWEEN 3 AND 15),
    CONSTRAINT chk_icuops_flowsheet_map CHECK (map_mmhg IS NULL OR map_mmhg BETWEEN 0 AND 250)
);
CREATE INDEX IF NOT EXISTS idx_icuops_flowsheet_hospital
    ON icuops.hdu_flow_sheet (hospital_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_icuops_flowsheet_patient
    ON icuops.hdu_flow_sheet (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS icuops.vent_weaning (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    mode             VARCHAR(40) NOT NULL,
    fio2_pct         INTEGER,
    peep_cmh2o       INTEGER,
    tidal_volume_ml  INTEGER,
    rsbi             NUMERIC(8, 2),
    weaning_readiness VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    status           VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    assessed_by      UUID,
    assessed_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_vent_readiness CHECK (weaning_readiness IN ('READY', 'NOT_READY', 'IN_PROGRESS', 'EXTUBATED')),
    CONSTRAINT chk_icuops_vent_status CHECK (status IN ('READY', 'NOT_READY', 'IN_PROGRESS', 'EXTUBATED'))
);
CREATE INDEX IF NOT EXISTS idx_icuops_vent_hospital
    ON icuops.vent_weaning (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_icuops_vent_patient
    ON icuops.vent_weaning (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS icuops.infusion_pump (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id   UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_name    VARCHAR(160) NOT NULL,
    rate_ml_hr   NUMERIC(10, 2) NOT NULL,
    dose         VARCHAR(120),
    pump_code    VARCHAR(80),
    status       VARCHAR(20) NOT NULL DEFAULT 'RUNNING',
    started_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    stopped_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_infusion_status CHECK (status IN ('RUNNING', 'PAUSED', 'STOPPED')),
    CONSTRAINT chk_icuops_infusion_rate CHECK (rate_ml_hr >= 0)
);
CREATE INDEX IF NOT EXISTS idx_icuops_infusion_hospital
    ON icuops.infusion_pump (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_icuops_infusion_patient
    ON icuops.infusion_pump (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS icuops.news_mews_score (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    score         INTEGER NOT NULL,
    risk_level    VARCHAR(20) NOT NULL DEFAULT 'LOW',
    respiration   INTEGER,
    spo2          INTEGER,
    bp_sys        INTEGER,
    pulse         INTEGER,
    temperature   NUMERIC(4, 1),
    consciousness VARCHAR(40),
    escalated     BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_news_risk CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_icuops_news_score CHECK (score >= 0)
);
CREATE INDEX IF NOT EXISTS idx_icuops_news_hospital
    ON icuops.news_mews_score (hospital_id, risk_level, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_icuops_news_patient
    ON icuops.news_mews_score (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS icuops.code_blue_event (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID REFERENCES patient.patient_record(id),
    location    VARCHAR(200) NOT NULL,
    called_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    team_lead   UUID,
    outcome     VARCHAR(80),
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ended_at    TIMESTAMPTZ,
    notes       TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_code_blue_status CHECK (status IN ('ACTIVE', 'ENDED', 'OUTCOME_RECORDED'))
);
CREATE INDEX IF NOT EXISTS idx_icuops_code_blue_hospital
    ON icuops.code_blue_event (hospital_id, status, called_at DESC);

CREATE TABLE IF NOT EXISTS icuops.tele_icu_consult (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id         UUID NOT NULL REFERENCES patient.patient_record(id),
    requesting_hospital VARCHAR(200),
    specialist_name    VARCHAR(160),
    reason             TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    responded_at       TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_teleicu_status CHECK (status IN ('REQUESTED', 'ACCEPTED', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_icuops_teleicu_hospital
    ON icuops.tele_icu_consult (hospital_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_icuops_teleicu_patient
    ON icuops.tele_icu_consult (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS icuops.device_telemetry (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id   UUID REFERENCES patient.patient_record(id),
    device_code  VARCHAR(80) NOT NULL,
    device_type  VARCHAR(60) NOT NULL,
    metric_name  VARCHAR(80) NOT NULL,
    metric_value NUMERIC(12, 3) NOT NULL,
    unit         VARCHAR(40),
    status       VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    recorded_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_icuops_device_status CHECK (status IN ('ONLINE', 'OFFLINE', 'ALARM'))
);
CREATE INDEX IF NOT EXISTS idx_icuops_device_hospital
    ON icuops.device_telemetry (hospital_id, status, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_icuops_device_patient
    ON icuops.device_telemetry (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'icuops', 'read', 'case', 'Read ICU/HDU flowsheets, ventilation, infusions, NEWS-MEWS, code blue, tele-ICU and device telemetry'),
    (gen_random_uuid(), 'icuops', 'write', 'case', 'Record and update ICU/HDU flowsheets, ventilation, infusions, NEWS-MEWS, code blue and device telemetry'),
    (gen_random_uuid(), 'icuops', 'manage', 'teleicu', 'Manage tele-ICU consult requests and responses')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'icuops:read:case'),
        ('SYSTEM_ADMIN', 'icuops:write:case'),
        ('SYSTEM_ADMIN', 'icuops:manage:teleicu'),
        ('HOSPITAL_ADMIN', 'icuops:read:case'),
        ('HOSPITAL_ADMIN', 'icuops:write:case'),
        ('HOSPITAL_ADMIN', 'icuops:manage:teleicu'),
        ('DOCTOR', 'icuops:read:case'),
        ('DOCTOR', 'icuops:write:case'),
        ('DOCTOR', 'icuops:manage:teleicu'),
        ('NURSE', 'icuops:read:case'),
        ('NURSE', 'icuops:write:case'),
        ('NURSE', 'icuops:manage:teleicu'),
        ('ICU_PHYSICIAN', 'icuops:read:case'),
        ('ICU_PHYSICIAN', 'icuops:write:case'),
        ('ICU_PHYSICIAN', 'icuops:manage:teleicu'),
        ('ICU_NURSE', 'icuops:read:case'),
        ('ICU_NURSE', 'icuops:write:case'),
        ('ICU_NURSE', 'icuops:manage:teleicu')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
