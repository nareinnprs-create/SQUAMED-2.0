-- V432: HITL Routing, Delegation & SLA Escalation Engine
-- Routing rules, requests, approval steps, delegations, SLA breaches and audit trail.
CREATE SCHEMA IF NOT EXISTS hitlengine;

CREATE TABLE IF NOT EXISTS hitlengine.routing_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_code VARCHAR(60) NOT NULL,
    domain VARCHAR(60) NOT NULL,
    trigger_action VARCHAR(80),
    approver_role VARCHAR(60) NOT NULL,
    escalation_role VARCHAR(60),
    sla_minutes INT NOT NULL DEFAULT 60 CHECK (sla_minutes > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_hitlengine_rule_code UNIQUE (hospital_id, rule_code)
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_rule_hospital
    ON hitlengine.routing_rule (hospital_id, status, domain);

CREATE TABLE IF NOT EXISTS hitlengine.routing_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_id UUID REFERENCES hitlengine.routing_rule (id) ON DELETE SET NULL,
    domain VARCHAR(60) NOT NULL,
    entity_ref VARCHAR(160) NOT NULL,
    title VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'ESCALATED')),
    assigned_role VARCHAR(60),
    assigned_user UUID,
    due_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_request_hospital
    ON hitlengine.routing_request (hospital_id, status, domain);
CREATE INDEX IF NOT EXISTS idx_hitlengine_request_due
    ON hitlengine.routing_request (hospital_id, due_at);

CREATE TABLE IF NOT EXISTS hitlengine.routing_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    request_id UUID REFERENCES hitlengine.routing_request (id) ON DELETE CASCADE,
    step_order INT NOT NULL DEFAULT 1,
    approver_role VARCHAR(60),
    approver_user UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    decided_at TIMESTAMPTZ,
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_step_hospital
    ON hitlengine.routing_step (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_hitlengine_step_request
    ON hitlengine.routing_step (hospital_id, request_id, step_order);

CREATE TABLE IF NOT EXISTS hitlengine.delegation_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    delegator_role VARCHAR(60) NOT NULL,
    delegate_role VARCHAR(60) NOT NULL,
    domain VARCHAR(60),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hitlengine_delegation_window CHECK (ends_at > starts_at)
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_delegation_hospital
    ON hitlengine.delegation_rule (hospital_id, status, delegator_role);

CREATE TABLE IF NOT EXISTS hitlengine.sla_breach (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    request_id UUID REFERENCES hitlengine.routing_request (id) ON DELETE SET NULL,
    breached_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    escalated_to_role VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ESCALATED', 'RESOLVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_breach_hospital
    ON hitlengine.sla_breach (hospital_id, status);

CREATE TABLE IF NOT EXISTS hitlengine.routing_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    request_id UUID REFERENCES hitlengine.routing_request (id) ON DELETE SET NULL,
    action VARCHAR(80) NOT NULL,
    actor_id UUID,
    notes TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hitlengine_audit_hospital
    ON hitlengine.routing_audit (hospital_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_hitlengine_audit_request
    ON hitlengine.routing_audit (hospital_id, request_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'hitlengine', 'read', 'routing', 'Read HITL routing rules, requests, steps, delegations, breaches and audit trail'),
    (gen_random_uuid(), 'hitlengine', 'write', 'routing', 'Manage HITL routing requests, steps, delegations and SLA breaches'),
    (gen_random_uuid(), 'hitlengine', 'manage', 'rule', 'Manage HITL routing rules and escalation configuration')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'hitlengine:read:routing'),
        ('SYSTEM_ADMIN', 'hitlengine:write:routing'),
        ('SYSTEM_ADMIN', 'hitlengine:manage:rule'),
        ('HOSPITAL_ADMIN', 'hitlengine:read:routing'),
        ('HOSPITAL_ADMIN', 'hitlengine:write:routing'),
        ('HOSPITAL_ADMIN', 'hitlengine:manage:rule'),
        ('RECEPTIONIST', 'hitlengine:read:routing'),
        ('RECEPTIONIST', 'hitlengine:write:routing'),
        ('RECEPTIONIST', 'hitlengine:manage:rule'),
        ('FRONT_DESK', 'hitlengine:read:routing'),
        ('FRONT_DESK', 'hitlengine:write:routing'),
        ('FRONT_DESK', 'hitlengine:manage:rule'),
        ('DOCTOR', 'hitlengine:read:routing'),
        ('DOCTOR', 'hitlengine:write:routing'),
        ('DOCTOR', 'hitlengine:manage:rule'),
        ('NURSE', 'hitlengine:read:routing'),
        ('NURSE', 'hitlengine:write:routing'),
        ('NURSE', 'hitlengine:manage:rule')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
