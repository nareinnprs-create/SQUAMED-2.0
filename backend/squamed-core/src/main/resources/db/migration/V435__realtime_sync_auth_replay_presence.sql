-- V435: Realtime Sync - authenticated WS tokens, subscriptions, sessions, presence, replay and DLQ
CREATE SCHEMA IF NOT EXISTS realtimesync;

CREATE TABLE IF NOT EXISTS realtimesync.ws_token (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    token_ref VARCHAR(120) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_token_hospital
    ON realtimesync.ws_token (hospital_id, status, expires_at);
CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_token_user
    ON realtimesync.ws_token (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS realtimesync.ws_subscription (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    topic VARCHAR(160) NOT NULL,
    filter_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_subscription_hospital
    ON realtimesync.ws_subscription (hospital_id, status, topic);
CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_subscription_user
    ON realtimesync.ws_subscription (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS realtimesync.ws_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    connection_ref VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONNECTED' CHECK (status IN ('CONNECTED', 'DISCONNECTED')),
    connected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    disconnected_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_session_hospital
    ON realtimesync.ws_session (hospital_id, status, connected_at DESC);
CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_session_user
    ON realtimesync.ws_session (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS realtimesync.ws_presence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ONLINE' CHECK (status IN ('ONLINE', 'AWAY', 'OFFLINE')),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_presence_hospital
    ON realtimesync.ws_presence (hospital_id, status, last_seen_at DESC);
CREATE INDEX IF NOT EXISTS idx_realtimesync_ws_presence_user
    ON realtimesync.ws_presence (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS realtimesync.replay_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    user_id UUID REFERENCES identity.user (id) ON DELETE SET NULL,
    topic VARCHAR(160) NOT NULL,
    from_cursor VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_replay_request_hospital
    ON realtimesync.replay_request (hospital_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_realtimesync_replay_request_user
    ON realtimesync.replay_request (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS realtimesync.replay_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    replay_id UUID REFERENCES realtimesync.replay_request (id) ON DELETE SET NULL,
    event_type VARCHAR(160) NOT NULL,
    payload TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DELIVERED' CHECK (status IN ('DELIVERED', 'FAILED')),
    delivered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_replay_event_hospital
    ON realtimesync.replay_event (hospital_id, status, delivered_at DESC);
CREATE INDEX IF NOT EXISTS idx_realtimesync_replay_event_replay
    ON realtimesync.replay_event (hospital_id, replay_id);

CREATE TABLE IF NOT EXISTS realtimesync.dlq_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    topic VARCHAR(160) NOT NULL,
    payload TEXT,
    error TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RETRIED', 'RESOLVED')),
    retried_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_realtimesync_dlq_entry_hospital
    ON realtimesync.dlq_entry (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_realtimesync_dlq_entry_topic
    ON realtimesync.dlq_entry (hospital_id, topic);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'realtimesync', 'read', 'sync', 'Read realtime sync WS tokens, subscriptions, sessions, presence, replays and DLQ'),
    (gen_random_uuid(), 'realtimesync', 'write', 'sync', 'Manage realtime sync WS tokens, subscriptions, sessions, presence, replays and DLQ'),
    (gen_random_uuid(), 'realtimesync', 'manage', 'replay', 'Manage realtime sync replay requests and replay events')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'realtimesync:read:sync'),
        ('SYSTEM_ADMIN', 'realtimesync:write:sync'),
        ('SYSTEM_ADMIN', 'realtimesync:manage:replay'),
        ('HOSPITAL_ADMIN', 'realtimesync:read:sync'),
        ('HOSPITAL_ADMIN', 'realtimesync:write:sync'),
        ('HOSPITAL_ADMIN', 'realtimesync:manage:replay'),
        ('RECEPTIONIST', 'realtimesync:read:sync'),
        ('RECEPTIONIST', 'realtimesync:write:sync'),
        ('RECEPTIONIST', 'realtimesync:manage:replay'),
        ('FRONT_DESK', 'realtimesync:read:sync'),
        ('FRONT_DESK', 'realtimesync:write:sync'),
        ('FRONT_DESK', 'realtimesync:manage:replay'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimesync:read:sync'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimesync:write:sync'),
        ('PATIENT_EXPERIENCE_OFFICER', 'realtimesync:manage:replay'),
        ('DOCTOR', 'realtimesync:read:sync'),
        ('DOCTOR', 'realtimesync:write:sync'),
        ('DOCTOR', 'realtimesync:manage:replay'),
        ('NURSE', 'realtimesync:read:sync'),
        ('NURSE', 'realtimesync:write:sync'),
        ('NURSE', 'realtimesync:manage:replay'),
        ('DPO', 'realtimesync:read:sync'),
        ('DPO', 'realtimesync:write:sync'),
        ('DPO', 'realtimesync:manage:replay')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
