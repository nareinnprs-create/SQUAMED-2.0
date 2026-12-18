-- V201: procurement depth (vendor payments, pharmacy link on requisition and receipt lines).
-- Rollback note: additive only - drop ops.vendor_payment and the added line columns to revert.

ALTER TABLE ops.requisition_line
    ADD COLUMN IF NOT EXISTS drug_id UUID;

ALTER TABLE ops.goods_receipt_line
    ADD COLUMN IF NOT EXISTS drug_id UUID,
    ADD COLUMN IF NOT EXISTS batch_number VARCHAR(100),
    ADD COLUMN IF NOT EXISTS expiry_date DATE,
    ADD COLUMN IF NOT EXISTS unit_price NUMERIC(12,2);

CREATE TABLE IF NOT EXISTS ops.vendor_payment (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    vendor_id   UUID NOT NULL,
    po_id       UUID,
    amount_qar  NUMERIC(14,2) NOT NULL,
    method      VARCHAR(30) NOT NULL DEFAULT 'BANK_TRANSFER',
    reference   VARCHAR(120),
    paid_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes       VARCHAR(400),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_vendor_payment_hospital ON ops.vendor_payment (hospital_id, paid_at DESC);
CREATE INDEX IF NOT EXISTS idx_vendor_payment_vendor ON ops.vendor_payment (vendor_id);
