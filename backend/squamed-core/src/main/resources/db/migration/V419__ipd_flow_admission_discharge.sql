-- V419: IPD Flow - Admission, Nursing, eMAR, Discharge, Final Bill
CREATE SCHEMA IF NOT EXISTS ipdflow;

CREATE TABLE IF NOT EXISTS ipdflow.ipd_admission_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL,
    admission_id UUID,
    ward VARCHAR(80),
    bed_code VARCHAR(40),
    doctor_id UUID,
    nurse_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'ADMITTED' CHECK (status IN ('ADMITTED', 'TRANSFERRED', 'DISCHARGE_PENDING', 'DISCHARGED')),
    admitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expected_discharge_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_case_hospital
    ON ipdflow.ipd_admission_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipdflow_case_patient
    ON ipdflow.ipd_admission_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ipdflow.nursing_task_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_id UUID REFERENCES ipdflow.ipd_admission_case (id) ON DELETE SET NULL,
    task_type VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    due_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'DONE')),
    assigned_to UUID,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_nursing_task_hospital
    ON ipdflow.nursing_task_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipdflow_nursing_task_case
    ON ipdflow.nursing_task_item (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS ipdflow.emar_dose (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_id UUID REFERENCES ipdflow.ipd_admission_case (id) ON DELETE SET NULL,
    patient_id UUID,
    drug_name VARCHAR(160) NOT NULL,
    dose VARCHAR(80) NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    barcode_verified BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'ADMINISTERED', 'REFUSED')),
    administered_by UUID,
    administered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_emar_hospital
    ON ipdflow.emar_dose (hospital_id, status, due_at);
CREATE INDEX IF NOT EXISTS idx_ipdflow_emar_case
    ON ipdflow.emar_dose (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS ipdflow.discharge_workflow (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_id UUID REFERENCES ipdflow.ipd_admission_case (id) ON DELETE SET NULL,
    patient_id UUID,
    checklist_json TEXT,
    tto_json TEXT,
    final_bill_inr NUMERIC(14, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CHECKLIST_DONE', 'APPROVED', 'COMPLETED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_discharge_hospital
    ON ipdflow.discharge_workflow (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipdflow_discharge_case
    ON ipdflow.discharge_workflow (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS ipdflow.bed_transfer_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_id UUID REFERENCES ipdflow.ipd_admission_case (id) ON DELETE SET NULL,
    from_bed VARCHAR(40),
    to_bed VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'COMPLETED', 'CANCELLED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_transfer_hospital
    ON ipdflow.bed_transfer_event (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipdflow_transfer_case
    ON ipdflow.bed_transfer_event (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS ipdflow.ward_round_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_id UUID REFERENCES ipdflow.ipd_admission_case (id) ON DELETE SET NULL,
    note TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED')),
    recorded_by UUID,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipdflow_round_note_hospital
    ON ipdflow.ward_round_note (hospital_id, recorded_at);
CREATE INDEX IF NOT EXISTS idx_ipdflow_round_note_case
    ON ipdflow.ward_round_note (hospital_id, case_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'ipdflow', 'read', 'ipd', 'Read IPD admissions, nursing tasks, eMAR, discharge, transfers and ward round notes'),
    (gen_random_uuid(), 'ipdflow', 'write', 'ipd', 'Manage IPD admissions, nursing tasks, eMAR, discharge workflows, transfers and ward round notes'),
    (gen_random_uuid(), 'ipdflow', 'discharge', 'case', 'Approve and complete IPD discharge and final bill')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ipdflow:read:ipd'),
        ('SYSTEM_ADMIN', 'ipdflow:write:ipd'),
        ('SYSTEM_ADMIN', 'ipdflow:discharge:case'),
        ('HOSPITAL_ADMIN', 'ipdflow:read:ipd'),
        ('HOSPITAL_ADMIN', 'ipdflow:write:ipd'),
        ('HOSPITAL_ADMIN', 'ipdflow:discharge:case'),
        ('DOCTOR', 'ipdflow:read:ipd'),
        ('DOCTOR', 'ipdflow:write:ipd'),
        ('DOCTOR', 'ipdflow:discharge:case'),
        ('NURSE', 'ipdflow:read:ipd'),
        ('NURSE', 'ipdflow:write:ipd'),
        ('NURSE', 'ipdflow:discharge:case'),
        ('RECEPTIONIST', 'ipdflow:read:ipd'),
        ('RECEPTIONIST', 'ipdflow:write:ipd'),
        ('FRONT_DESK', 'ipdflow:read:ipd'),
        ('FRONT_DESK', 'ipdflow:write:ipd')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
