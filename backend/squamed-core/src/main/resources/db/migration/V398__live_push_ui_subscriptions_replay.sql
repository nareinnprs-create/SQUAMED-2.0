-- V398: Live Push UI - WebSocket subscriptions, reconnect, backfill
CREATE SCHEMA IF NOT EXISTS livepush;

CREATE TABLE IF NOT EXISTS livepush.push_topic (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic_code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_livepush_push_topic UNIQUE (hospital_id, topic_code)
);

CREATE INDEX IF NOT EXISTS idx_livepush_push_topic_hospital
    ON livepush.push_topic (hospital_id, status);

CREATE TABLE IF NOT EXISTS livepush.push_subscription (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    topic_code VARCHAR(80) NOT NULL,
    filter_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_livepush_subscription_topic FOREIGN KEY (hospital_id, topic_code)
        REFERENCES livepush.push_topic (hospital_id, topic_code) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_livepush_push_subscription_hospital
    ON livepush.push_subscription (hospital_id, status, topic_code);
CREATE INDEX IF NOT EXISTS idx_livepush_push_subscription_user
    ON livepush.push_subscription (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS livepush.push_delivery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic_code VARCHAR(80) NOT NULL,
    event_id VARCHAR(120),
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'DELIVERED', 'ACKNOWLEDGED', 'FAILED')),
    delivered_at TIMESTAMPTZ,
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_livepush_delivery_topic FOREIGN KEY (hospital_id, topic_code)
        REFERENCES livepush.push_topic (hospital_id, topic_code) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_livepush_push_delivery_hospital
    ON livepush.push_delivery (hospital_id, status, topic_code);
CREATE INDEX IF NOT EXISTS idx_livepush_push_delivery_event
    ON livepush.push_delivery (hospital_id, event_id);

CREATE TABLE IF NOT EXISTS livepush.push_cursor (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    topic_code VARCHAR(80) NOT NULL,
    cursor_ref VARCHAR(160),
    last_event_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_livepush_cursor_topic FOREIGN KEY (hospital_id, topic_code)
        REFERENCES livepush.push_topic (hospital_id, topic_code) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_livepush_push_cursor_hospital
    ON livepush.push_cursor (hospital_id, status, topic_code);
CREATE INDEX IF NOT EXISTS idx_livepush_push_cursor_user
    ON livepush.push_cursor (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS livepush.reconnect_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    connection_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'CONNECTED' CHECK (status IN ('CONNECTED', 'DISCONNECTED', 'RECONNECTED')),
    connected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    disconnected_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_livepush_reconnect_session_hospital
    ON livepush.reconnect_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_livepush_reconnect_session_user
    ON livepush.reconnect_session (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS livepush.push_alert_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(80) NOT NULL,
    topic_code VARCHAR(80) NOT NULL,
    condition_summary TEXT,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_livepush_alert_rule_topic FOREIGN KEY (hospital_id, topic_code)
        REFERENCES livepush.push_topic (hospital_id, topic_code) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_livepush_alert_rule_hospital
    ON livepush.push_alert_rule (hospital_id, status, severity);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'livepush', 'read', 'push', 'Read live push topics, subscriptions, deliveries, cursors, reconnect sessions and alert rules'),
    (gen_random_uuid(), 'livepush', 'write', 'push', 'Manage live push subscriptions, deliveries, cursors, reconnect sessions and alert rules'),
    (gen_random_uuid(), 'livepush', 'manage', 'topic', 'Create and manage live push topics')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'livepush:read:push'),
        ('SYSTEM_ADMIN', 'livepush:write:push'),
        ('SYSTEM_ADMIN', 'livepush:manage:topic'),
        ('HOSPITAL_ADMIN', 'livepush:read:push'),
        ('HOSPITAL_ADMIN', 'livepush:write:push'),
        ('HOSPITAL_ADMIN', 'livepush:manage:topic'),
        ('RECEPTIONIST', 'livepush:read:push'),
        ('RECEPTIONIST', 'livepush:write:push'),
        ('FRONT_DESK', 'livepush:read:push'),
        ('FRONT_DESK', 'livepush:write:push'),
        ('PATIENT_EXPERIENCE_OFFICER', 'livepush:read:push'),
        ('PATIENT_EXPERIENCE_OFFICER', 'livepush:write:push'),
        ('DOCTOR', 'livepush:read:push'),
        ('DOCTOR', 'livepush:write:push'),
        ('NURSE', 'livepush:read:push'),
        ('NURSE', 'livepush:write:push'),
        ('DPO', 'livepush:read:push'),
        ('DPO', 'livepush:write:push')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
