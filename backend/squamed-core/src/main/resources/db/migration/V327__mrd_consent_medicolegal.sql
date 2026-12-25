-- V327: India Consent & MRD / Medico-Legal depth module (IND-13 / IND-14 / CLN-22).
-- Medical record charts, record release requests, medical certificates, court summons and
-- consent records (including DPDP and surrogate/evidence capture). Additive and idempotent.
-- Rollback note: drop schema mrdops cascade and delete the mrdops:* permissions and grants below.

CREATE SCHEMA IF NOT EXISTS mrdops;

CREATE TABLE IF NOT EXISTS mrdops.medical_record_chart (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    encounter_id  UUID,
    admission_id  UUID,
    mr_number     VARCHAR(80) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    location      VARCHAR(200),
    received_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    archived_at   TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_mrdops_chart_status CHECK (status IN ('ACTIVE', 'ARCHIVED', 'RELEASED'))
);
CREATE INDEX IF NOT EXISTS idx_mrdops_chart_hospital
    ON mrdops.medical_record_chart (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_mrdops_chart_patient
    ON mrdops.medical_record_chart (hospital_id, patient_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_mrdops_chart_mr_number
    ON mrdops.medical_record_chart (hospital_id, mr_number);

CREATE TABLE IF NOT EXISTS mrdops.record_release (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    chart_id           UUID,
    requester_name     VARCHAR(200) NOT NULL,
    requester_relation VARCHAR(120),
    purpose            TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_by        UUID,
    released_at        TIMESTAMPTZ,
    copies             INTEGER,
    fee_inr            NUMERIC(12, 2),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_mrdops_release_status CHECK (status IN ('REQUESTED', 'APPROVED', 'RELEASED', 'REJECTED'))
);
CREATE INDEX IF NOT EXISTS idx_mrdops_release_hospital
    ON mrdops.record_release (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_mrdops_release_patient
    ON mrdops.record_release (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS mrdops.medical_certificate (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    certificate_type   VARCHAR(30) NOT NULL,
    certificate_number VARCHAR(80) NOT NULL,
    issued_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    issued_by          UUID,
    valid_from         DATE,
    valid_to           DATE,
    content            TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'ISSUED',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_mrdops_certificate_type CHECK (certificate_type IN ('FITNESS', 'SICK_LEAVE', 'DISABILITY', 'BIRTH', 'DEATH', 'MEDICAL')),
    CONSTRAINT chk_mrdops_certificate_status CHECK (status IN ('ISSUED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_mrdops_certificate_hospital
    ON mrdops.medical_certificate (hospital_id, status, certificate_type);
CREATE INDEX IF NOT EXISTS idx_mrdops_certificate_patient
    ON mrdops.medical_certificate (hospital_id, patient_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_mrdops_certificate_number
    ON mrdops.medical_certificate (hospital_id, certificate_number);

CREATE TABLE IF NOT EXISTS mrdops.court_summons (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    chart_id      UUID,
    case_number   VARCHAR(120) NOT NULL,
    court_name    VARCHAR(200) NOT NULL,
    received_date DATE NOT NULL DEFAULT CURRENT_DATE,
    due_date      DATE,
    status        VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    submitted_at  TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_mrdops_court_status CHECK (status IN ('RECEIVED', 'SUBMITTED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_mrdops_court_hospital
    ON mrdops.court_summons (hospital_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_mrdops_court_patient
    ON mrdops.court_summons (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS mrdops.consent_record (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    encounter_id       UUID,
    consent_type       VARCHAR(30) NOT NULL,
    language_code      VARCHAR(10) NOT NULL DEFAULT 'en',
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    consented_by       VARCHAR(200),
    witness_name       VARCHAR(200),
    surrogate_relation VARCHAR(120),
    evidence_type      VARCHAR(20),
    evidence_reference VARCHAR(400),
    signed_at          TIMESTAMPTZ,
    expires_at         TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_mrdops_consent_type CHECK (consent_type IN ('GENERAL', 'PROCEDURE', 'ANESTHESIA', 'BLOOD_TRANSFUSION', 'TELEMEDICINE', 'DPDP')),
    CONSTRAINT chk_mrdops_consent_status CHECK (status IN ('PENDING', 'SIGNED', 'REFUSED', 'WITHDRAWN')),
    CONSTRAINT chk_mrdops_consent_evidence CHECK (evidence_type IS NULL OR evidence_type IN ('SIGNATURE', 'OTP', 'AUDIO_VIDEO'))
);
CREATE INDEX IF NOT EXISTS idx_mrdops_consent_hospital
    ON mrdops.consent_record (hospital_id, status, consent_type);
CREATE INDEX IF NOT EXISTS idx_mrdops_consent_patient
    ON mrdops.consent_record (hospital_id, patient_id);

-- Permissions (domain:action:resource => mrdops:read:case, mrdops:write:case, mrdops:manage:release).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('mrdops', 'read', 'case', 'Read medical record charts, release requests, certificates, court summons and consent records'),
    ('mrdops', 'write', 'case', 'Manage medical record charts, certificates, court summons and consent records'),
    ('mrdops', 'manage', 'release', 'Approve, release or reject medical record release requests')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'mrdops:read:case'),
        ('SYSTEM_ADMIN', 'mrdops:write:case'),
        ('SYSTEM_ADMIN', 'mrdops:manage:release'),
        ('HOSPITAL_ADMIN', 'mrdops:read:case'),
        ('HOSPITAL_ADMIN', 'mrdops:write:case'),
        ('HOSPITAL_ADMIN', 'mrdops:manage:release'),
        ('MRD_OFFICER', 'mrdops:read:case'),
        ('MRD_OFFICER', 'mrdops:write:case'),
        ('MRD_OFFICER', 'mrdops:manage:release'),
        ('DOCTOR', 'mrdops:read:case'),
        ('DOCTOR', 'mrdops:write:case'),
        ('NURSE', 'mrdops:read:case'),
        ('NURSE', 'mrdops:write:case'),
        ('DPO', 'mrdops:read:case'),
        ('DPO', 'mrdops:write:case'),
        ('QMS_OFFICER', 'mrdops:read:case'),
        ('QMS_OFFICER', 'mrdops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
