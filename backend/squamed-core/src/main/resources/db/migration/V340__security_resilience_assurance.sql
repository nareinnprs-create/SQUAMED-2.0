-- V340: security, resilience and India residency assurance (QSR-05/06/07/08/12, IND-25).
-- Vulnerability findings, security incidents, access reviews, key rotations, DR drills and
-- data-residency attestations. Additive and idempotent.
-- Rollback note: drop schema securityops cascade and the securityops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS securityops;

CREATE TABLE IF NOT EXISTS securityops.vulnerability_finding (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    scan_type          VARCHAR(20) NOT NULL,
    title              VARCHAR(255) NOT NULL,
    severity           VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    asset              VARCHAR(255),
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    found_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    due_date           DATE,
    owner              VARCHAR(200),
    remediation        TEXT,
    evidence_reference VARCHAR(255),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_vulnerability_finding_scan_type
        CHECK (scan_type IN ('SAST', 'DAST', 'VAPT', 'DEPENDENCY', 'CONFIG')),
    CONSTRAINT chk_vulnerability_finding_severity
        CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW')),
    CONSTRAINT chk_vulnerability_finding_status
        CHECK (status IN ('OPEN', 'TRIAGED', 'FIXED', 'ACCEPTED_RISK', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_vulnerability_finding_lookup
    ON securityops.vulnerability_finding (hospital_id, status, severity, scan_type);

CREATE TABLE IF NOT EXISTS securityops.security_incident (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    title            VARCHAR(255) NOT NULL,
    incident_type    VARCHAR(30) NOT NULL,
    severity         VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    detected_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    contained_at     TIMESTAMPTZ,
    closed_at        TIMESTAMPTZ,
    affected_records INTEGER,
    dpdp_notified    BOOLEAN NOT NULL DEFAULT FALSE,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_security_incident_type
        CHECK (incident_type IN ('BREACH', 'RANSOMWARE', 'UNAUTHORIZED_ACCESS', 'PHISHING', 'DDoS', 'OTHER')),
    CONSTRAINT chk_security_incident_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_security_incident_status
        CHECK (status IN ('OPEN', 'CONTAINED', 'ERADICATED', 'RECOVERED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_security_incident_lookup
    ON securityops.security_incident (hospital_id, status, severity, incident_type);

CREATE TABLE IF NOT EXISTS securityops.access_review (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    review_period VARCHAR(60) NOT NULL,
    scope         TEXT,
    reviewer      VARCHAR(200),
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    findings      TEXT,
    completed_at  TIMESTAMPTZ,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_access_review_status
        CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED'))
);
CREATE INDEX IF NOT EXISTS idx_access_review_lookup
    ON securityops.access_review (hospital_id, status, review_period);

CREATE TABLE IF NOT EXISTS securityops.key_rotation (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    key_name          VARCHAR(200) NOT NULL,
    key_type          VARCHAR(20) NOT NULL,
    last_rotated_at   TIMESTAMPTZ,
    next_rotation_due DATE,
    status            VARCHAR(20) NOT NULL DEFAULT 'CURRENT',
    owner             VARCHAR(200),
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_key_rotation_type
        CHECK (key_type IN ('JWT', 'DATA', 'API', 'TLS')),
    CONSTRAINT chk_key_rotation_status
        CHECK (status IN ('CURRENT', 'DUE', 'OVERDUE'))
);
CREATE INDEX IF NOT EXISTS idx_key_rotation_lookup
    ON securityops.key_rotation (hospital_id, status, key_type);

CREATE TABLE IF NOT EXISTS securityops.dr_drill (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    drill_type         VARCHAR(30) NOT NULL,
    scheduled_date     DATE,
    executed_date      DATE,
    rpo_minutes        INTEGER,
    rto_minutes        INTEGER,
    status             VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    findings           TEXT,
    evidence_reference VARCHAR(255),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dr_drill_type
        CHECK (drill_type IN ('BACKUP_RESTORE', 'FAILOVER', 'FULL_DR', 'RANSOMWARE')),
    CONSTRAINT chk_dr_drill_status
        CHECK (status IN ('SCHEDULED', 'COMPLETED', 'FAILED'))
);
CREATE INDEX IF NOT EXISTS idx_dr_drill_lookup
    ON securityops.dr_drill (hospital_id, status, drill_type);

CREATE TABLE IF NOT EXISTS securityops.data_residency_attestation (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    region             VARCHAR(80) NOT NULL,
    cloud_provider     VARCHAR(120),
    data_categories    TEXT,
    status             VARCHAR(20) NOT NULL DEFAULT 'REVIEW',
    attested_by        VARCHAR(200),
    attested_at        TIMESTAMPTZ,
    valid_until        DATE,
    evidence_reference VARCHAR(255),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_data_residency_status
        CHECK (status IN ('COMPLIANT', 'NON_COMPLIANT', 'REVIEW'))
);
CREATE INDEX IF NOT EXISTS idx_data_residency_lookup
    ON securityops.data_residency_attestation (hospital_id, status, region);

-- Permissions (domain:action:resource => securityops:read:assurance, securityops:write:assurance, securityops:approve:incident).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('securityops', 'read', 'assurance', 'Read vulnerabilities, security incidents, access reviews, key rotations, DR drills and residency attestations'),
    ('securityops', 'write', 'assurance', 'Manage vulnerabilities, access reviews, key rotations, DR drills and residency attestations'),
    ('securityops', 'approve', 'incident', 'Manage security incident lifecycle and DPDP breach notification state')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'securityops:read:assurance'),
        ('SYSTEM_ADMIN', 'securityops:write:assurance'),
        ('SYSTEM_ADMIN', 'securityops:approve:incident'),
        ('HOSPITAL_ADMIN', 'securityops:read:assurance'),
        ('HOSPITAL_ADMIN', 'securityops:write:assurance'),
        ('HOSPITAL_ADMIN', 'securityops:approve:incident'),
        ('DPO', 'securityops:read:assurance'),
        ('DPO', 'securityops:write:assurance'),
        ('DPO', 'securityops:approve:incident'),
        ('CISO', 'securityops:read:assurance'),
        ('CISO', 'securityops:write:assurance'),
        ('SECURITY_OFFICER', 'securityops:read:assurance'),
        ('SECURITY_OFFICER', 'securityops:write:assurance'),
        ('QMS_OFFICER', 'securityops:read:assurance'),
        ('QMS_OFFICER', 'securityops:write:assurance')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
