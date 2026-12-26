-- V345: Emergency Depth Operations (EMS dispatch, mass casualty, ED observation, crash cart checks,
-- ED triage records and ED dispositions).
-- Additive and idempotent. Rollback note: drop schema emergencyops cascade and delete emergencyops:* permissions/grants.

CREATE SCHEMA IF NOT EXISTS emergencyops;

CREATE TABLE IF NOT EXISTS emergencyops.ems_dispatch (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_name    VARCHAR(200),
    patient_id      UUID REFERENCES patient.patient_record(id),
    caller_phone    VARCHAR(40),
    location        TEXT,
    complaint       TEXT,
    priority        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    ambulance_code  VARCHAR(60),
    status          VARCHAR(20) NOT NULL DEFAULT 'DISPATCHED',
    dispatched_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    prearrival_at   TIMESTAMPTZ,
    handover_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_ems_status
        CHECK (status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SCENE', 'PREARRIVAL', 'HANDOVER', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_ems_hospital_status
    ON emergencyops.ems_dispatch (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_ems_patient
    ON emergencyops.ems_dispatch (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergencyops.mass_casualty_activation (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL REFERENCES hospital_config.hospital(id),
    activation_code    VARCHAR(80) NOT NULL,
    incident_type      VARCHAR(80) NOT NULL,
    location           TEXT,
    declared_by        UUID,
    declared_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    total_casualties   INTEGER NOT NULL DEFAULT 0,
    red_count          INTEGER NOT NULL DEFAULT 0,
    yellow_count       INTEGER NOT NULL DEFAULT 0,
    green_count        INTEGER NOT NULL DEFAULT 0,
    black_count        INTEGER NOT NULL DEFAULT 0,
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deactivated_at     TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_casualty_status CHECK (status IN ('ACTIVE', 'DEACTIVATED')),
    CONSTRAINT chk_emergencyops_casualty_counts CHECK (
        total_casualties >= 0 AND red_count >= 0 AND yellow_count >= 0 AND green_count >= 0 AND black_count >= 0
    )
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_casualty_hospital_status
    ON emergencyops.mass_casualty_activation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_casualty_code
    ON emergencyops.mass_casualty_activation (hospital_id, activation_code);

CREATE TABLE IF NOT EXISTS emergencyops.ed_observation (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID NOT NULL REFERENCES patient.patient_record(id),
    registration_id  UUID,
    triage_level     VARCHAR(20),
    bed_code         VARCHAR(40),
    observations     TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'OBSERVING',
    started_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    disposition      VARCHAR(120),
    disposed_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_observation_status
        CHECK (status IN ('OBSERVING', 'DISPOSED', 'ADMITTED', 'TRANSFERRED'))
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_observation_hospital_status
    ON emergencyops.ed_observation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_observation_patient
    ON emergencyops.ed_observation (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergencyops.crash_cart_check (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL REFERENCES hospital_config.hospital(id),
    cart_code         VARCHAR(60) NOT NULL,
    location          VARCHAR(160) NOT NULL,
    checked_by        UUID,
    checked_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    seal_intact       BOOLEAN NOT NULL DEFAULT TRUE,
    defibrillator_ok  BOOLEAN NOT NULL DEFAULT TRUE,
    airway_ok         BOOLEAN NOT NULL DEFAULT TRUE,
    drugs_ok          BOOLEAN NOT NULL DEFAULT TRUE,
    findings          TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'PASS',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_crash_cart_status CHECK (status IN ('PASS', 'FAIL', 'ACTION_REQUIRED'))
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_crash_cart_hospital_status
    ON emergencyops.crash_cart_check (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_crash_cart_code
    ON emergencyops.crash_cart_check (hospital_id, cart_code);

CREATE TABLE IF NOT EXISTS emergencyops.ed_triage_record (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID REFERENCES patient.patient_record(id),
    registration_id  UUID,
    chief_complaint  TEXT,
    triage_level     VARCHAR(20) NOT NULL,
    vitals_summary   TEXT,
    unknown_patient  BOOLEAN NOT NULL DEFAULT FALSE,
    status           VARCHAR(20) NOT NULL DEFAULT 'TRIAGED',
    triaged_by       UUID,
    triaged_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_triage_status CHECK (status IN ('TRIAGED', 'IN_TREATMENT', 'DISPOSITIONED'))
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_triage_hospital_status
    ON emergencyops.ed_triage_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_triage_patient
    ON emergencyops.ed_triage_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergencyops.ed_disposition (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id        UUID NOT NULL REFERENCES patient.patient_record(id),
    registration_id   UUID,
    disposition_type  VARCHAR(20) NOT NULL,
    destination       VARCHAR(160),
    notes             TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    decided_by        UUID,
    decided_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_emergencyops_disposition_type
        CHECK (disposition_type IN ('ADMIT', 'DISCHARGE', 'TRANSFER', 'LAMA', 'DEATH', 'MLC')),
    CONSTRAINT chk_emergencyops_disposition_status CHECK (status IN ('PLANNED', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_emergencyops_disposition_hospital_status
    ON emergencyops.ed_disposition (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergencyops_disposition_patient
    ON emergencyops.ed_disposition (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'emergencyops', 'read', 'case', 'Read EMS dispatch, mass casualty, ED observation, crash cart, triage and disposition records'),
    (gen_random_uuid(), 'emergencyops', 'write', 'case', 'Manage EMS dispatch, ED observation, crash cart checks, triage records and dispositions'),
    (gen_random_uuid(), 'emergencyops', 'manage', 'disaster', 'Declare and deactivate mass casualty activations')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'emergencyops:read:case'),
        ('SYSTEM_ADMIN', 'emergencyops:write:case'),
        ('SYSTEM_ADMIN', 'emergencyops:manage:disaster'),
        ('HOSPITAL_ADMIN', 'emergencyops:read:case'),
        ('HOSPITAL_ADMIN', 'emergencyops:write:case'),
        ('HOSPITAL_ADMIN', 'emergencyops:manage:disaster'),
        ('DOCTOR', 'emergencyops:read:case'),
        ('DOCTOR', 'emergencyops:write:case'),
        ('DOCTOR', 'emergencyops:manage:disaster'),
        ('NURSE', 'emergencyops:read:case'),
        ('NURSE', 'emergencyops:write:case'),
        ('NURSE', 'emergencyops:manage:disaster'),
        ('RECEPTIONIST', 'emergencyops:read:case'),
        ('RECEPTIONIST', 'emergencyops:write:case'),
        ('FRONT_DESK', 'emergencyops:read:case'),
        ('FRONT_DESK', 'emergencyops:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
