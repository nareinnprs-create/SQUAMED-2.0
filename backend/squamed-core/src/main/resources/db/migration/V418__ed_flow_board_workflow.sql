-- V418: ED Flow - single board triage -> bed -> orders -> disposition.
CREATE SCHEMA IF NOT EXISTS edflow;

CREATE TABLE IF NOT EXISTS edflow.ed_board_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    patient_name VARCHAR(200),
    triage_color VARCHAR(20) NOT NULL CHECK (triage_color IN ('RED', 'YELLOW', 'GREEN', 'BLACK')),
    cubicle_or_bed VARCHAR(80),
    doctor_id UUID,
    nurse_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'TRIAGED', 'IN_TREATMENT', 'OBSERVATION', 'DISPOSITIONED')),
    arrived_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    disposition_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_board_hospital
    ON edflow.ed_board_entry (hospital_id, status, triage_color);
CREATE INDEX IF NOT EXISTS idx_edflow_board_patient
    ON edflow.ed_board_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS edflow.ed_assessment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    entry_id UUID REFERENCES edflow.ed_board_entry(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    chief_complaint TEXT,
    vitals_json TEXT,
    esi_level INT CHECK (esi_level BETWEEN 1 AND 5),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    assessed_by UUID,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_assessment_hospital
    ON edflow.ed_assessment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_edflow_assessment_entry
    ON edflow.ed_assessment (hospital_id, entry_id);

CREATE TABLE IF NOT EXISTS edflow.ed_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    entry_id UUID REFERENCES edflow.ed_board_entry(id) ON DELETE SET NULL,
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('LAB', 'RADIOLOGY', 'DRUG', 'PROCEDURE')),
    item_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED' CHECK (status IN ('ORDERED', 'COMPLETED', 'CANCELLED')),
    ordered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_order_hospital
    ON edflow.ed_order (hospital_id, status, order_type);
CREATE INDEX IF NOT EXISTS idx_edflow_order_entry
    ON edflow.ed_order (hospital_id, entry_id);

CREATE TABLE IF NOT EXISTS edflow.ed_disposition_action (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    entry_id UUID REFERENCES edflow.ed_board_entry(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    disposition VARCHAR(20) NOT NULL CHECK (disposition IN ('ADMIT', 'DISCHARGE', 'TRANSFER', 'LAMA', 'DEATH', 'MLC')),
    destination VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'CANCELLED')),
    decided_by UUID,
    decided_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_disposition_hospital
    ON edflow.ed_disposition_action (hospital_id, status, disposition);
CREATE INDEX IF NOT EXISTS idx_edflow_disposition_entry
    ON edflow.ed_disposition_action (hospital_id, entry_id);

CREATE TABLE IF NOT EXISTS edflow.ed_crash_cart_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    cart_code VARCHAR(60) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OK' CHECK (status IN ('OK', 'LOW', 'EXPIRED')),
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_crash_cart_hospital
    ON edflow.ed_crash_cart_item (hospital_id, cart_code, status);

CREATE TABLE IF NOT EXISTS edflow.ed_mlc_detail (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    entry_id UUID REFERENCES edflow.ed_board_entry(id) ON DELETE SET NULL,
    mlc_no VARCHAR(80) NOT NULL,
    police_station VARCHAR(160),
    fir_no VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' CHECK (status IN ('REGISTERED', 'REPORTED', 'CLOSED')),
    reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_mlc_hospital
    ON edflow.ed_mlc_detail (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_edflow_mlc_entry
    ON edflow.ed_mlc_detail (hospital_id, entry_id);

CREATE TABLE IF NOT EXISTS edflow.ed_ems_handover (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    entry_id UUID REFERENCES edflow.ed_board_entry(id) ON DELETE SET NULL,
    ambulance_code VARCHAR(60),
    prearrival_notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'ACCEPTED')),
    handover_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_edflow_ems_hospital
    ON edflow.ed_ems_handover (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_edflow_ems_entry
    ON edflow.ed_ems_handover (hospital_id, entry_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'edflow', 'read', 'ed', 'Read ED flow board, assessments, orders, dispositions, crash cart, MLC and EMS handovers'),
    (gen_random_uuid(), 'edflow', 'write', 'ed', 'Manage ED flow board, assessments, orders, crash cart, MLC and EMS handovers'),
    (gen_random_uuid(), 'edflow', 'manage', 'disposition', 'Plan and complete ED patient dispositions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'edflow:read:ed'),
        ('SYSTEM_ADMIN', 'edflow:write:ed'),
        ('SYSTEM_ADMIN', 'edflow:manage:disposition'),
        ('HOSPITAL_ADMIN', 'edflow:read:ed'),
        ('HOSPITAL_ADMIN', 'edflow:write:ed'),
        ('HOSPITAL_ADMIN', 'edflow:manage:disposition'),
        ('DOCTOR', 'edflow:read:ed'),
        ('DOCTOR', 'edflow:write:ed'),
        ('DOCTOR', 'edflow:manage:disposition'),
        ('NURSE', 'edflow:read:ed'),
        ('NURSE', 'edflow:write:ed'),
        ('NURSE', 'edflow:manage:disposition'),
        ('RECEPTIONIST', 'edflow:read:ed'),
        ('RECEPTIONIST', 'edflow:write:ed'),
        ('FRONT_DESK', 'edflow:read:ed'),
        ('FRONT_DESK', 'edflow:write:ed')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
