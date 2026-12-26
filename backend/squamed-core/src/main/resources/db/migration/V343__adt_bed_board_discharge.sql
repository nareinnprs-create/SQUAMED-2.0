-- V343: ADT, Bed Board & Discharge module.
-- Schema adtops: admissions, bed reservations, transfers, discharge plans/summaries, TTO items, birth/death records.
-- Additive and idempotent. Rollback note: drop schema adtops cascade and delete the adtops:* permissions/grants.

CREATE SCHEMA IF NOT EXISTS adtops;

CREATE TABLE IF NOT EXISTS adtops.adt_admission (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL REFERENCES patient.patient_record(id),
    encounter_id           UUID,
    admission_type         VARCHAR(30) NOT NULL,
    ward                   VARCHAR(80),
    bed_code               VARCHAR(40),
    admitting_doctor       VARCHAR(160),
    reason                 TEXT,
    status                 VARCHAR(20) NOT NULL DEFAULT 'ADMITTED'
        CHECK (status IN ('ADMITTED', 'TRANSFERRED', 'DISCHARGED', 'ABSCONDED')),
    admitted_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    expected_discharge_at  TIMESTAMPTZ,
    discharged_at          TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_admission_hospital
    ON adtops.adt_admission (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_adtops_admission_patient
    ON adtops.adt_admission (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_adtops_admission_bed
    ON adtops.adt_admission (hospital_id, ward, bed_code);

CREATE TABLE IF NOT EXISTS adtops.bed_reservation (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    bed_code       VARCHAR(40) NOT NULL,
    ward           VARCHAR(80) NOT NULL,
    patient_id     UUID REFERENCES patient.patient_record(id),
    reserved_for   VARCHAR(160),
    status         VARCHAR(20) NOT NULL DEFAULT 'HELD'
        CHECK (status IN ('HELD', 'CONFIRMED', 'RELEASED', 'CANCELLED')),
    starts_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_reservation_hospital
    ON adtops.bed_reservation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_adtops_reservation_bed
    ON adtops.bed_reservation (hospital_id, ward, bed_code);
CREATE INDEX IF NOT EXISTS idx_adtops_reservation_patient
    ON adtops.bed_reservation (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS adtops.transfer_request (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL REFERENCES patient.patient_record(id),
    from_ward      VARCHAR(80) NOT NULL,
    from_bed       VARCHAR(40) NOT NULL,
    to_ward        VARCHAR(80) NOT NULL,
    to_bed         VARCHAR(40) NOT NULL,
    reason         TEXT,
    status         VARCHAR(20) NOT NULL DEFAULT 'REQUESTED'
        CHECK (status IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    requested_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_transfer_hospital
    ON adtops.transfer_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_adtops_transfer_patient
    ON adtops.transfer_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS adtops.discharge_plan (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL REFERENCES patient.patient_record(id),
    admission_id   UUID REFERENCES adtops.adt_admission(id),
    planned_date   DATE NOT NULL,
    discharge_type VARCHAR(30) NOT NULL,
    summary        TEXT,
    medications    TEXT,
    follow_up_date DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'APPROVED', 'COMPLETED')),
    approved_by    UUID,
    approved_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_discharge_plan_hospital
    ON adtops.discharge_plan (hospital_id, status, planned_date);
CREATE INDEX IF NOT EXISTS idx_adtops_discharge_plan_patient
    ON adtops.discharge_plan (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS adtops.discharge_summary (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL REFERENCES patient.patient_record(id),
    admission_id        UUID REFERENCES adtops.adt_admission(id),
    diagnosis           TEXT,
    course              TEXT,
    discharge_condition VARCHAR(200),
    language_code       VARCHAR(12) NOT NULL DEFAULT 'en',
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'FINALIZED')),
    finalized_by        UUID,
    finalized_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_discharge_summary_hospital
    ON adtops.discharge_summary (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_adtops_discharge_summary_patient
    ON adtops.discharge_summary (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS adtops.tto_item (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    discharge_plan_id UUID NOT NULL REFERENCES adtops.discharge_plan(id) ON DELETE CASCADE,
    drug_name         VARCHAR(160) NOT NULL,
    dose              VARCHAR(80) NOT NULL,
    frequency         VARCHAR(80) NOT NULL,
    duration_days     INT NOT NULL CHECK (duration_days > 0),
    instructions      TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_tto_hospital
    ON adtops.tto_item (hospital_id, discharge_plan_id);

CREATE TABLE IF NOT EXISTS adtops.birth_death_record (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID REFERENCES patient.patient_record(id),
    record_type         VARCHAR(10) NOT NULL CHECK (record_type IN ('BIRTH', 'DEATH')),
    event_at            TIMESTAMPTZ NOT NULL,
    certificate_no      VARCHAR(80),
    informant           VARCHAR(160),
    municipal_reported  BOOLEAN NOT NULL DEFAULT FALSE,
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'REPORTED', 'CERTIFIED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adtops_birth_death_hospital
    ON adtops.birth_death_record (hospital_id, status, record_type);
CREATE INDEX IF NOT EXISTS idx_adtops_birth_death_patient
    ON adtops.birth_death_record (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'adtops', 'read', 'case', 'Read ADT admissions, bed board, transfers, discharge plans/summaries, TTO items and birth/death records'),
    (gen_random_uuid(), 'adtops', 'write', 'case', 'Manage ADT admissions, transfers, discharge plans/summaries, TTO items and birth/death records'),
    (gen_random_uuid(), 'adtops', 'manage', 'bed', 'Manage bed board reservations')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'adtops:read:case'),
        ('SYSTEM_ADMIN', 'adtops:write:case'),
        ('SYSTEM_ADMIN', 'adtops:manage:bed'),
        ('HOSPITAL_ADMIN', 'adtops:read:case'),
        ('HOSPITAL_ADMIN', 'adtops:write:case'),
        ('HOSPITAL_ADMIN', 'adtops:manage:bed'),
        ('RECEPTIONIST', 'adtops:read:case'),
        ('RECEPTIONIST', 'adtops:write:case'),
        ('RECEPTIONIST', 'adtops:manage:bed'),
        ('FRONT_DESK', 'adtops:read:case'),
        ('FRONT_DESK', 'adtops:write:case'),
        ('FRONT_DESK', 'adtops:manage:bed'),
        ('PATIENT_EXPERIENCE_OFFICER', 'adtops:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'adtops:write:case'),
        ('DOCTOR', 'adtops:read:case'),
        ('DOCTOR', 'adtops:write:case'),
        ('NURSE', 'adtops:read:case'),
        ('NURSE', 'adtops:write:case'),
        ('NURSE', 'adtops:manage:bed'),
        ('DPO', 'adtops:read:case'),
        ('DPO', 'adtops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
