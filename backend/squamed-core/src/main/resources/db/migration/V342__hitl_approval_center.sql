-- V342: Unified HITL Approval Center
-- Approval requests, steps, rules, delegations and action audit log.
CREATE SCHEMA IF NOT EXISTS hitlops;

CREATE TABLE IF NOT EXISTS hitlops.approval_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    domain VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id UUID,
    title VARCHAR(240) NOT NULL,
    summary TEXT,
    payload JSONB,
    requested_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    assignee_role VARCHAR(80),
    assignee_user_id UUID,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    due_at TIMESTAMPTZ,
    decided_by UUID,
    decided_at TIMESTAMPTZ,
    decision_reason TEXT,
    escalated_to UUID,
    escalated_at TIMESTAMPTZ,
    sla_minutes INT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlops_request_status
    ON hitlops.approval_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_hitlops_request_domain
    ON hitlops.approval_request (hospital_id, domain);
CREATE INDEX IF NOT EXISTS idx_hitlops_request_hospital
    ON hitlops.approval_request (hospital_id);

CREATE TABLE IF NOT EXISTS hitlops.approval_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL REFERENCES hitlops.approval_request (id) ON DELETE CASCADE,
    step_order INT NOT NULL,
    reviewer_role VARCHAR(80),
    reviewer_user_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decided_at TIMESTAMPTZ,
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlops_step_request
    ON hitlops.approval_step (request_id);

CREATE TABLE IF NOT EXISTS hitlops.approval_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    domain VARCHAR(80) NOT NULL,
    rule_name VARCHAR(160) NOT NULL,
    condition_summary TEXT,
    approver_role VARCHAR(80) NOT NULL,
    escalation_role VARCHAR(80),
    sla_minutes INT NOT NULL DEFAULT 60,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlops_rule_hospital
    ON hitlops.approval_rule (hospital_id, domain);

CREATE TABLE IF NOT EXISTS hitlops.approval_delegation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    delegator_user_id UUID,
    delegate_user_id UUID,
    role_code VARCHAR(80),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlops_delegation_hospital
    ON hitlops.approval_delegation (hospital_id, active);

CREATE TABLE IF NOT EXISTS hitlops.approval_action_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL,
    action VARCHAR(60) NOT NULL,
    actor_id UUID,
    comment TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlops_action_request
    ON hitlops.approval_action_log (request_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'hitlops', 'read', 'approval', 'Read HITL approval requests, rules, delegations and audit log'),
    (gen_random_uuid(), 'hitlops', 'write', 'approval', 'Create, approve, reject, escalate and delegate HITL approval requests'),
    (gen_random_uuid(), 'hitlops', 'manage', 'rule', 'Manage HITL approval rules')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'hitlops:read:approval'),
        ('SYSTEM_ADMIN', 'hitlops:write:approval'),
        ('SYSTEM_ADMIN', 'hitlops:manage:rule'),
        ('HOSPITAL_ADMIN', 'hitlops:read:approval'),
        ('HOSPITAL_ADMIN', 'hitlops:write:approval'),
        ('HOSPITAL_ADMIN', 'hitlops:manage:rule'),
        ('DOCTOR', 'hitlops:read:approval'),
        ('DOCTOR', 'hitlops:write:approval'),
        ('NURSE', 'hitlops:read:approval'),
        ('NURSE', 'hitlops:write:approval'),
        ('RECEPTIONIST', 'hitlops:read:approval'),
        ('RECEPTIONIST', 'hitlops:write:approval'),
        ('FRONT_DESK', 'hitlops:read:approval'),
        ('FRONT_DESK', 'hitlops:write:approval')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
