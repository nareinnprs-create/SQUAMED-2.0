-- V202: lab depth (numeric reference-range bounds for abnormal flags, result status filter index).
-- Rollback note: additive only - drop the two reference-range columns and the index to revert.

ALTER TABLE laboratory.lab_reference_range
    ADD COLUMN IF NOT EXISTS low_value NUMERIC(12,3),
    ADD COLUMN IF NOT EXISTS high_value NUMERIC(12,3);

CREATE INDEX IF NOT EXISTS idx_lab_order_result_status ON laboratory.lab_order (hospital_id, result_status);
