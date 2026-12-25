-- V334: AI Operations & Revenue Agents (AI-07 / AI-09 / AI-10 / AI-15).
-- Deterministic rule-based predictions: insights, agent runs and audit trail. No external LLM calls.
-- Additive and idempotent. Rollback note: drop schema aiops cascade and the aiops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS aiops;

CREATE TABLE IF NOT EXISTS aiops.ops_insight (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    insight_type    VARCHAR(30) NOT NULL,
    entity_type     VARCHAR(60) NOT NULL,
    entity_id       UUID,
    risk_score      DOUBLE PRECISION NOT NULL,
    confidence      DOUBLE PRECISION,
    recommendation  TEXT NOT NULL,
    factors         JSONB NOT NULL DEFAULT '{}'::jsonb,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    model_name      VARCHAR(100),
    generated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_by     UUID,
    reviewed_at     TIMESTAMPTZ,
    notes           VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ops_insight_type
        CHECK (insight_type IN ('DENIAL_RISK', 'NO_SHOW_RISK', 'BED_FORECAST', 'OT_UTILISATION', 'INVENTORY_REORDER', 'COLLECTION_FORECAST', 'CODING_SUGGESTION')),
    CONSTRAINT chk_ops_insight_status
        CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'ACTED', 'DISMISSED')),
    CONSTRAINT chk_ops_insight_risk
        CHECK (risk_score >= 0 AND risk_score <= 100)
);
CREATE INDEX IF NOT EXISTS idx_ops_insight_lookup
    ON aiops.ops_insight (hospital_id, insight_type, status, entity_type);
CREATE INDEX IF NOT EXISTS idx_ops_insight_generated
    ON aiops.ops_insight (hospital_id, generated_at DESC);

CREATE TABLE IF NOT EXISTS aiops.ops_agent_run (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    agent_code        VARCHAR(30) NOT NULL,
    trigger_type      VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    status            VARCHAR(20) NOT NULL DEFAULT 'RUNNING',
    started_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at      TIMESTAMPTZ,
    insights_created  INTEGER NOT NULL DEFAULT 0,
    notes             VARCHAR(1000),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ops_agent_run_trigger
        CHECK (trigger_type IN ('SCHEDULED', 'MANUAL', 'EVENT')),
    CONSTRAINT chk_ops_agent_run_status
        CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED'))
);
CREATE INDEX IF NOT EXISTS idx_ops_agent_run_lookup
    ON aiops.ops_agent_run (hospital_id, agent_code, status, started_at DESC);

CREATE TABLE IF NOT EXISTS aiops.ops_agent_audit (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    run_id          UUID,
    insight_id      UUID,
    action          VARCHAR(20) NOT NULL,
    actor_id        UUID,
    details         JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ops_agent_audit_action
        CHECK (action IN ('GENERATED', 'ACKNOWLEDGED', 'ACTED', 'DISMISSED'))
);
CREATE INDEX IF NOT EXISTS idx_ops_agent_audit_lookup
    ON aiops.ops_agent_audit (hospital_id, run_id, insight_id, action, occurred_at DESC);

-- Permissions (domain:action:resource => aiops:read:insight, aiops:write:insight, aiops:run:agent).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('aiops', 'read', 'insight', 'Read AI operations insights, agent runs, audit trail and summary'),
    ('aiops', 'write', 'insight', 'Acknowledge, act on or dismiss AI operations insights'),
    ('aiops', 'run', 'agent', 'Trigger AI operations and revenue agents')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aiops:read:insight'),
        ('SYSTEM_ADMIN', 'aiops:write:insight'),
        ('SYSTEM_ADMIN', 'aiops:run:agent'),
        ('HOSPITAL_ADMIN', 'aiops:read:insight'),
        ('HOSPITAL_ADMIN', 'aiops:write:insight'),
        ('HOSPITAL_ADMIN', 'aiops:run:agent'),
        ('CMO', 'aiops:read:insight'),
        ('CMO', 'aiops:write:insight'),
        ('CMO', 'aiops:run:agent'),
        ('COO', 'aiops:read:insight'),
        ('COO', 'aiops:write:insight'),
        ('COO', 'aiops:run:agent'),
        ('CFO', 'aiops:read:insight'),
        ('CFO', 'aiops:write:insight'),
        ('CFO', 'aiops:run:agent'),
        ('FINANCE_MANAGER', 'aiops:read:insight'),
        ('FINANCE_MANAGER', 'aiops:write:insight'),
        ('BILLING_SUPERVISOR', 'aiops:read:insight'),
        ('BILLING_SUPERVISOR', 'aiops:write:insight'),
        ('TPA_INSURANCE_DESK', 'aiops:read:insight'),
        ('TPA_INSURANCE_DESK', 'aiops:write:insight')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
