-- V341: Biomedical / Facilities / Support Services depth module (OPS-08 / OPS-09 / OPS-10).
-- Schema supportops: biomedical assets + work orders, housekeeping, transport, mortuary and kitchen diet orders.
-- Additive and idempotent. Rollback note: drop schema supportops cascade and delete the supportops:* permissions/grants.

CREATE SCHEMA IF NOT EXISTS supportops;

CREATE TABLE IF NOT EXISTS supportops.biomedical_asset (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    asset_code      VARCHAR(80) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    category        VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    manufacturer    VARCHAR(160),
    model           VARCHAR(120),
    serial_number   VARCHAR(120),
    location        VARCHAR(160),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_pm_date    DATE,
    next_pm_date    DATE,
    amc_end         DATE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_asset_category CHECK (category IN ('IMAGING', 'ICU', 'LAB', 'SURGICAL', 'OTHER')),
    CONSTRAINT chk_supportops_asset_status CHECK (status IN ('ACTIVE', 'UNDER_REPAIR', 'DOWN', 'CALIBRATION_DUE', 'RETIRED'))
);
CREATE INDEX IF NOT EXISTS idx_supportops_asset_hospital_status
    ON supportops.biomedical_asset (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supportops_asset_hospital_category
    ON supportops.biomedical_asset (hospital_id, category);
CREATE UNIQUE INDEX IF NOT EXISTS uq_supportops_asset_hospital_code
    ON supportops.biomedical_asset (hospital_id, asset_code);

CREATE TABLE IF NOT EXISTS supportops.biomedical_work_order (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    asset_id          UUID,
    asset_name        VARCHAR(200) NOT NULL,
    issue_type        VARCHAR(20) NOT NULL,
    priority          VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status            VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reported_by       UUID,
    assigned_to       UUID,
    reported_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at       TIMESTAMPTZ,
    downtime_minutes  INTEGER,
    resolution_notes  TEXT,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_wo_issue_type CHECK (issue_type IN ('PM', 'CALIBRATION', 'BREAKDOWN', 'INSPECTION')),
    CONSTRAINT chk_supportops_wo_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_supportops_wo_status CHECK (status IN ('OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    CONSTRAINT chk_supportops_wo_downtime CHECK (downtime_minutes IS NULL OR downtime_minutes >= 0)
);
CREATE INDEX IF NOT EXISTS idx_supportops_wo_hospital_status
    ON supportops.biomedical_work_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supportops_wo_hospital_priority
    ON supportops.biomedical_work_order (hospital_id, priority);
CREATE INDEX IF NOT EXISTS idx_supportops_wo_asset
    ON supportops.biomedical_work_order (hospital_id, asset_id);

CREATE TABLE IF NOT EXISTS supportops.housekeeping_task (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    area          VARCHAR(160) NOT NULL,
    task_type     VARCHAR(20) NOT NULL DEFAULT 'CLEANING',
    priority      VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    assigned_to   UUID,
    scheduled_at  TIMESTAMPTZ,
    completed_at  TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_hk_type CHECK (task_type IN ('CLEANING', 'DISINFECTION', 'WASTE', 'LINEN', 'OTHER')),
    CONSTRAINT chk_supportops_hk_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_supportops_hk_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'COMPLETED'))
);
CREATE INDEX IF NOT EXISTS idx_supportops_hk_hospital_status
    ON supportops.housekeeping_task (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supportops_hk_area
    ON supportops.housekeeping_task (hospital_id, area);

CREATE TABLE IF NOT EXISTS supportops.transport_request (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID,
    request_type   VARCHAR(20) NOT NULL,
    from_location  VARCHAR(160) NOT NULL,
    to_location    VARCHAR(160) NOT NULL,
    priority       VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status         VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at   TIMESTAMPTZ,
    assigned_to    UUID,
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_transport_type CHECK (request_type IN ('PATIENT', 'SPECIMEN', 'EQUIPMENT', 'DOCUMENT', 'MORTUARY')),
    CONSTRAINT chk_supportops_transport_priority CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    CONSTRAINT chk_supportops_transport_status CHECK (status IN ('REQUESTED', 'ASSIGNED', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_supportops_transport_hospital_status
    ON supportops.transport_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supportops_transport_patient
    ON supportops.transport_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS supportops.mortuary_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID,
    body_tag        VARCHAR(80) NOT NULL,
    received_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    released_at     TIMESTAMPTZ,
    cause_of_death  VARCHAR(300),
    police_case     BOOLEAN NOT NULL DEFAULT FALSE,
    mlc_number      VARCHAR(80),
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_MORTUARY',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_mortuary_status CHECK (status IN ('IN_MORTUARY', 'RELEASED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_supportops_mortuary_hospital_status
    ON supportops.mortuary_record (hospital_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_supportops_mortuary_hospital_tag
    ON supportops.mortuary_record (hospital_id, body_tag);

CREATE TABLE IF NOT EXISTS supportops.kitchen_diet_order (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    diet_type     VARCHAR(20) NOT NULL,
    allergies     VARCHAR(400),
    status        VARCHAR(20) NOT NULL DEFAULT 'ORDERED',
    ordered_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    delivered_at  TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supportops_diet_type CHECK (diet_type IN ('NORMAL', 'DIABETIC', 'RENAL', 'LOW_SALT', 'LIQUID', 'NPO', 'OTHER')),
    CONSTRAINT chk_supportops_diet_status CHECK (status IN ('ORDERED', 'PREPARING', 'DELIVERED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_supportops_diet_hospital_status
    ON supportops.kitchen_diet_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supportops_diet_patient
    ON supportops.kitchen_diet_order (hospital_id, patient_id);

-- Permissions (domain:action:resource => supportops:read:asset, supportops:write:asset, supportops:manage:support).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('supportops', 'read', 'asset', 'View biomedical assets, work orders, housekeeping, transport, mortuary and diet orders'),
    ('supportops', 'write', 'asset', 'Manage biomedical assets and maintenance work orders'),
    ('supportops', 'manage', 'support', 'Manage housekeeping, transport, mortuary and kitchen diet orders')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'supportops:read:asset'),
        ('SYSTEM_ADMIN', 'supportops:write:asset'),
        ('SYSTEM_ADMIN', 'supportops:manage:support'),
        ('HOSPITAL_ADMIN', 'supportops:read:asset'),
        ('HOSPITAL_ADMIN', 'supportops:write:asset'),
        ('HOSPITAL_ADMIN', 'supportops:manage:support'),
        ('BIOMEDICAL_ENGINEER', 'supportops:read:asset'),
        ('BIOMEDICAL_ENGINEER', 'supportops:write:asset'),
        ('BIOMEDICAL_ENGINEER', 'supportops:manage:support'),
        ('FACILITIES_OFFICER', 'supportops:read:asset'),
        ('FACILITIES_OFFICER', 'supportops:write:asset'),
        ('FACILITIES_OFFICER', 'supportops:manage:support'),
        ('HOUSEKEEPING_SUPERVISOR', 'supportops:read:asset'),
        ('HOUSEKEEPING_SUPERVISOR', 'supportops:manage:support'),
        ('KITCHEN_STAFF', 'supportops:read:asset'),
        ('KITCHEN_STAFF', 'supportops:manage:support'),
        ('NURSE', 'supportops:read:asset'),
        ('NURSE', 'supportops:manage:support'),
        ('DOCTOR', 'supportops:read:asset'),
        ('DOCTOR', 'supportops:manage:support')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
