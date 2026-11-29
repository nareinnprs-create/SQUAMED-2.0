-- V123: deployment modes productized (chunk-08 section 08.04, runtime slice)
-- The mode is a setting, not a build: an on-prem installer flips it without a rebuild. Sovereign
-- mode refuses any model provider whose endpoint is not local, and the egress audit reports every
-- external endpoint it can see. Licensing records the entitlement an on-prem/sovereign install runs
-- under (expiry + hospital cap); key issuance stays with the vendor.
-- Rollback note: additive only - drop the two tables; delete the two permissions.

CREATE SCHEMA IF NOT EXISTS platform;

CREATE TABLE IF NOT EXISTS platform.setting (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    setting_key   VARCHAR(60) NOT NULL,
    setting_value VARCHAR(200) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_platform_setting ON platform.setting (setting_key);

INSERT INTO platform.setting (setting_key, setting_value)
VALUES ('deployment.mode', 'CLOUD')
ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS platform.license (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_name    VARCHAR(200) NOT NULL,
    max_hospitals  INTEGER NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'platform', 'read', 'deployment', 'Read the deployment mode, egress audit and licence'),
    (gen_random_uuid(), 'platform', 'manage', 'deployment', 'Change the deployment mode and record a licence')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'platform'
WHERE r.name IN ('SYSTEM_ADMIN')
ON CONFLICT DO NOTHING;
