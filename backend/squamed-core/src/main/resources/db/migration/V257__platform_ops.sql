-- V257: Platform operations (G10, M28, H5, H6, H7, E10, E14).
-- Observability, tenant onboarding/flags/metering, security controls, HA/DR records,
-- commercial/support readiness, developer API keys and ops automation.
-- Rollback note: additive only - drop schema platform_ops cascade and the seeded permissions.

CREATE SCHEMA IF NOT EXISTS platform_ops;

CREATE TABLE IF NOT EXISTS platform_ops.ops_alert_rule (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    code            VARCHAR(80) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    metric          VARCHAR(160) NOT NULL,
    comparison      VARCHAR(8) NOT NULL DEFAULT 'GT',
    threshold       NUMERIC(14, 4) NOT NULL DEFAULT 0,
    window_minutes  INTEGER NOT NULL DEFAULT 5,
    severity        VARCHAR(20) NOT NULL DEFAULT 'WARNING',
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_alert_rule_code ON platform_ops.ops_alert_rule (code);

CREATE TABLE IF NOT EXISTS platform_ops.ops_slo (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID,
    service               VARCHAR(80) NOT NULL,
    indicator             VARCHAR(160) NOT NULL,
    target_percent        NUMERIC(6, 3) NOT NULL DEFAULT 99.900,
    window_days           INTEGER NOT NULL DEFAULT 30,
    error_budget_minutes  INTEGER NOT NULL DEFAULT 43,
    enabled               BOOLEAN NOT NULL DEFAULT TRUE,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_error_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    source       VARCHAR(80) NOT NULL,
    severity     VARCHAR(20) NOT NULL DEFAULT 'ERROR',
    message      TEXT NOT NULL,
    fingerprint  VARCHAR(160),
    stack_trace  TEXT,
    context      TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    occurred_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_error_event_fingerprint ON platform_ops.ops_error_event (fingerprint);

CREATE TABLE IF NOT EXISTS platform_ops.ops_release (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID,
    release_version   VARCHAR(80) NOT NULL,
    environment       VARCHAR(40) NOT NULL DEFAULT 'production',
    status            VARCHAR(20) NOT NULL DEFAULT 'DEPLOYED',
    commit_sha        VARCHAR(80),
    deployed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    canary_percent    INTEGER NOT NULL DEFAULT 0,
    rollback_version  VARCHAR(80),
    rollback_at       TIMESTAMPTZ,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_tenant_onboarding (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    tenant_name     VARCHAR(200) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    current_step    VARCHAR(120),
    checklist       TEXT,
    owner           VARCHAR(160),
    go_live_date    DATE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_onboarding_hospital ON platform_ops.ops_tenant_onboarding (hospital_id);

CREATE TABLE IF NOT EXISTS platform_ops.ops_feature_flag (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID,
    flag_key         VARCHAR(120) NOT NULL,
    name             VARCHAR(200) NOT NULL,
    description      TEXT,
    enabled          BOOLEAN NOT NULL DEFAULT FALSE,
    rollout_percent  INTEGER NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_feature_flag_key ON platform_ops.ops_feature_flag (flag_key);

CREATE TABLE IF NOT EXISTS platform_ops.ops_usage_meter (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    metric_key    VARCHAR(120) NOT NULL,
    quantity      NUMERIC(18, 4) NOT NULL DEFAULT 0,
    unit          VARCHAR(40) NOT NULL DEFAULT 'count',
    period_start  DATE NOT NULL,
    period_end    DATE NOT NULL,
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_usage_meter_lookup ON platform_ops.ops_usage_meter (hospital_id, metric_key, period_start);

CREATE TABLE IF NOT EXISTS platform_ops.ops_subscription_record (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    plan_code     VARCHAR(60) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    billing_cycle VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    currency      VARCHAR(8) NOT NULL DEFAULT 'INR',
    started_at    DATE NOT NULL,
    renews_at     DATE,
    cancelled_at  DATE,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_data_request (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    request_type  VARCHAR(20) NOT NULL,
    subject_type  VARCHAR(60) NOT NULL,
    subject_ref   VARCHAR(160) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    reason        TEXT,
    requested_by  UUID,
    due_at        TIMESTAMPTZ,
    completed_at  TIMESTAMPTZ,
    resolution    TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_break_glass_request (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    requester_id   UUID NOT NULL,
    approver_id    UUID,
    reason         TEXT NOT NULL,
    scope          VARCHAR(400) NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_at    TIMESTAMPTZ,
    expires_at     TIMESTAMPTZ,
    revoked_at     TIMESTAMPTZ,
    decision_note  TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_kms_rotation (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID,
    key_alias         VARCHAR(160) NOT NULL,
    provider          VARCHAR(60) NOT NULL DEFAULT 'LOCAL_KMS',
    key_version       INTEGER NOT NULL DEFAULT 1,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    rotated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    next_rotation_at  TIMESTAMPTZ,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_dr_config (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    rto_minutes     INTEGER NOT NULL DEFAULT 60,
    rpo_minutes     INTEGER NOT NULL DEFAULT 15,
    primary_region  VARCHAR(80),
    dr_region       VARCHAR(80),
    backup_cron     VARCHAR(80) NOT NULL DEFAULT '0 0 2 * * *',
    backup_type     VARCHAR(20) NOT NULL DEFAULT 'FULL',
    retention_days  INTEGER NOT NULL DEFAULT 30,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    next_run_at     TIMESTAMPTZ,
    last_drill_at   TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_backup_drill (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID,
    backup_type            VARCHAR(20) NOT NULL DEFAULT 'FULL',
    backup_at              TIMESTAMPTZ NOT NULL,
    restore_started_at     TIMESTAMPTZ,
    restore_completed_at   TIMESTAMPTZ,
    rto_minutes            INTEGER,
    rpo_minutes            INTEGER,
    status                 VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verified_by            UUID,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_checklist_item (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID,
    checklist_type    VARCHAR(30) NOT NULL,
    item_key          VARCHAR(80) NOT NULL,
    title             VARCHAR(200) NOT NULL,
    description       TEXT,
    owner             VARCHAR(160),
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    sort_order        INTEGER NOT NULL DEFAULT 0,
    due_date          DATE,
    completed_at      TIMESTAMPTZ,
    last_checked_at   TIMESTAMPTZ,
    notes             TEXT,
    category          VARCHAR(40),
    target_rps        INTEGER,
    duration_minutes  INTEGER,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ops_checklist_type ON platform_ops.ops_checklist_item (checklist_type, hospital_id);

CREATE TABLE IF NOT EXISTS platform_ops.ops_support_ticket (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    ticket_ref            VARCHAR(40) NOT NULL,
    subject               VARCHAR(240) NOT NULL,
    description           TEXT,
    priority              VARCHAR(8) NOT NULL DEFAULT 'P3',
    status                VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    category              VARCHAR(60),
    requester_id          UUID,
    assigned_to           UUID,
    sla_response_due_at   TIMESTAMPTZ,
    sla_resolve_due_at    TIMESTAMPTZ,
    first_response_at     TIMESTAMPTZ,
    resolved_at           TIMESTAMPTZ,
    resolution            TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_sandbox_config (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    name            VARCHAR(160) NOT NULL,
    base_url        VARCHAR(400),
    api_key_prefix  VARCHAR(40),
    data_reset_cron VARCHAR(80),
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_partner (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID,
    name               VARCHAR(200) NOT NULL,
    contact_email      VARCHAR(200),
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    tier               VARCHAR(40),
    onboarding_status  VARCHAR(30) NOT NULL DEFAULT 'STARTED',
    region             VARCHAR(80),
    portal_url         VARCHAR(400),
    notes              TEXT,
    onboarded_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_marketplace_billing (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID,
    partner_id          UUID,
    listing_code        VARCHAR(100) NOT NULL,
    period_start        DATE NOT NULL,
    period_end          DATE NOT NULL,
    gross_amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    rev_share_percent   NUMERIC(6, 2) NOT NULL DEFAULT 20,
    platform_fee        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    net_payout          NUMERIC(14, 2) NOT NULL DEFAULT 0,
    currency            VARCHAR(8) NOT NULL DEFAULT 'USD',
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    invoice_ref         VARCHAR(100),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_dev_api_key (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    developer_name  VARCHAR(160) NOT NULL,
    key_name        VARCHAR(160) NOT NULL,
    key_prefix      VARCHAR(40) NOT NULL,
    secret_hash     VARCHAR(128) NOT NULL,
    scopes          TEXT NOT NULL,
    environment     VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at      TIMESTAMPTZ,
    last_used_at    TIMESTAMPTZ,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_api_version (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    api_version  VARCHAR(40) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'CURRENT',
    released_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sunset_at    TIMESTAMPTZ,
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_listing_version (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID,
    listing_code           VARCHAR(100) NOT NULL,
    listing_version        VARCHAR(40) NOT NULL,
    status                 VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    changelog              TEXT,
    released_at            TIMESTAMPTZ,
    security_gate_passed   BOOLEAN NOT NULL DEFAULT FALSE,
    sandbox_key_prefix     VARCHAR(40),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_alert_runbook (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID,
    alert_code          VARCHAR(80) NOT NULL,
    title               VARCHAR(200) NOT NULL,
    steps               TEXT NOT NULL,
    owner               VARCHAR(160),
    escalation_contact  VARCHAR(200),
    last_reviewed_at    TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS platform_ops.ops_cost_record (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID,
    category      VARCHAR(40) NOT NULL,
    provider      VARCHAR(100),
    period_start  DATE NOT NULL,
    period_end    DATE NOT NULL,
    amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    currency      VARCHAR(8) NOT NULL DEFAULT 'USD',
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

-- Default failover checklist (platform-wide, visible to every tenant).
WITH seeds(item_key, title, description, sort_order) AS (
    VALUES
        ('DECLARE_INCIDENT', 'Declare DR incident and page on-call', 'Confirm primary region failure and notify incident commander.', 1),
        ('FREEZE_WRITES', 'Freeze writes / activate degraded mode', 'Put the hospital into degraded mode so clinical appends queue safely.', 2),
        ('PROMOTE_REPLICA', 'Promote standby database', 'Promote read replica in the DR region and repoint application connections.', 3),
        ('RESTORE_OBJECTS', 'Verify object storage availability', 'Confirm document/backup buckets are reachable in the DR region.', 4),
        ('VERIFY_CLINICAL', 'Verify clinical write path', 'Smoke test registration, orders and audit chain in DR.', 5),
        ('COMMUNICATE', 'Notify hospitals and support', 'Publish status update and open a support bridge.', 6)
)
INSERT INTO platform_ops.ops_checklist_item (hospital_id, checklist_type, item_key, title, description, status, sort_order)
SELECT NULL, 'FAILOVER', s.item_key, s.title, s.description, 'PENDING', s.sort_order
FROM seeds s
WHERE NOT EXISTS (
    SELECT 1 FROM platform_ops.ops_checklist_item c
    WHERE c.hospital_id IS NULL AND c.checklist_type = 'FAILOVER' AND c.item_key = s.item_key
);

-- Default load/chaos checklist (platform-wide).
WITH seeds(item_key, title, description, sort_order, category, target_rps, duration_minutes) AS (
    VALUES
        ('LOAD_OPD', 'OPD registration load test', 'Sustained registration and encounter throughput at peak load.', 1, 'LOAD', 200, 30),
        ('LOAD_EMAR', 'eMAR burst load test', 'Concurrent medication administration writes during shift change.', 2, 'LOAD', 100, 20),
        ('CHAOS_DB_FAILOVER', 'Database failover chaos', 'Kill primary database and verify failover within RTO.', 3, 'CHAOS', NULL, 15),
        ('CHAOS_REDIS', 'Redis outage chaos', 'Drop Redis and confirm permission cache fallback and degraded auth.', 4, 'CHAOS', NULL, 10),
        ('CHAOS_KAFKA', 'Kafka broker pause', 'Pause broker and verify event buffering and replay.', 5, 'CHAOS', NULL, 15)
)
INSERT INTO platform_ops.ops_checklist_item (hospital_id, checklist_type, item_key, title, description, status, sort_order, category, target_rps, duration_minutes)
SELECT NULL, 'LOAD_CHAOS', s.item_key, s.title, s.description, 'PENDING', s.sort_order, s.category, s.target_rps, s.duration_minutes
FROM seeds s
WHERE NOT EXISTS (
    SELECT 1 FROM platform_ops.ops_checklist_item c
    WHERE c.hospital_id IS NULL AND c.checklist_type = 'LOAD_CHAOS' AND c.item_key = s.item_key
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'platform-ops', 'read',   'observability', 'Read SLOs, alert rules, error events, releases and trace metrics'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'observability', 'Manage SLOs, alert rules, error events and release metadata'),
    (gen_random_uuid(), 'platform-ops', 'read',   'onboarding',    'Read tenant onboarding, feature flags, usage, subscriptions and data requests'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'onboarding',    'Manage tenant onboarding, feature flags, usage, subscriptions and data requests'),
    (gen_random_uuid(), 'platform-ops', 'read',   'security',      'Read break-glass requests, KMS rotations, WORM and tenant-isolation checks'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'security',      'Request/revoke break-glass access, record KMS rotations and run security checks'),
    (gen_random_uuid(), 'platform-ops', 'approve','security',      'Approve or reject break-glass access requests'),
    (gen_random_uuid(), 'platform-ops', 'read',   'reliability',   'Read DR config, backup/restore drills, failover checklist and queue state'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'reliability',   'Manage DR config, backup/restore drills, failover checklist and queue retries'),
    (gen_random_uuid(), 'platform-ops', 'read',   'commercial',    'Read support tickets, training, sandbox config, partners and marketplace billing'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'commercial',    'Manage support tickets, training, sandbox config, partners and marketplace billing'),
    (gen_random_uuid(), 'platform-ops', 'read',   'developer',     'Read developer API keys, API versions, listing versions and docs metadata'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'developer',     'Manage developer API keys, API versions, listing versions and docs metadata'),
    (gen_random_uuid(), 'platform-ops', 'read',   'automation',    'Read alert runbooks, cost records and load/chaos checklist'),
    (gen_random_uuid(), 'platform-ops', 'manage', 'automation',    'Manage alert runbooks, cost records and load/chaos checklist')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'platform-ops'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'platform-ops' AND p.action = 'read'
WHERE r.name = 'READ_ONLY_VIEWER'
ON CONFLICT DO NOTHING;
