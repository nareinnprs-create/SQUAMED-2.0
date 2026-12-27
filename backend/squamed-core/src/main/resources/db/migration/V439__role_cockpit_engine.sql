-- V439: Role Cockpit Engine - Task-First Homes for Indian Hospital Roles
-- Cockpit definitions, tasks, queues, metrics, preferences and role shortcuts.
CREATE SCHEMA IF NOT EXISTS rolecockpit;

CREATE TABLE IF NOT EXISTS rolecockpit.cockpit_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    subtitle VARCHAR(240),
    primary_action_label VARCHAR(120),
    primary_action_route VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_rolecockpit_definition UNIQUE (hospital_id, role_code)
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_definition_hospital
    ON rolecockpit.cockpit_definition (hospital_id, status);

CREATE TABLE IF NOT EXISTS rolecockpit.cockpit_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cockpit_id UUID,
    task_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    route_path VARCHAR(240) NOT NULL,
    icon VARCHAR(60),
    position INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_task_hospital
    ON rolecockpit.cockpit_task (hospital_id, status, position);

CREATE TABLE IF NOT EXISTS rolecockpit.cockpit_queue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cockpit_id UUID,
    queue_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    source_url VARCHAR(240) NOT NULL,
    filter_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_queue_hospital
    ON rolecockpit.cockpit_queue (hospital_id, status);

CREATE TABLE IF NOT EXISTS rolecockpit.cockpit_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cockpit_id UUID,
    metric_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    source_url VARCHAR(240) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_metric_hospital
    ON rolecockpit.cockpit_metric (hospital_id, status);

CREATE TABLE IF NOT EXISTS rolecockpit.cockpit_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID,
    cockpit_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_preference_hospital
    ON rolecockpit.cockpit_preference (hospital_id, status);

CREATE TABLE IF NOT EXISTS rolecockpit.role_shortcut (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    shortcut_code VARCHAR(80) NOT NULL,
    label VARCHAR(160) NOT NULL,
    route_path VARCHAR(240) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rolecockpit_shortcut_hospital
    ON rolecockpit.role_shortcut (hospital_id, role_code, status);

INSERT INTO rolecockpit.cockpit_definition
    (hospital_id, role_code, name, subtitle, primary_action_label, primary_action_route, status)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'DOCTOR', 'Doctor Cockpit', 'Today''s rounds, orders and results', 'Open OPD queue', '/opd', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'NURSE', 'Nurse Cockpit', 'Ward tasks, medication and vitals', 'Start shift handover', '/nursing', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'EMERGENCY_PHYSICIAN', 'Emergency Physician Cockpit', 'Triage, resuscitation and admissions', 'Open triage board', '/emergency', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'EMERGENCY_NURSE', 'Emergency Nurse Cockpit', 'Triage queue and bay assignments', 'Open triage queue', '/emergency', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'OT_TECHNICIAN', 'OT Technician Cockpit', 'Theatre schedule and readiness', 'Open theatre board', '/ot', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'PHARMACIST', 'Pharmacist Cockpit', 'Prescription verification and dispensing', 'Open pharmacy counter', '/pharmacy', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'LAB_TECHNICIAN', 'Lab Technician Cockpit', 'Sample collection and result entry', 'Open lab worklist', '/lab', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'RADIOLOGIST', 'Radiologist Cockpit', 'Imaging worklist and reporting', 'Open radiology worklist', '/radiology', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'BILLING_STAFF', 'Billing Staff Cockpit', 'Invoices, payments and claims', 'Open billing queue', '/billing', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'RECEPTIONIST', 'Receptionist Cockpit', 'Registration, appointments and enquiries', 'Register patient', '/registration', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'HOSPITAL_ADMIN', 'Hospital Admin Cockpit', 'Operations, compliance and escalations', 'Open command centre', '/admin', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'PATIENT', 'Patient Cockpit', 'Appointments, reports and payments', 'Book appointment', '/patient-access', 'ACTIVE')
ON CONFLICT (hospital_id, role_code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'rolecockpit', 'read', 'cockpit', 'Read role cockpit definitions, tasks, queues, metrics, preferences and shortcuts'),
    (gen_random_uuid(), 'rolecockpit', 'write', 'cockpit', 'Manage role cockpit tasks, queues, metrics, preferences and shortcuts'),
    (gen_random_uuid(), 'rolecockpit', 'manage', 'definition', 'Create and activate role cockpit definitions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'rolecockpit:read:cockpit'),
        ('SYSTEM_ADMIN', 'rolecockpit:write:cockpit'),
        ('SYSTEM_ADMIN', 'rolecockpit:manage:definition'),
        ('HOSPITAL_ADMIN', 'rolecockpit:read:cockpit'),
        ('HOSPITAL_ADMIN', 'rolecockpit:write:cockpit'),
        ('HOSPITAL_ADMIN', 'rolecockpit:manage:definition'),
        ('RECEPTIONIST', 'rolecockpit:read:cockpit'),
        ('RECEPTIONIST', 'rolecockpit:write:cockpit'),
        ('FRONT_DESK', 'rolecockpit:read:cockpit'),
        ('FRONT_DESK', 'rolecockpit:write:cockpit'),
        ('DOCTOR', 'rolecockpit:read:cockpit'),
        ('NURSE', 'rolecockpit:read:cockpit'),
        ('PHARMACIST', 'rolecockpit:read:cockpit'),
        ('LAB_TECHNICIAN', 'rolecockpit:read:cockpit'),
        ('RADIOLOGIST', 'rolecockpit:read:cockpit'),
        ('BILLING_STAFF', 'rolecockpit:read:cockpit'),
        ('PATIENT', 'rolecockpit:read:cockpit')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
