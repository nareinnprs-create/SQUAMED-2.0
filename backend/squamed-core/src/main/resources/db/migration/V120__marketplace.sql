-- V120: marketplace listings (chunk-08 section 08.03)
-- A listing moves DRAFT -> IN_REVIEW -> CERTIFIED -> PUBLISHED. Certification needs a passing
-- security gate and, for an AI agent, a passing eval run. Revocation is immediate and cascades to
-- every install and to the linked agent's kill switch - the section's "<1 h" requirement is met by
-- making it one transaction, not a scheduled job.
-- Commercial model (owner decision 2026-11-29): flat listing fee, 0% revenue share.
-- Rollback note: additive only - drop the two tables; delete the two permissions.

CREATE TABLE IF NOT EXISTS ecosystem.marketplace_listing (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code               VARCHAR(80) NOT NULL,
    name               VARCHAR(160) NOT NULL,
    listing_type       VARCHAR(30) NOT NULL,
    developer_id       UUID NOT NULL REFERENCES ecosystem.developer_account (id),
    description        VARCHAR(600),
    listing_version    VARCHAR(20) NOT NULL DEFAULT '1.0.0',
    status             VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    security_gate      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    security_notes     VARCHAR(400),
    certified_at       TIMESTAMPTZ,
    published_at       TIMESTAMPTZ,
    revoked_reason     VARCHAR(300),
    linked_agent_code  VARCHAR(80),
    listing_fee        NUMERIC(10, 2) NOT NULL DEFAULT 0,
    fee_currency       VARCHAR(10) NOT NULL DEFAULT 'USD',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_marketplace_listing_code ON ecosystem.marketplace_listing (code, listing_version);

CREATE TABLE IF NOT EXISTS ecosystem.listing_install (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id    UUID NOT NULL REFERENCES ecosystem.marketplace_listing (id),
    hospital_id   UUID NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    fee_charged   NUMERIC(10, 2) NOT NULL DEFAULT 0,
    fee_currency  VARCHAR(10) NOT NULL DEFAULT 'USD',
    revoked_at    TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_listing_install ON ecosystem.listing_install (listing_id, hospital_id);
CREATE INDEX IF NOT EXISTS idx_listing_install_hospital ON ecosystem.listing_install (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'marketplace', 'read', 'listing', 'Read marketplace listings and installs'),
    (gen_random_uuid(), 'marketplace', 'manage', 'listing', 'Submit, certify, publish, install and revoke listings')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'marketplace'
WHERE r.name IN ('SYSTEM_ADMIN')
ON CONFLICT DO NOTHING;
