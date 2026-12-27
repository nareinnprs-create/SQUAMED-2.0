-- V415: Journey Orchestration - Define, Track, Analyze Hospital Journeys
-- Journey definitions, steps, runs, run steps, events and bottlenecks.
CREATE SCHEMA IF NOT EXISTS journeyops;

CREATE TABLE IF NOT EXISTS journeyops.journey_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    journey_code VARCHAR(40) NOT NULL,
    name VARCHAR(160) NOT NULL,
    journey_type VARCHAR(20) NOT NULL CHECK (journey_type IN ('OPD', 'ED', 'IPD', 'OT', 'DIAGNOSTICS', 'PHARMACY', 'BILLING', 'PATIENT')),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_journeyops_definition_code UNIQUE (hospital_id, journey_code)
);

CREATE INDEX IF NOT EXISTS idx_journeyops_definition_hospital
    ON journeyops.journey_definition (hospital_id, status, journey_type);

CREATE TABLE IF NOT EXISTS journeyops.journey_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    journey_id UUID,
    step_order INT NOT NULL,
    step_code VARCHAR(40) NOT NULL,
    step_name VARCHAR(160) NOT NULL,
    route_path VARCHAR(240),
    role_scope VARCHAR(60),
    sla_minutes INT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_journeyops_step_journey FOREIGN KEY (journey_id) REFERENCES journeyops.journey_definition (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_journeyops_step_hospital
    ON journeyops.journey_step (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_journeyops_step_journey
    ON journeyops.journey_step (hospital_id, journey_id, step_order);

CREATE TABLE IF NOT EXISTS journeyops.journey_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    journey_id UUID,
    patient_id UUID,
    encounter_id UUID,
    current_step_order INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_journeyops_run_journey FOREIGN KEY (journey_id) REFERENCES journeyops.journey_definition (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_journeyops_run_hospital
    ON journeyops.journey_run (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_journeyops_run_patient
    ON journeyops.journey_run (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS journeyops.journey_run_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID,
    step_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    completed_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_journeyops_run_step_run FOREIGN KEY (run_id) REFERENCES journeyops.journey_run (id) ON DELETE SET NULL,
    CONSTRAINT fk_journeyops_run_step_step FOREIGN KEY (step_id) REFERENCES journeyops.journey_step (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_journeyops_run_step_hospital
    ON journeyops.journey_run_step (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_journeyops_run_step_run
    ON journeyops.journey_run_step (hospital_id, run_id);

CREATE TABLE IF NOT EXISTS journeyops.journey_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID,
    event_type VARCHAR(60) NOT NULL,
    detail TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_journeyops_event_run FOREIGN KEY (run_id) REFERENCES journeyops.journey_run (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_journeyops_event_hospital
    ON journeyops.journey_event (hospital_id, event_type, occurred_at);
CREATE INDEX IF NOT EXISTS idx_journeyops_event_run
    ON journeyops.journey_event (hospital_id, run_id);

CREATE TABLE IF NOT EXISTS journeyops.journey_bottleneck (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    journey_id UUID,
    step_code VARCHAR(40) NOT NULL,
    avg_minutes NUMERIC(10, 2) NOT NULL DEFAULT 0,
    breach_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'RESOLVED')),
    measured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_journeyops_bottleneck_journey FOREIGN KEY (journey_id) REFERENCES journeyops.journey_definition (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_journeyops_bottleneck_hospital
    ON journeyops.journey_bottleneck (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_journeyops_bottleneck_journey
    ON journeyops.journey_bottleneck (hospital_id, journey_id, step_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'journeyops', 'read', 'journey', 'Read hospital journey definitions, steps, runs, events and bottlenecks'),
    (gen_random_uuid(), 'journeyops', 'write', 'journey', 'Manage journey runs, run steps, events and bottlenecks'),
    (gen_random_uuid(), 'journeyops', 'manage', 'definition', 'Manage journey definitions and step configuration')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'journeyops:read:journey'),
        ('SYSTEM_ADMIN', 'journeyops:write:journey'),
        ('SYSTEM_ADMIN', 'journeyops:manage:definition'),
        ('HOSPITAL_ADMIN', 'journeyops:read:journey'),
        ('HOSPITAL_ADMIN', 'journeyops:write:journey'),
        ('HOSPITAL_ADMIN', 'journeyops:manage:definition'),
        ('RECEPTIONIST', 'journeyops:read:journey'),
        ('RECEPTIONIST', 'journeyops:write:journey'),
        ('FRONT_DESK', 'journeyops:read:journey'),
        ('FRONT_DESK', 'journeyops:write:journey'),
        ('PATIENT_EXPERIENCE_OFFICER', 'journeyops:read:journey'),
        ('PATIENT_EXPERIENCE_OFFICER', 'journeyops:write:journey'),
        ('DOCTOR', 'journeyops:read:journey'),
        ('DOCTOR', 'journeyops:write:journey'),
        ('NURSE', 'journeyops:read:journey'),
        ('NURSE', 'journeyops:write:journey'),
        ('DPO', 'journeyops:read:journey'),
        ('DPO', 'journeyops:write:journey')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
