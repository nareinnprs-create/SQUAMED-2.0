-- V250: radiology depth (M12) - radiation-dose tracking, DICOM/PACS/MWL configuration
-- records, teleradiology assignment workflow, and role grants for the new surfaces.
-- Rollback note: additive only - drop radiology.teleradiology_assignment,
-- radiology.dicom_config, radiology.radiation_dose; delete the three radiology
-- permissions and their role grants.

CREATE TABLE IF NOT EXISTS radiology.radiation_dose (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    order_id                 UUID NOT NULL REFERENCES radiology.rad_order(id) ON DELETE CASCADE,
    study_id                 UUID REFERENCES radiology.study(id) ON DELETE SET NULL,
    patient_id               UUID NOT NULL,
    modality                 VARCHAR(16) NOT NULL,
    body_part                VARCHAR(80),
    dose_length_product      NUMERIC(12, 2),
    ctdi_vol                 NUMERIC(12, 3),
    dose_area_product        NUMERIC(12, 2),
    entrance_skin_dose       NUMERIC(12, 3),
    effective_dose           NUMERIC(12, 4),
    exposure_count           INTEGER NOT NULL DEFAULT 1,
    acquisition_datetime     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    recorded_by              UUID,
    notes                    VARCHAR(600),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_radiation_dose_order
    ON radiology.radiation_dose (order_id, acquisition_datetime DESC);
CREATE INDEX IF NOT EXISTS idx_radiation_dose_hospital
    ON radiology.radiation_dose (hospital_id, acquisition_datetime DESC);

CREATE TABLE IF NOT EXISTS radiology.dicom_config (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    config_type     VARCHAR(10) NOT NULL CHECK (config_type IN ('PACS', 'MWL', 'DICOM')),
    name            VARCHAR(120) NOT NULL,
    ae_title        VARCHAR(16) NOT NULL,
    host            VARCHAR(120) NOT NULL,
    port            INTEGER NOT NULL CHECK (port BETWEEN 1 AND 65535),
    tls_enabled     BOOLEAN NOT NULL DEFAULT FALSE,
    pacs_url        VARCHAR(500),
    mwl_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    notes           VARCHAR(600),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_dicom_config
    ON radiology.dicom_config (hospital_id, config_type, name);
CREATE INDEX IF NOT EXISTS idx_rad_dicom_config_hospital
    ON radiology.dicom_config (hospital_id, config_type, is_active);

CREATE TABLE IF NOT EXISTS radiology.teleradiology_assignment (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    order_id              UUID NOT NULL REFERENCES radiology.rad_order(id) ON DELETE CASCADE,
    assigned_to           UUID NOT NULL,
    assigned_by           UUID,
    assigned_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status                VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED'
        CHECK (status IN ('ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    remote_organization   VARCHAR(200),
    due_at                TIMESTAMPTZ,
    accepted_at           TIMESTAMPTZ,
    started_at            TIMESTAMPTZ,
    completed_at          TIMESTAMPTZ,
    notes                 VARCHAR(600),
    status_note           VARCHAR(400),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_telerad_assignment_hospital
    ON radiology.teleradiology_assignment (hospital_id, status, assigned_at DESC);
CREATE INDEX IF NOT EXISTS idx_telerad_assignment_order
    ON radiology.teleradiology_assignment (order_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_telerad_active_order
    ON radiology.teleradiology_assignment (order_id)
    WHERE status NOT IN ('COMPLETED', 'CANCELLED');

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'radiology', 'record', 'dose',   'Record radiation dose metrics for imaging studies'),
    (gen_random_uuid(), 'radiology', 'manage', 'config', 'Manage DICOM, PACS and modality worklist configuration records'),
    (gen_random_uuid(), 'radiology', 'assign', 'telerad','Assign and progress teleradiology reading cases')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'radiology' AND p.action = 'record' AND p.resource = 'dose'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'RADIOLOGIST', 'RADIOLOGY_TECHNICIAN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'radiology' AND p.action = 'manage' AND p.resource = 'config'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'RADIOLOGIST', 'RADIOLOGY_TECHNICIAN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'radiology' AND p.action = 'assign' AND p.resource = 'telerad'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'RADIOLOGIST')
ON CONFLICT DO NOTHING;

-- Ensure hospital admins can read the radiology workspace where the new tabs live.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'radiology' AND p.action = 'read' AND p.resource = 'worklist'
WHERE r.name = 'HOSPITAL_ADMIN'
ON CONFLICT DO NOTHING;
