-- V291: G1 identity assurance - SSO (OIDC/SAML/LDAP), SCIM provisioning, MFA enforcement
-- with recovery codes, session/device management and self-service break-glass access.
-- Additive and idempotent. Rollback note: drop the new identity tables/columns and permissions.

ALTER TABLE identity."user"
    ADD COLUMN IF NOT EXISTS external_id VARCHAR(200),
    ADD COLUMN IF NOT EXISTS auth_provider VARCHAR(40) NOT NULL DEFAULT 'LOCAL';

CREATE TABLE IF NOT EXISTS identity.sso_config (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID,
    code              VARCHAR(80) NOT NULL,
    name              VARCHAR(200) NOT NULL,
    provider_type     VARCHAR(20) NOT NULL,
    enabled           BOOLEAN NOT NULL DEFAULT TRUE,
    mode              VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    config            JSONB NOT NULL DEFAULT '{}'::jsonb,
    default_role      VARCHAR(100),
    last_tested_at    TIMESTAMPTZ,
    last_test_ok      BOOLEAN,
    last_test_detail  TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_identity_sso_config_scope_code
    ON identity.sso_config (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), code);

CREATE TABLE IF NOT EXISTS identity.scim_token (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    name         VARCHAR(160) NOT NULL,
    token_prefix VARCHAR(40) NOT NULL,
    token_hash   VARCHAR(128) NOT NULL,
    default_role VARCHAR(100),
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_used_at TIMESTAMPTZ,
    expires_at   TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_identity_scim_token_prefix ON identity.scim_token (token_prefix);

CREATE TABLE IF NOT EXISTS identity.scim_group (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    external_id  VARCHAR(200),
    display_name VARCHAR(200) NOT NULL,
    role_name    VARCHAR(100) NOT NULL,
    members      JSONB NOT NULL DEFAULT '[]'::jsonb,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_identity_scim_group_scope_name
    ON identity.scim_group (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), display_name);

CREATE TABLE IF NOT EXISTS identity.scim_provision_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID,
    action        VARCHAR(40) NOT NULL,
    resource_type VARCHAR(40) NOT NULL,
    external_id   VARCHAR(200),
    status        VARCHAR(20) NOT NULL DEFAULT 'OK',
    detail        TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS identity.mfa_recovery_code (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL,
    code_hash  VARCHAR(128) NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version    BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_identity_mfa_recovery_user ON identity.mfa_recovery_code (user_id);

CREATE TABLE IF NOT EXISTS identity.security_policy (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID,
    mfa_required_all       BOOLEAN NOT NULL DEFAULT FALSE,
    mfa_required_roles     TEXT NOT NULL DEFAULT '',
    session_idle_minutes   INTEGER NOT NULL DEFAULT 480,
    max_active_sessions    INTEGER NOT NULL DEFAULT 10,
    break_glass_max_minutes INTEGER NOT NULL DEFAULT 120,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_identity_security_policy_scope
    ON identity.security_policy (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid));

CREATE TABLE IF NOT EXISTS identity.break_glass_access (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    user_id         UUID NOT NULL,
    reason          TEXT NOT NULL,
    scope           VARCHAR(400) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_by     UUID,
    approved_at     TIMESTAMPTZ,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ,
    session_id      UUID,
    redeemed_at     TIMESTAMPTZ,
    decision_note   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_identity_break_glass_user ON identity.break_glass_access (user_id, status);

INSERT INTO identity.security_policy (hospital_id, mfa_required_all, mfa_required_roles, session_idle_minutes, max_active_sessions)
SELECT NULL, FALSE, '', 480, 10
WHERE NOT EXISTS (SELECT 1 FROM identity.security_policy WHERE hospital_id IS NULL);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'identity', 'read',    'sso',        'Read SSO provider configuration and readiness'),
    (gen_random_uuid(), 'identity', 'manage',  'sso',        'Create, update and test OIDC/SAML/LDAP SSO providers'),
    (gen_random_uuid(), 'identity', 'manage',  'scim',       'Manage SCIM provisioning tokens and inspect provisioning logs'),
    (gen_random_uuid(), 'identity', 'read',    'security',   'Read identity security policy, sessions and break-glass requests'),
    (gen_random_uuid(), 'identity', 'manage',  'security',   'Manage identity security policy and break-glass access'),
    (gen_random_uuid(), 'identity', 'approve', 'breakglass', 'Approve or reject identity break-glass access requests')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'identity' AND p.resource IN ('sso', 'scim', 'security', 'breakglass')
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'identity' AND p.action = 'read' AND p.resource IN ('sso', 'security')
WHERE r.name IN ('READ_ONLY_VIEWER', 'CMO', 'QMS_OFFICER', 'GROUP_AUDITOR')
ON CONFLICT DO NOTHING;
