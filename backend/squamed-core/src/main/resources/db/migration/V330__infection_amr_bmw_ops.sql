-- V330: India Infection Control & AMR / BMW depth module (IND-12 / CLN-23 / QSR-03).
-- Schema infectionops: HAI surveillance, isolation precautions, AMR stewardship, biomedical waste
-- records, needle-stick exposures and disinfection audits. Additive and idempotent.
-- Rollback note: drop schema infectionops cascade and delete the infectionops:* permissions and grants below.

CREATE SCHEMA IF NOT EXISTS infectionops;

CREATE TABLE IF NOT EXISTS infectionops.hai_surveillance (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    admission_id        UUID,
    infection_type      VARCHAR(20) NOT NULL,
    organism            VARCHAR(160),
    specimen_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'SUSPECTED',
    isolation_required  BOOLEAN NOT NULL DEFAULT FALSE,
    reported_by         UUID,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_hai_type CHECK (infection_type IN ('CAUTI', 'CLABSI', 'VAP', 'SSI', 'OTHER')),
    CONSTRAINT chk_infectionops_hai_status CHECK (status IN ('SUSPECTED', 'CONFIRMED', 'RULED_OUT'))
);
CREATE INDEX IF NOT EXISTS idx_infectionops_hai_hospital_status
    ON infectionops.hai_surveillance (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_infectionops_hai_patient
    ON infectionops.hai_surveillance (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS infectionops.isolation_precaution (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    precaution_type  VARCHAR(20) NOT NULL,
    reason           VARCHAR(240),
    start_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    end_date         DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    room_or_bed      VARCHAR(80),
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_isolation_type CHECK (precaution_type IN ('CONTACT', 'DROPLET', 'AIRBORNE', 'PROTECTIVE')),
    CONSTRAINT chk_infectionops_isolation_status CHECK (status IN ('ACTIVE', 'DISCONTINUED'))
);
CREATE INDEX IF NOT EXISTS idx_infectionops_isolation_hospital_status
    ON infectionops.isolation_precaution (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_infectionops_isolation_patient
    ON infectionops.isolation_precaution (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS infectionops.amr_stewardship (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    antibiotic_name        VARCHAR(160) NOT NULL,
    indication             VARCHAR(240),
    culture_sent           BOOLEAN NOT NULL DEFAULT FALSE,
    de_escalation_planned  BOOLEAN NOT NULL DEFAULT FALSE,
    duration_days          INT,
    status                 VARCHAR(20) NOT NULL DEFAULT 'REVIEW',
    reviewed_by            UUID,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_amr_status CHECK (status IN ('REVIEW', 'APPROVED', 'STOPPED', 'COMPLETED'))
);
CREATE INDEX IF NOT EXISTS idx_infectionops_amr_hospital_status
    ON infectionops.amr_stewardship (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_infectionops_amr_patient
    ON infectionops.amr_stewardship (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS infectionops.bmw_record (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    category         VARCHAR(20) NOT NULL,
    weight_kg        DOUBLE PRECISION NOT NULL,
    bags_count       INT,
    collected_at     DATE NOT NULL DEFAULT CURRENT_DATE,
    vendor_name      VARCHAR(160),
    manifest_number  VARCHAR(120),
    status           VARCHAR(20) NOT NULL DEFAULT 'COLLECTED',
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_bmw_category CHECK (category IN ('YELLOW', 'RED', 'BLUE', 'WHITE')),
    CONSTRAINT chk_infectionops_bmw_status CHECK (status IN ('COLLECTED', 'STORED', 'HANDED_OVER', 'DISPOSED')),
    CONSTRAINT chk_infectionops_bmw_weight CHECK (weight_kg > 0)
);
CREATE INDEX IF NOT EXISTS idx_infectionops_bmw_hospital_date
    ON infectionops.bmw_record (hospital_id, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_infectionops_bmw_hospital_status
    ON infectionops.bmw_record (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS infectionops.needle_stick_exposure (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    staff_name        VARCHAR(160) NOT NULL,
    department        VARCHAR(120),
    exposure_date     DATE NOT NULL DEFAULT CURRENT_DATE,
    source_patient_id UUID,
    injury_type       VARCHAR(160),
    pep_started       BOOLEAN NOT NULL DEFAULT FALSE,
    status            VARCHAR(20) NOT NULL DEFAULT 'REPORTED',
    follow_up_date    DATE,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_exposure_status CHECK (status IN ('REPORTED', 'UNDER_FOLLOWUP', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_infectionops_exposure_hospital_status
    ON infectionops.needle_stick_exposure (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_infectionops_exposure_department
    ON infectionops.needle_stick_exposure (hospital_id, department);

CREATE TABLE IF NOT EXISTS infectionops.disinfection_audit (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    area              VARCHAR(160) NOT NULL,
    audit_date        DATE NOT NULL DEFAULT CURRENT_DATE,
    score             DOUBLE PRECISION,
    checklist         JSONB,
    status            VARCHAR(20) NOT NULL DEFAULT 'REVIEW',
    corrective_action TEXT,
    audited_by        UUID,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_infectionops_audit_status CHECK (status IN ('PASS', 'FAIL', 'REVIEW')),
    CONSTRAINT chk_infectionops_audit_score CHECK (score IS NULL OR (score >= 0 AND score <= 100))
);
CREATE INDEX IF NOT EXISTS idx_infectionops_audit_hospital_status
    ON infectionops.disinfection_audit (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_infectionops_audit_area
    ON infectionops.disinfection_audit (hospital_id, area);

-- Permissions (domain:action:resource => infectionops:read:case, infectionops:write:case, infectionops:manage:bmw).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('infectionops', 'read', 'case', 'View HAI surveillance, isolation, AMR stewardship, BMW, needle-stick and disinfection audits'),
    ('infectionops', 'write', 'case', 'Record HAI surveillance, isolation, AMR stewardship, needle-stick and disinfection audits'),
    ('infectionops', 'manage', 'bmw', 'Manage biomedical waste collection, handover and disposal records')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'infectionops:read:case'),
        ('SYSTEM_ADMIN', 'infectionops:write:case'),
        ('SYSTEM_ADMIN', 'infectionops:manage:bmw'),
        ('HOSPITAL_ADMIN', 'infectionops:read:case'),
        ('HOSPITAL_ADMIN', 'infectionops:write:case'),
        ('HOSPITAL_ADMIN', 'infectionops:manage:bmw'),
        ('DOCTOR', 'infectionops:read:case'),
        ('DOCTOR', 'infectionops:write:case'),
        ('NURSE', 'infectionops:read:case'),
        ('NURSE', 'infectionops:write:case'),
        ('INFECTION_CONTROL_NURSE', 'infectionops:read:case'),
        ('INFECTION_CONTROL_NURSE', 'infectionops:write:case'),
        ('INFECTION_CONTROL_NURSE', 'infectionops:manage:bmw'),
        ('QMS_OFFICER', 'infectionops:read:case'),
        ('QMS_OFFICER', 'infectionops:write:case'),
        ('QMS_OFFICER', 'infectionops:manage:bmw'),
        ('HOUSEKEEPING_SUPERVISOR', 'infectionops:read:case'),
        ('HOUSEKEEPING_SUPERVISOR', 'infectionops:manage:bmw')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
