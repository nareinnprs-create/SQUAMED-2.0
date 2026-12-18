-- V191: transfusion reaction resolution trail.
-- Rollback note: additive only - drop the added transfusion_reaction columns.

ALTER TABLE bloodbank.transfusion_reaction
    ADD COLUMN IF NOT EXISTS resolution TEXT,
    ADD COLUMN IF NOT EXISTS resolved_by UUID,
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ;
