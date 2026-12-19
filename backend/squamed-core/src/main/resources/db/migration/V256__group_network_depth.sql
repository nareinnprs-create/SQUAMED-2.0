-- V256: H8/E12 group depth - shared services, group credentialing, inter-hospital transfers, network permissions.
-- Consolidated finance already lives in finance.*; consolidated procurement/formulary are read models over ops/pharmacy.
-- Additive and idempotent. Rollback note: drop the three tables and delete the two permissions.

CREATE TABLE IF NOT EXISTS grp.shared_service (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id          UUID NOT NULL,
    hospital_id       UUID,
    name              VARCHAR(200) NOT NULL,
    service_type      VARCHAR(60) NOT NULL DEFAULT 'CLINICAL',
    lead_hospital_id  UUID,
    sla_hours         INTEGER,
    description       VARCHAR(800),
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_shared_service_group ON grp.shared_service (group_id, status);

CREATE TABLE IF NOT EXISTS grp.clinician_credential (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id          UUID NOT NULL,
    hospital_id       UUID,
    staff_user_id     UUID,
    staff_name        VARCHAR(200) NOT NULL,
    credential_type   VARCHAR(80) NOT NULL,
    registration_no   VARCHAR(120),
    issuing_body      VARCHAR(200),
    issued_on         DATE,
    expires_on        DATE,
    privileges        VARCHAR(600),
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes             VARCHAR(600),
    verified_by       UUID,
    verified_at       TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_clinician_credential_group ON grp.clinician_credential (group_id, status, expires_on);

CREATE TABLE IF NOT EXISTS grp.inter_hospital_transfer (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id            UUID NOT NULL,
    patient_id          UUID NOT NULL,
    from_hospital_id    UUID NOT NULL,
    to_hospital_id      UUID NOT NULL,
    transfer_type       VARCHAR(30) NOT NULL DEFAULT 'IPD',
    reason              VARCHAR(400) NOT NULL,
    clinical_summary    VARCHAR(1000),
    status              VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_by        UUID,
    accepted_by         UUID,
    accepted_at         TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_inter_hospital_transfer_group ON grp.inter_hospital_transfer (group_id, status, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'group', 'read', 'network', 'Read group consolidated finance/procurement/formulary, shared services, credentialing, transfers and capacity'),
    (gen_random_uuid(), 'group', 'manage', 'network', 'Manage group shared services, credentialing and inter-hospital transfers')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'group:read:network'),
        ('SYSTEM_ADMIN', 'group:manage:network'),
        ('GROUP_ADMIN', 'group:read:network'),
        ('GROUP_ADMIN', 'group:manage:network'),
        ('GROUP_AUDITOR', 'group:read:network'),
        ('HOSPITAL_ADMIN', 'group:read:network'),
        ('CEO', 'group:read:network'),
        ('CFO', 'group:read:network'),
        ('COO', 'group:read:network'),
        ('CMO', 'group:read:network'),
        ('FINANCE_MANAGER', 'group:read:network')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
