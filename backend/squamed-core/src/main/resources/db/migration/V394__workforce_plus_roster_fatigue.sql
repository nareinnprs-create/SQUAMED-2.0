-- V394: Workforce Plus - Shift Swap, Leave, Overtime, Fatigue & Training Matrix
CREATE SCHEMA IF NOT EXISTS workforceplus;

CREATE TABLE IF NOT EXISTS workforceplus.shift_swap_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    requester_name VARCHAR(160) NOT NULL,
    shift_date DATE NOT NULL,
    shift_code VARCHAR(40) NOT NULL,
    target_staff_name VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_swap_hospital
    ON workforceplus.shift_swap_request (hospital_id, status, shift_date);

CREATE TABLE IF NOT EXISTS workforceplus.leave_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    staff_name VARCHAR(160) NOT NULL,
    leave_type VARCHAR(20) NOT NULL CHECK (leave_type IN ('CASUAL', 'SICK', 'EARNED', 'MATERNITY')),
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CANCELLED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_leave_hospital
    ON workforceplus.leave_request (hospital_id, status, from_date);

CREATE TABLE IF NOT EXISTS workforceplus.overtime_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    staff_name VARCHAR(160) NOT NULL,
    work_date DATE NOT NULL,
    overtime_hours NUMERIC(5, 2) NOT NULL CHECK (overtime_hours >= 0),
    reason VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_overtime_hospital
    ON workforceplus.overtime_record (hospital_id, status, work_date);

CREATE TABLE IF NOT EXISTS workforceplus.fatigue_score (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    staff_name VARCHAR(160) NOT NULL,
    period VARCHAR(40) NOT NULL,
    consecutive_nights INT NOT NULL DEFAULT 0,
    hours_last_7d NUMERIC(6, 2) NOT NULL DEFAULT 0,
    score NUMERIC(5, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OK' CHECK (status IN ('OK', 'WARN', 'HIGH')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_fatigue_hospital
    ON workforceplus.fatigue_score (hospital_id, status, recorded_at);

CREATE TABLE IF NOT EXISTS workforceplus.credential_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    staff_name VARCHAR(160) NOT NULL,
    credential_type VARCHAR(120) NOT NULL,
    expiry_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'EXPIRED')),
    acknowledged_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_credential_hospital
    ON workforceplus.credential_alert (hospital_id, status, expiry_date);

CREATE TABLE IF NOT EXISTS workforceplus.training_matrix (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    role_code VARCHAR(60) NOT NULL,
    course_code VARCHAR(60) NOT NULL,
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_matrix_hospital
    ON workforceplus.training_matrix (hospital_id, role_code, status);

CREATE TABLE IF NOT EXISTS workforceplus.training_compliance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    staff_name VARCHAR(160) NOT NULL,
    course_code VARCHAR(60) NOT NULL,
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'COMPLETED', 'OVERDUE')),
    completed_on DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_compliance_hospital
    ON workforceplus.training_compliance (hospital_id, status, due_date);

CREATE TABLE IF NOT EXISTS workforceplus.roster_forecast (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    ward VARCHAR(120) NOT NULL,
    shift_date DATE NOT NULL,
    shift_code VARCHAR(40) NOT NULL,
    required_staff INT NOT NULL CHECK (required_staff >= 0),
    available_staff INT NOT NULL CHECK (available_staff >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'BALANCED' CHECK (status IN ('BALANCED', 'SHORTAGE', 'SURPLUS')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workforceplus_forecast_hospital
    ON workforceplus.roster_forecast (hospital_id, status, shift_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'workforceplus', 'read', 'case', 'Read workforce shift swaps, leave, overtime, fatigue, credentials, training and roster forecasts'),
    (gen_random_uuid(), 'workforceplus', 'write', 'case', 'Create and update workforce shift swaps, leave, overtime, fatigue, credentials and training compliance'),
    (gen_random_uuid(), 'workforceplus', 'manage', 'roster', 'Manage training matrix and roster forecasts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'workforceplus:read:case'),
        ('SYSTEM_ADMIN', 'workforceplus:write:case'),
        ('SYSTEM_ADMIN', 'workforceplus:manage:roster'),
        ('HOSPITAL_ADMIN', 'workforceplus:read:case'),
        ('HOSPITAL_ADMIN', 'workforceplus:write:case'),
        ('HOSPITAL_ADMIN', 'workforceplus:manage:roster'),
        ('HR_MANAGER', 'workforceplus:read:case'),
        ('HR_MANAGER', 'workforceplus:write:case'),
        ('HR_MANAGER', 'workforceplus:manage:roster'),
        ('NURSE', 'workforceplus:read:case'),
        ('NURSE', 'workforceplus:write:case'),
        ('NURSE', 'workforceplus:manage:roster'),
        ('DOCTOR', 'workforceplus:read:case'),
        ('DOCTOR', 'workforceplus:write:case'),
        ('DOCTOR', 'workforceplus:manage:roster'),
        ('WARD_MANAGER', 'workforceplus:read:case'),
        ('WARD_MANAGER', 'workforceplus:write:case'),
        ('WARD_MANAGER', 'workforceplus:manage:roster')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
