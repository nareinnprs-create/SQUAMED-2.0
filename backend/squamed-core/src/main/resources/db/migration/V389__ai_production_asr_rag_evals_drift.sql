-- V389: AI Production - ASR, RAG citations, evals, drift, shadow mode, agent sandbox.
-- Additive and idempotent. Rollback note: drop schema aiprod cascade and aiprod:*:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS aiprod;

CREATE TABLE IF NOT EXISTS aiprod.asr_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    audio_ref VARCHAR(240),
    transcript TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'TRANSCRIBED', 'FAILED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_asr_session_hospital
    ON aiprod.asr_session (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiprod.transcript_segment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    asr_session_id UUID REFERENCES aiprod.asr_session (id) ON DELETE SET NULL,
    speaker VARCHAR(80),
    segment_text TEXT,
    start_ms INT,
    end_ms INT,
    status VARCHAR(20) NOT NULL DEFAULT 'TRANSCRIBED' CHECK (status IN ('TRANSCRIBED', 'EDITED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_transcript_segment_hospital
    ON aiprod.transcript_segment (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_aiprod_transcript_segment_session
    ON aiprod.transcript_segment (hospital_id, asr_session_id);

CREATE TABLE IF NOT EXISTS aiprod.rag_query (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    query TEXT NOT NULL,
    answer TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ANSWERED' CHECK (status IN ('ANSWERED', 'ESCALATED')),
    asked_by UUID,
    asked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_rag_query_hospital
    ON aiprod.rag_query (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiprod.rag_citation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rag_query_id UUID REFERENCES aiprod.rag_query (id) ON DELETE SET NULL,
    source_title VARCHAR(240) NOT NULL,
    source_ref VARCHAR(240),
    confidence NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'CITED' CHECK (status IN ('CITED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_rag_citation_hospital
    ON aiprod.rag_citation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_aiprod_rag_citation_query
    ON aiprod.rag_citation (hospital_id, rag_query_id);

CREATE TABLE IF NOT EXISTS aiprod.eval_dataset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dataset_code VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    case_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_eval_dataset_hospital
    ON aiprod.eval_dataset (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiprod.eval_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dataset_id UUID REFERENCES aiprod.eval_dataset (id) ON DELETE SET NULL,
    input_text TEXT,
    expected_output TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_eval_case_hospital
    ON aiprod.eval_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_aiprod_eval_case_dataset
    ON aiprod.eval_case (hospital_id, dataset_id);

CREATE TABLE IF NOT EXISTS aiprod.eval_result (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dataset_id UUID REFERENCES aiprod.eval_dataset (id) ON DELETE SET NULL,
    model_code VARCHAR(80) NOT NULL,
    metric VARCHAR(80) NOT NULL,
    score NUMERIC(8, 4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (status IN ('PASS', 'FAIL', 'WARN')),
    ran_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_eval_result_hospital
    ON aiprod.eval_result (hospital_id, status, model_code);

CREATE TABLE IF NOT EXISTS aiprod.drift_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    model_code VARCHAR(80) NOT NULL,
    metric_name VARCHAR(80) NOT NULL,
    baseline_value NUMERIC(12, 4) NOT NULL,
    current_value NUMERIC(12, 4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OK' CHECK (status IN ('OK', 'WARN', 'CRITICAL')),
    measured_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_drift_metric_hospital
    ON aiprod.drift_metric (hospital_id, status, model_code);

CREATE TABLE IF NOT EXISTS aiprod.shadow_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    model_code VARCHAR(80) NOT NULL,
    patient_id UUID,
    shadow_output TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RUNNING' CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_shadow_run_hospital
    ON aiprod.shadow_run (hospital_id, status, model_code);

CREATE TABLE IF NOT EXISTS aiprod.ai_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    model_code VARCHAR(80) NOT NULL,
    user_id UUID,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comments TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_ai_feedback_hospital
    ON aiprod.ai_feedback (hospital_id, status, model_code);

CREATE TABLE IF NOT EXISTS aiprod.prompt_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    prompt_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    prompt_version VARCHAR(40),
    template_text TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_prompt_template_hospital
    ON aiprod.prompt_template (hospital_id, status, prompt_code);

CREATE TABLE IF NOT EXISTS aiprod.deployment_target (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    target_name VARCHAR(160) NOT NULL,
    deployment_mode VARCHAR(20) NOT NULL CHECK (deployment_mode IN ('ON_PREM', 'EDGE', 'INDIAN_CLOUD', 'CLOUD')),
    endpoint_url VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_deployment_target_hospital
    ON aiprod.deployment_target (hospital_id, status, deployment_mode);

CREATE TABLE IF NOT EXISTS aiprod.agent_sandbox_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    agent_code VARCHAR(80) NOT NULL,
    task TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    output TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_agent_sandbox_run_hospital
    ON aiprod.agent_sandbox_run (hospital_id, status, agent_code);

CREATE TABLE IF NOT EXISTS aiprod.rollback_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    model_code VARCHAR(80) NOT NULL,
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ROLLED_BACK' CHECK (status IN ('ROLLED_BACK', 'REVERTED')),
    occurred_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_aiprod_rollback_event_hospital
    ON aiprod.rollback_event (hospital_id, status, model_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'aiprod', 'read', 'ai', 'Read AI production ASR, RAG, evals, drift, shadow runs, prompts, deployments, agent runs and rollbacks'),
    (gen_random_uuid(), 'aiprod', 'write', 'ai', 'Manage AI production ASR, RAG, evals, drift, shadow runs, feedback, prompts and agent runs'),
    (gen_random_uuid(), 'aiprod', 'approve', 'model', 'Approve AI production deployments and model rollbacks')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aiprod:read:ai'),
        ('SYSTEM_ADMIN', 'aiprod:write:ai'),
        ('SYSTEM_ADMIN', 'aiprod:approve:model'),
        ('HOSPITAL_ADMIN', 'aiprod:read:ai'),
        ('HOSPITAL_ADMIN', 'aiprod:write:ai'),
        ('HOSPITAL_ADMIN', 'aiprod:approve:model'),
        ('DOCTOR', 'aiprod:read:ai'),
        ('DOCTOR', 'aiprod:write:ai'),
        ('DOCTOR', 'aiprod:approve:model'),
        ('NURSE', 'aiprod:read:ai'),
        ('NURSE', 'aiprod:write:ai'),
        ('DPO', 'aiprod:read:ai')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

