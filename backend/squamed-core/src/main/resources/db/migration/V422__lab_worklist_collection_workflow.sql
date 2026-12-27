-- V422: Lab Worklist Flow - collection round, accession, result, critical callback and report release.
CREATE SCHEMA IF NOT EXISTS labflow;

CREATE TABLE IF NOT EXISTS labflow.collection_round (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    ward VARCHAR(120),
    collector_id UUID,
    round_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_round_hospital
    ON labflow.collection_round (hospital_id, status, round_date);
CREATE INDEX IF NOT EXISTS idx_labflow_round_collector
    ON labflow.collection_round (hospital_id, collector_id);

CREATE TABLE IF NOT EXISTS labflow.collection_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    round_id UUID REFERENCES labflow.collection_round(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    order_ref VARCHAR(120),
    sample_type VARCHAR(80),
    barcode VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COLLECTED', 'MISSED')),
    collected_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_task_hospital
    ON labflow.collection_task (hospital_id, status, round_id);
CREATE INDEX IF NOT EXISTS idx_labflow_task_patient
    ON labflow.collection_task (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_labflow_task_barcode
    ON labflow.collection_task (hospital_id, barcode);

CREATE TABLE IF NOT EXISTS labflow.accession_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    barcode VARCHAR(120) NOT NULL,
    sample_type VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACCESSIONED' CHECK (status IN ('ACCESSIONED', 'RECEIVED', 'REJECTED')),
    accessioned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_accession_hospital
    ON labflow.accession_record (hospital_id, status, barcode);
CREATE INDEX IF NOT EXISTS idx_labflow_accession_patient
    ON labflow.accession_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS labflow.lab_result_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    accession_id UUID REFERENCES labflow.accession_record(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    test_name VARCHAR(160) NOT NULL,
    result_value VARCHAR(200),
    unit VARCHAR(60),
    flag VARCHAR(20) CHECK (flag IN ('NORMAL', 'HIGH', 'LOW', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'VERIFIED', 'AMENDED')),
    entered_by UUID,
    entered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_result_hospital
    ON labflow.lab_result_entry (hospital_id, status, flag);
CREATE INDEX IF NOT EXISTS idx_labflow_result_accession
    ON labflow.lab_result_entry (hospital_id, accession_id);
CREATE INDEX IF NOT EXISTS idx_labflow_result_patient
    ON labflow.lab_result_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS labflow.critical_callback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    result_id UUID REFERENCES labflow.lab_result_entry(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    called_to VARCHAR(160),
    read_back_by UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CALLED', 'CLOSED')),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_callback_hospital
    ON labflow.critical_callback (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_labflow_callback_result
    ON labflow.critical_callback (hospital_id, result_id);

CREATE TABLE IF NOT EXISTS labflow.lab_report_release (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    accession_id UUID REFERENCES labflow.accession_record(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    report_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'RELEASED', 'AMENDED')),
    released_by UUID,
    released_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_labflow_report_hospital
    ON labflow.lab_report_release (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_labflow_report_accession
    ON labflow.lab_report_release (hospital_id, accession_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'labflow', 'read', 'lab', 'Read lab worklist collection rounds, tasks, accessions, results, critical callbacks and reports'),
    (gen_random_uuid(), 'labflow', 'write', 'lab', 'Manage lab worklist collection rounds, tasks, accessions, results and critical callbacks'),
    (gen_random_uuid(), 'labflow', 'release', 'report', 'Release and amend lab reports')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'labflow:read:lab'),
        ('SYSTEM_ADMIN', 'labflow:write:lab'),
        ('SYSTEM_ADMIN', 'labflow:release:report'),
        ('HOSPITAL_ADMIN', 'labflow:read:lab'),
        ('HOSPITAL_ADMIN', 'labflow:write:lab'),
        ('HOSPITAL_ADMIN', 'labflow:release:report'),
        ('DOCTOR', 'labflow:read:lab'),
        ('DOCTOR', 'labflow:write:lab'),
        ('DOCTOR', 'labflow:release:report'),
        ('NURSE', 'labflow:read:lab'),
        ('NURSE', 'labflow:write:lab'),
        ('LAB_TECHNICIAN', 'labflow:read:lab'),
        ('LAB_TECHNICIAN', 'labflow:write:lab'),
        ('LAB_TECHNICIAN', 'labflow:release:report')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
