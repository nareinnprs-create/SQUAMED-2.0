-- V400: AI Execution Runtime - providers, prompt/RAG runs, RAG corpus, retrievals, ASR jobs and execution audit.
CREATE SCHEMA IF NOT EXISTS aiexec;

CREATE TABLE IF NOT EXISTS aiexec.ai_provider (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    provider_code VARCHAR(80) NOT NULL,
    provider_type VARCHAR(20) NOT NULL CHECK (provider_type IN ('LOCAL', 'OPENAI', 'ON_PREM', 'EDGE')),
    endpoint_url VARCHAR(400),
    model_name VARCHAR(160),
    credential_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_aiexec_provider_code UNIQUE (hospital_id, provider_code)
);

CREATE INDEX IF NOT EXISTS idx_aiexec_provider_hospital
    ON aiexec.ai_provider (hospital_id, status, provider_type);

CREATE TABLE IF NOT EXISTS aiexec.ai_execution_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    provider_id UUID REFERENCES aiexec.ai_provider (id) ON DELETE SET NULL,
    run_type VARCHAR(20) NOT NULL CHECK (run_type IN ('PROMPT', 'RAG', 'ASR', 'EMBEDDING')),
    input_ref VARCHAR(240),
    input_text TEXT,
    output_text TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    latency_ms INT,
    tokens INT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiexec_run_hospital
    ON aiexec.ai_execution_run (hospital_id, status, run_type);
CREATE INDEX IF NOT EXISTS idx_aiexec_run_provider
    ON aiexec.ai_execution_run (hospital_id, provider_id);

CREATE TABLE IF NOT EXISTS aiexec.rag_document (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    doc_code VARCHAR(80) NOT NULL,
    title VARCHAR(240) NOT NULL,
    source_ref VARCHAR(240),
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'INDEXED' CHECK (status IN ('DRAFT', 'INDEXED', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_aiexec_rag_document_code UNIQUE (hospital_id, doc_code)
);

CREATE INDEX IF NOT EXISTS idx_aiexec_rag_document_hospital
    ON aiexec.rag_document (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiexec.rag_chunk (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    document_id UUID REFERENCES aiexec.rag_document (id) ON DELETE SET NULL,
    chunk_no INT NOT NULL,
    chunk_text TEXT,
    token_count INT,
    status VARCHAR(20) NOT NULL DEFAULT 'INDEXED' CHECK (status IN ('INDEXED', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiexec_rag_chunk_hospital
    ON aiexec.rag_chunk (hospital_id, status, document_id);

CREATE TABLE IF NOT EXISTS aiexec.rag_retrieval (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID REFERENCES aiexec.ai_execution_run (id) ON DELETE SET NULL,
    chunk_id UUID REFERENCES aiexec.rag_chunk (id) ON DELETE SET NULL,
    score NUMERIC(8, 4) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'RETRIEVED' CHECK (status IN ('RETRIEVED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiexec_retrieval_hospital
    ON aiexec.rag_retrieval (hospital_id, status, run_id);
CREATE INDEX IF NOT EXISTS idx_aiexec_retrieval_chunk
    ON aiexec.rag_retrieval (hospital_id, chunk_id);

CREATE TABLE IF NOT EXISTS aiexec.asr_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID REFERENCES aiexec.ai_execution_run (id) ON DELETE SET NULL,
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

CREATE INDEX IF NOT EXISTS idx_aiexec_asr_job_hospital
    ON aiexec.asr_job (hospital_id, status, patient_id);
CREATE INDEX IF NOT EXISTS idx_aiexec_asr_job_run
    ON aiexec.asr_job (hospital_id, run_id);

CREATE TABLE IF NOT EXISTS aiexec.execution_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID REFERENCES aiexec.ai_execution_run (id) ON DELETE SET NULL,
    action VARCHAR(80) NOT NULL,
    actor_id UUID,
    detail TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiexec_audit_hospital
    ON aiexec.execution_audit (hospital_id, action, occurred_at);
CREATE INDEX IF NOT EXISTS idx_aiexec_audit_run
    ON aiexec.execution_audit (hospital_id, run_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'aiexec', 'read', 'execution', 'Read AI execution providers, runs, RAG corpus, retrievals, ASR jobs, audit and summary'),
    (gen_random_uuid(), 'aiexec', 'write', 'execution', 'Create AI execution runs, RAG corpus records, retrievals and ASR jobs'),
    (gen_random_uuid(), 'aiexec', 'manage', 'provider', 'Manage AI execution providers and their status')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aiexec:read:execution'),
        ('SYSTEM_ADMIN', 'aiexec:write:execution'),
        ('SYSTEM_ADMIN', 'aiexec:manage:provider'),
        ('HOSPITAL_ADMIN', 'aiexec:read:execution'),
        ('HOSPITAL_ADMIN', 'aiexec:write:execution'),
        ('HOSPITAL_ADMIN', 'aiexec:manage:provider'),
        ('DOCTOR', 'aiexec:read:execution'),
        ('DOCTOR', 'aiexec:write:execution'),
        ('NURSE', 'aiexec:read:execution'),
        ('NURSE', 'aiexec:write:execution'),
        ('DPO', 'aiexec:read:execution'),
        ('DPO', 'aiexec:write:execution')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
