-- V382: Enterprise Operations Depth - SSO/SCIM/MFA/PAM, Break-Glass, Franchise, Benchmark,
-- release rings and config drift.
CREATE SCHEMA IF NOT EXISTS entops;

CREATE TABLE IF NOT EXISTS entops.sso_provider (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    provider_name VARCHAR(160) NOT NULL,
    protocol VARCHAR(20) NOT NULL CHECK (protocol IN ('SAML', 'OIDC')),
    metadata_url VARCHAR(500),
    client_id VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_sso_provider_hospital
    ON entops.sso_provider (hospital_id, status);

CREATE TABLE IF NOT EXISTS entops.scim_sync_log (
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
CREATE INDEX IF NOT EXISTS idx_entops_scim_sync_hospital
    ON entops.scim_sync_log (hospital_id, status, synced_at);

CREATE TABLE IF NOT EXISTS entops.mfa_enrollment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    method VARCHAR(20) NOT NULL CHECK (method IN ('TOTP', 'SMS', 'EMAIL', 'WEBAUTHN')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ENROLLED', 'REVOKED')),
    enrolled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_mfa_enrollment_hospital
    ON entops.mfa_enrollment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_entops_mfa_enrollment_user
    ON entops.mfa_enrollment (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS entops.pam_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    resource_name VARCHAR(200) NOT NULL,
    reason TEXT,
    approved_by UUID REFERENCES identity.user(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED', 'REVOKED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_pam_session_hospital
    ON entops.pam_session (hospital_id, status, started_at);

CREATE TABLE IF NOT EXISTS entops.break_glass_access (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'EXPIRED')),
    approved_by UUID REFERENCES identity.user(id),
    approved_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_break_glass_hospital
    ON entops.break_glass_access (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_entops_break_glass_patient
    ON entops.break_glass_access (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS entops.shared_service (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    service_code VARCHAR(80) NOT NULL,
    service_name VARCHAR(200) NOT NULL,
    owner_department VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_shared_service_hospital
    ON entops.shared_service (hospital_id, status, service_code);

CREATE TABLE IF NOT EXISTS entops.transfer_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    from_hospital VARCHAR(200),
    to_hospital VARCHAR(200),
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_transfer_order_hospital
    ON entops.transfer_order (hospital_id, status);

CREATE TABLE IF NOT EXISTS entops.franchise_invoice (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    franchise_name VARCHAR(200) NOT NULL,
    period VARCHAR(40) NOT NULL,
    fee_pct NUMERIC(6, 2) NOT NULL CHECK (fee_pct >= 0),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'INVOICED', 'PAID')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_franchise_invoice_hospital
    ON entops.franchise_invoice (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS entops.benchmark_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    metric_code VARCHAR(80) NOT NULL,
    period VARCHAR(40) NOT NULL,
    value NUMERIC(14, 2) NOT NULL,
    percentile NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_benchmark_metric_hospital
    ON entops.benchmark_metric (hospital_id, metric_code, period);

CREATE TABLE IF NOT EXISTS entops.release_ring (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    ring_name VARCHAR(120) NOT NULL,
    release_version VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'ROLLED_BACK')),
    rolled_out_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_release_ring_hospital
    ON entops.release_ring (hospital_id, status);

CREATE TABLE IF NOT EXISTS entops.config_drift (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    config_key VARCHAR(200) NOT NULL,
    expected_value TEXT,
    actual_value TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'ACCEPTED')),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_entops_config_drift_hospital
    ON entops.config_drift (hospital_id, status, config_key);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'entops', 'read', 'ops', 'Read enterprise operations SSO, SCIM, MFA, PAM, break-glass, franchise, benchmark, release and drift data'),
    (gen_random_uuid(), 'entops', 'write', 'ops', 'Manage enterprise operations records'),
    (gen_random_uuid(), 'entops', 'manage', 'security', 'Manage enterprise security controls: break-glass, PAM, MFA and SSO')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'entops:read:ops'),
        ('SYSTEM_ADMIN', 'entops:write:ops'),
        ('SYSTEM_ADMIN', 'entops:manage:security'),
        ('HOSPITAL_ADMIN', 'entops:read:ops'),
        ('HOSPITAL_ADMIN', 'entops:write:ops'),
        ('HOSPITAL_ADMIN', 'entops:manage:security'),
        ('DPO', 'entops:read:ops'),
        ('DPO', 'entops:manage:security'),
        ('DOCTOR', 'entops:read:ops'),
        ('NURSE', 'entops:read:ops')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
