-- V130: OAuth clients (chunk-08 section 08.01)
-- A client registration is the credential pair a third-party backend uses to obtain a short-lived
-- token without holding a long-lived API key. The token it receives IS an api_credential row with an
-- expiry, so it travels the same authentication path as a key - one gate, not two.
-- Rollback note: additive only - drop the table.

CREATE TABLE IF NOT EXISTS ecosystem.oauth_client (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_id             UUID NOT NULL REFERENCES ecosystem.app_registration (id) ON DELETE CASCADE,
    client_id          VARCHAR(60) NOT NULL,
    client_secret_hash VARCHAR(100) NOT NULL,
    redirect_uris      TEXT,
    grant_types        VARCHAR(120) NOT NULL DEFAULT 'client_credentials',
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_oauth_client_id ON ecosystem.oauth_client (client_id);
