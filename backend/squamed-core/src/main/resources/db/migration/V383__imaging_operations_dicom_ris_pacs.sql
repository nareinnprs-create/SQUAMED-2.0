-- V383: Imaging Operations - DICOM Viewer, RIS Worklist, PACS & Teleradiology
CREATE SCHEMA IF NOT EXISTS imagingops;

CREATE TABLE IF NOT EXISTS imagingops.pacs_connection (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    pacs_name VARCHAR(160) NOT NULL,
    ae_title VARCHAR(60),
    host VARCHAR(160),
    port INT CHECK (port IS NULL OR (port > 0 AND port <= 65535)),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'ERROR')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_pacs_connection_hospital
    ON imagingops.pacs_connection (hospital_id, status);

CREATE TABLE IF NOT EXISTS imagingops.ris_worklist_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    modality VARCHAR(30) NOT NULL,
    study_type VARCHAR(120) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'ROUTINE' CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    accession_no VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'ACQUIRED', 'READ', 'REPORTED', 'CANCELLED')),
    scheduled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_ris_worklist_hospital
    ON imagingops.ris_worklist_item (hospital_id, status, scheduled_at);
CREATE INDEX IF NOT EXISTS idx_imagingops_ris_worklist_patient
    ON imagingops.ris_worklist_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.dicom_viewer_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    study_uid VARCHAR(160) NOT NULL,
    viewer_url VARCHAR(500),
    layout VARCHAR(30),
    status VARCHAR(20) NOT NULL DEFAULT 'OPENED' CHECK (status IN ('OPENED', 'CLOSED')),
    opened_by UUID REFERENCES identity.user(id),
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_viewer_session_hospital
    ON imagingops.dicom_viewer_session (hospital_id, status, opened_at);
CREATE INDEX IF NOT EXISTS idx_imagingops_viewer_session_patient
    ON imagingops.dicom_viewer_session (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.radiology_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    study_uid VARCHAR(160),
    accession_no VARCHAR(60),
    findings TEXT,
    impression TEXT,
    radiologist_name VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SIGNED', 'AMENDED')),
    signed_by UUID REFERENCES identity.user(id),
    signed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_radiology_report_hospital
    ON imagingops.radiology_report (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_imagingops_radiology_report_patient
    ON imagingops.radiology_report (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.teleradiology_consult (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    study_uid VARCHAR(160) NOT NULL,
    remote_radiologist VARCHAR(160),
    priority VARCHAR(20) NOT NULL DEFAULT 'ROUTINE' CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    status VARCHAR(20) NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'REPORTED', 'ESCALATED')),
    sent_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    reported_at TIMESTAMPTZ,
    report_summary TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_teleradiology_hospital
    ON imagingops.teleradiology_consult (hospital_id, status, sent_at);
CREATE INDEX IF NOT EXISTS idx_imagingops_teleradiology_patient
    ON imagingops.teleradiology_consult (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.imaging_dose_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    modality VARCHAR(30) NOT NULL,
    study_type VARCHAR(120) NOT NULL,
    dose_msv NUMERIC(10, 3) NOT NULL CHECK (dose_msv >= 0),
    aerb_reference VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_dose_record_hospital
    ON imagingops.imaging_dose_record (hospital_id, modality, recorded_at);
CREATE INDEX IF NOT EXISTS idx_imagingops_dose_record_patient
    ON imagingops.imaging_dose_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.imaging_contrast_consent (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    study_type VARCHAR(120) NOT NULL,
    contrast_agent VARCHAR(120),
    egfr NUMERIC(6, 2) CHECK (egfr IS NULL OR egfr >= 0),
    allergy_screened BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONSENTED', 'DECLINED')),
    consented_by UUID REFERENCES identity.user(id),
    consented_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_contrast_consent_hospital
    ON imagingops.imaging_contrast_consent (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_imagingops_contrast_consent_patient
    ON imagingops.imaging_contrast_consent (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS imagingops.imaging_ai_route (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    study_uid VARCHAR(160),
    model_code VARCHAR(80),
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'ROUTED', 'REPORTED')),
    routed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imagingops_ai_route_hospital
    ON imagingops.imaging_ai_route (hospital_id, status, routed_at);
CREATE INDEX IF NOT EXISTS idx_imagingops_ai_route_patient
    ON imagingops.imaging_ai_route (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'imagingops', 'read', 'imaging', 'Read PACS connections, RIS worklist, DICOM viewer sessions, radiology reports, teleradiology, dose, contrast consent and AI routes'),
    (gen_random_uuid(), 'imagingops', 'write', 'imaging', 'Manage RIS worklist, viewer sessions, radiology reports, teleradiology, dose, contrast consent and AI routes'),
    (gen_random_uuid(), 'imagingops', 'manage', 'dicom', 'Manage PACS connections and DICOM connectivity')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'imagingops:read:imaging'),
        ('SYSTEM_ADMIN', 'imagingops:write:imaging'),
        ('SYSTEM_ADMIN', 'imagingops:manage:dicom'),
        ('HOSPITAL_ADMIN', 'imagingops:read:imaging'),
        ('HOSPITAL_ADMIN', 'imagingops:write:imaging'),
        ('HOSPITAL_ADMIN', 'imagingops:manage:dicom'),
        ('DOCTOR', 'imagingops:read:imaging'),
        ('DOCTOR', 'imagingops:write:imaging'),
        ('NURSE', 'imagingops:read:imaging'),
        ('RADIOLOGIST', 'imagingops:read:imaging'),
        ('RADIOLOGIST', 'imagingops:write:imaging'),
        ('RADIOLOGIST', 'imagingops:manage:dicom'),
        ('RADIOLOGY_TECHNICIAN', 'imagingops:read:imaging'),
        ('RADIOLOGY_TECHNICIAN', 'imagingops:write:imaging')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
