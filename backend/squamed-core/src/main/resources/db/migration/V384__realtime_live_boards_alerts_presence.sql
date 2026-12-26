-- V384: Realtime Live Boards, Alerts & Presence
-- Live boards/columns/items, realtime alerts & escalations, presence sessions,
-- topic subscriptions and realtime event log.
CREATE SCHEMA IF NOT EXISTS realtimeops;

CREATE TABLE IF NOT EXISTS realtimeops.live_board (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    board_code VARCHAR(80) NOT NULL,
    board_name VARCHAR(200) NOT NULL,
    board_type VARCHAR(20) NOT NULL CHECK (board_type IN ('BED', 'ED', 'OT', 'QUEUE', 'PHARMACY', 'ICU')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_live_board_hospital
    ON realtimeops.live_board (hospital_id, status, board_type);

CREATE TABLE IF NOT EXISTS realtimeops.board_column (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    board_id UUID REFERENCES realtimeops.live_board(id),
    column_key VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    position INT NOT NULL DEFAULT 0 CHECK (position >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_board_column_hospital
    ON realtimeops.board_column (hospital_id, board_id, status, position);

CREATE TABLE IF NOT EXISTS realtimeops.board_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    board_id UUID REFERENCES realtimeops.live_board(id),
    column_key VARCHAR(80) NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    reference_ref VARCHAR(120),
    title VARCHAR(200) NOT NULL,
    subtitle VARCHAR(300),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_board_item_hospital
    ON realtimeops.board_item (hospital_id, board_id, column_key, status);
CREATE INDEX IF NOT EXISTS idx_realtimeops_board_item_patient
    ON realtimeops.board_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS realtimeops.realtime_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    board_code VARCHAR(80),
    alert_type VARCHAR(80) NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    message TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'ESCALATED', 'CLOSED')),
    acknowledged_by UUID REFERENCES identity.user(id),
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_realtime_alert_hospital
    ON realtimeops.realtime_alert (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS realtimeops.alert_escalation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    alert_id UUID REFERENCES realtimeops.realtime_alert(id),
    escalate_to_role VARCHAR(80),
    escalate_to_user UUID REFERENCES identity.user(id),
    level INT NOT NULL DEFAULT 1 CHECK (level >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SENT', 'ACKNOWLEDGED')),
    escalated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_alert_escalation_hospital
    ON realtimeops.alert_escalation (hospital_id, status, level);
CREATE INDEX IF NOT EXISTS idx_realtimeops_alert_escalation_alert
    ON realtimeops.alert_escalation (hospital_id, alert_id);

CREATE TABLE IF NOT EXISTS realtimeops.presence_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    module_code VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ONLINE' CHECK (status IN ('ONLINE', 'AWAY', 'OFFLINE')),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_presence_session_hospital
    ON realtimeops.presence_session (hospital_id, status, last_seen_at);

CREATE TABLE IF NOT EXISTS realtimeops.subscription (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id),
    topic VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_subscription_hospital
    ON realtimeops.subscription (hospital_id, status, topic);

CREATE TABLE IF NOT EXISTS realtimeops.realtime_event_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic VARCHAR(160) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'FAILED')),
    published_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_realtimeops_event_log_hospital
    ON realtimeops.realtime_event_log (hospital_id, status, topic, published_at);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'realtimeops', 'read', 'board', 'Read realtime live boards, columns, items, alerts, escalations, presence, subscriptions and events'),
    (gen_random_uuid(), 'realtimeops', 'write', 'board', 'Manage realtime live boards, columns, items, presence, subscriptions and events'),
    (gen_random_uuid(), 'realtimeops', 'manage', 'alert', 'Manage realtime alerts and escalations')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'realtimeops:read:board'),
        ('SYSTEM_ADMIN', 'realtimeops:write:board'),
        ('SYSTEM_ADMIN', 'realtimeops:manage:alert'),
        ('HOSPITAL_ADMIN', 'realtimeops:read:board'),
        ('HOSPITAL_ADMIN', 'realtimeops:write:board'),
        ('HOSPITAL_ADMIN', 'realtimeops:manage:alert'),
        ('RECEPTIONIST', 'realtimeops:read:board'),
        ('RECEPTIONIST', 'realtimeops:write:board'),
        ('FRONT_DESK', 'realtimeops:read:board'),
        ('FRONT_DESK', 'realtimeops:write:board'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimeops:read:board'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimeops:write:board'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimeops:manage:alert'),
        ('DOCTOR', 'realtimeops:read:board'),
        ('DOCTOR', 'realtimeops:manage:alert'),
        ('NURSE', 'realtimeops:read:board'),
        ('NURSE', 'realtimeops:manage:alert'),
        ('DPO', 'realtimeops:read:board')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
