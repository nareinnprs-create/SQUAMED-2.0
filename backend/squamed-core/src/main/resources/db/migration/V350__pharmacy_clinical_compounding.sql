-- V350: Pharmacy Clinical & Compounding depth module.
-- Schema pharmacyplus: compounding orders, unit-dose carts, NDPS register, Schedule H register,
-- clinical medication reconciliation, drug interaction checks and pharmacy returns.
-- Additive and idempotent. Rollback note: drop schema pharmacyplus cascade and delete pharmacyplus:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS pharmacyplus;

CREATE TABLE IF NOT EXISTS pharmacyplus.compounding_order (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID NOT NULL REFERENCES patient.patient_record(id),
    order_type  VARCHAR(20) NOT NULL CHECK (order_type IN ('IV', 'CHEMO', 'TPN')),
    formula     TEXT NOT NULL,
    dose        VARCHAR(120),
    prepared_by UUID,
    checked_by  UUID,
    status      VARCHAR(20) NOT NULL DEFAULT 'ORDERED'
                CHECK (status IN ('ORDERED', 'PREPARED', 'CHECKED', 'DISPENSED', 'CANCELLED')),
    prepared_at TIMESTAMPTZ,
    expiry_at   TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_compounding_hospital_status
    ON pharmacyplus.compounding_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_compounding_patient
    ON pharmacyplus.compounding_order (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.unit_dose_cart (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    ward        VARCHAR(120) NOT NULL,
    patient_id  UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_name   VARCHAR(200) NOT NULL,
    dose        VARCHAR(120) NOT NULL,
    frequency   VARCHAR(80),
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                CHECK (status IN ('PENDING', 'FILLED', 'VERIFIED', 'DISPENSED')),
    filled_by   UUID,
    verified_by UUID,
    filled_at   TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_unitdose_hospital_status
    ON pharmacyplus.unit_dose_cart (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_unitdose_patient
    ON pharmacyplus.unit_dose_cart (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.ndps_register (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    drug_name        VARCHAR(200) NOT NULL,
    batch_no         VARCHAR(80),
    quantity         NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    transaction_type VARCHAR(20) NOT NULL CHECK (transaction_type IN ('RECEIPT', 'ISSUE', 'DESTRUCTION', 'BALANCE')),
    patient_id       UUID REFERENCES patient.patient_record(id),
    witness_id       UUID,
    recorded_by      UUID,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status           VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'VERIFIED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_ndps_hospital_type
    ON pharmacyplus.ndps_register (hospital_id, transaction_type);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_ndps_patient
    ON pharmacyplus.ndps_register (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.schedule_h_register (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL REFERENCES hospital_config.hospital(id),
    drug_name      VARCHAR(200) NOT NULL,
    schedule_class VARCHAR(10) NOT NULL CHECK (schedule_class IN ('H', 'H1', 'X')),
    patient_id     UUID REFERENCES patient.patient_record(id),
    prescriber_name VARCHAR(160),
    quantity       NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    dispensed_by   UUID,
    dispensed_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status         VARCHAR(20) NOT NULL DEFAULT 'DISPENSED' CHECK (status IN ('DISPENSED', 'CANCELLED')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_scheduleh_hospital_class
    ON pharmacyplus.schedule_h_register (hospital_id, schedule_class);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_scheduleh_patient
    ON pharmacyplus.schedule_h_register (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.clinical_med_rec (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    encounter_id     UUID REFERENCES clinical.encounter(id),
    medication_list  TEXT,
    discrepancies    TEXT,
    recommendations  TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REVIEWED', 'COMPLETED')),
    reviewed_by      UUID,
    reviewed_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_medrec_hospital_status
    ON pharmacyplus.clinical_med_rec (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_medrec_patient
    ON pharmacyplus.clinical_med_rec (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.drug_interaction_check (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID NOT NULL REFERENCES patient.patient_record(id),
    drug_a          VARCHAR(200) NOT NULL,
    drug_b          VARCHAR(200) NOT NULL,
    severity        VARCHAR(20) NOT NULL CHECK (severity IN ('MINOR', 'MODERATE', 'MAJOR', 'CONTRAINDICATED')),
    recommendation  TEXT,
    override_reason TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'FLAGGED' CHECK (status IN ('FLAGGED', 'OVERRIDDEN', 'RESOLVED')),
    checked_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_interaction_hospital_status
    ON pharmacyplus.drug_interaction_check (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_interaction_patient
    ON pharmacyplus.drug_interaction_check (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacyplus.pharmacy_return (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID REFERENCES patient.patient_record(id),
    drug_name   VARCHAR(200) NOT NULL,
    quantity    NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    reason      TEXT,
    status      VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CREDITED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_return_hospital_status
    ON pharmacyplus.pharmacy_return (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_pharmacyplus_return_patient
    ON pharmacyplus.pharmacy_return (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'pharmacyplus', 'read', 'case', 'Read pharmacy compounding, unit-dose, NDPS, Schedule H, medication reconciliation, interactions and returns'),
    (gen_random_uuid(), 'pharmacyplus', 'write', 'case', 'Manage pharmacy compounding, unit-dose, Schedule H, medication reconciliation, interactions and returns'),
    (gen_random_uuid(), 'pharmacyplus', 'manage', 'ndps', 'Record and verify NDPS controlled drug register entries')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'pharmacyplus:read:case'),
        ('SYSTEM_ADMIN', 'pharmacyplus:write:case'),
        ('SYSTEM_ADMIN', 'pharmacyplus:manage:ndps'),
        ('HOSPITAL_ADMIN', 'pharmacyplus:read:case'),
        ('HOSPITAL_ADMIN', 'pharmacyplus:write:case'),
        ('HOSPITAL_ADMIN', 'pharmacyplus:manage:ndps'),
        ('PHARMACIST', 'pharmacyplus:read:case'),
        ('PHARMACIST', 'pharmacyplus:write:case'),
        ('PHARMACIST', 'pharmacyplus:manage:ndps'),
        ('DOCTOR', 'pharmacyplus:read:case'),
        ('DOCTOR', 'pharmacyplus:write:case'),
        ('NURSE', 'pharmacyplus:read:case'),
        ('NURSE', 'pharmacyplus:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
