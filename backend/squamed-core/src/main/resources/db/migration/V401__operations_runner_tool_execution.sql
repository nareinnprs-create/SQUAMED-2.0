-- V401: Operations Runner - Backup/DR/Chaos/Security Tool Execution
CREATE SCHEMA IF NOT EXISTS opsrunner;

CREATE TABLE IF NOT EXISTS opsrunner.runner_target (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    target_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    target_type VARCHAR(20) NOT NULL CHECK (target_type IN ('BACKUP', 'DR', 'CHAOS', 'SIEM', 'SOC', 'WAF', 'PAM', 'VAPT')),
    endpoint_url VARCHAR(400),
    auth_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_target_hospital
    ON opsrunner.runner_target (hospital_id, status, target_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_opsrunner_target_code
    ON opsrunner.runner_target (hospital_id, target_code);

CREATE TABLE IF NOT EXISTS opsrunner.runner_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_code VARCHAR(60) NOT NULL,
    job_name VARCHAR(160) NOT NULL,
    target_id UUID REFERENCES opsrunner.runner_target (id),
    job_type VARCHAR(40) NOT NULL,
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')),
    requested_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_job_hospital
    ON opsrunner.runner_job (hospital_id, status, job_type);
CREATE INDEX IF NOT EXISTS idx_opsrunner_job_target
    ON opsrunner.runner_job (hospital_id, target_id);

CREATE TABLE IF NOT EXISTS opsrunner.runner_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_id UUID REFERENCES opsrunner.runner_job (id),
    step_order INT NOT NULL,
    step_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED', 'SKIPPED')),
    output TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_step_hospital
    ON opsrunner.runner_step (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_opsrunner_step_job
    ON opsrunner.runner_step (hospital_id, job_id, step_order);

CREATE TABLE IF NOT EXISTS opsrunner.runner_callback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_id UUID REFERENCES opsrunner.runner_job (id),
    callback_ref VARCHAR(160),
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'PROCESSED', 'FAILED')),
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_callback_hospital
    ON opsrunner.runner_callback (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_opsrunner_callback_job
    ON opsrunner.runner_callback (hospital_id, job_id);

CREATE TABLE IF NOT EXISTS opsrunner.runner_schedule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_code VARCHAR(60) NOT NULL,
    cron_expr VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    last_run_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_schedule_hospital
    ON opsrunner.runner_schedule (hospital_id, status, job_code);

CREATE TABLE IF NOT EXISTS opsrunner.runner_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_id UUID REFERENCES opsrunner.runner_job (id),
    evidence_type VARCHAR(60) NOT NULL,
    evidence_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ATTACHED' CHECK (status IN ('ATTACHED', 'VERIFIED')),
    attached_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opsrunner_evidence_hospital
    ON opsrunner.runner_evidence (hospital_id, status, evidence_type);
CREATE INDEX IF NOT EXISTS idx_opsrunner_evidence_job
    ON opsrunner.runner_evidence (hospital_id, job_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'opsrunner', 'read', 'runner', 'Read operations runner targets, jobs, steps, callbacks, schedules, evidence and summary'),
    (gen_random_uuid(), 'opsrunner', 'write', 'runner', 'Manage operations runner targets, steps, callbacks, schedules and evidence'),
    (gen_random_uuid(), 'opsrunner', 'execute', 'job', 'Create and execute operations runner jobs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'opsrunner:read:runner'),
        ('SYSTEM_ADMIN', 'opsrunner:write:runner'),
        ('SYSTEM_ADMIN', 'opsrunner:execute:job'),
        ('HOSPITAL_ADMIN', 'opsrunner:read:runner'),
        ('HOSPITAL_ADMIN', 'opsrunner:write:runner'),
        ('HOSPITAL_ADMIN', 'opsrunner:execute:job')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
