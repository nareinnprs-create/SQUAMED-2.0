-- V181: HSN/SAC on tariff items and invoice lines, plus the e-invoice IRP submission log.
-- The e-invoice sender runs in sandbox/stub mode until the hospital's IRP credentials are live.
ALTER TABLE billing.tariff_item
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(12);

ALTER TABLE billing.invoice_line
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(12);

CREATE TABLE IF NOT EXISTS billing.e_invoice_submission (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    invoice_id       UUID NOT NULL REFERENCES billing.invoice(id),
    mode             VARCHAR(20) NOT NULL DEFAULT 'sandbox',
    status           VARCHAR(30) NOT NULL,
    irn              VARCHAR(80),
    ack_no           VARCHAR(80),
    request_payload  JSONB NOT NULL,
    response_payload JSONB,
    error_message    VARCHAR(400),
    submitted_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_e_invoice_submission_invoice
    ON billing.e_invoice_submission (invoice_id, submitted_at DESC);
