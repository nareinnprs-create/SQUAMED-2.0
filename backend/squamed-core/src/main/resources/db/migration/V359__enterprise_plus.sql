-- V359: Enterprise Plus - Shared Services, SSO/SCIM/MFA/PAM, Transfer Pricing,
-- Benchmarking, release rings, config drift and franchise billing.
CREATE SCHEMA IF NOT EXISTS enterpriseplus;

CREATE TABLE IF NOT EXISTS enterpriseplus.shared_service (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    hospital_id UUID REFERENCES hospital_config.hospital(id) ON DELETE SET NULL,
    service_code VARCHAR(60) NOT NULL,
    service_name VARCHAR(200) NOT NULL,
    owner_department VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_shared_service_scope
    ON enterpriseplus.shared_service (group_id, hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_enterpriseplus_shared_service_code
    ON enterpriseplus.shared_service (service_code);

CREATE TABLE IF NOT EXISTS enterpriseplus.inter_branch_transfer (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    from_hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    to_hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    value_inr NUMERIC(14, 2) NOT NULL CHECK (value_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_transfer_scope
    ON enterpriseplus.inter_branch_transfer (group_id, status);
CREATE INDEX IF NOT EXISTS idx_enterpriseplus_transfer_hospitals
    ON enterpriseplus.inter_branch_transfer (from_hospital_id, to_hospital_id);

CREATE TABLE IF NOT EXISTS enterpriseplus.transfer_pricing_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    service_code VARCHAR(60) NOT NULL,
    pricing_method VARCHAR(40) NOT NULL,
    rate_pct NUMERIC(6, 2) NOT NULL CHECK (rate_pct >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_pricing_scope
    ON enterpriseplus.transfer_pricing_rule (group_id, service_code, status);

CREATE TABLE IF NOT EXISTS enterpriseplus.sso_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_name VARCHAR(160) NOT NULL,
    protocol VARCHAR(20) NOT NULL CHECK (protocol IN ('SAML', 'OIDC')),
    entity_id VARCHAR(255),
    metadata_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_sso_hospital
    ON enterpriseplus.sso_config (hospital_id, status);

CREATE TABLE IF NOT EXISTS enterpriseplus.scim_sync (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_name VARCHAR(160) NOT NULL,
    users_synced INT NOT NULL DEFAULT 0 CHECK (users_synced >= 0),
    groups_synced INT NOT NULL DEFAULT 0 CHECK (groups_synced >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' CHECK (status IN ('SUCCESS', 'FAILED')),
    synced_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_scim_hospital
    ON enterpriseplus.scim_sync (hospital_id, status, synced_at);

CREATE TABLE IF NOT EXISTS enterpriseplus.mfa_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    role_code VARCHAR(60) NOT NULL,
    mfa_required BOOLEAN NOT NULL DEFAULT TRUE,
    methods VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_mfa_hospital
    ON enterpriseplus.mfa_policy (hospital_id, role_code, status);

CREATE TABLE IF NOT EXISTS enterpriseplus.pam_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    resource_name VARCHAR(200) NOT NULL,
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED', 'REVOKED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_pam_hospital
    ON enterpriseplus.pam_session (hospital_id, status, started_at);

CREATE TABLE IF NOT EXISTS enterpriseplus.release_ring (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    ring_name VARCHAR(120) NOT NULL,
    release_version VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'ROLLED_BACK')),
    rolled_out_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_release_ring_scope
    ON enterpriseplus.release_ring (group_id, status);

CREATE TABLE IF NOT EXISTS enterpriseplus.config_drift (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    config_key VARCHAR(200) NOT NULL,
    expected_value TEXT,
    actual_value TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'ACCEPTED')),
    detected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_drift_hospital
    ON enterpriseplus.config_drift (hospital_id, status, detected_at);

CREATE TABLE IF NOT EXISTS enterpriseplus.benchmark_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    metric_code VARCHAR(80) NOT NULL,
    hospital_id UUID REFERENCES hospital_config.hospital(id) ON DELETE SET NULL,
    period VARCHAR(40) NOT NULL,
    value NUMERIC(14, 2) NOT NULL,
    percentile NUMERIC(5, 2) CHECK (percentile IS NULL OR (percentile >= 0 AND percentile <= 100)),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_benchmark_scope
    ON enterpriseplus.benchmark_metric (group_id, hospital_id, metric_code, period);

CREATE TABLE IF NOT EXISTS enterpriseplus.franchise_billing (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES grp.hospital_group(id) ON DELETE SET NULL,
    franchise_name VARCHAR(200) NOT NULL,
    hospital_id UUID REFERENCES hospital_config.hospital(id) ON DELETE SET NULL,
    fee_pct NUMERIC(6, 2) NOT NULL CHECK (fee_pct >= 0 AND fee_pct <= 100),
    period VARCHAR(40) NOT NULL,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'INVOICED', 'PAID')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_enterpriseplus_franchise_scope
    ON enterpriseplus.franchise_billing (group_id, hospital_id, status, period);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'enterpriseplus', 'read', 'ops', 'Read enterprise plus shared services, transfers, pricing, SSO/SCIM/MFA/PAM, release rings, config drift, benchmarks and franchise billing'),
    (gen_random_uuid(), 'enterpriseplus', 'write', 'ops', 'Manage enterprise plus shared services, transfers, pricing, release rings, config drift, benchmarks and franchise billing'),
    (gen_random_uuid(), 'enterpriseplus', 'manage', 'security', 'Manage enterprise plus SSO, SCIM, MFA and PAM security configuration')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'enterpriseplus:read:ops'),
        ('SYSTEM_ADMIN', 'enterpriseplus:write:ops'),
        ('SYSTEM_ADMIN', 'enterpriseplus:manage:security'),
        ('HOSPITAL_ADMIN', 'enterpriseplus:read:ops'),
        ('HOSPITAL_ADMIN', 'enterpriseplus:write:ops'),
        ('HOSPITAL_ADMIN', 'enterpriseplus:manage:security'),
        ('GROUP_ADMIN', 'enterpriseplus:read:ops'),
        ('GROUP_ADMIN', 'enterpriseplus:write:ops'),
        ('GROUP_ADMIN', 'enterpriseplus:manage:security'),
        ('GROUP_AUDITOR', 'enterpriseplus:read:ops'),
        ('COO', 'enterpriseplus:read:ops'),
        ('COO', 'enterpriseplus:write:ops'),
        ('CFO', 'enterpriseplus:read:ops'),
        ('CFO', 'enterpriseplus:write:ops'),
        ('FINANCE_MANAGER', 'enterpriseplus:read:ops'),
        ('FINANCE_MANAGER', 'enterpriseplus:write:ops'),
        ('IT_ADMIN', 'enterpriseplus:read:ops'),
        ('IT_ADMIN', 'enterpriseplus:write:ops'),
        ('IT_ADMIN', 'enterpriseplus:manage:security'),
        ('CISO', 'enterpriseplus:read:ops'),
        ('CISO', 'enterpriseplus:manage:security'),
        ('SECURITY_OFFICER', 'enterpriseplus:read:ops'),
        ('SECURITY_OFFICER', 'enterpriseplus:manage:security')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

