-- V329: India Community & Outreach / Referral Network (IND-22) - outreach camps, screening records,
-- home care visits, referral partners and referral tracking.
-- Additive and idempotent. Rollback note: drop schema communityops cascade and delete communityops grants.

CREATE SCHEMA IF NOT EXISTS communityops;

CREATE TABLE IF NOT EXISTS communityops.outreach_camp (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    camp_code              VARCHAR(60) NOT NULL,
    title                  VARCHAR(255) NOT NULL,
    camp_type              VARCHAR(20) NOT NULL,
    location               VARCHAR(255),
    village_or_ward        VARCHAR(150),
    planned_date           DATE,
    status                 VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    expected_beneficiaries INT,
    actual_beneficiaries   INT,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_communityops_camp_type
        CHECK (camp_type IN ('SCREENING', 'HEALTH_CAMP', 'VACCINATION', 'SCHOOL', 'EMPLOYEE', 'AWARENESS')),
    CONSTRAINT chk_communityops_camp_status
        CHECK (status IN ('PLANNED', 'ONGOING', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_communityops_camp_expected CHECK (expected_beneficiaries IS NULL OR expected_beneficiaries >= 0),
    CONSTRAINT chk_communityops_camp_actual CHECK (actual_beneficiaries IS NULL OR actual_beneficiaries >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_communityops_camp_code
    ON communityops.outreach_camp (hospital_id, camp_code);
CREATE INDEX IF NOT EXISTS idx_communityops_camp_hospital_status
    ON communityops.outreach_camp (hospital_id, status, planned_date DESC);

CREATE TABLE IF NOT EXISTS communityops.referral_partner (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    name           VARCHAR(255) NOT NULL,
    partner_type   VARCHAR(20) NOT NULL,
    contact_person VARCHAR(255),
    phone          VARCHAR(30),
    address        TEXT,
    city           VARCHAR(120),
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_communityops_partner_type
        CHECK (partner_type IN ('HOSPITAL', 'CLINIC', 'DIAGNOSTIC', 'AMBULANCE', 'ASHA', 'PHC', 'CHC')),
    CONSTRAINT chk_communityops_partner_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_communityops_partner_hospital_status
    ON communityops.referral_partner (hospital_id, status, partner_type);

CREATE TABLE IF NOT EXISTS communityops.referral_tracking (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    partner_id    UUID REFERENCES communityops.referral_partner (id) ON DELETE SET NULL,
    direction     VARCHAR(20) NOT NULL,
    reason        TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    referred_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at   TIMESTAMPTZ,
    completed_at  TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_communityops_referral_direction
        CHECK (direction IN ('INBOUND', 'OUTBOUND')),
    CONSTRAINT chk_communityops_referral_status
        CHECK (status IN ('CREATED', 'SENT', 'ACCEPTED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_communityops_referral_hospital_status
    ON communityops.referral_tracking (hospital_id, status, direction);
CREATE INDEX IF NOT EXISTS idx_communityops_referral_patient
    ON communityops.referral_tracking (hospital_id, patient_id, referred_at DESC);

CREATE TABLE IF NOT EXISTS communityops.screening_record (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    camp_id        UUID REFERENCES communityops.outreach_camp (id) ON DELETE SET NULL,
    patient_id     UUID,
    name           VARCHAR(255) NOT NULL,
    age            INT,
    gender         VARCHAR(30),
    phone          VARCHAR(30),
    screening_type VARCHAR(20) NOT NULL,
    findings       TEXT,
    risk_level     VARCHAR(20) NOT NULL DEFAULT 'LOW',
    referred       BOOLEAN NOT NULL DEFAULT FALSE,
    referral_id    UUID REFERENCES communityops.referral_tracking (id) ON DELETE SET NULL,
    screened_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_communityops_screening_type
        CHECK (screening_type IN ('BP', 'DIABETES', 'CANCER', 'TB', 'EYE', 'OTHER')),
    CONSTRAINT chk_communityops_screening_risk
        CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_communityops_screening_age CHECK (age IS NULL OR age BETWEEN 0 AND 130)
);

CREATE INDEX IF NOT EXISTS idx_communityops_screening_hospital_risk
    ON communityops.screening_record (hospital_id, risk_level, referred);
CREATE INDEX IF NOT EXISTS idx_communityops_screening_camp
    ON communityops.screening_record (hospital_id, camp_id);

CREATE TABLE IF NOT EXISTS communityops.home_care_visit (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    visit_date        DATE NOT NULL DEFAULT CURRENT_DATE,
    care_type         VARCHAR(20) NOT NULL,
    caregiver_name    VARCHAR(255),
    vitals            JSONB NOT NULL DEFAULT '{}'::jsonb,
    services_provided TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_communityops_home_care_type
        CHECK (care_type IN ('NURSING', 'PHYSIO', 'PALLIATIVE', 'POST_OP', 'MATERNAL', 'OTHER')),
    CONSTRAINT chk_communityops_home_care_status
        CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_communityops_home_visit_hospital_status
    ON communityops.home_care_visit (hospital_id, status, visit_date DESC);
CREATE INDEX IF NOT EXISTS idx_communityops_home_visit_patient
    ON communityops.home_care_visit (hospital_id, patient_id, visit_date DESC);

INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('communityops', 'read',   'case',    'View outreach camps, screening records, home care visits, referral partners and referrals'),
    ('communityops', 'write',  'case',    'Create and update outreach camps, screenings, home care visits and referrals'),
    ('communityops', 'manage', 'partner', 'Create and activate / deactivate referral partners')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'communityops:read:case'),
        ('SYSTEM_ADMIN', 'communityops:write:case'),
        ('SYSTEM_ADMIN', 'communityops:manage:partner'),
        ('HOSPITAL_ADMIN', 'communityops:read:case'),
        ('HOSPITAL_ADMIN', 'communityops:write:case'),
        ('HOSPITAL_ADMIN', 'communityops:manage:partner'),
        ('DOCTOR', 'communityops:read:case'),
        ('DOCTOR', 'communityops:write:case'),
        ('DOCTOR', 'communityops:manage:partner'),
        ('NURSE', 'communityops:read:case'),
        ('NURSE', 'communityops:write:case'),
        ('NURSE', 'communityops:manage:partner'),
        ('RECEPTIONIST', 'communityops:read:case'),
        ('RECEPTIONIST', 'communityops:write:case'),
        ('FRONT_DESK', 'communityops:read:case'),
        ('FRONT_DESK', 'communityops:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'communityops:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'communityops:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'communityops:manage:partner'),
        ('ASHA', 'communityops:read:case'),
        ('ASHA', 'communityops:write:case'),
        ('COMMUNITY_HEALTH_WORKER', 'communityops:read:case'),
        ('COMMUNITY_HEALTH_WORKER', 'communityops:write:case'),
        ('HEALTH_WORKER', 'communityops:read:case'),
        ('HEALTH_WORKER', 'communityops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
