-- V314: India Transplant & Organ Donation module (CLN-17 / IND-08).
-- Transplant case registry, donor workup checklist, immunosuppression plans and follow-up visits.
-- Additive and idempotent. Rollback note: drop schema transplant cascade and delete the
-- transplant:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS transplant;

CREATE TABLE IF NOT EXISTS transplant.transplant_case (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    patient_id                UUID NOT NULL,
    donor_patient_id          UUID,
    case_number               VARCHAR(30) NOT NULL,
    organ_type                VARCHAR(30) NOT NULL,
    case_type                 VARCHAR(30) NOT NULL,
    status                    VARCHAR(30) NOT NULL DEFAULT 'WORKUP',
    notto_reference           VARCHAR(120),
    brain_death_certified     BOOLEAN NOT NULL DEFAULT FALSE,
    brain_death_certified_at  TIMESTAMPTZ,
    transplant_date           DATE,
    surgeon_name              VARCHAR(200),
    coordinator_name          VARCHAR(200),
    hla_matching              VARCHAR(255),
    crossmatch_result         VARCHAR(120),
    notes                     TEXT,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transplant_case_organ CHECK (organ_type IN ('KIDNEY', 'LIVER', 'HEART', 'LUNG', 'CORNEA', 'PANCREAS', 'BONE_MARROW', 'OTHER')),
    CONSTRAINT chk_transplant_case_type CHECK (case_type IN ('LIVING_DONOR', 'DECEASED_DONOR')),
    CONSTRAINT chk_transplant_case_status CHECK (status IN ('WORKUP', 'APPROVED', 'WAITING', 'SCHEDULED', 'TRANSPLANTED', 'FOLLOW_UP', 'CANCELLED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_transplant_case_number
    ON transplant.transplant_case (hospital_id, case_number);
CREATE INDEX IF NOT EXISTS idx_transplant_case_hospital_status
    ON transplant.transplant_case (hospital_id, status, organ_type);
CREATE INDEX IF NOT EXISTS idx_transplant_case_patient
    ON transplant.transplant_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS transplant.donor_workup (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    transplant_case_id UUID NOT NULL REFERENCES transplant.transplant_case(id) ON DELETE CASCADE,
    step_code          VARCHAR(60) NOT NULL,
    step_name          VARCHAR(200) NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    completed_at       TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transplant_workup_status CHECK (status IN ('PENDING', 'COMPLETED', 'NOT_APPLICABLE')),
    CONSTRAINT uq_transplant_workup_step UNIQUE (transplant_case_id, step_code)
);
CREATE INDEX IF NOT EXISTS idx_transplant_workup_hospital
    ON transplant.donor_workup (hospital_id, transplant_case_id, status);

CREATE TABLE IF NOT EXISTS transplant.immunosuppression_plan (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    transplant_case_id UUID NOT NULL REFERENCES transplant.transplant_case(id) ON DELETE CASCADE,
    drug_name          VARCHAR(200) NOT NULL,
    dose               VARCHAR(100),
    frequency          VARCHAR(100),
    start_date         DATE,
    end_date           DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transplant_plan_status CHECK (status IN ('ACTIVE', 'STOPPED'))
);
CREATE INDEX IF NOT EXISTS idx_transplant_plan_hospital
    ON transplant.immunosuppression_plan (hospital_id, transplant_case_id, status);

CREATE TABLE IF NOT EXISTS transplant.followup_visit (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    transplant_case_id UUID NOT NULL REFERENCES transplant.transplant_case(id) ON DELETE CASCADE,
    patient_id         UUID NOT NULL,
    visit_date         DATE NOT NULL,
    creatinine         DOUBLE PRECISION,
    egfr               DOUBLE PRECISION,
    tacrolimus_level   DOUBLE PRECISION,
    bp_systolic        INTEGER,
    bp_diastolic       INTEGER,
    rejection_episode  BOOLEAN NOT NULL DEFAULT FALSE,
    infection          BOOLEAN NOT NULL DEFAULT FALSE,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_transplant_followup_hospital
    ON transplant.followup_visit (hospital_id, transplant_case_id, patient_id, visit_date DESC);

-- Permissions (domain:action:resource => transplant:read:case, transplant:write:case, transplant:manage:registry).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('transplant', 'read', 'case', 'Read transplant cases, donor workup, immunosuppression plans and follow-up visits'),
    ('transplant', 'write', 'case', 'Create and update transplant cases, workup, immunosuppression plans and follow-up visits'),
    ('transplant', 'manage', 'registry', 'Manage NOTTO / legal registry details for transplant and organ donation cases')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'transplant:read:case'),
        ('SYSTEM_ADMIN', 'transplant:write:case'),
        ('SYSTEM_ADMIN', 'transplant:manage:registry'),
        ('HOSPITAL_ADMIN', 'transplant:read:case'),
        ('HOSPITAL_ADMIN', 'transplant:write:case'),
        ('HOSPITAL_ADMIN', 'transplant:manage:registry'),
        ('DOCTOR', 'transplant:read:case'),
        ('DOCTOR', 'transplant:write:case'),
        ('NURSE', 'transplant:read:case'),
        ('NURSE', 'transplant:write:case'),
        ('TRANSPLANT_COORDINATOR', 'transplant:read:case'),
        ('TRANSPLANT_COORDINATOR', 'transplant:write:case'),
        ('TRANSPLANT_COORDINATOR', 'transplant:manage:registry')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
