-- V261: AI production controls (M30) + AI expansion models (E2).
-- Additive and idempotent: tables, columns, permissions and demo role grants only.
-- Rollback note: drop the new ai tables/columns and delete the new ai permissions.

CREATE SCHEMA IF NOT EXISTS ai;

-- M30: model registry card (purpose, risk class, bias/explainability, eval score, approval)
CREATE TABLE IF NOT EXISTS ai.model_card (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    model_key               VARCHAR(160) NOT NULL,
    name                    VARCHAR(200) NOT NULL,
    provider                VARCHAR(60) NOT NULL DEFAULT 'ECHO',
    model_version           VARCHAR(60) NOT NULL DEFAULT '1.0',
    purpose                 VARCHAR(300),
    risk_class              VARCHAR(20) NOT NULL DEFAULT 'LIMITED',
    validation_status       VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    bias_assessment         TEXT,
    explainability_method   VARCHAR(300),
    eval_score              NUMERIC(6, 2),
    clinical_validation_ref UUID,
    approved_by             UUID,
    approved_at             TIMESTAMPTZ,
    metadata                TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, model_key, model_version)
);

CREATE INDEX IF NOT EXISTS idx_ai_model_card_hospital ON ai.model_card (hospital_id, model_key);

-- M30: human-in-the-loop approval queue for AI outputs and releases
CREATE TABLE IF NOT EXISTS ai.hitl_approval (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    subject_type    VARCHAR(40) NOT NULL,
    subject_ref     VARCHAR(200) NOT NULL,
    summary         VARCHAR(400) NOT NULL,
    risk_class      VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_by    UUID,
    decided_by      UUID,
    decided_at      TIMESTAMPTZ,
    decision_reason VARCHAR(400),
    expires_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_hitl_approval_hospital ON ai.hitl_approval (hospital_id, status);

-- M30: CDSCO / clinical validation record per model
CREATE TABLE IF NOT EXISTS ai.clinical_validation (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    model_key              VARCHAR(160) NOT NULL,
    model_version          VARCHAR(60) NOT NULL DEFAULT '1.0',
    device_class           VARCHAR(20) NOT NULL DEFAULT 'CLASS_A',
    cdsco_registration_no  VARCHAR(80),
    intended_use           VARCHAR(500) NOT NULL,
    validation_summary     TEXT,
    status                 VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    reviewer_notes         VARCHAR(400),
    approved_by            UUID,
    approved_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_clinical_validation_hospital ON ai.clinical_validation (hospital_id, model_key);

-- M30: hospital-level kill switch
CREATE TABLE IF NOT EXISTS ai.kill_switch (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    engaged     BOOLEAN NOT NULL DEFAULT FALSE,
    reason      VARCHAR(400),
    engaged_by  UUID,
    engaged_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id)
);

-- M30: per-capability cost budgets (daily/monthly USD)
CREATE TABLE IF NOT EXISTS ai.cost_budget (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    capability             VARCHAR(30) NOT NULL,
    daily_cost_cap_usd     NUMERIC(12, 4),
    monthly_cost_cap_usd   NUMERIC(12, 4),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, capability)
);

-- E2: coding assist suggestions
CREATE TABLE IF NOT EXISTS ai.coding_suggestion (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    encounter_id   UUID,
    clinical_text  TEXT,
    suggested_code VARCHAR(30) NOT NULL,
    code_system    VARCHAR(20) NOT NULL DEFAULT 'ICD-10',
    description    VARCHAR(300) NOT NULL,
    confidence     NUMERIC(5, 2) NOT NULL DEFAULT 0,
    rationale      VARCHAR(400),
    status         VARCHAR(20) NOT NULL DEFAULT 'SUGGESTED',
    reviewed_by    UUID,
    reviewed_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_coding_suggestion_hospital ON ai.coding_suggestion (hospital_id, status);

-- E2: denial prediction
CREATE TABLE IF NOT EXISTS ai.denial_prediction (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    invoice_id      UUID,
    claim_id        UUID,
    risk_score      INTEGER NOT NULL DEFAULT 0,
    risk_band       VARCHAR(20) NOT NULL DEFAULT 'LOW',
    factors         TEXT,
    predicted_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_denial_prediction_hospital ON ai.denial_prediction (hospital_id, risk_score DESC);

-- E2: no-show prediction
CREATE TABLE IF NOT EXISTS ai.no_show_prediction (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    appointment_id UUID NOT NULL,
    risk_score     INTEGER NOT NULL DEFAULT 0,
    risk_band      VARCHAR(20) NOT NULL DEFAULT 'LOW',
    factors        TEXT,
    predicted_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_no_show_prediction_hospital ON ai.no_show_prediction (hospital_id, risk_score DESC);

-- E2: bed occupancy forecast
CREATE TABLE IF NOT EXISTS ai.bed_occupancy_forecast (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    generated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    horizon_hours            INTEGER NOT NULL DEFAULT 24,
    beds_total               INTEGER NOT NULL DEFAULT 0,
    beds_occupied_now        INTEGER NOT NULL DEFAULT 0,
    forecast_occupied        INTEGER NOT NULL DEFAULT 0,
    forecast_occupancy_pct   NUMERIC(6, 2) NOT NULL DEFAULT 0,
    admissions_expected      NUMERIC(8, 2) NOT NULL DEFAULT 0,
    discharges_expected      NUMERIC(8, 2) NOT NULL DEFAULT 0,
    basis                    TEXT,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_bed_forecast_hospital ON ai.bed_occupancy_forecast (hospital_id, generated_at DESC);

-- E2: inventory forecast
CREATE TABLE IF NOT EXISTS ai.inventory_forecast (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    generated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    item_ref              VARCHAR(160) NOT NULL,
    item_name             VARCHAR(255) NOT NULL,
    current_stock         INTEGER NOT NULL DEFAULT 0,
    avg_daily_usage       NUMERIC(10, 2) NOT NULL DEFAULT 0,
    days_to_stockout      NUMERIC(10, 2),
    reorder_suggested_qty INTEGER NOT NULL DEFAULT 0,
    risk                  VARCHAR(20) NOT NULL DEFAULT 'LOW',
    basis                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_inventory_forecast_hospital ON ai.inventory_forecast (hospital_id, risk);

-- E2: revenue leakage findings
CREATE TABLE IF NOT EXISTS ai.revenue_leakage_finding (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    finding_type  VARCHAR(60) NOT NULL,
    severity      VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    amount_inr    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    reference_id  UUID,
    reference_ref VARCHAR(120),
    summary       VARCHAR(400) NOT NULL,
    detail        TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    detected_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_revenue_leakage_hospital ON ai.revenue_leakage_finding (hospital_id, status);

-- E2: ambient scribe enhancements (language, template, structured extraction)
ALTER TABLE scribe.scribe_session ADD COLUMN IF NOT EXISTS language VARCHAR(10) NOT NULL DEFAULT 'en';
ALTER TABLE scribe.scribe_session ADD COLUMN IF NOT EXISTS template VARCHAR(30) NOT NULL DEFAULT 'SOAP';
ALTER TABLE scribe.scribe_session ADD COLUMN IF NOT EXISTS extracted_data TEXT;

-- Permissions
INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'read', 'registry', 'Read AI model registry, validation and production controls'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'read' AND resource = 'registry');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'manage', 'registry', 'Manage AI model registry, validation, budgets and kill switch'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'manage' AND resource = 'registry');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'approve', 'agent', 'Approve or reject AI human-in-the-loop items'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'approve' AND resource = 'agent');

-- Demo role grants
WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ai:read:registry'),
        ('SYSTEM_ADMIN', 'ai:manage:registry'),
        ('SYSTEM_ADMIN', 'ai:approve:agent'),
        ('SYSTEM_ADMIN', 'ai:read:agent'),
        ('SYSTEM_ADMIN', 'ai:manage:agent'),
        ('SYSTEM_ADMIN', 'ai:chat:agent'),
        ('HOSPITAL_ADMIN', 'ai:read:registry'),
        ('HOSPITAL_ADMIN', 'ai:manage:registry'),
        ('HOSPITAL_ADMIN', 'ai:approve:agent'),
        ('HOSPITAL_ADMIN', 'ai:read:agent'),
        ('HOSPITAL_ADMIN', 'ai:manage:agent'),
        ('HOSPITAL_ADMIN', 'ai:chat:agent'),
        ('AI_AGENT', 'ai:read:registry'),
        ('AI_AGENT', 'ai:manage:registry'),
        ('AI_AGENT', 'ai:approve:agent'),
        ('DOCTOR', 'ai:read:registry'),
        ('DOCTOR', 'ai:approve:agent'),
        ('NURSE', 'ai:read:registry'),
        ('NURSE', 'ai:approve:agent'),
        ('CMO', 'ai:read:registry'),
        ('QMS_OFFICER', 'ai:read:registry'),
        ('MEDICAL_CODER', 'ai:read:registry'),
        ('MEDICAL_CODER', 'ai:read:agent'),
        ('MEDICAL_CODER', 'ai:chat:agent'),
        ('BILLING_SUPERVISOR', 'ai:read:agent'),
        ('BILLING_SUPERVISOR', 'ai:manage:agent'),
        ('CFO', 'ai:read:agent'),
        ('CFO', 'ai:manage:agent'),
        ('COO', 'ai:read:agent'),
        ('COO', 'ai:manage:agent'),
        ('PHARMACIST', 'ai:read:agent'),
        ('PHARMACIST', 'ai:manage:agent'),
        ('READ_ONLY_VIEWER', 'ai:read:registry')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Imaging AI connector hook: grant existing imaging AI permissions to demo operator roles.
WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'imaging:manage:ai'),
        ('HOSPITAL_ADMIN', 'imaging:manage:ai'),
        ('AI_AGENT', 'imaging:manage:ai')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
