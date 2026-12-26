-- V362: AI Deployment Profiles & Agentic Workflows
-- Deployment profiles, PHI redaction rules, consent routing, validation runs,
-- agentic workflows, runs, steps, rollback checkpoints and approval gates.
CREATE SCHEMA IF NOT EXISTS aiflow;

CREATE TABLE IF NOT EXISTS aiflow.deployment_profile (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    profile_name VARCHAR(200) NOT NULL,
    deployment_mode VARCHAR(20) NOT NULL CHECK (deployment_mode IN ('ON_PREM', 'EDGE', 'INDIAN_CLOUD', 'CLOUD')),
    region VARCHAR(120),
    model_endpoint VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE')),
    activated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiflow_deployment_profile_hospital
    ON aiflow.deployment_profile (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiflow.phi_redaction_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    entity_type VARCHAR(20) NOT NULL CHECK (entity_type IN ('NAME', 'PHONE', 'ABHA', 'AADHAAR', 'ADDRESS')),
    action VARCHAR(20) NOT NULL CHECK (action IN ('MASK', 'REDACT', 'BLOCK')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiflow_redaction_rule_hospital
    ON aiflow.phi_redaction_rule (hospital_id, entity_type, active);

CREATE TABLE IF NOT EXISTS aiflow.consent_routing_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    purpose VARCHAR(160) NOT NULL,
    consent_required BOOLEAN NOT NULL DEFAULT TRUE,
    routing_scope VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiflow_consent_routing_hospital
    ON aiflow.consent_routing_rule (hospital_id, status, purpose);

CREATE TABLE IF NOT EXISTS aiflow.validation_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    model_code VARCHAR(80) NOT NULL,
    dataset_ref VARCHAR(200),
    metric VARCHAR(80) NOT NULL,
    score NUMERIC(8, 4) NOT NULL,
    threshold NUMERIC(8, 4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (status IN ('PASS', 'FAIL', 'WARN')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiflow_validation_run_hospital
    ON aiflow.validation_run (hospital_id, model_code, status, ran_at DESC);

CREATE TABLE IF NOT EXISTS aiflow.agentic_workflow (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    trigger_type VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_aiflow_workflow_hospital
    ON aiflow.agentic_workflow (hospital_id, status, workflow_code);

CREATE TABLE IF NOT EXISTS aiflow.workflow_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'ROLLED_BACK')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    outcome TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_aiflow_workflow_run_workflow
        FOREIGN KEY (workflow_id) REFERENCES aiflow.agentic_workflow (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_aiflow_workflow_run_hospital
    ON aiflow.workflow_run (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_aiflow_workflow_run_workflow
    ON aiflow.workflow_run (hospital_id, workflow_id);

CREATE TABLE IF NOT EXISTS aiflow.workflow_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_run_id UUID,
    step_order INT NOT NULL,
    step_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'FAILED')),
    requires_approval BOOLEAN NOT NULL DEFAULT TRUE,
    output TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_aiflow_workflow_step_run
        FOREIGN KEY (workflow_run_id) REFERENCES aiflow.workflow_run (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_aiflow_workflow_step_hospital
    ON aiflow.workflow_step (hospital_id, workflow_run_id, step_order);
CREATE INDEX IF NOT EXISTS idx_aiflow_workflow_step_status
    ON aiflow.workflow_step (hospital_id, status);

CREATE TABLE IF NOT EXISTS aiflow.rollback_checkpoint (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_run_id UUID,
    checkpoint_ref VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'ROLLED_BACK')),
    rolled_back_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_aiflow_rollback_checkpoint_run
        FOREIGN KEY (workflow_run_id) REFERENCES aiflow.workflow_run (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_aiflow_rollback_checkpoint_hospital
    ON aiflow.rollback_checkpoint (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_aiflow_rollback_checkpoint_run
    ON aiflow.rollback_checkpoint (hospital_id, workflow_run_id);

CREATE TABLE IF NOT EXISTS aiflow.approval_gate (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    workflow_id UUID,
    gate_name VARCHAR(160) NOT NULL,
    approver_role VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_aiflow_approval_gate_workflow
        FOREIGN KEY (workflow_id) REFERENCES aiflow.agentic_workflow (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_aiflow_approval_gate_hospital
    ON aiflow.approval_gate (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_aiflow_approval_gate_workflow
    ON aiflow.approval_gate (hospital_id, workflow_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'aiflow', 'read', 'workflow', 'Read AI deployment profiles, redaction rules, consent routing, validation runs and agentic workflows'),
    (gen_random_uuid(), 'aiflow', 'write', 'workflow', 'Manage and run agentic workflows, steps, rollback checkpoints and approval gates'),
    (gen_random_uuid(), 'aiflow', 'manage', 'deployment', 'Manage AI deployment profiles, PHI redaction rules, consent routing and validation runs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aiflow:read:workflow'),
        ('SYSTEM_ADMIN', 'aiflow:write:workflow'),
        ('SYSTEM_ADMIN', 'aiflow:manage:deployment'),
        ('HOSPITAL_ADMIN', 'aiflow:read:workflow'),
        ('HOSPITAL_ADMIN', 'aiflow:write:workflow'),
        ('HOSPITAL_ADMIN', 'aiflow:manage:deployment'),
        ('CMO', 'aiflow:read:workflow'),
        ('CMO', 'aiflow:write:workflow'),
        ('CMO', 'aiflow:manage:deployment'),
        ('COO', 'aiflow:read:workflow'),
        ('COO', 'aiflow:write:workflow'),
        ('COO', 'aiflow:manage:deployment'),
        ('DPO', 'aiflow:read:workflow'),
        ('DPO', 'aiflow:write:workflow'),
        ('DPO', 'aiflow:manage:deployment'),
        ('DOCTOR', 'aiflow:read:workflow'),
        ('DOCTOR', 'aiflow:write:workflow'),
        ('NURSE', 'aiflow:read:workflow'),
        ('NURSE', 'aiflow:write:workflow')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
