-- V388: Security Console - SIEM, SOC, WAF, DDoS, PAM, Break-glass, SBOM, VAPT, Red team, Forensics, Key rotation, Tenant checks.
CREATE SCHEMA IF NOT EXISTS secconsole;

CREATE TABLE IF NOT EXISTS secconsole.siem_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    source VARCHAR(120) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    alert_type VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'TRIAGED', 'CLOSED')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_siem_hospital ON secconsole.siem_alert (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS secconsole.soc_ticket (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    title VARCHAR(200) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    assigned_to UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'INVESTIGATING', 'CONTAINED', 'CLOSED')),
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_soc_hospital ON secconsole.soc_ticket (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS secconsole.waf_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    policy_name VARCHAR(160) NOT NULL,
    rule_expression TEXT,
    action VARCHAR(20) NOT NULL CHECK (action IN ('BLOCK', 'ALLOW', 'LOG')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_waf_hospital ON secconsole.waf_policy (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.ddos_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    source_ip VARCHAR(64),
    peak_rps INT,
    mitigation VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'MITIGATED' CHECK (status IN ('MITIGATED', 'ONGOING')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_ddos_hospital ON secconsole.ddos_event (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.pam_approval (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    resource_name VARCHAR(200) NOT NULL,
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'EXPIRED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_pam_hospital ON secconsole.pam_approval (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.break_glass_review (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    break_glass_ref VARCHAR(120) NOT NULL,
    reviewer VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REVIEWED', 'ESCALATED')),
    reviewed_at TIMESTAMPTZ,
    findings TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_breakglass_hospital ON secconsole.break_glass_review (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.sbom_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    component_count INT NOT NULL DEFAULT 0,
    vulnerability_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'CLEAN' CHECK (status IN ('CLEAN', 'VULNERABLE', 'PATCHED')),
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_sbom_hospital ON secconsole.sbom_scan (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.vulnerability_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    scan_type VARCHAR(60) NOT NULL,
    critical_count INT NOT NULL DEFAULT 0,
    high_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    report_ref VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_vuln_hospital ON secconsole.vulnerability_scan (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.red_team_finding (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    title VARCHAR(200) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_REMEDIATION', 'CLOSED')),
    remediation TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_redteam_hospital ON secconsole.red_team_finding (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS secconsole.forensics_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    case_name VARCHAR(200) NOT NULL,
    evidence_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_forensics_hospital ON secconsole.forensics_case (hospital_id, status);

CREATE TABLE IF NOT EXISTS secconsole.key_rotation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    key_alias VARCHAR(160) NOT NULL,
    rotation_due DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ROTATED', 'REVOKED')),
    rotated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_keyrot_hospital ON secconsole.key_rotation (hospital_id, status, rotation_due);

CREATE TABLE IF NOT EXISTS secconsole.tenant_isolation_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    check_name VARCHAR(160) NOT NULL,
    result VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (result IN ('PASS', 'FAIL')),
    details TEXT,
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_secconsole_tenantcheck_hospital ON secconsole.tenant_isolation_check (hospital_id, result);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'secconsole', 'read', 'security', 'Read security console SIEM, SOC, WAF, DDoS, PAM, break-glass, SBOM, VAPT, red team, forensics, key rotation and tenant checks'),
    (gen_random_uuid(), 'secconsole', 'write', 'security', 'Manage security console controls, scans and reviews'),
    (gen_random_uuid(), 'secconsole', 'manage', 'incident', 'Manage security incidents, SOC tickets, forensics and break-glass escalation')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'secconsole:read:security'),
        ('SYSTEM_ADMIN', 'secconsole:write:security'),
        ('SYSTEM_ADMIN', 'secconsole:manage:incident'),
        ('HOSPITAL_ADMIN', 'secconsole:read:security'),
        ('HOSPITAL_ADMIN', 'secconsole:write:security'),
        ('HOSPITAL_ADMIN', 'secconsole:manage:incident'),
        ('CISO', 'secconsole:read:security'),
        ('CISO', 'secconsole:write:security'),
        ('CISO', 'secconsole:manage:incident'),
        ('SECURITY_OFFICER', 'secconsole:read:security'),
        ('SECURITY_OFFICER', 'secconsole:write:security'),
        ('SECURITY_OFFICER', 'secconsole:manage:incident'),
        ('DPO', 'secconsole:read:security'),
        ('DPO', 'secconsole:manage:incident')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
