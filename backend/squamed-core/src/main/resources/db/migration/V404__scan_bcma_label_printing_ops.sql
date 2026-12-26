-- V404: Scan, BCMA & Label Printing Operations
-- Scanner devices, barcode scans, label templates, print jobs, wristbands,
-- specimen labels and statutory prints.
CREATE SCHEMA IF NOT EXISTS scanops;

CREATE TABLE IF NOT EXISTS scanops.scanner_device (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_code VARCHAR(80) NOT NULL,
    location VARCHAR(160),
    scanner_type VARCHAR(20) NOT NULL CHECK (scanner_type IN ('BARCODE', 'QR', 'RFID', 'BCMA')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_scanner_hospital
    ON scanops.scanner_device (hospital_id, status, scanner_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_scanops_scanner_code
    ON scanops.scanner_device (hospital_id, device_code);

CREATE TABLE IF NOT EXISTS scanops.barcode_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    scanner_id UUID REFERENCES scanops.scanner_device(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    scan_type VARCHAR(20) NOT NULL CHECK (scan_type IN ('WRISTBAND', 'SPECIMEN', 'DRUG', 'IMPLANT', 'PASS')),
    scanned_code VARCHAR(200) NOT NULL,
    result VARCHAR(20) NOT NULL CHECK (result IN ('MATCH', 'MISMATCH', 'UNKNOWN')),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'VERIFIED', 'MISMATCH')),
    scanned_by UUID,
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_scan_hospital
    ON scanops.barcode_scan (hospital_id, status, scan_type);
CREATE INDEX IF NOT EXISTS idx_scanops_scan_patient
    ON scanops.barcode_scan (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_scanops_scan_scanner
    ON scanops.barcode_scan (hospital_id, scanner_id);

CREATE TABLE IF NOT EXISTS scanops.label_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    template_code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    label_type VARCHAR(20) NOT NULL CHECK (label_type IN ('WRISTBAND', 'SPECIMEN', 'DRUG', 'IMPLANT', 'STATUTORY')),
    format VARCHAR(20) NOT NULL DEFAULT 'ZPL',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_template_hospital
    ON scanops.label_template (hospital_id, status, label_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_scanops_template_code
    ON scanops.label_template (hospital_id, template_code);

CREATE TABLE IF NOT EXISTS scanops.label_print_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    template_id UUID REFERENCES scanops.label_template(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    reference_ref VARCHAR(160),
    copies INT NOT NULL DEFAULT 1 CHECK (copies >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    printed_by UUID,
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_print_job_hospital
    ON scanops.label_print_job (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_scanops_print_job_patient
    ON scanops.label_print_job (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_scanops_print_job_template
    ON scanops.label_print_job (hospital_id, template_id);

CREATE TABLE IF NOT EXISTS scanops.wristband_print (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    band_code VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PRINTED' CHECK (status IN ('PRINTED', 'VOID')),
    printed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_wristband_hospital
    ON scanops.wristband_print (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_scanops_wristband_patient
    ON scanops.wristband_print (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS scanops.specimen_label (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    specimen_ref VARCHAR(160) NOT NULL,
    barcode VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PRINTED' CHECK (status IN ('PRINTED', 'VOID')),
    printed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_specimen_hospital
    ON scanops.specimen_label (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_scanops_specimen_patient
    ON scanops.specimen_label (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_scanops_specimen_ref
    ON scanops.specimen_label (hospital_id, specimen_ref);

CREATE TABLE IF NOT EXISTS scanops.statutory_print (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    print_type VARCHAR(20) NOT NULL CHECK (print_type IN ('MLC', 'PCPNDT', 'BMW', 'NDPS', 'AERB', 'BIRTH_DEATH')),
    reference_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scanops_statutory_hospital
    ON scanops.statutory_print (hospital_id, status, print_type);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'scanops', 'read', 'scan', 'Read scan ops scanners, scans, label templates, print jobs, wristbands, specimen labels and statutory prints'),
    (gen_random_uuid(), 'scanops', 'write', 'scan', 'Manage scan ops scanners and barcode scans'),
    (gen_random_uuid(), 'scanops', 'print', 'label', 'Manage scan ops label templates, print jobs, wristbands, specimen labels and statutory prints')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'scanops:read:scan'),
        ('SYSTEM_ADMIN', 'scanops:write:scan'),
        ('SYSTEM_ADMIN', 'scanops:print:label'),
        ('HOSPITAL_ADMIN', 'scanops:read:scan'),
        ('HOSPITAL_ADMIN', 'scanops:write:scan'),
        ('HOSPITAL_ADMIN', 'scanops:print:label'),
        ('DOCTOR', 'scanops:read:scan'),
        ('DOCTOR', 'scanops:print:label'),
        ('NURSE', 'scanops:read:scan'),
        ('NURSE', 'scanops:write:scan'),
        ('NURSE', 'scanops:print:label'),
        ('RECEPTIONIST', 'scanops:read:scan'),
        ('RECEPTIONIST', 'scanops:write:scan'),
        ('RECEPTIONIST', 'scanops:print:label'),
        ('FRONT_DESK', 'scanops:read:scan'),
        ('FRONT_DESK', 'scanops:write:scan'),
        ('FRONT_DESK', 'scanops:print:label'),
        ('LAB_TECHNICIAN', 'scanops:read:scan'),
        ('LAB_TECHNICIAN', 'scanops:print:label'),
        ('PHARMACIST', 'scanops:read:scan'),
        ('PHARMACIST', 'scanops:write:scan'),
        ('PHARMACIST', 'scanops:print:label'),
        ('DPO', 'scanops:read:scan')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
