-- V118: third-party agent SDK (chunk-08 section 08.02)
-- A third-party agent is registered against an app, declares the tools and events it may use, and
-- stays DRAFT until a passing eval run exists for it. The platform enforces the allow-list, the
-- daily cost cap and the kill switch on every invocation - the agent is never trusted to police
-- itself.
-- Rollback note: additive only - drop the two tables; delete the two permissions.

CREATE TABLE IF NOT EXISTS ecosystem.third_party_agent (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_id              UUID NOT NULL REFERENCES ecosystem.app_registration (id),
    code                VARCHAR(80) NOT NULL,
    name                VARCHAR(160) NOT NULL,
    description         VARCHAR(400),
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    tool_allowlist      TEXT NOT NULL,
    event_subscriptions TEXT,
    daily_cost_cap_usd  NUMERIC(10, 2) NOT NULL DEFAULT 1.00,
    suspended_reason    VARCHAR(300),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ecosystem_agent_code ON ecosystem.third_party_agent (app_id, code);

CREATE TABLE IF NOT EXISTS ecosystem.agent_invocation (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    agent_id    UUID NOT NULL REFERENCES ecosystem.third_party_agent (id),
    tool        VARCHAR(80) NOT NULL,
    status      VARCHAR(20) NOT NULL,
    detail      VARCHAR(400),
    cost_usd    NUMERIC(10, 4) NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ecosystem_agent_invocation ON ecosystem.agent_invocation (agent_id, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'agent-sdk', 'read', 'agent', 'Read third-party agent registrations and invocations'),
    (gen_random_uuid(), 'agent-sdk', 'manage', 'agent', 'Register, activate, suspend and invoke third-party agents')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'agent-sdk'
WHERE r.name IN ('SYSTEM_ADMIN')
ON CONFLICT DO NOTHING;
