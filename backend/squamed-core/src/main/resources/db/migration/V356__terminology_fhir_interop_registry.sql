-- V356: Terminology, FHIR & Interop Registry
-- Code systems, concept maps, FHIR resources, HL7 messages, DICOM studies, IHE documents and NAMASTE mappings.
CREATE SCHEMA IF NOT EXISTS terminology;

CREATE TABLE IF NOT EXISTS terminology.code_system (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    code VARCHAR(64) NOT NULL,
    name VARCHAR(160) NOT NULL,
    version VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'DEPRECATED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    lock_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_terminology_code_system UNIQUE (hospital_id, code)
);

CREATE INDEX IF NOT EXISTS idx_terminology_code_system_hospital
    ON terminology.code_system (hospital_id, status);

CREATE TABLE IF NOT EXISTS terminology.concept_map (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    source_system VARCHAR(64) NOT NULL,
    source_code VARCHAR(64) NOT NULL,
    target_system VARCHAR(64) NOT NULL,
    target_code VARCHAR(64) NOT NULL,
    equivalence VARCHAR(32) NOT NULL DEFAULT 'EQUIVALENT' CHECK (equivalence IN ('EQUIVALENT', 'RELATED', 'NARROWER', 'BROADER', 'UNMATCHED')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_concept_map_hospital
    ON terminology.concept_map (hospital_id, status, source_system);

CREATE TABLE IF NOT EXISTS terminology.fhir_resource_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    resource_type VARCHAR(40) NOT NULL CHECK (resource_type IN ('Patient', 'Encounter', 'Observation', 'DiagnosticReport', 'MedicationRequest', 'Claim')),
    resource_id VARCHAR(120) NOT NULL,
    fhir_version VARCHAR(10) NOT NULL DEFAULT 'R4',
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'VALID' CHECK (status IN ('VALID', 'INVALID', 'ARCHIVED')),
    validated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_fhir_hospital
    ON terminology.fhir_resource_record (hospital_id, status, resource_type);
CREATE INDEX IF NOT EXISTS idx_terminology_fhir_patient
    ON terminology.fhir_resource_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS terminology.hl7_message_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    message_type VARCHAR(20) NOT NULL CHECK (message_type IN ('ADT^A01', 'ORU^R01', 'ORM^O01')),
    direction VARCHAR(12) NOT NULL CHECK (direction IN ('INBOUND', 'OUTBOUND')),
    message_control_id VARCHAR(120) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'PROCESSED', 'FAILED')),
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_hl7_hospital
    ON terminology.hl7_message_log (hospital_id, status, message_type);

CREATE TABLE IF NOT EXISTS terminology.dicom_study (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    study_uid VARCHAR(128) NOT NULL,
    modality VARCHAR(20),
    accession_no VARCHAR(64),
    pacs_url VARCHAR(400),
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' CHECK (status IN ('REGISTERED', 'AVAILABLE', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_dicom_hospital
    ON terminology.dicom_study (hospital_id, status, modality);
CREATE INDEX IF NOT EXISTS idx_terminology_dicom_patient
    ON terminology.dicom_study (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS terminology.ihe_document (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    document_type VARCHAR(60) NOT NULL,
    document_uid VARCHAR(128) NOT NULL,
    repository_url VARCHAR(400),
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED', 'ACCEPTED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_ihe_hospital
    ON terminology.ihe_document (hospital_id, status, document_type);
CREATE INDEX IF NOT EXISTS idx_terminology_ihe_patient
    ON terminology.ihe_document (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS terminology.namaste_mapping (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    diagnosis_code VARCHAR(64) NOT NULL,
    namaste_code VARCHAR(64) NOT NULL,
    description VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_terminology_namaste_hospital
    ON terminology.namaste_mapping (hospital_id, status, diagnosis_code);

INSERT INTO terminology.code_system (hospital_id, code, name, version, status)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'ICD-10', 'International Classification of Diseases 10th Revision', '2019', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ICD-11', 'International Classification of Diseases 11th Revision', '2024', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'SNOMED-CT', 'SNOMED Clinical Terms', '2024', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'LOINC', 'Logical Observation Identifiers Names and Codes', '2.78', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'NAMASTE', 'National AYUSH Morbidity and Standardized Terminologies Electronic', '2024', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'FHIR-R4', 'HL7 FHIR Release 4', 'R4', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'terminology', 'read', 'registry', 'Read terminology code systems, concept maps, FHIR resources, HL7 logs, DICOM studies, IHE documents and NAMASTE mappings'),
    (gen_random_uuid(), 'terminology', 'write', 'registry', 'Manage terminology registry entries and interoperability records'),
    (gen_random_uuid(), 'terminology', 'manage', 'map', 'Manage terminology concept maps and NAMASTE mappings')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'terminology:read:registry'),
        ('SYSTEM_ADMIN', 'terminology:write:registry'),
        ('SYSTEM_ADMIN', 'terminology:manage:map'),
        ('HOSPITAL_ADMIN', 'terminology:read:registry'),
        ('HOSPITAL_ADMIN', 'terminology:write:registry'),
        ('HOSPITAL_ADMIN', 'terminology:manage:map'),
        ('DOCTOR', 'terminology:read:registry'),
        ('DOCTOR', 'terminology:write:registry'),
        ('MEDICAL_CODER', 'terminology:read:registry'),
        ('MEDICAL_CODER', 'terminology:write:registry'),
        ('MEDICAL_CODER', 'terminology:manage:map'),
        ('MRD_OFFICER', 'terminology:read:registry'),
        ('MRD_OFFICER', 'terminology:write:registry'),
        ('MRD_OFFICER', 'terminology:manage:map'),
        ('LAB_TECHNICIAN', 'terminology:read:registry'),
        ('LAB_TECHNICIAN', 'terminology:write:registry'),
        ('RADIOLOGIST', 'terminology:read:registry'),
        ('RADIOLOGIST', 'terminology:write:registry'),
        ('DEPARTMENT_ADMIN', 'terminology:read:registry'),
        ('DEPARTMENT_ADMIN', 'terminology:write:registry')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
