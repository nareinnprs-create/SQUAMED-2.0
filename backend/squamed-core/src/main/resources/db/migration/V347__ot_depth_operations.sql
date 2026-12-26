-- V347: OT Scheduling, PAC, Recovery, Implants & CSSD Cycles
-- Schema otdepthops: ot_schedule, pac_assessment, who_checklist, anesthesia_record,
-- pacu_record, implant_trace, cssd_instrument_cycle.
-- Additive and idempotent. Rollback note: drop schema otdepthops cascade and delete the
-- otdepthops:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS otdepthops;

CREATE TABLE IF NOT EXISTS otdepthops.ot_schedule (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    theatre           VARCHAR(80) NOT NULL,
    procedure_name    VARCHAR(200) NOT NULL,
    surgeon_name      VARCHAR(160),
    anaesthetist_name VARCHAR(160),
    scheduled_start   TIMESTAMPTZ NOT NULL,
    scheduled_end     TIMESTAMPTZ NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
                      CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_otdepthops_schedule_window CHECK (scheduled_end > scheduled_start)
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_schedule_hospital_status
    ON otdepthops.ot_schedule (hospital_id, status, scheduled_start);
CREATE INDEX IF NOT EXISTS idx_otdepthops_schedule_patient
    ON otdepthops.ot_schedule (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_otdepthops_schedule_theatre
    ON otdepthops.ot_schedule (hospital_id, theatre, scheduled_start);

CREATE TABLE IF NOT EXISTS otdepthops.pac_assessment (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    asa_grade          VARCHAR(20),
    airway_assessment  TEXT,
    anaesthesia_plan   TEXT,
    risks              TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                       CHECK (status IN ('PENDING', 'APPROVED', 'ON_HOLD')),
    assessed_by        UUID,
    assessed_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_pac_hospital_status
    ON otdepthops.pac_assessment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_pac_patient
    ON otdepthops.pac_assessment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otdepthops.who_checklist (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    ot_schedule_id  UUID REFERENCES otdepthops.ot_schedule(id) ON DELETE SET NULL,
    sign_in         BOOLEAN NOT NULL DEFAULT FALSE,
    time_out        BOOLEAN NOT NULL DEFAULT FALSE,
    sign_out        BOOLEAN NOT NULL DEFAULT FALSE,
    team_members    TEXT,
    notes           TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS'
                    CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'SIGNED')),
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_checklist_hospital_status
    ON otdepthops.who_checklist (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_checklist_schedule
    ON otdepthops.who_checklist (hospital_id, ot_schedule_id);

CREATE TABLE IF NOT EXISTS otdepthops.anesthesia_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    ot_schedule_id    UUID REFERENCES otdepthops.ot_schedule(id) ON DELETE SET NULL,
    anaesthesia_type  VARCHAR(80) NOT NULL,
    agents            TEXT,
    airway_device     VARCHAR(120),
    monitoring        TEXT,
    complications     TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS'
                      CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    started_at        TIMESTAMPTZ NOT NULL,
    ended_at          TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_anesthesia_hospital_status
    ON otdepthops.anesthesia_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_anesthesia_schedule
    ON otdepthops.anesthesia_record (hospital_id, ot_schedule_id);

CREATE TABLE IF NOT EXISTS otdepthops.pacu_record (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    patient_id               UUID NOT NULL,
    ot_schedule_id           UUID REFERENCES otdepthops.ot_schedule(id) ON DELETE SET NULL,
    aldrete_score            INT CHECK (aldrete_score BETWEEN 0 AND 10),
    pain_score               INT CHECK (pain_score BETWEEN 0 AND 10),
    nausea                   BOOLEAN NOT NULL DEFAULT FALSE,
    discharge_criteria_met   BOOLEAN NOT NULL DEFAULT FALSE,
    status                   VARCHAR(20) NOT NULL DEFAULT 'IN_PACU'
                             CHECK (status IN ('IN_PACU', 'DISCHARGED', 'TRANSFERRED')),
    admitted_at              TIMESTAMPTZ NOT NULL,
    discharged_at            TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_pacu_hospital_status
    ON otdepthops.pacu_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_pacu_patient
    ON otdepthops.pacu_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otdepthops.implant_trace (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    ot_schedule_id UUID REFERENCES otdepthops.ot_schedule(id) ON DELETE SET NULL,
    implant_code   VARCHAR(120) NOT NULL,
    serial_number  VARCHAR(120),
    lot_number     VARCHAR(120),
    manufacturer   VARCHAR(160),
    expiry_date    DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'IMPLANTED'
                   CHECK (status IN ('IMPLANTED', 'EXPLANTED', 'RETURNED')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_implant_hospital_status
    ON otdepthops.implant_trace (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_implant_patient
    ON otdepthops.implant_trace (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_otdepthops_implant_code
    ON otdepthops.implant_trace (hospital_id, implant_code);

CREATE TABLE IF NOT EXISTS otdepthops.cssd_instrument_cycle (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    set_code             VARCHAR(80) NOT NULL,
    set_name             VARCHAR(160) NOT NULL,
    washer_cycle         VARCHAR(80),
    sterilizer_code      VARCHAR(80),
    biological_indicator VARCHAR(40),
    status               VARCHAR(20) NOT NULL DEFAULT 'IN_CSSD'
                         CHECK (status IN ('IN_CSSD', 'STERILISED', 'ISSUED', 'QUARANTINED')),
    completed_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otdepthops_cssd_hospital_status
    ON otdepthops.cssd_instrument_cycle (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otdepthops_cssd_set_code
    ON otdepthops.cssd_instrument_cycle (hospital_id, set_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'otdepthops', 'read', 'case', 'Read OT schedules, PAC assessments, WHO checklists, anesthesia, PACU, implants and CSSD cycles'),
    (gen_random_uuid(), 'otdepthops', 'write', 'case', 'Manage OT schedules, PAC assessments, WHO checklists, anesthesia, PACU and implant traceability'),
    (gen_random_uuid(), 'otdepthops', 'manage', 'cssd', 'Manage CSSD instrument sterilization cycles')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'otdepthops:read:case'),
        ('SYSTEM_ADMIN', 'otdepthops:write:case'),
        ('SYSTEM_ADMIN', 'otdepthops:manage:cssd'),
        ('HOSPITAL_ADMIN', 'otdepthops:read:case'),
        ('HOSPITAL_ADMIN', 'otdepthops:write:case'),
        ('HOSPITAL_ADMIN', 'otdepthops:manage:cssd'),
        ('DOCTOR', 'otdepthops:read:case'),
        ('DOCTOR', 'otdepthops:write:case'),
        ('NURSE', 'otdepthops:read:case'),
        ('NURSE', 'otdepthops:write:case'),
        ('NURSE', 'otdepthops:manage:cssd'),
        ('DEPARTMENT_ADMIN', 'otdepthops:read:case'),
        ('DEPARTMENT_ADMIN', 'otdepthops:write:case'),
        ('DEPARTMENT_ADMIN', 'otdepthops:manage:cssd')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
