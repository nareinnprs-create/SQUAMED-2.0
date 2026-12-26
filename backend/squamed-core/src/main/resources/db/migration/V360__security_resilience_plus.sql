-- V360: Security, Resilience & Assurance Plus.
-- Zero trust, SIEM, SOC, WAF, PAM, immutable backups, restore drills, load tests,
-- chaos experiments, incident response, breach notifications, VAPT, SBOM and key custody.
-- Additive and idempotent.
-- Rollback note: drop schema securityplus cascade and the securityplus:*:* permissions/grants below.
CREATE SCHEMA IF NOT EXISTS securityplus;

CREATE TABLE IF NOT EXISTS securityplus.zero_trust_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    policy_name VARCHAR(200) NOT NULL,
    scope VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_zero_trust_hospital
    ON securityplus.zero_trust_policy (hospital_id, status);

CREATE TABLE IF NOT EXISTS securityplus.siem_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    source VARCHAR(120) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'TRIAGED', 'CLOSED')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_siem_event_hospital
    ON securityplus.siem_event (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS securityplus.soc_incident (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'INVESTIGATING', 'CONTAINED', 'CLOSED')),
    assigned_to UUID,
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_soc_incident_hospital
    ON securityplus.soc_incident (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS securityplus.waf_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_name VARCHAR(200) NOT NULL,
    pattern VARCHAR(500),
    action VARCHAR(20) NOT NULL CHECK (action IN ('BLOCK', 'ALLOW', 'LOG')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_waf_rule_hospital
    ON securityplus.waf_rule (hospital_id, status);

CREATE TABLE IF NOT EXISTS securityplus.pam_credential (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    credential_name VARCHAR(200) NOT NULL,
    vault_ref VARCHAR(255),
    rotation_due DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ROTATION_DUE', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_pam_credential_hospital
    ON securityplus.pam_credential (hospital_id, status, rotation_due);

CREATE TABLE IF NOT EXISTS securityplus.immutable_backup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    backup_ref VARCHAR(200) NOT NULL,
    backup_type VARCHAR(20) NOT NULL CHECK (backup_type IN ('FULL', 'INCREMENTAL')),
    immutability_until TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_backup_hospital
    ON securityplus.immutable_backup (hospital_id, status, backup_type);

CREATE TABLE IF NOT EXISTS securityplus.restore_drill (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    backup_id UUID REFERENCES securityplus.immutable_backup (id) ON DELETE SET NULL,
    rpo_minutes INT,
    rto_minutes INT,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'FAILED')),
    executed_at TIMESTAMPTZ,
    evidence_ref VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_restore_drill_hospital
    ON securityplus.restore_drill (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_securityplus_restore_drill_backup
    ON securityplus.restore_drill (hospital_id, backup_id);

CREATE TABLE IF NOT EXISTS securityplus.load_test_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    scenario VARCHAR(200) NOT NULL,
    virtual_users INT NOT NULL CHECK (virtual_users > 0),
    p95_ms INT,
    error_pct NUMERIC(6, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'RUNNING', 'PASSED', 'FAILED')),
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_load_test_hospital
    ON securityplus.load_test_run (hospital_id, status);

CREATE TABLE IF NOT EXISTS securityplus.chaos_experiment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    experiment_name VARCHAR(200) NOT NULL,
    target_component VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'FAILED')),
    result VARCHAR(400),
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_chaos_hospital
    ON securityplus.chaos_experiment (hospital_id, status);

CREATE TABLE IF NOT EXISTS securityplus.incident_response_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    incident_type VARCHAR(80) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CONTAINED', 'RESOLVED', 'CLOSED')),
    notified_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_incident_response_hospital
    ON securityplus.incident_response_case (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS securityplus.breach_notification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES securityplus.incident_response_case (id) ON DELETE SET NULL,
    authority VARCHAR(160),
    notified_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'NOTIFIED', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_breach_notification_hospital
    ON securityplus.breach_notification (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_securityplus_breach_notification_case
    ON securityplus.breach_notification (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS securityplus.vapt_engagement (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    vendor_name VARCHAR(200) NOT NULL,
    scope TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED')),
    report_ref VARCHAR(255),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_vapt_hospital
    ON securityplus.vapt_engagement (hospital_id, status);

CREATE TABLE IF NOT EXISTS securityplus.sbom_component (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    component_name VARCHAR(200) NOT NULL,
    version VARCHAR(60) NOT NULL,
    license VARCHAR(120),
    vulnerability_status VARCHAR(20) NOT NULL DEFAULT 'CLEAN' CHECK (vulnerability_status IN ('CLEAN', 'VULNERABLE', 'PATCHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    lock_version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_sbom_hospital
    ON securityplus.sbom_component (hospital_id, vulnerability_status);

CREATE TABLE IF NOT EXISTS securityplus.key_custody_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    key_alias VARCHAR(200) NOT NULL,
    custodian VARCHAR(160),
    rotation_due DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ROTATED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_securityplus_key_custody_hospital
    ON securityplus.key_custody_record (hospital_id, status, rotation_due);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'securityplus', 'read', 'assurance', 'Read security, resilience and assurance policies, SIEM, SOC, WAF, PAM, backups, drills, load tests, chaos, incidents, breaches, VAPT, SBOM and key custody'),
    (gen_random_uuid(), 'securityplus', 'write', 'assurance', 'Manage security, resilience and assurance policies, SIEM, SOC, WAF, PAM, backups, drills, load tests, chaos, breaches, VAPT, SBOM and key custody'),
    (gen_random_uuid(), 'securityplus', 'manage', 'incident', 'Manage incident response cases')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'securityplus:read:assurance'),
        ('SYSTEM_ADMIN', 'securityplus:write:assurance'),
        ('SYSTEM_ADMIN', 'securityplus:manage:incident'),
        ('HOSPITAL_ADMIN', 'securityplus:read:assurance'),
        ('HOSPITAL_ADMIN', 'securityplus:write:assurance'),
        ('HOSPITAL_ADMIN', 'securityplus:manage:incident'),
        ('DPO', 'securityplus:read:assurance'),
        ('DPO', 'securityplus:write:assurance'),
        ('DPO', 'securityplus:manage:incident'),
        ('SECURITY_OFFICER', 'securityplus:read:assurance'),
        ('SECURITY_OFFICER', 'securityplus:write:assurance'),
        ('SECURITY_OFFICER', 'securityplus:manage:incident'),
        ('QUALITY_HEAD', 'securityplus:read:assurance'),
        ('QUALITY_HEAD', 'securityplus:write:assurance'),
        ('QUALITY_HEAD', 'securityplus:manage:incident'),
        ('NABH_COORDINATOR', 'securityplus:read:assurance'),
        ('NABH_COORDINATOR', 'securityplus:write:assurance'),
        ('NABH_COORDINATOR', 'securityplus:manage:incident')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
