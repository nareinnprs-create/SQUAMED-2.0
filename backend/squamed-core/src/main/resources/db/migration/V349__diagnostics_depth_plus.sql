-- V349: Diagnostics Depth Plus module.
-- Schema diagnosticsplus: histopathology, microbiology cultures, molecular tests, phlebotomy rounds,
-- teleradiology, radiation dose, contrast consent and DICOM study links.
-- Additive and idempotent. Rollback note: drop schema diagnosticsplus cascade and delete diagnosticsplus:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS diagnosticsplus;

CREATE TABLE IF NOT EXISTS diagnosticsplus.histopath_case (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    specimen_type VARCHAR(120) NOT NULL,
    accession_no  VARCHAR(80) NOT NULL,
    gross_finding TEXT,
    microscopy    TEXT,
    diagnosis     TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    reported_by   UUID,
    reported_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_histopath_status CHECK (status IN ('RECEIVED', 'PROCESSED', 'REPORTED', 'AMENDED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_histopath_hospital_status
    ON diagnosticsplus.histopath_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_histopath_patient
    ON diagnosticsplus.histopath_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.micro_culture (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    specimen_type VARCHAR(120) NOT NULL,
    organism      VARCHAR(200),
    sensitivity   TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'COLLECTED',
    result_at     TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_micro_status CHECK (status IN ('COLLECTED', 'INCUBATING', 'POSITIVE', 'NEGATIVE', 'REPORTED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_micro_hospital_status
    ON diagnosticsplus.micro_culture (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_micro_patient
    ON diagnosticsplus.micro_culture (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.molecular_test (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id  UUID NOT NULL REFERENCES patient.patient_record(id),
    test_code   VARCHAR(60) NOT NULL,
    test_name   VARCHAR(200) NOT NULL,
    method      VARCHAR(120),
    result      TEXT,
    status      VARCHAR(20) NOT NULL DEFAULT 'ORDERED',
    resulted_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_molecular_status CHECK (status IN ('ORDERED', 'IN_PROGRESS', 'RESULTED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_molecular_hospital_status
    ON diagnosticsplus.molecular_test (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_molecular_patient
    ON diagnosticsplus.molecular_test (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.phlebotomy_round (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL REFERENCES hospital_config.hospital(id),
    ward          VARCHAR(120) NOT NULL,
    patient_id    UUID NOT NULL REFERENCES patient.patient_record(id),
    collector_id  UUID,
    scheduled_at  TIMESTAMPTZ NOT NULL,
    collected_at  TIMESTAMPTZ,
    samples_count INT NOT NULL DEFAULT 0,
    status        VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_phlebotomy_status CHECK (status IN ('SCHEDULED', 'COLLECTED', 'MISSED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_phlebotomy_hospital_status
    ON diagnosticsplus.phlebotomy_round (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_phlebotomy_patient
    ON diagnosticsplus.phlebotomy_round (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.teleradiology_case (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id          UUID NOT NULL REFERENCES patient.patient_record(id),
    study_type          VARCHAR(120) NOT NULL,
    remote_radiologist  VARCHAR(160),
    priority            VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status              VARCHAR(20) NOT NULL DEFAULT 'SENT',
    sent_at             TIMESTAMPTZ NOT NULL,
    reported_at         TIMESTAMPTZ,
    report_summary      TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_teleradiology_status CHECK (status IN ('SENT', 'REPORTED', 'ESCALATED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_teleradiology_hospital_status
    ON diagnosticsplus.teleradiology_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_teleradiology_patient
    ON diagnosticsplus.teleradiology_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.radiation_dose_record (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id     UUID NOT NULL REFERENCES patient.patient_record(id),
    modality       VARCHAR(60) NOT NULL,
    study_type     VARCHAR(120) NOT NULL,
    dose_msv       NUMERIC(10, 3) NOT NULL,
    body_part      VARCHAR(120),
    aerb_reference VARCHAR(120),
    status         VARCHAR(20) NOT NULL DEFAULT 'RECORDED',
    recorded_at    TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_dose_hospital_status
    ON diagnosticsplus.radiation_dose_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_dose_patient
    ON diagnosticsplus.radiation_dose_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.contrast_consent (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    study_type       VARCHAR(120) NOT NULL,
    contrast_agent   VARCHAR(120),
    egfr             NUMERIC(6, 2),
    allergy_screened BOOLEAN NOT NULL DEFAULT FALSE,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    consented_by     UUID,
    consented_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_contrast_status CHECK (status IN ('PENDING', 'CONSENTED', 'DECLINED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_contrast_hospital_status
    ON diagnosticsplus.contrast_consent (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_contrast_patient
    ON diagnosticsplus.contrast_consent (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsplus.dicom_study_link (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id   UUID NOT NULL REFERENCES patient.patient_record(id),
    accession_no VARCHAR(80) NOT NULL,
    study_uid    VARCHAR(200) NOT NULL,
    pacs_url     VARCHAR(400),
    modality     VARCHAR(40),
    status       VARCHAR(20) NOT NULL DEFAULT 'LINKED',
    linked_at    TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsplus_dicom_status CHECK (status IN ('LINKED', 'UNLINKED'))
);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_dicom_hospital_status
    ON diagnosticsplus.dicom_study_link (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsplus_dicom_patient
    ON diagnosticsplus.dicom_study_link (hospital_id, patient_id);

-- Permissions (diagnosticsplus:read:case, diagnosticsplus:write:case, diagnosticsplus:manage:dicom).
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'diagnosticsplus', 'read', 'case', 'Read histopathology, microbiology, molecular, phlebotomy, teleradiology, radiation dose, contrast consent and DICOM records'),
    (gen_random_uuid(), 'diagnosticsplus', 'write', 'case', 'Manage diagnostics plus clinical workflows and statuses'),
    (gen_random_uuid(), 'diagnosticsplus', 'manage', 'dicom', 'Manage DICOM study links')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    SELECT r.role_name, p.perm
    FROM (VALUES
        ('SYSTEM_ADMIN'),
        ('HOSPITAL_ADMIN'),
        ('DOCTOR'),
        ('NURSE'),
        ('LAB_TECHNICIAN'),
        ('PATHOLOGIST'),
        ('RADIOLOGIST'),
        ('RADIOLOGY_TECHNICIAN'),
        ('PHLEBOTOMIST')
    ) AS r(role_name)
    CROSS JOIN (VALUES
        ('diagnosticsplus:read:case'),
        ('diagnosticsplus:write:case')
    ) AS p(perm)
    UNION ALL
    SELECT r.role_name, 'diagnosticsplus:manage:dicom'
    FROM (VALUES
        ('SYSTEM_ADMIN'),
        ('HOSPITAL_ADMIN'),
        ('RADIOLOGIST'),
        ('RADIOLOGY_TECHNICIAN')
    ) AS r(role_name)
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
