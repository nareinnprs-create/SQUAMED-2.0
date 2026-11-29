-- V128: certification pipeline (chunk-08 sections 08.01 / 08.03)
-- A listing cannot be published on a security gate alone: it needs a certification record covering
-- the checklist the marketplace promises. The results are stored per listing version, so a v2 has to
-- be certified on its own merits rather than inheriting v1's certificate.
-- Rollback note: additive only - drop the table.

CREATE TABLE IF NOT EXISTS ecosystem.certification (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id     UUID NOT NULL REFERENCES ecosystem.marketplace_listing (id) ON DELETE CASCADE,
    listing_version VARCHAR(20) NOT NULL,
    results        TEXT NOT NULL,
    status         VARCHAR(20) NOT NULL,
    notes          VARCHAR(600),
    certified_by   UUID,
    certified_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_certification_listing_version ON ecosystem.certification (listing_id, listing_version);
