-- V264: M22 front-office depth.
-- Visitor/attendant pass workflow, document capture/OCR metadata and front-office permissions
-- for ABHA linking and statutory birth/death registration UX.
-- Rollback note: additive only - drop patient.visitor_pass, the document columns, permissions and grants.

CREATE TABLE IF NOT EXISTS patient.visitor_pass (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    visit_id      UUID,
    pass_number   VARCHAR(30) NOT NULL,
    visitor_name  VARCHAR(120) NOT NULL,
    relation      VARCHAR(30) NOT NULL DEFAULT 'attendant',
    phone         VARCHAR(30),
    id_reference  VARCHAR(60),
    purpose       VARCHAR(200),
    host_name     VARCHAR(160),
    qr_token      VARCHAR(80) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'active',
    valid_from    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    valid_until   TIMESTAMPTZ,
    issued_by     UUID,
    returned_at   TIMESTAMPTZ,
    revoked_at    TIMESTAMPTZ,
    revoke_reason VARCHAR(300),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, pass_number),
    UNIQUE (qr_token)
);

CREATE INDEX IF NOT EXISTS idx_patient_visitor_pass_lookup
    ON patient.visitor_pass (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_patient_visitor_pass_patient
    ON patient.visitor_pass (hospital_id, patient_id, created_at DESC);

ALTER TABLE patient.document
    ADD COLUMN IF NOT EXISTS document_type VARCHAR(40),
    ADD COLUMN IF NOT EXISTS capture_source VARCHAR(30),
    ADD COLUMN IF NOT EXISTS captured_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS ocr_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUESTED',
    ADD COLUMN IF NOT EXISTS ocr_text TEXT,
    ADD COLUMN IF NOT EXISTS ocr_confidence NUMERIC(5,2),
    ADD COLUMN IF NOT EXISTS ocr_language VARCHAR(20),
    ADD COLUMN IF NOT EXISTS verified BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS verified_by UUID,
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS notes VARCHAR(400);

CREATE INDEX IF NOT EXISTS idx_patient_document_ocr
    ON patient.document (hospital_id, ocr_status, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'frontoffice', 'read',  'frontoffice', 'Read visitor passes and document capture queue'),
    (gen_random_uuid(), 'frontoffice', 'write', 'frontoffice', 'Issue visitor passes and capture/verify documents')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'frontoffice:read:frontoffice'),
        ('SYSTEM_ADMIN', 'frontoffice:write:frontoffice'),
        ('HOSPITAL_ADMIN', 'frontoffice:read:frontoffice'),
        ('HOSPITAL_ADMIN', 'frontoffice:write:frontoffice'),
        ('DEPARTMENT_ADMIN', 'frontoffice:read:frontoffice'),
        ('DEPARTMENT_ADMIN', 'frontoffice:write:frontoffice'),
        ('RECEPTIONIST', 'frontoffice:read:frontoffice'),
        ('RECEPTIONIST', 'frontoffice:write:frontoffice'),
        ('PATIENT_EXPERIENCE_OFFICER', 'frontoffice:read:frontoffice'),
        ('PATIENT_EXPERIENCE_OFFICER', 'frontoffice:write:frontoffice'),
        ('KIOSK', 'frontoffice:read:frontoffice'),
        ('KIOSK', 'frontoffice:write:frontoffice'),
        ('READ_ONLY_VIEWER', 'frontoffice:read:frontoffice')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Front-office seats need the existing ABDM and statutory endpoints for the M22 UX.
WITH grants(role_name, perm) AS (
    VALUES
        ('RECEPTIONIST', 'abdm:read:abdm'),
        ('RECEPTIONIST', 'abdm:write:abdm'),
        ('RECEPTIONIST', 'qms:read:qms'),
        ('RECEPTIONIST', 'qms:write:qms'),
        ('PATIENT_EXPERIENCE_OFFICER', 'abdm:read:abdm'),
        ('PATIENT_EXPERIENCE_OFFICER', 'abdm:write:abdm'),
        ('PATIENT_EXPERIENCE_OFFICER', 'qms:read:qms'),
        ('PATIENT_EXPERIENCE_OFFICER', 'qms:write:qms'),
        ('HOSPITAL_ADMIN', 'abdm:read:abdm'),
        ('HOSPITAL_ADMIN', 'abdm:write:abdm'),
        ('HOSPITAL_ADMIN', 'qms:read:qms'),
        ('HOSPITAL_ADMIN', 'qms:write:qms'),
        ('SYSTEM_ADMIN', 'abdm:read:abdm'),
        ('SYSTEM_ADMIN', 'abdm:write:abdm'),
        ('SYSTEM_ADMIN', 'qms:read:qms'),
        ('SYSTEM_ADMIN', 'qms:write:qms')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
