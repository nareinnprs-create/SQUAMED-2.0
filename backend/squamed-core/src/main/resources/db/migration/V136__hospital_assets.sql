-- 01.10: a hospital's own assets. The brand payload could carry identity text only because there was
-- nowhere to put a logo. One row per (hospital, kind); the bytes live here because a logo is small and
-- must be served with the same transaction and tenancy as the hospital it belongs to.
CREATE TABLE IF NOT EXISTS hospital_config.hospital_asset (
  id UUID PRIMARY KEY,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by UUID,
  updated_by UUID,
  version BIGINT NOT NULL DEFAULT 0,
  hospital_id UUID NOT NULL,
  kind VARCHAR(30) NOT NULL,
  content_type VARCHAR(60) NOT NULL,
  size_bytes INTEGER NOT NULL,
  checksum VARCHAR(64) NOT NULL,
  bytes BYTEA NOT NULL,
  CONSTRAINT uq_hospital_asset_kind UNIQUE (hospital_id, kind)
);
