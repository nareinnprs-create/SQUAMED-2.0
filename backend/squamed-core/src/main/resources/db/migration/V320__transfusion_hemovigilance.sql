-- V320: India Blood Bank / Transfusion / Hemovigilance depth module (IND-09 / CLN-18).
-- Schema transfusion: donor, donation, component_unit, crossmatch_request, transfusion_reaction.
-- Additive and idempotent. Rollback note: drop schema transfusion cascade and delete the
-- transfusion:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS transfusion;

CREATE TABLE IF NOT EXISTS transfusion.donor (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    donor_code         VARCHAR(30) NOT NULL,
    name               VARCHAR(255) NOT NULL,
    phone              VARCHAR(30),
    blood_group        VARCHAR(5) NOT NULL,
    rh_factor          VARCHAR(10) NOT NULL,
    date_of_birth      DATE,
    gender             VARCHAR(20),
    last_donation_date DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transfusion_donor_group CHECK (blood_group IN ('A', 'B', 'AB', 'O')),
    CONSTRAINT chk_transfusion_donor_rh CHECK (rh_factor IN ('POSITIVE', 'NEGATIVE')),
    CONSTRAINT chk_transfusion_donor_status CHECK (status IN ('ACTIVE', 'DEFERRED', 'INACTIVE'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_transfusion_donor_code
    ON transfusion.donor (hospital_id, donor_code);
CREATE INDEX IF NOT EXISTS idx_transfusion_donor_hospital_status
    ON transfusion.donor (hospital_id, status, blood_group);

CREATE TABLE IF NOT EXISTS transfusion.donation (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    donor_id           UUID REFERENCES transfusion.donor(id) ON DELETE SET NULL,
    donation_number    VARCHAR(30) NOT NULL,
    blood_group        VARCHAR(5) NOT NULL,
    component_type     VARCHAR(20) NOT NULL,
    collection_date    DATE NOT NULL,
    expiry_date        DATE NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'COLLECTED',
    screening_results  JSONB,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transfusion_donation_group CHECK (blood_group IN ('A', 'B', 'AB', 'O')),
    CONSTRAINT chk_transfusion_donation_component CHECK (component_type IN ('WHOLE_BLOOD', 'PRBC', 'FFP', 'PLATELETS', 'CRYO')),
    CONSTRAINT chk_transfusion_donation_status CHECK (status IN ('COLLECTED', 'TESTED', 'QUARANTINED', 'DISCARDED')),
    CONSTRAINT chk_transfusion_donation_dates CHECK (expiry_date >= collection_date)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_transfusion_donation_number
    ON transfusion.donation (hospital_id, donation_number);
CREATE INDEX IF NOT EXISTS idx_transfusion_donation_hospital_status
    ON transfusion.donation (hospital_id, status, component_type);
CREATE INDEX IF NOT EXISTS idx_transfusion_donation_donor
    ON transfusion.donation (hospital_id, donor_id);

CREATE TABLE IF NOT EXISTS transfusion.component_unit (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    donation_id        UUID NOT NULL REFERENCES transfusion.donation(id) ON DELETE RESTRICT,
    unit_number        VARCHAR(30) NOT NULL,
    component_type     VARCHAR(20) NOT NULL,
    blood_group        VARCHAR(5) NOT NULL,
    rh_factor          VARCHAR(10) NOT NULL,
    expiry_date        DATE NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    storage_location   VARCHAR(80),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transfusion_component_type CHECK (component_type IN ('WHOLE_BLOOD', 'PRBC', 'FFP', 'PLATELETS', 'CRYO')),
    CONSTRAINT chk_transfusion_component_group CHECK (blood_group IN ('A', 'B', 'AB', 'O')),
    CONSTRAINT chk_transfusion_component_rh CHECK (rh_factor IN ('POSITIVE', 'NEGATIVE')),
    CONSTRAINT chk_transfusion_component_status CHECK (status IN ('AVAILABLE', 'RESERVED', 'ISSUED', 'EXPIRED', 'DISCARDED'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_transfusion_component_unit_number
    ON transfusion.component_unit (hospital_id, unit_number);
CREATE INDEX IF NOT EXISTS idx_transfusion_component_hospital_status
    ON transfusion.component_unit (hospital_id, status, blood_group, component_type);
CREATE INDEX IF NOT EXISTS idx_transfusion_component_expiry
    ON transfusion.component_unit (hospital_id, status, expiry_date);

CREATE TABLE IF NOT EXISTS transfusion.crossmatch_request (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    encounter_id       UUID,
    component_unit_id  UUID REFERENCES transfusion.component_unit(id) ON DELETE SET NULL,
    requested_by       UUID,
    urgency            VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    crossmatch_result  VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    issued_at          TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transfusion_crossmatch_urgency CHECK (urgency IN ('ROUTINE', 'URGENT', 'EMERGENCY')),
    CONSTRAINT chk_transfusion_crossmatch_status CHECK (status IN ('PENDING', 'MATCHED', 'ISSUED', 'CANCELLED')),
    CONSTRAINT chk_transfusion_crossmatch_result CHECK (crossmatch_result IN ('COMPATIBLE', 'INCOMPATIBLE', 'PENDING'))
);
CREATE INDEX IF NOT EXISTS idx_transfusion_crossmatch_hospital_status
    ON transfusion.crossmatch_request (hospital_id, status, patient_id);
CREATE INDEX IF NOT EXISTS idx_transfusion_crossmatch_component
    ON transfusion.crossmatch_request (hospital_id, component_unit_id);

CREATE TABLE IF NOT EXISTS transfusion.transfusion_reaction (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    component_unit_id  UUID REFERENCES transfusion.component_unit(id) ON DELETE SET NULL,
    reaction_type      VARCHAR(20) NOT NULL,
    severity           VARCHAR(20) NOT NULL,
    symptoms           TEXT,
    action_taken       TEXT,
    reported_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_transfusion_reaction_type CHECK (reaction_type IN ('FEBRILE', 'ALLERGIC', 'HEMOLYTIC', 'TACO', 'TRALI', 'OTHER')),
    CONSTRAINT chk_transfusion_reaction_severity CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE')),
    CONSTRAINT chk_transfusion_reaction_status CHECK (status IN ('OPEN', 'REVIEWED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_transfusion_reaction_hospital_status
    ON transfusion.transfusion_reaction (hospital_id, status, patient_id);

-- Permissions (domain:action:resource => transfusion:read:case, transfusion:write:case, transfusion:manage:inventory).
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'transfusion', 'read', 'case', 'View donors, donations, components, crossmatch requests and transfusion reactions'),
    (gen_random_uuid(), 'transfusion', 'write', 'case', 'Create and update donors, donations, crossmatch requests and transfusion reactions'),
    (gen_random_uuid(), 'transfusion', 'manage', 'inventory', 'Manage blood component inventory, crossmatch results and component issue')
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
        ('BLOOD_BANK_TECHNICIAN')
    ) AS r(role_name)
    CROSS JOIN (VALUES
        ('transfusion:read:case'),
        ('transfusion:write:case'),
        ('transfusion:manage:inventory')
    ) AS p(perm)
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
