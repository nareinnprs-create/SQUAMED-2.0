-- V116: device gateway (chunk-04 section 04.04, standards-based slice)
-- A monitor/ventilator sends ORU^R01 with OBX observations; the gateway records them as a vital
-- sign and keeps the sending application as the source device. Per-vendor code maps and the
-- 24 h / 8-bed device soak need exp:E7 device specs.
-- Rollback note: additive only - drop the column.

ALTER TABLE clinical.vital_sign
    ADD COLUMN IF NOT EXISTS source_device VARCHAR(80);
