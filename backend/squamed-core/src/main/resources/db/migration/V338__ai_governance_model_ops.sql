-- V338: AI Governance & Model Operations (AI-12 / AI-13 / AI-14 / AI-15).
-- Deterministic governance registry: model inventory, evaluations, bias checks, incidents,
-- consent policies, kill switches and cost caps. No external LLM calls.
-- Additive and idempotent. Rollback note: drop schema aigovernance cascade and the aigovernance:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS aigovernance;

CREATE TABLE IF NOT EXISTS aigovernance.ai_model (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    model_code            VARCHAR(60) NOT NULL,
    name                  VARCHAR(160) NOT NULL,
    provider              VARCHAR(120) NOT NULL,
    model_type            VARCHAR(20) NOT NULL,
    model_version         VARCHAR(40) NOT NULL DEFAULT '1.0.0',
    status                VARCHAR(20) NOT NULL DEFAULT 'SHADOW',
    data_region           VARCHAR(60),
    risk_level            VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    approved_for_clinical BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by           UUID,
    approved_at           TIMESTAMPTZ,
    notes                 VARCHAR(1000),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_model_type
        CHECK (model_type IN ('LLM', 'CLASSIFIER', 'FORECAST', 'RULES')),
    CONSTRAINT chk_ai_model_status
        CHECK (status IN ('ACTIVE', 'SHADOW', 'RETIRED', 'BLOCKED')),
    CONSTRAINT chk_ai_model_risk
        CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH'))
);
CREATE INDEX IF NOT EXISTS idx_ai_model_lookup
    ON aigovernance.ai_model (hospital_id, status, model_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_model_code_version
    ON aigovernance.ai_model (hospital_id, model_code, model_version);

CREATE TABLE IF NOT EXISTS aigovernance.ai_model_eval (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    model_id          UUID NOT NULL,
    eval_type         VARCHAR(20) NOT NULL,
    dataset_reference VARCHAR(200) NOT NULL,
    score             DOUBLE PRECISION NOT NULL,
    threshold         DOUBLE PRECISION NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'REVIEW',
    evaluated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    evaluated_by      UUID,
    notes             VARCHAR(1000),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_model_eval_type
        CHECK (eval_type IN ('ACCURACY', 'BIAS', 'SAFETY', 'LATENCY')),
    CONSTRAINT chk_ai_model_eval_status
        CHECK (status IN ('PASS', 'FAIL', 'REVIEW'))
);
CREATE INDEX IF NOT EXISTS idx_ai_model_eval_lookup
    ON aigovernance.ai_model_eval (hospital_id, model_id, status, eval_type);

CREATE TABLE IF NOT EXISTS aigovernance.ai_bias_check (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    model_id        UUID NOT NULL,
    attribute       VARCHAR(20) NOT NULL,
    group_name      VARCHAR(120) NOT NULL,
    sample_size     INTEGER NOT NULL DEFAULT 0,
    metric_value    DOUBLE PRECISION NOT NULL,
    disparity_ratio DOUBLE PRECISION NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACCEPTABLE',
    checked_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes           VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_bias_check_attribute
        CHECK (attribute IN ('GENDER', 'AGE', 'REGION', 'LANGUAGE', 'CASTE')),
    CONSTRAINT chk_ai_bias_check_status
        CHECK (status IN ('ACCEPTABLE', 'REVIEW', 'FAIL'))
);
CREATE INDEX IF NOT EXISTS idx_ai_bias_check_lookup
    ON aigovernance.ai_bias_check (hospital_id, model_id, status, attribute);

CREATE TABLE IF NOT EXISTS aigovernance.ai_incident (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    model_id      UUID,
    title         VARCHAR(200) NOT NULL,
    incident_type VARCHAR(20) NOT NULL,
    severity      VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    description   TEXT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reported_by   UUID,
    reported_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at   TIMESTAMPTZ,
    notes         VARCHAR(1000),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_incident_type
        CHECK (incident_type IN ('HALLUCINATION', 'BIAS', 'PRIVACY', 'OUTAGE', 'MISUSE', 'OTHER')),
    CONSTRAINT chk_ai_incident_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_ai_incident_status
        CHECK (status IN ('OPEN', 'INVESTIGATING', 'MITIGATED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_ai_incident_lookup
    ON aigovernance.ai_incident (hospital_id, status, severity, model_id);

CREATE TABLE IF NOT EXISTS aigovernance.ai_consent_policy (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    policy_name            VARCHAR(160) NOT NULL,
    purpose                VARCHAR(300) NOT NULL,
    consent_required       BOOLEAN NOT NULL DEFAULT TRUE,
    phi_redaction_required BOOLEAN NOT NULL DEFAULT TRUE,
    retention_days         INTEGER NOT NULL DEFAULT 365,
    status                 VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes                  VARCHAR(1000),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_consent_policy_status
        CHECK (status IN ('ACTIVE', 'DRAFT', 'RETIRED'))
);
CREATE INDEX IF NOT EXISTS idx_ai_consent_policy_lookup
    ON aigovernance.ai_consent_policy (hospital_id, status);

CREATE TABLE IF NOT EXISTS aigovernance.ai_kill_switch (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    scope          VARCHAR(20) NOT NULL,
    target_code    VARCHAR(100) NOT NULL,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    reason         VARCHAR(500),
    activated_by   UUID,
    activated_at   TIMESTAMPTZ,
    deactivated_at TIMESTAMPTZ,
    notes          VARCHAR(1000),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_kill_switch_scope
        CHECK (scope IN ('GLOBAL', 'MODEL', 'TASK_TYPE'))
);
CREATE INDEX IF NOT EXISTS idx_ai_kill_switch_lookup
    ON aigovernance.ai_kill_switch (hospital_id, active, scope);

CREATE TABLE IF NOT EXISTS aigovernance.ai_cost_cap (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    period_month  VARCHAR(7) NOT NULL,
    cost_cap_inr  NUMERIC(14, 2) NOT NULL,
    spent_inr     NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status        VARCHAR(20) NOT NULL DEFAULT 'OK',
    notes         VARCHAR(1000),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_cost_cap_status
        CHECK (status IN ('OK', 'WARNING', 'EXCEEDED')),
    CONSTRAINT chk_ai_cost_cap_month
        CHECK (period_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$')
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_cost_cap_period
    ON aigovernance.ai_cost_cap (hospital_id, period_month);

-- Permissions (domain:action:resource => aigovernance:read:model, aigovernance:write:model, aigovernance:manage:governance).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('aigovernance', 'read', 'model', 'Read AI model registry, evaluations, bias checks, incidents, consent policies, kill switches, cost caps and summary'),
    ('aigovernance', 'write', 'model', 'Register AI models and record evaluations and bias checks'),
    ('aigovernance', 'manage', 'governance', 'Manage AI incidents, consent policies, kill switches and cost caps')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aigovernance:read:model'),
        ('SYSTEM_ADMIN', 'aigovernance:write:model'),
        ('SYSTEM_ADMIN', 'aigovernance:manage:governance'),
        ('HOSPITAL_ADMIN', 'aigovernance:read:model'),
        ('HOSPITAL_ADMIN', 'aigovernance:write:model'),
        ('HOSPITAL_ADMIN', 'aigovernance:manage:governance'),
        ('CMO', 'aigovernance:read:model'),
        ('CMO', 'aigovernance:write:model'),
        ('CMO', 'aigovernance:manage:governance'),
        ('DPO', 'aigovernance:read:model'),
        ('DPO', 'aigovernance:write:model'),
        ('DPO', 'aigovernance:manage:governance'),
        ('QMS_OFFICER', 'aigovernance:read:model'),
        ('QMS_OFFICER', 'aigovernance:write:model'),
        ('QMS_OFFICER', 'aigovernance:manage:governance'),
        ('AI_GOVERNANCE_OFFICER', 'aigovernance:read:model'),
        ('AI_GOVERNANCE_OFFICER', 'aigovernance:write:model'),
        ('AI_GOVERNANCE_OFFICER', 'aigovernance:manage:governance')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
