-- V420: OT Flow - Theatre Board, PAC, WHO Checklist, Recovery, Implants & Utilisation
CREATE SCHEMA IF NOT EXISTS otflow;

CREATE TABLE IF NOT EXISTS otflow.theatre_board_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    theatre VARCHAR(120) NOT NULL,
    procedure_name VARCHAR(200) NOT NULL,
    surgeon_name VARCHAR(160),
    anaesthetist_name VARCHAR(160),
    scheduled_start TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'IN_THEATRE', 'RECOVERY', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_board_hospital
    ON otflow.theatre_board_case (hospital_id, status, scheduled_start);
CREATE INDEX IF NOT EXISTS idx_otflow_board_theatre
    ON otflow.theatre_board_case (hospital_id, theatre);
CREATE INDEX IF NOT EXISTS idx_otflow_board_patient
    ON otflow.theatre_board_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otflow.pac_queue_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES otflow.theatre_board_case(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    asa_grade VARCHAR(10),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'HOLD')),
    assessed_by UUID,
    assessed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_pac_hospital
    ON otflow.pac_queue_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otflow_pac_case
    ON otflow.pac_queue_item (hospital_id, case_id);
CREATE INDEX IF NOT EXISTS idx_otflow_pac_patient
    ON otflow.pac_queue_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otflow.who_signoff (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES otflow.theatre_board_case(id),
    sign_in BOOLEAN NOT NULL DEFAULT FALSE,
    time_out BOOLEAN NOT NULL DEFAULT FALSE,
    sign_out BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS'
        CHECK (status IN ('IN_PROGRESS', 'SIGNED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_who_hospital
    ON otflow.who_signoff (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otflow_who_case
    ON otflow.who_signoff (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS otflow.recovery_bed_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES otflow.theatre_board_case(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    aldrete_score INT CHECK (aldrete_score IS NULL OR (aldrete_score >= 0 AND aldrete_score <= 10)),
    status VARCHAR(20) NOT NULL DEFAULT 'IN_RECOVERY'
        CHECK (status IN ('IN_RECOVERY', 'DISCHARGED', 'TRANSFERRED')),
    admitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    discharged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_recovery_hospital
    ON otflow.recovery_bed_log (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otflow_recovery_case
    ON otflow.recovery_bed_log (hospital_id, case_id);
CREATE INDEX IF NOT EXISTS idx_otflow_recovery_patient
    ON otflow.recovery_bed_log (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otflow.ot_implant_billing (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES otflow.theatre_board_case(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    implant_code VARCHAR(80) NOT NULL,
    serial_no VARCHAR(120),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED'
        CHECK (status IN ('RECORDED', 'BILLED', 'VOID')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_implant_hospital
    ON otflow.ot_implant_billing (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_otflow_implant_case
    ON otflow.ot_implant_billing (hospital_id, case_id);
CREATE INDEX IF NOT EXISTS idx_otflow_implant_patient
    ON otflow.ot_implant_billing (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS otflow.theatre_utilization (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    theatre VARCHAR(120) NOT NULL,
    period VARCHAR(40) NOT NULL,
    utilization_pct NUMERIC(5, 2) NOT NULL CHECK (utilization_pct >= 0 AND utilization_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'MEASURED'
        CHECK (status IN ('MEASURED')),
    measured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_otflow_utilization_hospital
    ON otflow.theatre_utilization (hospital_id, status, period);
CREATE INDEX IF NOT EXISTS idx_otflow_utilization_theatre
    ON otflow.theatre_utilization (hospital_id, theatre);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'otflow', 'read', 'ot', 'Read OT theatre board, PAC queue, WHO checklist, recovery, implant billing and utilization'),
    (gen_random_uuid(), 'otflow', 'write', 'ot', 'Manage OT theatre board cases, PAC queue, WHO checklist, recovery and implant billing'),
    (gen_random_uuid(), 'otflow', 'manage', 'theatre', 'Manage theatre utilization and board scheduling')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'otflow:read:ot'),
        ('SYSTEM_ADMIN', 'otflow:write:ot'),
        ('SYSTEM_ADMIN', 'otflow:manage:theatre'),
        ('HOSPITAL_ADMIN', 'otflow:read:ot'),
        ('HOSPITAL_ADMIN', 'otflow:write:ot'),
        ('HOSPITAL_ADMIN', 'otflow:manage:theatre'),
        ('DOCTOR', 'otflow:read:ot'),
        ('DOCTOR', 'otflow:write:ot'),
        ('DOCTOR', 'otflow:manage:theatre'),
        ('NURSE', 'otflow:read:ot'),
        ('NURSE', 'otflow:write:ot'),
        ('NURSE', 'otflow:manage:theatre'),
        ('RECEPTIONIST', 'otflow:read:ot'),
        ('RECEPTIONIST', 'otflow:write:ot'),
        ('FRONT_DESK', 'otflow:read:ot'),
        ('FRONT_DESK', 'otflow:write:ot')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
