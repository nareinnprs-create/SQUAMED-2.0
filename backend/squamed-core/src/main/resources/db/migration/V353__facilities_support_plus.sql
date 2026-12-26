-- V353: Facilities & Support Services Plus
-- Laundry, engineering work orders, medical gas checks, fire safety drills,
-- gate passes, helpdesk tickets and call centre logs.
CREATE SCHEMA IF NOT EXISTS facilitiesops;

CREATE TABLE IF NOT EXISTS facilitiesops.laundry_batch (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    batch_no VARCHAR(60) NOT NULL,
    linen_type VARCHAR(80) NOT NULL,
    soiled_count INT NOT NULL CHECK (soiled_count >= 0),
    clean_count INT NOT NULL DEFAULT 0 CHECK (clean_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'WASHING', 'READY', 'DISPATCHED')),
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_laundry_hospital
    ON facilitiesops.laundry_batch (hospital_id, status);

CREATE TABLE IF NOT EXISTS facilitiesops.engineering_work_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    asset_or_area VARCHAR(160) NOT NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('ELECTRICAL', 'HVAC', 'MEDICAL_GAS', 'WATER', 'CIVIL')),
    issue TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    assigned_to UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    downtime_minutes INT CHECK (downtime_minutes IS NULL OR downtime_minutes >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_engineering_hospital
    ON facilitiesops.engineering_work_order (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS facilitiesops.medical_gas_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    location VARCHAR(160) NOT NULL,
    gas_type VARCHAR(20) NOT NULL CHECK (gas_type IN ('OXYGEN', 'VACUUM', 'AIR', 'N2O')),
    pressure_bar NUMERIC(8, 2) NOT NULL CHECK (pressure_bar >= 0),
    checked_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'OK' CHECK (status IN ('OK', 'LOW', 'LEAK', 'MAINTENANCE')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_gas_hospital
    ON facilitiesops.medical_gas_check (hospital_id, status, gas_type);

CREATE TABLE IF NOT EXISTS facilitiesops.fire_safety_drill (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    drill_date DATE NOT NULL,
    conducted_by VARCHAR(160),
    evacuation_time_sec INT CHECK (evacuation_time_sec IS NULL OR evacuation_time_sec >= 0),
    participants INT CHECK (participants IS NULL OR participants >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FOLLOW_UP')),
    findings TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_fire_hospital
    ON facilitiesops.fire_safety_drill (hospital_id, status, drill_date);

CREATE TABLE IF NOT EXISTS facilitiesops.gate_pass (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    pass_type VARCHAR(20) NOT NULL CHECK (pass_type IN ('VISITOR', 'ATTENDANT', 'VENDOR', 'VEHICLE')),
    pass_no VARCHAR(60) NOT NULL,
    person_name VARCHAR(160) NOT NULL,
    purpose TEXT,
    valid_from TIMESTAMPTZ NOT NULL DEFAULT now(),
    valid_until TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'ENTERED', 'EXITED', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_gate_hospital
    ON facilitiesops.gate_pass (hospital_id, status, pass_type);

CREATE TABLE IF NOT EXISTS facilitiesops.helpdesk_ticket (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    category VARCHAR(20) NOT NULL CHECK (category IN ('IT', 'EHR', 'BIOMEDICAL', 'FACILITY', 'OTHER')),
    title VARCHAR(200) NOT NULL,
    description TEXT,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ASSIGNED', 'RESOLVED', 'CLOSED')),
    raised_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    assigned_to UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_helpdesk_hospital
    ON facilitiesops.helpdesk_ticket (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS facilitiesops.call_centre_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    caller_phone VARCHAR(30),
    caller_name VARCHAR(160),
    call_type VARCHAR(20) NOT NULL CHECK (call_type IN ('APPOINTMENT', 'QUERY', 'GRIEVANCE', 'EMERGENCY')),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'LOGGED' CHECK (status IN ('LOGGED', 'CONVERTED', 'CLOSED')),
    agent_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    logged_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_facilitiesops_call_hospital
    ON facilitiesops.call_centre_log (hospital_id, status, call_type);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'facilitiesops', 'read', 'case', 'Read laundry, engineering work orders, medical gas checks, fire drills, gate passes, helpdesk tickets and call centre logs'),
    (gen_random_uuid(), 'facilitiesops', 'write', 'case', 'Manage laundry, engineering work orders, medical gas checks, gate passes, helpdesk tickets and call centre logs'),
    (gen_random_uuid(), 'facilitiesops', 'manage', 'fire', 'Manage fire safety drills and fire safety compliance')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'facilitiesops:read:case'),
        ('SYSTEM_ADMIN', 'facilitiesops:write:case'),
        ('SYSTEM_ADMIN', 'facilitiesops:manage:fire'),
        ('HOSPITAL_ADMIN', 'facilitiesops:read:case'),
        ('HOSPITAL_ADMIN', 'facilitiesops:write:case'),
        ('HOSPITAL_ADMIN', 'facilitiesops:manage:fire'),
        ('FACILITIES_OFFICER', 'facilitiesops:read:case'),
        ('FACILITIES_OFFICER', 'facilitiesops:write:case'),
        ('FACILITIES_OFFICER', 'facilitiesops:manage:fire'),
        ('BIOMEDICAL_ENGINEER', 'facilitiesops:read:case'),
        ('BIOMEDICAL_ENGINEER', 'facilitiesops:write:case'),
        ('HOUSEKEEPING_SUPERVISOR', 'facilitiesops:read:case'),
        ('HOUSEKEEPING_SUPERVISOR', 'facilitiesops:write:case'),
        ('RECEPTIONIST', 'facilitiesops:read:case'),
        ('RECEPTIONIST', 'facilitiesops:write:case'),
        ('FRONT_DESK', 'facilitiesops:read:case'),
        ('FRONT_DESK', 'facilitiesops:write:case'),
        ('NURSE', 'facilitiesops:read:case'),
        ('NURSE', 'facilitiesops:write:case'),
        ('DOCTOR', 'facilitiesops:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
