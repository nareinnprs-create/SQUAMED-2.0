-- V283: statutory compliance depth - government formats, portal hooks, licence expiry alerting,
-- PCPNDT safeguards/audit, organ transplant coordinator/licence workflow, BMW operational workflow.
-- Additive and idempotent. Rollback note: drop the new tables/columns and delete the new permissions.

ALTER TABLE statutory.mlc_case
    ADD COLUMN IF NOT EXISTS police_intimation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS police_intimation_ref VARCHAR(120),
    ADD COLUMN IF NOT EXISTS brought_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS department VARCHAR(120);

ALTER TABLE statutory.birth_register
    ADD COLUMN IF NOT EXISTS baby_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS mother_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS father_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS place_of_birth VARCHAR(200),
    ADD COLUMN IF NOT EXISTS municipal_registration_no VARCHAR(80),
    ADD COLUMN IF NOT EXISTS municipal_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS municipal_reported_at TIMESTAMPTZ;

ALTER TABLE statutory.death_register
    ADD COLUMN IF NOT EXISTS age_at_death VARCHAR(40),
    ADD COLUMN IF NOT EXISTS sex VARCHAR(20),
    ADD COLUMN IF NOT EXISTS place_of_death VARCHAR(200),
    ADD COLUMN IF NOT EXISTS municipal_registration_no VARCHAR(80),
    ADD COLUMN IF NOT EXISTS municipal_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS municipal_reported_at TIMESTAMPTZ;

ALTER TABLE statutory.bmw_log
    ADD COLUMN IF NOT EXISTS bin_color VARCHAR(20),
    ADD COLUMN IF NOT EXISTS department VARCHAR(120),
    ADD COLUMN IF NOT EXISTS barcode VARCHAR(80),
    ADD COLUMN IF NOT EXISTS cbm_operator VARCHAR(160),
    ADD COLUMN IF NOT EXISTS transport_vehicle VARCHAR(80),
    ADD COLUMN IF NOT EXISTS manifest_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN IF NOT EXISTS manifest_id UUID;

ALTER TABLE statutory.idsp_notification
    ADD COLUMN IF NOT EXISTS patient_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS age VARCHAR(20),
    ADD COLUMN IF NOT EXISTS sex VARCHAR(20),
    ADD COLUMN IF NOT EXISTS address VARCHAR(400),
    ADD COLUMN IF NOT EXISTS reporting_week VARCHAR(10),
    ADD COLUMN IF NOT EXISTS facility_code VARCHAR(80),
    ADD COLUMN IF NOT EXISTS portal_reference VARCHAR(120),
    ADD COLUMN IF NOT EXISTS reported_to_portal_at TIMESTAMPTZ;

ALTER TABLE statutory.pcpndt_register
    ADD COLUMN IF NOT EXISTS patient_age INTEGER,
    ADD COLUMN IF NOT EXISTS spouse_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS address VARCHAR(400),
    ADD COLUMN IF NOT EXISTS indication VARCHAR(400),
    ADD COLUMN IF NOT EXISTS referred_doctor_registration VARCHAR(120),
    ADD COLUMN IF NOT EXISTS clinic_registration VARCHAR(120),
    ADD COLUMN IF NOT EXISTS prior_scan BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS audit_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS audit_notes TEXT,
    ADD COLUMN IF NOT EXISTS audited_by UUID,
    ADD COLUMN IF NOT EXISTS audited_at TIMESTAMPTZ;

ALTER TABLE statutory.radiation_register
    ADD COLUMN IF NOT EXISTS license_no VARCHAR(120),
    ADD COLUMN IF NOT EXISTS equipment_serial VARCHAR(120),
    ADD COLUMN IF NOT EXISTS room_no VARCHAR(80),
    ADD COLUMN IF NOT EXISTS installation_date DATE,
    ADD COLUMN IF NOT EXISTS last_qa_date DATE,
    ADD COLUMN IF NOT EXISTS next_qa_due DATE,
    ADD COLUMN IF NOT EXISTS qa_status VARCHAR(20),
    ADD COLUMN IF NOT EXISTS shielded_room BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS form_type VARCHAR(40) NOT NULL DEFAULT 'AERB_FORM_A';

ALTER TABLE statutory.ndps_register
    ADD COLUMN IF NOT EXISTS prescription_no VARCHAR(80),
    ADD COLUMN IF NOT EXISTS patient_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS witness_designation VARCHAR(160),
    ADD COLUMN IF NOT EXISTS disposal_method VARCHAR(120);

ALTER TABLE statutory.fire_safety_register
    ADD COLUMN IF NOT EXISTS noc_number VARCHAR(120),
    ADD COLUMN IF NOT EXISTS noc_valid_until DATE,
    ADD COLUMN IF NOT EXISTS agency VARCHAR(200);

ALTER TABLE statutory.organ_donation_register
    ADD COLUMN IF NOT EXISTS donor_age INTEGER,
    ADD COLUMN IF NOT EXISTS donor_sex VARCHAR(20),
    ADD COLUMN IF NOT EXISTS donor_address VARCHAR(400),
    ADD COLUMN IF NOT EXISTS next_of_kin VARCHAR(200),
    ADD COLUMN IF NOT EXISTS next_of_kin_relation VARCHAR(80),
    ADD COLUMN IF NOT EXISTS brain_stem_death_certified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS certified_by VARCHAR(200),
    ADD COLUMN IF NOT EXISTS transplant_licence_id UUID,
    ADD COLUMN IF NOT EXISTS coordinator_id UUID,
    ADD COLUMN IF NOT EXISTS authorization_no VARCHAR(120),
    ADD COLUMN IF NOT EXISTS workflow_status VARCHAR(30) NOT NULL DEFAULT 'PLEDGE';

UPDATE statutory.organ_donation_register
SET workflow_status = UPPER(status)
WHERE workflow_status = 'PLEDGE' AND UPPER(status) <> 'PLEDGE';

CREATE TABLE IF NOT EXISTS statutory.portal_submission (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    register_type       VARCHAR(40) NOT NULL,
    record_id           UUID,
    portal_name         VARCHAR(80) NOT NULL,
    endpoint_url        VARCHAR(500),
    mode                VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    acknowledgement_no  VARCHAR(120),
    request_payload     TEXT,
    response_detail     TEXT,
    submitted_at        TIMESTAMPTZ,
    submitted_by        UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_portal_submission_hospital ON statutory.portal_submission (hospital_id, register_type, submitted_at DESC);

CREATE TABLE IF NOT EXISTS statutory.licence (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    licence_type          VARCHAR(40) NOT NULL,
    licence_number        VARCHAR(120) NOT NULL,
    authority             VARCHAR(200),
    holder_name           VARCHAR(200),
    issued_on             DATE,
    valid_until           DATE,
    status                VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    reminder_days_before  INTEGER NOT NULL DEFAULT 60,
    document_ref          VARCHAR(200),
    notes                 TEXT,
    last_alerted_at       TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_statutory_licence_hospital ON statutory.licence (hospital_id, licence_type, valid_until);
CREATE UNIQUE INDEX IF NOT EXISTS uq_statutory_licence ON statutory.licence (hospital_id, licence_type, licence_number);

CREATE TABLE IF NOT EXISTS statutory.licence_alert (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    licence_id      UUID NOT NULL,
    alert_type      VARCHAR(30) NOT NULL,
    due_on          DATE,
    days_remaining  INTEGER,
    message         VARCHAR(400) NOT NULL,
    acknowledged    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_licence_alert_hospital ON statutory.licence_alert (hospital_id, acknowledged, due_on);

CREATE TABLE IF NOT EXISTS statutory.transplant_licence (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    licence_number  VARCHAR(120) NOT NULL,
    licence_type    VARCHAR(40) NOT NULL DEFAULT 'TRANSPLANT_CENTRE',
    authority       VARCHAR(200),
    valid_from      DATE,
    valid_until     DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_transplant_licence_hospital ON statutory.transplant_licence (hospital_id, valid_until);

CREATE TABLE IF NOT EXISTS statutory.transplant_coordinator (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    full_name               VARCHAR(200) NOT NULL,
    role                    VARCHAR(60) NOT NULL DEFAULT 'TRANSPLANT_COORDINATOR',
    registration_no         VARCHAR(120),
    contact_phone           VARCHAR(40),
    email                   VARCHAR(200),
    training_completed_on   DATE,
    appointment_order_no    VARCHAR(120),
    valid_until             DATE,
    status                  VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes                   TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_transplant_coordinator_hospital ON statutory.transplant_coordinator (hospital_id, status);

CREATE TABLE IF NOT EXISTS statutory.bmw_bin (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    bin_code           VARCHAR(60) NOT NULL,
    color              VARCHAR(20) NOT NULL,
    category           VARCHAR(80) NOT NULL,
    department         VARCHAR(120),
    location           VARCHAR(160),
    capacity_kg        NUMERIC(10,3),
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_collected_at  TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_bmw_bin_hospital_code ON statutory.bmw_bin (hospital_id, bin_code);

CREATE TABLE IF NOT EXISTS statutory.bmw_manifest (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    manifest_number           VARCHAR(80) NOT NULL,
    cbwtf_name                VARCHAR(200) NOT NULL,
    cbwtf_authorization_no    VARCHAR(120),
    period_from               DATE,
    period_to                 DATE,
    total_weight_kg           NUMERIC(12,3) NOT NULL DEFAULT 0,
    status                    VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    generated_at              TIMESTAMPTZ,
    handed_over_at            TIMESTAMPTZ,
    received_by               VARCHAR(200),
    notes                     TEXT,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_bmw_manifest_hospital_number ON statutory.bmw_manifest (hospital_id, manifest_number);

CREATE TABLE IF NOT EXISTS statutory.bmw_collection (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    bin_id         UUID,
    bin_code       VARCHAR(60),
    department     VARCHAR(120),
    color          VARCHAR(20) NOT NULL,
    category       VARCHAR(80) NOT NULL,
    weight_kg      NUMERIC(10,3) NOT NULL,
    collected_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    collected_by   VARCHAR(160),
    barcode        VARCHAR(80),
    manifest_id    UUID,
    status         VARCHAR(20) NOT NULL DEFAULT 'COLLECTED',
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bmw_collection_hospital ON statutory.bmw_collection (hospital_id, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_bmw_collection_manifest ON statutory.bmw_collection (manifest_id);

CREATE TABLE IF NOT EXISTS statutory.bmw_transport (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    manifest_id         UUID NOT NULL,
    vehicle_number      VARCHAR(80) NOT NULL,
    driver_name         VARCHAR(160),
    transporter_name    VARCHAR(200),
    destination_cbwtf   VARCHAR(200),
    started_at          TIMESTAMPTZ,
    reached_at          TIMESTAMPTZ,
    weight_kg           NUMERIC(12,3),
    status              VARCHAR(20) NOT NULL DEFAULT 'IN_TRANSIT',
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bmw_transport_manifest ON statutory.bmw_transport (manifest_id);

-- Permissions + role grants
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'statutory', 'read', 'licence', 'Read statutory licences, expiry alerts, portal submission logs and inspection evidence packs'),
    (gen_random_uuid(), 'statutory', 'manage', 'licence', 'Create and update statutory licences and acknowledge expiry alerts'),
    (gen_random_uuid(), 'statutory', 'manage', 'portal', 'Submit statutory registers to government portals and record acknowledgements'),
    (gen_random_uuid(), 'statutory', 'manage', 'bmw', 'Operate BMW colour bins, collections, transport trips and manifests'),
    (gen_random_uuid(), 'statutory', 'manage', 'transplant', 'Manage organ transplant licences, coordinators and retrieval/transplant workflow')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'statutory:read:licence'),
        ('SYSTEM_ADMIN', 'statutory:manage:licence'),
        ('SYSTEM_ADMIN', 'statutory:manage:portal'),
        ('SYSTEM_ADMIN', 'statutory:manage:bmw'),
        ('SYSTEM_ADMIN', 'statutory:manage:transplant'),
        ('HOSPITAL_ADMIN', 'statutory:read:licence'),
        ('HOSPITAL_ADMIN', 'statutory:manage:licence'),
        ('HOSPITAL_ADMIN', 'statutory:manage:portal'),
        ('HOSPITAL_ADMIN', 'statutory:manage:bmw'),
        ('HOSPITAL_ADMIN', 'statutory:manage:transplant'),
        ('QMS_OFFICER', 'statutory:read:licence'),
        ('QMS_OFFICER', 'statutory:manage:licence'),
        ('QMS_OFFICER', 'statutory:manage:portal'),
        ('QMS_OFFICER', 'statutory:manage:bmw'),
        ('QMS_OFFICER', 'statutory:manage:transplant'),
        ('NABH_COORDINATOR', 'statutory:read:licence'),
        ('NABH_COORDINATOR', 'statutory:manage:licence'),
        ('NABH_COORDINATOR', 'statutory:manage:portal'),
        ('CMO', 'statutory:read:licence'),
        ('CMO', 'statutory:manage:licence'),
        ('CMO', 'statutory:manage:portal'),
        ('CMO', 'statutory:manage:transplant'),
        ('DPO', 'statutory:read:licence'),
        ('FACILITIES_OFFICER', 'statutory:read:licence'),
        ('FACILITIES_OFFICER', 'statutory:manage:licence'),
        ('FACILITIES_OFFICER', 'statutory:manage:bmw'),
        ('PHARMACIST', 'statutory:read:licence'),
        ('PHARMACIST', 'statutory:manage:licence'),
        ('DOCTOR', 'statutory:read:licence'),
        ('NURSE', 'statutory:read:licence'),
        ('RECEPTIONIST', 'statutory:read:licence'),
        ('GROUP_ADMIN', 'statutory:read:licence'),
        ('READ_ONLY_VIEWER', 'statutory:read:licence')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
