-- V124: developer webhooks + sandbox provisioning (chunk-08 section 08.01, second slice)
-- A webhook endpoint subscribes an app to catalog event types. Delivery is HMAC-signed, recorded per
-- attempt, and retried a bounded number of times. The sandbox flow reuses the chunk-6 synthetic
-- hospital: a developer gets a seeded hospital without touching production data.
-- Rollback note: additive only - drop the two tables.

CREATE TABLE IF NOT EXISTS ecosystem.webhook_endpoint (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_id          UUID NOT NULL REFERENCES ecosystem.app_registration (id),
    url             VARCHAR(500) NOT NULL,
    signing_secret  VARCHAR(120) NOT NULL,
    event_types     TEXT NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_webhook_endpoint_app ON ecosystem.webhook_endpoint (app_id, status);

CREATE TABLE IF NOT EXISTS ecosystem.webhook_delivery (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    endpoint_id  UUID NOT NULL REFERENCES ecosystem.webhook_endpoint (id) ON DELETE CASCADE,
    event_id     UUID NOT NULL,
    event_type   VARCHAR(120) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts     INTEGER NOT NULL DEFAULT 0,
    last_error   VARCHAR(400),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_webhook_delivery ON ecosystem.webhook_delivery (endpoint_id, event_id);
CREATE INDEX IF NOT EXISTS idx_webhook_delivery_status ON ecosystem.webhook_delivery (status, attempts);
