-- V323: OT / Anesthesia / CSSD depth (pre-op checklist, anesthesia record, implants billing, recovery, CSSD cycles).
-- Additive and idempotent. Rollback note: drop schema otops cascade and delete otops grants.

CREATE SCHEMA IF NOT EXISTS otops;

CREATE TABLE IF NOT EXISTS otops.preop_checklist (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    surgery_id       UUID,
    checklist_items  JSONB NOT NULL DEFAULT '[]'::jsonb,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    completed_by     UUID,
    completed_at     TIMESTAMPTZ,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otops_preop_status CHECK (status IN ('PENDING', 'COMPLETED'))
);

CREATE INDEX IF NOT EXISTS idx_otops_preop_hospital_status
    ON otops.preop_checklist (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otops_preop_patient
    ON otops.preop_checklist (patient_id);

CREATE TABLE IF NOT EXISTS otops.anesthesia_record (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    patient_id                UUID NOT NULL,
    surgery_id                UUID,
    anesthesia_type           VARCHAR(20) NOT NULL,
    asa_grade                 VARCHAR(10),
    preop_hr                  INT,
    preop_bp_sys              INT,
    preop_bp_dia              INT,
    induction_agents          JSONB NOT NULL DEFAULT '[]'::jsonb,
    airway                    VARCHAR(120),
    intraop_events            JSONB NOT NULL DEFAULT '[]'::jsonb,
    estimated_blood_loss_ml   INT,
    fluids_ml                 INT,
    urine_output_ml           INT,
    status                    VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    started_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at              TIMESTAMPTZ,
    notes                     TEXT,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otops_anesthesia_type CHECK (anesthesia_type IN ('GENERAL', 'SPINAL', 'EPIDURAL', 'LOCAL', 'SEDATION')),
    CONSTRAINT chk_otops_anesthesia_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED'))
);

CREATE INDEX IF NOT EXISTS idx_otops_anesthesia_hospital_status
    ON otops.anesthesia_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otops_anesthesia_patient
    ON otops.anesthesia_record (patient_id);
CREATE INDEX IF NOT EXISTS idx_otops_anesthesia_surgery
    ON otops.anesthesia_record (surgery_id);

CREATE TABLE IF NOT EXISTS otops.or_implant_use (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    surgery_id      UUID,
    patient_id      UUID NOT NULL,
    encounter_id    UUID,
    item_code       VARCHAR(100),
    item_name       VARCHAR(255) NOT NULL,
    batch_number    VARCHAR(100),
    serial_number   VARCHAR(100),
    quantity        INT NOT NULL DEFAULT 1,
    unit_price_inr  NUMERIC(12, 2) NOT NULL,
    gst_rate        NUMERIC(5, 2) NOT NULL DEFAULT 0,
    billed          BOOLEAN NOT NULL DEFAULT FALSE,
    charge_id       UUID,
    used_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otops_implant_quantity CHECK (quantity >= 1),
    CONSTRAINT chk_otops_implant_price CHECK (unit_price_inr >= 0),
    CONSTRAINT chk_otops_implant_gst CHECK (gst_rate >= 0)
);

CREATE INDEX IF NOT EXISTS idx_otops_implant_hospital_billed
    ON otops.or_implant_use (hospital_id, billed);
CREATE INDEX IF NOT EXISTS idx_otops_implant_patient
    ON otops.or_implant_use (patient_id);
CREATE INDEX IF NOT EXISTS idx_otops_implant_surgery
    ON otops.or_implant_use (surgery_id);

CREATE TABLE IF NOT EXISTS otops.recovery_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    surgery_id      UUID,
    aldrete_score   INT,
    bp_systolic     INT,
    bp_diastolic    INT,
    heart_rate      INT,
    spo2            INT,
    pain_score      INT,
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_RECOVERY',
    admitted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    discharged_at   TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otops_recovery_status CHECK (status IN ('IN_RECOVERY', 'DISCHARGED', 'TRANSFERRED'))
);

CREATE INDEX IF NOT EXISTS idx_otops_recovery_hospital_status
    ON otops.recovery_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otops_recovery_patient
    ON otops.recovery_record (patient_id);

CREATE TABLE IF NOT EXISTS otops.cssd_cycle (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    cycle_number          VARCHAR(60) NOT NULL,
    load_type             VARCHAR(60) NOT NULL,
    items                 JSONB NOT NULL DEFAULT '[]'::jsonb,
    sterilizer             VARCHAR(120),
    cycle_started_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    cycle_completed_at    TIMESTAMPTZ,
    biological_indicator  VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    status                VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    released_by           UUID,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otops_cssd_bio CHECK (biological_indicator IN ('PASS', 'FAIL', 'PENDING')),
    CONSTRAINT chk_otops_cssd_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'QUARANTINED', 'RELEASED'))
);

CREATE INDEX IF NOT EXISTS idx_otops_cssd_hospital_status
    ON otops.cssd_cycle (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'otops', 'read',   'case', 'View OT pre-op checklists, anesthesia, implants, recovery and CSSD cycles'),
    (gen_random_uuid(), 'otops', 'write',  'case', 'Record OT pre-op checklists, anesthesia, implants and recovery'),
    (gen_random_uuid(), 'otops', 'manage', 'cssd', 'Create and update CSSD sterilization cycles')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'otops:read:case'),
        ('SYSTEM_ADMIN', 'otops:write:case'),
        ('SYSTEM_ADMIN', 'otops:manage:cssd'),
        ('HOSPITAL_ADMIN', 'otops:read:case'),
        ('HOSPITAL_ADMIN', 'otops:write:case'),
        ('HOSPITAL_ADMIN', 'otops:manage:cssd'),
        ('DOCTOR', 'otops:read:case'),
        ('DOCTOR', 'otops:write:case'),
        ('DOCTOR', 'otops:manage:cssd'),
        ('NURSE', 'otops:read:case'),
        ('NURSE', 'otops:write:case'),
        ('NURSE', 'otops:manage:cssd'),
        ('SURGEON', 'otops:read:case'),
        ('SURGEON', 'otops:write:case'),
        ('SURGEON', 'otops:manage:cssd'),
        ('ANAESTHESIOLOGIST', 'otops:read:case'),
        ('ANAESTHESIOLOGIST', 'otops:write:case'),
        ('ANAESTHESIOLOGIST', 'otops:manage:cssd'),
        ('OT_TECHNICIAN', 'otops:read:case'),
        ('OT_TECHNICIAN', 'otops:write:case'),
        ('OT_TECHNICIAN', 'otops:manage:cssd'),
        ('CSSD_TECHNICIAN', 'otops:read:case'),
        ('CSSD_TECHNICIAN', 'otops:write:case'),
        ('CSSD_TECHNICIAN', 'otops:manage:cssd')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
