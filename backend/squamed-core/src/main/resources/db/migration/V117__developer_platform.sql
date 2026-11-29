-- V117: developer platform (chunk-08 section 08.01, credential and access slice)
-- A developer account owns app registrations; an app owns API credentials. A credential carries
-- scopes and is bound to one hospital, so an API key can never see another tenant's data.
-- Secrets are stored as BCrypt hashes and shown once at issue time.
-- Webhooks, the sandbox provisioning flow, SDK generation and the portal UI are the next slice.
-- Rollback note: additive only - drop schema ecosystem; delete the two permissions.

CREATE SCHEMA IF NOT EXISTS ecosystem;

CREATE TABLE IF NOT EXISTS ecosystem.developer_account (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(160) NOT NULL,
    email         VARCHAR(200) NOT NULL,
    organization  VARCHAR(200),
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ecosystem_developer_email ON ecosystem.developer_account (email);

CREATE TABLE IF NOT EXISTS ecosystem.app_registration (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    developer_id  UUID NOT NULL REFERENCES ecosystem.developer_account (id),
    hospital_id   UUID,
    name          VARCHAR(160) NOT NULL,
    description   VARCHAR(400),
    scopes        TEXT NOT NULL,
    redirect_uris TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ecosystem_app_developer ON ecosystem.app_registration (developer_id);

CREATE TABLE IF NOT EXISTS ecosystem.api_credential (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_id        UUID NOT NULL REFERENCES ecosystem.app_registration (id),
    key_prefix    VARCHAR(24) NOT NULL,
    secret_hash   VARCHAR(100) NOT NULL,
    scopes        TEXT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at    TIMESTAMPTZ,
    last_used_at  TIMESTAMPTZ,
    revoked_at    TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ecosystem_credential_prefix ON ecosystem.api_credential (key_prefix);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'developer', 'read', 'app', 'Read developer accounts, apps and credentials'),
    (gen_random_uuid(), 'developer', 'manage', 'app', 'Register developers, apps and API credentials')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'developer'
WHERE r.name IN ('SYSTEM_ADMIN')
ON CONFLICT DO NOTHING;
