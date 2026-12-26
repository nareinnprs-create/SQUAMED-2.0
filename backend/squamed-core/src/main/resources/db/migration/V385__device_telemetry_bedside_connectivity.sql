-- V385: Device Telemetry & Bedside Connectivity
-- Device registry, telemetry stream, alarms, commands, vendor mappings, bedside observations and maintenance.
CREATE SCHEMA IF NOT EXISTS deviceops;

CREATE TABLE IF NOT EXISTS deviceops.device_registry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_code VARCHAR(80) NOT NULL,
    device_name VARCHAR(160) NOT NULL,
    device_type VARCHAR(20) NOT NULL CHECK (device_type IN ('VENTILATOR', 'PUMP', 'MONITOR', 'OXYGEN', 'ANALYZER')),
    location VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ONLINE' CHECK (status IN ('ONLINE', 'OFFLINE', 'MAINTENANCE', 'ALARM')),
    last_seen_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_device_hospital
    ON deviceops.device_registry (hospital_id, status, device_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_deviceops_device_code
    ON deviceops.device_registry (hospital_id, device_code);

CREATE TABLE IF NOT EXISTS deviceops.device_telemetry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    metric_name VARCHAR(120) NOT NULL,
    metric_value NUMERIC(12, 3) NOT NULL,
    unit VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'FLAGGED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_telemetry_hospital
    ON deviceops.device_telemetry (hospital_id, status, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_deviceops_telemetry_device
    ON deviceops.device_telemetry (hospital_id, device_id);
CREATE INDEX IF NOT EXISTS idx_deviceops_telemetry_patient
    ON deviceops.device_telemetry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS deviceops.device_alarm (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    alarm_code VARCHAR(60) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    message TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ACKNOWLEDGED', 'CLEARED')),
    acknowledged_by UUID,
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_alarm_hospital
    ON deviceops.device_alarm (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_deviceops_alarm_device
    ON deviceops.device_alarm (hospital_id, device_id);
CREATE INDEX IF NOT EXISTS idx_deviceops_alarm_patient
    ON deviceops.device_alarm (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS deviceops.device_command (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    command_type VARCHAR(80) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'ACKNOWLEDGED', 'FAILED')),
    issued_by UUID,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_command_hospital
    ON deviceops.device_command (hospital_id, status, issued_at DESC);
CREATE INDEX IF NOT EXISTS idx_deviceops_command_device
    ON deviceops.device_command (hospital_id, device_id);

CREATE TABLE IF NOT EXISTS deviceops.device_mapping (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    vendor_code VARCHAR(80) NOT NULL,
    internal_code VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_mapping_hospital
    ON deviceops.device_mapping (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_deviceops_mapping_device
    ON deviceops.device_mapping (hospital_id, device_id);

CREATE TABLE IF NOT EXISTS deviceops.bedside_observation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    observation_type VARCHAR(20) NOT NULL CHECK (observation_type IN ('VITALS', 'INFUSION', 'VENTILATOR', 'GLUCOSE')),
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_bedside_hospital
    ON deviceops.bedside_observation (hospital_id, status, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_deviceops_bedside_patient
    ON deviceops.bedside_observation (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_deviceops_bedside_device
    ON deviceops.bedside_observation (hospital_id, device_id);

CREATE TABLE IF NOT EXISTS deviceops.device_maintenance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    device_id UUID REFERENCES deviceops.device_registry(id) ON DELETE SET NULL,
    maintenance_type VARCHAR(20) NOT NULL CHECK (maintenance_type IN ('PM', 'CALIBRATION', 'REPAIR')),
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'OVERDUE')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deviceops_maintenance_hospital
    ON deviceops.device_maintenance (hospital_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_deviceops_maintenance_device
    ON deviceops.device_maintenance (hospital_id, device_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'deviceops', 'read', 'device', 'Read device registry, telemetry, alarms, commands, mappings, bedside observations and maintenance'),
    (gen_random_uuid(), 'deviceops', 'write', 'device', 'Manage device registry, telemetry, commands, mappings, bedside observations and maintenance'),
    (gen_random_uuid(), 'deviceops', 'manage', 'alarm', 'Create, acknowledge and clear device alarms')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'deviceops:read:device'),
        ('SYSTEM_ADMIN', 'deviceops:write:device'),
        ('SYSTEM_ADMIN', 'deviceops:manage:alarm'),
        ('HOSPITAL_ADMIN', 'deviceops:read:device'),
        ('HOSPITAL_ADMIN', 'deviceops:write:device'),
        ('HOSPITAL_ADMIN', 'deviceops:manage:alarm'),
        ('BIOMEDICAL_ENGINEER', 'deviceops:read:device'),
        ('BIOMEDICAL_ENGINEER', 'deviceops:write:device'),
        ('BIOMEDICAL_ENGINEER', 'deviceops:manage:alarm'),
        ('DOCTOR', 'deviceops:read:device'),
        ('DOCTOR', 'deviceops:write:device'),
        ('DOCTOR', 'deviceops:manage:alarm'),
        ('NURSE', 'deviceops:read:device'),
        ('NURSE', 'deviceops:write:device'),
        ('NURSE', 'deviceops:manage:alarm'),
        ('ICU_MANAGER', 'deviceops:read:device'),
        ('ICU_MANAGER', 'deviceops:write:device'),
        ('ICU_MANAGER', 'deviceops:manage:alarm')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
