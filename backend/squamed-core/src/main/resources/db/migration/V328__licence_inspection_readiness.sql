-- V328: India statutory licensing & inspection readiness (IND-19 / QSR-01 / REG-15).
-- Hospital licences, inspection records, corrective actions and compliance evidence. Additive and idempotent.
-- Rollback note: drop schema licenceops cascade and the licenceops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS licenceops;

CREATE TABLE IF NOT EXISTS licenceops.hospital_licence (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    licence_type       VARCHAR(30) NOT NULL,
    licence_number     VARCHAR(120) NOT NULL,
    issuing_authority  VARCHAR(200),
    valid_from         DATE,
    valid_until        DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'VALID',
    document_reference VARCHAR(255),
    verified_by        UUID,
    verified_at        TIMESTAMPTZ,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_hospital_licence_type
        CHECK (licence_type IN ('CLINICAL_ESTABLISHMENT', 'DRUG_LICENCE', 'BLOOD_BANK', 'AERB', 'FIRE', 'POLLUTION', 'BIOMEDICAL', 'NDPS', 'OTHER')),
    CONSTRAINT chk_hospital_licence_status
        CHECK (status IN ('VALID', 'EXPIRING', 'EXPIRED', 'SUSPENDED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_hospital_licence_lookup
    ON licenceops.hospital_licence (hospital_id, status, licence_type);

CREATE TABLE IF NOT EXISTS licenceops.inspection_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    inspection_type VARCHAR(20) NOT NULL,
    scheduled_date  DATE,
    conducted_date  DATE,
    inspector_name  VARCHAR(200),
    status          VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    score           NUMERIC(6,2),
    findings        TEXT,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_inspection_record_type
        CHECK (inspection_type IN ('NABH', 'STATE', 'DRUGS', 'FIRE', 'BMW', 'AERB', 'INTERNAL')),
    CONSTRAINT chk_inspection_record_status
        CHECK (status IN ('SCHEDULED', 'COMPLETED', 'FOLLOW_UP', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_inspection_record_lookup
    ON licenceops.inspection_record (hospital_id, status, inspection_type);

CREATE TABLE IF NOT EXISTS licenceops.inspection_action (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    inspection_id      UUID NOT NULL,
    finding            TEXT NOT NULL,
    severity           VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    corrective_action  TEXT,
    due_date           DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    closed_at          TIMESTAMPTZ,
    evidence_reference VARCHAR(255),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_inspection_action_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_inspection_action_status
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_inspection_action_lookup
    ON licenceops.inspection_action (hospital_id, status, severity, inspection_id);

CREATE TABLE IF NOT EXISTS licenceops.compliance_evidence (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    licence_id     UUID,
    inspection_id  UUID,
    evidence_type  VARCHAR(60) NOT NULL,
    title          VARCHAR(255) NOT NULL,
    file_reference VARCHAR(255),
    valid_until    DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_compliance_evidence_status
        CHECK (status IN ('VALID', 'EXPIRED', 'PENDING'))
);
CREATE INDEX IF NOT EXISTS idx_compliance_evidence_lookup
    ON licenceops.compliance_evidence (hospital_id, status, licence_id, inspection_id);

-- Permissions (domain:action:resource => licenceops:read:licence, licenceops:write:licence, licenceops:approve:inspection).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('licenceops', 'read', 'licence', 'Read hospital licences, inspections, corrective actions and compliance evidence'),
    ('licenceops', 'write', 'licence', 'Manage hospital licences, inspections, corrective actions and compliance evidence'),
    ('licenceops', 'approve', 'inspection', 'Update inspection status and close inspections')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'licenceops:read:licence'),
        ('SYSTEM_ADMIN', 'licenceops:write:licence'),
        ('SYSTEM_ADMIN', 'licenceops:approve:inspection'),
        ('HOSPITAL_ADMIN', 'licenceops:read:licence'),
        ('HOSPITAL_ADMIN', 'licenceops:write:licence'),
        ('HOSPITAL_ADMIN', 'licenceops:approve:inspection'),
        ('QMS_OFFICER', 'licenceops:read:licence'),
        ('QMS_OFFICER', 'licenceops:write:licence'),
        ('QMS_OFFICER', 'licenceops:approve:inspection'),
        ('NABH_COORDINATOR', 'licenceops:read:licence'),
        ('NABH_COORDINATOR', 'licenceops:write:licence'),
        ('NABH_COORDINATOR', 'licenceops:approve:inspection'),
        ('DPO', 'licenceops:read:licence'),
        ('FACILITIES_OFFICER', 'licenceops:read:licence'),
        ('FACILITIES_OFFICER', 'licenceops:write:licence'),
        ('PHARMACIST', 'licenceops:read:licence'),
        ('PHARMACIST', 'licenceops:write:licence'),
        ('NABH', 'licenceops:read:licence'),
        ('NABH', 'licenceops:write:licence'),
        ('NABH', 'licenceops:approve:inspection')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
