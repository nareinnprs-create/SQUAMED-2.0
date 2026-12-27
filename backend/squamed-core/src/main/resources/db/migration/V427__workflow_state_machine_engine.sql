-- V427: Workflow State Machine & SLA Engine
-- Configurable state machines, state/transition definitions, transition logs, SLA timers and escalations.
CREATE SCHEMA IF NOT EXISTS workflowengine;

CREATE TABLE IF NOT EXISTS workflowengine.state_machine (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    machine_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_workflowengine_machine_code UNIQUE (hospital_id, machine_code)
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_machine_hospital
    ON workflowengine.state_machine (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_workflowengine_machine_entity_type
    ON workflowengine.state_machine (hospital_id, entity_type);

CREATE TABLE IF NOT EXISTS workflowengine.state_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    machine_id UUID REFERENCES workflowengine.state_machine(id) ON DELETE SET NULL,
    state_code VARCHAR(80) NOT NULL,
    label VARCHAR(200) NOT NULL,
    is_initial BOOLEAN NOT NULL DEFAULT FALSE,
    is_terminal BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_state_hospital
    ON workflowengine.state_definition (hospital_id, machine_id, status);
CREATE INDEX IF NOT EXISTS idx_workflowengine_state_code
    ON workflowengine.state_definition (hospital_id, state_code);

CREATE TABLE IF NOT EXISTS workflowengine.transition_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    machine_id UUID REFERENCES workflowengine.state_machine(id) ON DELETE SET NULL,
    from_state VARCHAR(80) NOT NULL,
    to_state VARCHAR(80) NOT NULL,
    role_scope VARCHAR(120),
    guard_expression TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_transition_hospital
    ON workflowengine.transition_definition (hospital_id, machine_id, status);
CREATE INDEX IF NOT EXISTS idx_workflowengine_transition_states
    ON workflowengine.transition_definition (hospital_id, from_state, to_state);

CREATE TABLE IF NOT EXISTS workflowengine.transition_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    machine_code VARCHAR(80) NOT NULL,
    entity_ref VARCHAR(160) NOT NULL,
    from_state VARCHAR(80) NOT NULL,
    to_state VARCHAR(80) NOT NULL,
    actor_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' CHECK (status IN ('SUCCESS', 'REJECTED')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_log_hospital
    ON workflowengine.transition_log (hospital_id, machine_code, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_workflowengine_log_entity
    ON workflowengine.transition_log (hospital_id, entity_ref);

CREATE TABLE IF NOT EXISTS workflowengine.sla_timer (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    machine_code VARCHAR(80) NOT NULL,
    entity_ref VARCHAR(160) NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RUNNING' CHECK (status IN ('RUNNING', 'BREACHED', 'STOPPED')),
    breached_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_timer_hospital
    ON workflowengine.sla_timer (hospital_id, status, due_at);
CREATE INDEX IF NOT EXISTS idx_workflowengine_timer_entity
    ON workflowengine.sla_timer (hospital_id, machine_code, entity_ref);

CREATE TABLE IF NOT EXISTS workflowengine.sla_escalation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    timer_id UUID REFERENCES workflowengine.sla_timer(id) ON DELETE SET NULL,
    escalate_to_role VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SENT', 'ACKNOWLEDGED')),
    escalated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workflowengine_escalation_hospital
    ON workflowengine.sla_escalation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_workflowengine_escalation_timer
    ON workflowengine.sla_escalation (hospital_id, timer_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'workflowengine', 'read', 'workflow', 'Read workflow state machines, states, transitions, transition logs, SLA timers and escalations'),
    (gen_random_uuid(), 'workflowengine', 'write', 'workflow', 'Evaluate transitions and manage workflow transition logs, SLA timers and escalations'),
    (gen_random_uuid(), 'workflowengine', 'manage', 'machine', 'Manage workflow state machine, state and transition definitions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'workflowengine:read:workflow'),
        ('SYSTEM_ADMIN', 'workflowengine:write:workflow'),
        ('SYSTEM_ADMIN', 'workflowengine:manage:machine'),
        ('HOSPITAL_ADMIN', 'workflowengine:read:workflow'),
        ('HOSPITAL_ADMIN', 'workflowengine:write:workflow'),
        ('HOSPITAL_ADMIN', 'workflowengine:manage:machine'),
        ('RECEPTIONIST', 'workflowengine:read:workflow'),
        ('RECEPTIONIST', 'workflowengine:write:workflow'),
        ('RECEPTIONIST', 'workflowengine:manage:machine'),
        ('FRONT_DESK', 'workflowengine:read:workflow'),
        ('FRONT_DESK', 'workflowengine:write:workflow'),
        ('FRONT_DESK', 'workflowengine:manage:machine'),
        ('PATIENT_EXPERIENCE_OFFICER', 'workflowengine:read:workflow'),
        ('PATIENT_EXPERIENCE_OFFICER', 'workflowengine:write:workflow'),
        ('PATIENT_EXPERIENCE_OFFICER', 'workflowengine:manage:machine'),
        ('DOCTOR', 'workflowengine:read:workflow'),
        ('DOCTOR', 'workflowengine:write:workflow'),
        ('DOCTOR', 'workflowengine:manage:machine'),
        ('NURSE', 'workflowengine:read:workflow'),
        ('NURSE', 'workflowengine:write:workflow'),
        ('NURSE', 'workflowengine:manage:machine'),
        ('DPO', 'workflowengine:read:workflow'),
        ('DPO', 'workflowengine:write:workflow'),
        ('DPO', 'workflowengine:manage:machine')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
