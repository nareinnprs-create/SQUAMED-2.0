-- V321: Critical Care depth (ICU flowsheet, ventilator, infusion, NEWS/MEWS, code blue).
-- Additive and idempotent. Rollback note: drop schema criticalcare cascade and delete criticalcare grants.

CREATE SCHEMA IF NOT EXISTS criticalcare;

CREATE TABLE IF NOT EXISTS criticalcare.icu_flow_sheet (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    admission_id      UUID,
    shift             VARCHAR(20) NOT NULL,
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    gcs               INT,
    map_mmhg          INT,
    heart_rate        INT,
    spo2              INT,
    respiratory_rate  INT,
    temperature_c     DOUBLE PRECISION,
    urine_output_ml   DOUBLE PRECISION,
    fluid_balance_ml  DOUBLE PRECISION,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_criticalcare_flow_shift CHECK (shift IN ('MORNING', 'EVENING', 'NIGHT'))
);

CREATE INDEX IF NOT EXISTS idx_criticalcare_flow_patient_time
    ON criticalcare.icu_flow_sheet (patient_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_criticalcare_flow_hospital_time
    ON criticalcare.icu_flow_sheet (hospital_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS criticalcare.ventilator_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    admission_id      UUID,
    mode              VARCHAR(50) NOT NULL,
    fio2_pct          DOUBLE PRECISION,
    peep_cmh2o        DOUBLE PRECISION,
    tidal_volume_ml   INT,
    respiratory_rate  INT,
    plateau_pressure  DOUBLE PRECISION,
    spo2              INT,
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_criticalcare_vent_patient_time
    ON criticalcare.ventilator_record (patient_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_criticalcare_vent_hospital_time
    ON criticalcare.ventilator_record (hospital_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS criticalcare.infusion_record (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    drug_name    VARCHAR(255) NOT NULL,
    dose         VARCHAR(100),
    unit         VARCHAR(40),
    rate_ml_hr   DOUBLE PRECISION,
    start_time   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    end_time     TIMESTAMPTZ,
    status       VARCHAR(20) NOT NULL DEFAULT 'RUNNING',
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_criticalcare_infusion_status CHECK (status IN ('RUNNING', 'STOPPED'))
);

CREATE INDEX IF NOT EXISTS idx_criticalcare_infusion_patient
    ON criticalcare.infusion_record (patient_id, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_criticalcare_infusion_hospital_status
    ON criticalcare.infusion_record (hospital_id, status);

CREATE TABLE IF NOT EXISTS criticalcare.news_score (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    admission_id     UUID,
    score            INT NOT NULL,
    risk_level       VARCHAR(10) NOT NULL,
    triggers         JSONB NOT NULL DEFAULT '[]'::jsonb,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged     BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_by  UUID,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_criticalcare_news_score CHECK (score BETWEEN 0 AND 20),
    CONSTRAINT chk_criticalcare_news_risk CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH'))
);

CREATE INDEX IF NOT EXISTS idx_criticalcare_news_patient_time
    ON criticalcare.news_score (patient_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_criticalcare_news_hospital_risk
    ON criticalcare.news_score (hospital_id, risk_level, acknowledged);

CREATE TABLE IF NOT EXISTS criticalcare.code_blue_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID,
    location     VARCHAR(200) NOT NULL DEFAULT 'ICU',
    called_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    arrived_at   TIMESTAMPTZ,
    rosc_at      TIMESTAMPTZ,
    outcome      VARCHAR(20) NOT NULL DEFAULT 'ONGOING',
    team_lead    VARCHAR(200),
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_criticalcare_code_blue_outcome CHECK (outcome IN ('ROSC', 'DECEASED', 'ONGOING'))
);

CREATE INDEX IF NOT EXISTS idx_criticalcare_code_blue_hospital_called
    ON criticalcare.code_blue_event (hospital_id, called_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'criticalcare', 'read',  'flow', 'View ICU flowsheets, ventilator, infusion, NEWS and code blue records'),
    (gen_random_uuid(), 'criticalcare', 'write', 'flow', 'Record ICU flowsheets, ventilator, infusion, NEWS and code blue records')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'criticalcare:read:flow'),
        ('SYSTEM_ADMIN', 'criticalcare:write:flow'),
        ('HOSPITAL_ADMIN', 'criticalcare:read:flow'),
        ('HOSPITAL_ADMIN', 'criticalcare:write:flow'),
        ('DOCTOR', 'criticalcare:read:flow'),
        ('DOCTOR', 'criticalcare:write:flow'),
        ('NURSE', 'criticalcare:read:flow'),
        ('NURSE', 'criticalcare:write:flow'),
        ('ICU_PHYSICIAN', 'criticalcare:read:flow'),
        ('ICU_PHYSICIAN', 'criticalcare:write:flow'),
        ('ICU_NURSE', 'criticalcare:read:flow'),
        ('ICU_NURSE', 'criticalcare:write:flow')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
