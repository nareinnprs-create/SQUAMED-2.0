-- V126: imaging-AI priority and result ingestion (chunk-08 section 08.07)
-- A dispatch carries the order's priority so a STAT study is handed over first, and the connector can
-- report a finding that the platform stores as an auditable row. The platform does not interpret the
-- image and does not invent a vendor payload: summary + confidence + critical flag is the minimum a
-- radiologist needs to triage.
-- Rollback note: additive only - drop the table and the column.

ALTER TABLE imaging.ai_dispatch
    ADD COLUMN IF NOT EXISTS priority VARCHAR(10) NOT NULL DEFAULT 'routine';

CREATE TABLE IF NOT EXISTS imaging.ai_finding (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    dispatch_id   UUID NOT NULL REFERENCES imaging.ai_dispatch (id) ON DELETE CASCADE,
    rad_order_id  UUID NOT NULL,
    summary       VARCHAR(2000) NOT NULL,
    confidence    NUMERIC(5, 4),
    critical      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_imaging_ai_finding_dispatch ON imaging.ai_finding (dispatch_id, created_at DESC);
