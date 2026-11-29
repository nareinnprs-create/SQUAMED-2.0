-- V127: per-vendor device code maps (chunk-04 section 04.04, second slice)
-- A vendor's OBX codes become data: the hospital maps its monitor's mnemonic to a canonical vital
-- field once, and the gateway uses that map before its built-in LOINC/mnemonic table. A new vendor
-- is a row, not a release.
-- Rollback note: additive only - drop the table.

CREATE TABLE IF NOT EXISTS imaging.device_code_map (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    vendor_code  VARCHAR(60) NOT NULL,
    vital_field  VARCHAR(30) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_device_code_map ON imaging.device_code_map (hospital_id, vendor_code);
