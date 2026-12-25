-- V319: India Maternity / Labour & Delivery / NICU depth module (IND-04 / IND-05 / CLN-09 / CLN-10).
-- High-risk pregnancy registry, partogram, delivery record, MTP/PCPNDT register and NICU/SNCU admissions.
-- Additive and idempotent. Rollback note: drop schema maternityops cascade and delete the
-- maternityops:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS maternityops;

CREATE TABLE IF NOT EXISTS maternityops.high_risk_pregnancy (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    gravida       INTEGER,
    para          INTEGER,
    lmp           DATE,
    edd           DATE,
    risk_factors  JSONB,
    risk_level    VARCHAR(20) NOT NULL DEFAULT 'LOW',
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_maternityops_pregnancy_risk CHECK (risk_level IN ('LOW', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_maternityops_pregnancy_status CHECK (status IN ('ACTIVE', 'DELIVERED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_maternityops_pregnancy_hospital
    ON maternityops.high_risk_pregnancy (hospital_id, status, risk_level);
CREATE INDEX IF NOT EXISTS idx_maternityops_pregnancy_patient
    ON maternityops.high_risk_pregnancy (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternityops.partogram_record (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    admission_id           UUID,
    recorded_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    cervical_dilation_cm   DOUBLE PRECISION,
    fetal_heart_rate       INTEGER,
    contractions_per_10min INTEGER,
    membrane_status        VARCHAR(40),
    bp_systolic            INTEGER,
    bp_diastolic           INTEGER,
    temperature            DOUBLE PRECISION,
    urine_output           DOUBLE PRECISION,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternityops_partogram_hospital
    ON maternityops.partogram_record (hospital_id, patient_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS maternityops.delivery_record (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    admission_id     UUID,
    delivery_type    VARCHAR(20) NOT NULL,
    outcome          VARCHAR(20) NOT NULL,
    baby_sex         VARCHAR(20),
    birth_weight_kg  DOUBLE PRECISION,
    apgar_1          INTEGER,
    apgar_5          INTEGER,
    delivered_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    blood_loss_ml    INTEGER,
    placenta_complete BOOLEAN NOT NULL DEFAULT FALSE,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_maternityops_delivery_type CHECK (delivery_type IN ('NORMAL', 'ASSISTED', 'CESAREAN', 'OTHER')),
    CONSTRAINT chk_maternityops_delivery_outcome CHECK (outcome IN ('LIVE_BIRTH', 'STILL_BIRTH', 'MATERNAL_DEATH'))
);
CREATE INDEX IF NOT EXISTS idx_maternityops_delivery_hospital
    ON maternityops.delivery_record (hospital_id, delivered_at DESC);
CREATE INDEX IF NOT EXISTS idx_maternityops_delivery_patient
    ON maternityops.delivery_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternityops.mtp_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    mtp_number        VARCHAR(60) NOT NULL,
    gestation_weeks   DOUBLE PRECISION,
    indication        TEXT,
    method            VARCHAR(120),
    consent_recorded  BOOLEAN NOT NULL DEFAULT FALSE,
    pc_pndt_compliant BOOLEAN NOT NULL DEFAULT FALSE,
    performed_at      TIMESTAMPTZ,
    performed_by      VARCHAR(200),
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternityops_mtp_hospital
    ON maternityops.mtp_record (hospital_id, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_maternityops_mtp_number
    ON maternityops.mtp_record (hospital_id, mtp_number);

CREATE TABLE IF NOT EXISTS maternityops.nicu_admission (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    admission_id           UUID,
    birth_weight_kg        DOUBLE PRECISION,
    gestational_age_weeks  DOUBLE PRECISION,
    nicu_level             VARCHAR(20) NOT NULL DEFAULT 'LEVEL_II',
    status                 VARCHAR(20) NOT NULL DEFAULT 'ADMITTED',
    admitted_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    discharged_at          TIMESTAMPTZ,
    kmc_started            BOOLEAN NOT NULL DEFAULT FALSE,
    immunization_due_date  DATE,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_maternityops_nicu_level CHECK (nicu_level IN ('LEVEL_II', 'LEVEL_III')),
    CONSTRAINT chk_maternityops_nicu_status CHECK (status IN ('ADMITTED', 'DISCHARGED', 'TRANSFERRED'))
);
CREATE INDEX IF NOT EXISTS idx_maternityops_nicu_hospital
    ON maternityops.nicu_admission (hospital_id, status, nicu_level);
CREATE INDEX IF NOT EXISTS idx_maternityops_nicu_patient
    ON maternityops.nicu_admission (hospital_id, patient_id);

-- Permissions (domain:action:resource => maternityops:read:case, maternityops:write:case).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('maternityops', 'read', 'case', 'Read high-risk pregnancy, partogram, delivery, MTP/PCPNDT and NICU/SNCU records'),
    ('maternityops', 'write', 'case', 'Record high-risk pregnancy, partogram, delivery, MTP/PCPNDT and NICU/SNCU records')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'maternityops:read:case'),
        ('SYSTEM_ADMIN', 'maternityops:write:case'),
        ('HOSPITAL_ADMIN', 'maternityops:read:case'),
        ('HOSPITAL_ADMIN', 'maternityops:write:case'),
        ('DOCTOR', 'maternityops:read:case'),
        ('DOCTOR', 'maternityops:write:case'),
        ('NURSE', 'maternityops:read:case'),
        ('NURSE', 'maternityops:write:case'),
        ('OBSTETRICIAN', 'maternityops:read:case'),
        ('OBSTETRICIAN', 'maternityops:write:case'),
        ('NEONATOLOGIST', 'maternityops:read:case'),
        ('NEONATOLOGIST', 'maternityops:write:case'),
        ('PAEDIATRICIAN', 'maternityops:read:case'),
        ('PAEDIATRICIAN', 'maternityops:write:case'),
        ('LABOUR_ROOM_NURSE', 'maternityops:read:case'),
        ('LABOUR_ROOM_NURSE', 'maternityops:write:case'),
        ('READ_ONLY_VIEWER', 'maternityops:read:case'),
        ('ANAESTHESIOLOGIST', 'maternityops:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
