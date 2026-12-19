-- V294: Indian-hospital AI embedded workflows, auditable outputs and CDSCO evidence registry.
-- Additive and idempotent: new ai tables/columns and permissions only.
-- Rollback note: drop the new ai tables/columns and delete the new ai permissions.

CREATE SCHEMA IF NOT EXISTS ai;

-- Auditable AI output: model version, prompt version, confidence, human review and task/worklist links.
CREATE TABLE IF NOT EXISTS ai.output_record (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    output_type           VARCHAR(40) NOT NULL,
    source_type           VARCHAR(40),
    source_id             UUID,
    patient_id            UUID,
    encounter_id          UUID,
    admission_id          UUID,
    model_key             VARCHAR(160) NOT NULL,
    model_version         VARCHAR(60) NOT NULL DEFAULT '1.0',
    prompt_version        VARCHAR(120) NOT NULL,
    provider              VARCHAR(60) NOT NULL DEFAULT 'ECHO',
    language              VARCHAR(10) NOT NULL DEFAULT 'en',
    risk_class            VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    confidence            NUMERIC(5, 2),
    input_summary         TEXT,
    redacted_input        TEXT,
    output_text           TEXT,
    structured_json       TEXT,
    human_review_status   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by           UUID,
    reviewed_at           TIMESTAMPTZ,
    review_notes          VARCHAR(400),
    task_id               UUID,
    worklist              VARCHAR(80),
    worklist_status       VARCHAR(20),
    linked_at             TIMESTAMPTZ,
    approval_id           UUID,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_output_record_hospital_created ON ai.output_record (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ai_output_record_hospital_type ON ai.output_record (hospital_id, output_type, human_review_status);
CREATE INDEX IF NOT EXISTS idx_ai_output_record_hospital_worklist ON ai.output_record (hospital_id, worklist);

-- Model evaluation / bias / fairness registry entries.
CREATE TABLE IF NOT EXISTS ai.model_evaluation (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    model_key         VARCHAR(160) NOT NULL,
    model_version     VARCHAR(60) NOT NULL DEFAULT '1.0',
    evaluation_type   VARCHAR(20) NOT NULL DEFAULT 'EVAL',
    dataset_name      VARCHAR(200) NOT NULL,
    dataset_size      INTEGER NOT NULL DEFAULT 0,
    metrics_json      TEXT,
    subgroup_json     TEXT,
    fairness_score    NUMERIC(6, 2),
    verdict           VARCHAR(20) NOT NULL DEFAULT 'PASS',
    notes             TEXT,
    evaluated_by      UUID,
    evaluated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_model_evaluation_hospital_model ON ai.model_evaluation (hospital_id, model_key, evaluated_at DESC);

-- Clinical validation / CDSCO submission run records.
CREATE TABLE IF NOT EXISTS ai.validation_run (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    model_key              VARCHAR(160) NOT NULL,
    model_version          VARCHAR(60) NOT NULL DEFAULT '1.0',
    validation_type        VARCHAR(30) NOT NULL DEFAULT 'LOCAL_VALIDATION',
    protocol_ref           VARCHAR(160),
    dataset_ref            VARCHAR(160),
    cases_total            INTEGER NOT NULL DEFAULT 0,
    cases_passed           INTEGER NOT NULL DEFAULT 0,
    sensitivity            NUMERIC(6, 2),
    specificity            NUMERIC(6, 2),
    ppv                    NUMERIC(6, 2),
    npv                    NUMERIC(6, 2),
    auc                    NUMERIC(6, 2),
    verdict                VARCHAR(20) NOT NULL DEFAULT 'PASS',
    cdsco_class            VARCHAR(20),
    cdsco_registration_no  VARCHAR(80),
    evidence_json          TEXT,
    status                 VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    notes                  TEXT,
    run_by                 UUID,
    run_at                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_validation_run_hospital_model ON ai.validation_run (hospital_id, model_key, run_at DESC);

-- Unified forecast insight with explanation + confidence (bed / OT / inventory / no-show).
CREATE TABLE IF NOT EXISTS ai.forecast_insight (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    forecast_type   VARCHAR(30) NOT NULL,
    horizon_hours   INTEGER NOT NULL DEFAULT 24,
    generated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    summary         VARCHAR(500) NOT NULL,
    explanation     TEXT,
    confidence      NUMERIC(5, 2) NOT NULL DEFAULT 0,
    metrics_json    TEXT,
    basis_json      TEXT,
    model_version   VARCHAR(60) NOT NULL DEFAULT '1.0',
    prompt_version  VARCHAR(120) NOT NULL DEFAULT 'in-forecast-v1',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_forecast_insight_hospital_type ON ai.forecast_insight (hospital_id, forecast_type, generated_at DESC);

-- Incident register gains model/output linkage for AI audit evidence.
ALTER TABLE ai.incident ADD COLUMN IF NOT EXISTS model_key VARCHAR(160);
ALTER TABLE ai.incident ADD COLUMN IF NOT EXISTS model_version VARCHAR(60);
ALTER TABLE ai.incident ADD COLUMN IF NOT EXISTS output_id UUID;

-- Chat interaction log also carries model version, confidence and review status.
ALTER TABLE ai.interaction_log ADD COLUMN IF NOT EXISTS model_version VARCHAR(60);
ALTER TABLE ai.interaction_log ADD COLUMN IF NOT EXISTS confidence NUMERIC(5, 2);
ALTER TABLE ai.interaction_log ADD COLUMN IF NOT EXISTS review_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REVIEWED';

-- Permissions
INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'run', 'workflow', 'Run Indian-hospital AI workflows (ED triage, discharge summary, claim scrub, prior-auth check, forecasts)'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'run' AND resource = 'workflow');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'read', 'output', 'Read auditable AI outputs, pickers, worklists and validation evidence'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'read' AND resource = 'output');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'review', 'output', 'Review AI outputs and link them to tasks or worklists'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'review' AND resource = 'output');

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'manage', 'evidence', 'Record model eval, bias/fairness and clinical validation/CDSCO run evidence'
WHERE NOT EXISTS (SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'manage' AND resource = 'evidence');
