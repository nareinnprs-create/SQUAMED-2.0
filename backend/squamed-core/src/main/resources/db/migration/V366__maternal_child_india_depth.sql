-- V366: Maternal, Newborn & Child Health India depth module.
-- Schema maternalchild: high-risk pregnancy, partogram, CTG, deliveries, MTP, PCPNDT,
-- NICU, KMC, MCP card, referral transport, IMNCI, malnutrition, UIP, growth and paediatric dose checks.
-- Additive and idempotent. Rollback note: drop schema maternalchild cascade and delete maternalchild:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS maternalchild;

CREATE TABLE IF NOT EXISTS maternalchild.high_risk_pregnancy (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id   UUID NOT NULL REFERENCES patient.patient_record(id),
    gravida      INT,
    para         INT,
    risk_factors TEXT,
    risk_level   VARCHAR(40) NOT NULL,
    edd          DATE,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DELIVERED', 'CLOSED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_high_risk_hospital_status
    ON maternalchild.high_risk_pregnancy (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_high_risk_patient
    ON maternalchild.high_risk_pregnancy (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.partogram (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id          UUID NOT NULL REFERENCES patient.patient_record(id),
    admission_id        UUID REFERENCES ipd.admission(id) ON DELETE SET NULL,
    cervical_dilation_cm NUMERIC(4, 1),
    fetal_heart_rate    INT,
    contractions        VARCHAR(200),
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status              VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_partogram_hospital_status
    ON maternalchild.partogram (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_partogram_patient
    ON maternalchild.partogram (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.ctg_record (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    trace_summary TEXT,
    category      VARCHAR(20) NOT NULL CHECK (category IN ('CATEGORY_I', 'CATEGORY_II', 'CATEGORY_III')),
    status        VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED', 'ESCALATED')),
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_ctg_hospital_status
    ON maternalchild.ctg_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_ctg_patient
    ON maternalchild.ctg_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.delivery_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    delivery_type   VARCHAR(20) NOT NULL CHECK (delivery_type IN ('NORMAL', 'ASSISTED', 'LSCS')),
    outcome         VARCHAR(200),
    baby_sex        VARCHAR(20),
    birth_weight_g  INT,
    delivered_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status          VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'REFERRED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_delivery_hospital_status
    ON maternalchild.delivery_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_delivery_patient
    ON maternalchild.delivery_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.mtp_case (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    gestation_weeks  INT NOT NULL,
    approval_ref     VARCHAR(120),
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'COMPLETED', 'REJECTED')),
    approved_by      UUID,
    approved_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_mtp_hospital_status
    ON maternalchild.mtp_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_mtp_patient
    ON maternalchild.mtp_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.pcpndt_form (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    form_type       VARCHAR(10) NOT NULL CHECK (form_type IN ('F', 'III')),
    registration_no VARCHAR(80),
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED')),
    submitted_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_pcpndt_hospital_status
    ON maternalchild.pcpndt_form (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_pcpndt_patient
    ON maternalchild.pcpndt_form (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.nicu_admission (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID REFERENCES patient.patient_record(id),
    baby_name       VARCHAR(160),
    birth_weight_g  INT,
    gestation_weeks INT,
    nicu_level      VARCHAR(20) NOT NULL CHECK (nicu_level IN ('SNCU', 'NICU_LEVEL_II', 'NICU_LEVEL_III')),
    status          VARCHAR(20) NOT NULL DEFAULT 'ADMITTED' CHECK (status IN ('ADMITTED', 'DISCHARGED', 'TRANSFERRED')),
    admitted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    discharged_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_nicu_hospital_status
    ON maternalchild.nicu_admission (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_nicu_patient
    ON maternalchild.nicu_admission (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.kmc_record (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID REFERENCES patient.patient_record(id),
    mother_name   VARCHAR(160),
    hours_per_day NUMERIC(4, 1),
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED')),
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_kmc_hospital_status
    ON maternalchild.kmc_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_kmc_patient
    ON maternalchild.kmc_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.mcp_card_entry (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID NOT NULL REFERENCES patient.patient_record(id),
    milestone   VARCHAR(160) NOT NULL,
    due_date    DATE,
    completed   BOOLEAN NOT NULL DEFAULT FALSE,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_mcp_hospital_status
    ON maternalchild.mcp_card_entry (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_mcp_patient
    ON maternalchild.mcp_card_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.referral_transport (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID REFERENCES patient.patient_record(id),
    from_facility VARCHAR(200),
    to_facility   VARCHAR(200) NOT NULL,
    reason        TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'DISPATCHED', 'COMPLETED')),
    dispatched_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_transport_hospital_status
    ON maternalchild.referral_transport (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_transport_patient
    ON maternalchild.referral_transport (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.imnci_assessment (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    age_months    INT,
    danger_signs  TEXT,
    classification VARCHAR(200),
    status        VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'REFERRED')),
    assessed_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_imnci_hospital_status
    ON maternalchild.imnci_assessment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_imnci_patient
    ON maternalchild.imnci_assessment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.malnutrition_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id        UUID NOT NULL REFERENCES patient.patient_record(id),
    weight_for_height VARCHAR(80),
    grade             VARCHAR(10) NOT NULL CHECK (grade IN ('SAM', 'MAM')),
    status            VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'DISCHARGED')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_malnutrition_hospital_status
    ON maternalchild.malnutrition_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_malnutrition_patient
    ON maternalchild.malnutrition_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.uip_immunization (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    vaccine_code    VARCHAR(60) NOT NULL,
    dose_number     INT NOT NULL,
    aefi            BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'ADMINISTERED', 'MISSED')),
    administered_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_uip_hospital_status
    ON maternalchild.uip_immunization (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_uip_patient
    ON maternalchild.uip_immunization (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.growth_chart_entry (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID NOT NULL REFERENCES patient.patient_record(id),
    age_months  INT NOT NULL,
    weight_kg   NUMERIC(5, 2) NOT NULL,
    height_cm   NUMERIC(5, 2),
    status      VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_growth_hospital_status
    ON maternalchild.growth_chart_entry (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_growth_patient
    ON maternalchild.growth_chart_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS maternalchild.paediatric_dose_check (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_name       VARCHAR(200) NOT NULL,
    weight_kg       NUMERIC(5, 2) NOT NULL,
    calculated_dose VARCHAR(120),
    status          VARCHAR(20) NOT NULL DEFAULT 'CHECKED' CHECK (status IN ('CHECKED', 'OVERRIDDEN')),
    checked_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_maternalchild_paediatric_dose_hospital_status
    ON maternalchild.paediatric_dose_check (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_maternalchild_paediatric_dose_patient
    ON maternalchild.paediatric_dose_check (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'maternalchild', 'read', 'case', 'Read maternal, newborn and child health records'),
    (gen_random_uuid(), 'maternalchild', 'write', 'case', 'Manage maternal, newborn and child health records'),
    (gen_random_uuid(), 'maternalchild', 'manage', 'pcpndt', 'Manage and submit PCPNDT forms')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'maternalchild:read:case'),
        ('SYSTEM_ADMIN', 'maternalchild:write:case'),
        ('SYSTEM_ADMIN', 'maternalchild:manage:pcpndt'),
        ('HOSPITAL_ADMIN', 'maternalchild:read:case'),
        ('HOSPITAL_ADMIN', 'maternalchild:write:case'),
        ('HOSPITAL_ADMIN', 'maternalchild:manage:pcpndt'),
        ('DOCTOR', 'maternalchild:read:case'),
        ('DOCTOR', 'maternalchild:write:case'),
        ('DOCTOR', 'maternalchild:manage:pcpndt'),
        ('NURSE', 'maternalchild:read:case'),
        ('NURSE', 'maternalchild:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
