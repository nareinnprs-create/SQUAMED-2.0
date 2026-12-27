-- V423: Radiology Worklist Flow - Acquire, Read, Report Sign, DICOM Link
-- Modality worklist, acquisition, reading sessions, report drafts, DICOM links and teleradiology handoffs.
CREATE SCHEMA IF NOT EXISTS radflow;

CREATE TABLE IF NOT EXISTS radflow.rad_worklist_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record (id),
    modality VARCHAR(20) NOT NULL,
    study_type VARCHAR(120) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'ROUTINE' CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    accession_no VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'ACQUIRED', 'READING', 'REPORTED', 'CANCELLED')),
    scheduled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_worklist_hospital
    ON radflow.rad_worklist_entry (hospital_id, status, modality);
CREATE INDEX IF NOT EXISTS idx_radflow_worklist_patient
    ON radflow.rad_worklist_entry (hospital_id, patient_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_radflow_worklist_accession
    ON radflow.rad_worklist_entry (hospital_id, accession_no);

CREATE TABLE IF NOT EXISTS radflow.rad_acquisition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    worklist_id UUID REFERENCES radflow.rad_worklist_entry (id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record (id) ON DELETE SET NULL,
    study_uid VARCHAR(200),
    image_count INT NOT NULL DEFAULT 0 CHECK (image_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    acquired_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_acquisition_hospital
    ON radflow.rad_acquisition (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_radflow_acquisition_worklist
    ON radflow.rad_acquisition (hospital_id, worklist_id);

CREATE TABLE IF NOT EXISTS radflow.rad_reading_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    worklist_id UUID REFERENCES radflow.rad_worklist_entry (id) ON DELETE SET NULL,
    radiologist_id UUID,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_reading_hospital
    ON radflow.rad_reading_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_radflow_reading_worklist
    ON radflow.rad_reading_session (hospital_id, worklist_id);

CREATE TABLE IF NOT EXISTS radflow.rad_report_draft (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    worklist_id UUID REFERENCES radflow.rad_worklist_entry (id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record (id) ON DELETE SET NULL,
    findings TEXT,
    impression TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SIGNED', 'AMENDED')),
    signed_by UUID,
    signed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_report_hospital
    ON radflow.rad_report_draft (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_radflow_report_worklist
    ON radflow.rad_report_draft (hospital_id, worklist_id);

CREATE TABLE IF NOT EXISTS radflow.rad_dicom_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    worklist_id UUID REFERENCES radflow.rad_worklist_entry (id) ON DELETE SET NULL,
    study_uid VARCHAR(200) NOT NULL,
    viewer_url VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'LINKED' CHECK (status IN ('LINKED', 'UNLINKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_dicom_hospital
    ON radflow.rad_dicom_link (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_radflow_dicom_worklist
    ON radflow.rad_dicom_link (hospital_id, worklist_id);

CREATE TABLE IF NOT EXISTS radflow.rad_telerad_handoff (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    worklist_id UUID REFERENCES radflow.rad_worklist_entry (id) ON DELETE SET NULL,
    remote_radiologist VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'REPORTED', 'ESCALATED')),
    sent_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    reported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radflow_telerad_hospital
    ON radflow.rad_telerad_handoff (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_radflow_telerad_worklist
    ON radflow.rad_telerad_handoff (hospital_id, worklist_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'radflow', 'read', 'rad', 'Read radiology worklist, acquisitions, reading sessions, reports, DICOM links and teleradiology handoffs'),
    (gen_random_uuid(), 'radflow', 'write', 'rad', 'Manage radiology worklist, acquisitions, reading sessions, report drafts, DICOM links and teleradiology handoffs'),
    (gen_random_uuid(), 'radflow', 'sign', 'report', 'Sign and amend radiology reports')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'radflow:read:rad'),
        ('SYSTEM_ADMIN', 'radflow:write:rad'),
        ('SYSTEM_ADMIN', 'radflow:sign:report'),
        ('HOSPITAL_ADMIN', 'radflow:read:rad'),
        ('HOSPITAL_ADMIN', 'radflow:write:rad'),
        ('HOSPITAL_ADMIN', 'radflow:sign:report'),
        ('DOCTOR', 'radflow:read:rad'),
        ('DOCTOR', 'radflow:write:rad'),
        ('DOCTOR', 'radflow:sign:report'),
        ('RADIOLOGIST', 'radflow:read:rad'),
        ('RADIOLOGIST', 'radflow:write:rad'),
        ('RADIOLOGIST', 'radflow:sign:report'),
        ('RADIOLOGY_TECHNICIAN', 'radflow:read:rad'),
        ('RADIOLOGY_TECHNICIAN', 'radflow:write:rad'),
        ('NURSE', 'radflow:read:rad'),
        ('NURSE', 'radflow:write:rad'),
        ('RECEPTIONIST', 'radflow:read:rad'),
        ('RECEPTIONIST', 'radflow:write:rad'),
        ('FRONT_DESK', 'radflow:read:rad'),
        ('FRONT_DESK', 'radflow:write:rad'),
        ('PATIENT_EXPERIENCE_OFFICER', 'radflow:read:rad'),
        ('PATIENT_EXPERIENCE_OFFICER', 'radflow:write:rad'),
        ('DPO', 'radflow:read:rad'),
        ('DPO', 'radflow:write:rad')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
