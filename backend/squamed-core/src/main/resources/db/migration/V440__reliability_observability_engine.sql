-- V440: Reliability & Observability Engine (SLO alerts, job monitoring, circuit breakers)
CREATE SCHEMA IF NOT EXISTS reliabilityops;

CREATE TABLE IF NOT EXISTS reliabilityops.slo_dashboard (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    slo_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    service_name VARCHAR(120) NOT NULL,
    target_pct NUMERIC(5, 2) NOT NULL CHECK (target_pct >= 0 AND target_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_slo_hospital
    ON reliabilityops.slo_dashboard (hospital_id, status, service_name);
CREATE UNIQUE INDEX IF NOT EXISTS uq_reliabilityops_slo_code
    ON reliabilityops.slo_dashboard (hospital_id, slo_code);

CREATE TABLE IF NOT EXISTS reliabilityops.slo_alert_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    slo_id UUID REFERENCES reliabilityops.slo_dashboard (id),
    rule_name VARCHAR(160) NOT NULL,
    threshold_pct NUMERIC(5, 2) NOT NULL CHECK (threshold_pct >= 0 AND threshold_pct <= 100),
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('INFO', 'WARNING', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_alert_rule_hospital
    ON reliabilityops.slo_alert_rule (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_reliabilityops_alert_rule_slo
    ON reliabilityops.slo_alert_rule (hospital_id, slo_id);

CREATE TABLE IF NOT EXISTS reliabilityops.slo_alert_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_id UUID REFERENCES reliabilityops.slo_alert_rule (id),
    observed_pct NUMERIC(5, 2) NOT NULL CHECK (observed_pct >= 0 AND observed_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED')),
    triggered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    acknowledged_by UUID,
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_alert_event_hospital
    ON reliabilityops.slo_alert_event (hospital_id, status, triggered_at);
CREATE INDEX IF NOT EXISTS idx_reliabilityops_alert_event_rule
    ON reliabilityops.slo_alert_event (hospital_id, rule_id);

CREATE TABLE IF NOT EXISTS reliabilityops.worker_monitor (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    worker_name VARCHAR(160) NOT NULL,
    last_heartbeat_at TIMESTAMPTZ,
    queue_depth INT NOT NULL DEFAULT 0 CHECK (queue_depth >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'HEALTHY' CHECK (status IN ('HEALTHY', 'DEGRADED', 'STOPPED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_worker_hospital
    ON reliabilityops.worker_monitor (hospital_id, status);

CREATE TABLE IF NOT EXISTS reliabilityops.circuit_breaker (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dependency_name VARCHAR(160) NOT NULL,
    failure_threshold INT NOT NULL DEFAULT 5 CHECK (failure_threshold > 0),
    state VARCHAR(20) NOT NULL DEFAULT 'CLOSED' CHECK (state IN ('CLOSED', 'OPEN', 'HALF_OPEN')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_breaker_hospital
    ON reliabilityops.circuit_breaker (hospital_id, state, status);

CREATE TABLE IF NOT EXISTS reliabilityops.backup_dr_automation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    job_name VARCHAR(160) NOT NULL,
    schedule_cron VARCHAR(80),
    last_run_status VARCHAR(20),
    last_run_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_backup_hospital
    ON reliabilityops.backup_dr_automation (hospital_id, status);

CREATE TABLE IF NOT EXISTS reliabilityops.load_chaos_script (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    script_name VARCHAR(160) NOT NULL,
    script_type VARCHAR(20) NOT NULL CHECK (script_type IN ('LOAD', 'SOAK', 'CHAOS', 'DR')),
    status VARCHAR(20) NOT NULL DEFAULT 'READY' CHECK (status IN ('READY', 'RUNNING', 'PASSED', 'FAILED')),
    last_run_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_script_hospital
    ON reliabilityops.load_chaos_script (hospital_id, script_type, status);

CREATE TABLE IF NOT EXISTS reliabilityops.oncall_contact (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    role_code VARCHAR(60) NOT NULL,
    contact_name VARCHAR(160) NOT NULL,
    channel VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_reliabilityops_oncall_hospital
    ON reliabilityops.oncall_contact (hospital_id, status, role_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'reliabilityops', 'read', 'reliability', 'Read SLOs, alert rules/events, workers, circuit breakers, backup automation, scripts and on-call contacts'),
    (gen_random_uuid(), 'reliabilityops', 'write', 'reliability', 'Manage reliability SLOs, workers, circuit breakers, backup automation, scripts and on-call contacts'),
    (gen_random_uuid(), 'reliabilityops', 'manage', 'alert', 'Manage reliability alert rules and alert events')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'reliabilityops:read:reliability'),
        ('SYSTEM_ADMIN', 'reliabilityops:write:reliability'),
        ('SYSTEM_ADMIN', 'reliabilityops:manage:alert'),
        ('HOSPITAL_ADMIN', 'reliabilityops:read:reliability'),
        ('HOSPITAL_ADMIN', 'reliabilityops:write:reliability'),
        ('HOSPITAL_ADMIN', 'reliabilityops:manage:alert'),
        ('IT_ADMIN', 'reliabilityops:read:reliability'),
        ('IT_ADMIN', 'reliabilityops:write:reliability'),
        ('IT_ADMIN', 'reliabilityops:manage:alert'),
        ('DPO', 'reliabilityops:read:reliability'),
        ('DPO', 'reliabilityops:write:reliability'),
        ('DPO', 'reliabilityops:manage:alert')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
