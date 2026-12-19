-- V276: GST-compliant purchase invoice matching/ITC, rate-contract enforcement, tender award
-- automation, vendor portal and scorecard automation, plus bin-level stock transfer rebalancing.
-- Additive and idempotent. Rollback note: drop the new ops tables/columns to revert.

-- ---------------- GST fields on vendor invoice ----------------
ALTER TABLE ops.vendor_invoice
    ADD COLUMN IF NOT EXISTS supplier_gstin VARCHAR(20),
    ADD COLUMN IF NOT EXISTS place_of_supply VARCHAR(60),
    ADD COLUMN IF NOT EXISTS invoice_type VARCHAR(30) NOT NULL DEFAULT 'GST',
    ADD COLUMN IF NOT EXISTS cgst_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS sgst_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS igst_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS cess_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS tds_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS reverse_charge BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS itc_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS itc_claimed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS itc_claim_period VARCHAR(10),
    ADD COLUMN IF NOT EXISTS irn VARCHAR(80),
    ADD COLUMN IF NOT EXISTS eway_bill_no VARCHAR(40),
    ADD COLUMN IF NOT EXISTS due_date DATE,
    ADD COLUMN IF NOT EXISTS credit_days INTEGER,
    ADD COLUMN IF NOT EXISTS gst_match_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS gst_mismatch_reason VARCHAR(600);

CREATE TABLE IF NOT EXISTS ops.vendor_invoice_line (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id     UUID NOT NULL,
    item_code      VARCHAR(60) NOT NULL,
    item_name      VARCHAR(200),
    hsn_code       VARCHAR(12),
    quantity       INTEGER NOT NULL DEFAULT 0,
    unit_price     NUMERIC(14,2) NOT NULL DEFAULT 0,
    taxable_value  NUMERIC(14,2) NOT NULL DEFAULT 0,
    gst_rate       NUMERIC(5,2) NOT NULL DEFAULT 0,
    cgst_amount    NUMERIC(14,2) NOT NULL DEFAULT 0,
    sgst_amount    NUMERIC(14,2) NOT NULL DEFAULT 0,
    igst_amount    NUMERIC(14,2) NOT NULL DEFAULT 0,
    cess_amount    NUMERIC(14,2) NOT NULL DEFAULT 0,
    line_total     NUMERIC(14,2) NOT NULL DEFAULT 0,
    matched_quantity INTEGER NOT NULL DEFAULT 0,
    rate_contract_id UUID,
    rate_contract_rate NUMERIC(14,2),
    rate_variance  NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendor_invoice_line_invoice ON ops.vendor_invoice_line (invoice_id);

-- ---------------- GST ITC register ----------------
CREATE TABLE IF NOT EXISTS ops.gst_itc_entry (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    vendor_invoice_id UUID NOT NULL,
    vendor_id         UUID,
    supplier_gstin    VARCHAR(20),
    invoice_number    VARCHAR(80) NOT NULL,
    invoice_date      DATE NOT NULL,
    taxable_value     NUMERIC(14,2) NOT NULL DEFAULT 0,
    cgst_amount       NUMERIC(14,2) NOT NULL DEFAULT 0,
    sgst_amount       NUMERIC(14,2) NOT NULL DEFAULT 0,
    igst_amount       NUMERIC(14,2) NOT NULL DEFAULT 0,
    cess_amount       NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_itc         NUMERIC(14,2) NOT NULL DEFAULT 0,
    eligible          BOOLEAN NOT NULL DEFAULT TRUE,
    claimed           BOOLEAN NOT NULL DEFAULT FALSE,
    claim_period      VARCHAR(10),
    status            VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reversal_reason   VARCHAR(400),
    claimed_by        UUID,
    claimed_at        TIMESTAMPTZ,
    reversed_at       TIMESTAMPTZ,
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_gst_itc_invoice ON ops.gst_itc_entry (hospital_id, vendor_invoice_id);

-- ---------------- Tender items + award automation ----------------
CREATE TABLE IF NOT EXISTS ops.tender_item (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    tender_id      UUID NOT NULL,
    item_code      VARCHAR(60) NOT NULL,
    item_name      VARCHAR(200) NOT NULL,
    quantity       INTEGER NOT NULL DEFAULT 1,
    unit           VARCHAR(30) NOT NULL DEFAULT 'UNIT',
    estimated_rate NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_tender_item_tender ON ops.tender_item (tender_id);

ALTER TABLE ops.tender
    ADD COLUMN IF NOT EXISTS awarded_bid_id UUID,
    ADD COLUMN IF NOT EXISTS awarded_at TIMESTAMPTZ;

ALTER TABLE ops.stock_transfer
    ADD COLUMN IF NOT EXISTS bin_rebalanced BOOLEAN NOT NULL DEFAULT FALSE;

-- ---------------- Vendor portal + automation ----------------
CREATE TABLE IF NOT EXISTS ops.vendor_portal_access (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    vendor_id    UUID NOT NULL,
    portal_token VARCHAR(80) NOT NULL,
    contact_email VARCHAR(255),
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at   TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    notes        VARCHAR(600),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_vendor_portal_token ON ops.vendor_portal_access (portal_token);
CREATE UNIQUE INDEX IF NOT EXISTS uq_vendor_portal_vendor ON ops.vendor_portal_access (hospital_id, vendor_id);

CREATE TABLE IF NOT EXISTS ops.vendor_portal_submission (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    vendor_id     UUID NOT NULL,
    access_id     UUID,
    submission_type VARCHAR(30) NOT NULL,
    reference_id  UUID,
    reference_number VARCHAR(80),
    payload       VARCHAR(4000),
    status        VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes         VARCHAR(600),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendor_portal_sub_hospital ON ops.vendor_portal_submission (hospital_id, vendor_id, submitted_at DESC);

-- ---------------- Bin-level stock for transfers ----------------
CREATE TABLE IF NOT EXISTS ops.bin_stock (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    location        VARCHAR(120) NOT NULL,
    item_code       VARCHAR(60) NOT NULL,
    item_name       VARCHAR(200) NOT NULL,
    batch_number    VARCHAR(100),
    expiry_date     DATE,
    quantity_on_hand INTEGER NOT NULL DEFAULT 0,
    unit_price      NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bin_stock_hospital ON ops.bin_stock (hospital_id, location, item_code);

CREATE INDEX IF NOT EXISTS idx_vendor_invoice_gst ON ops.vendor_invoice (hospital_id, gst_match_status);
CREATE INDEX IF NOT EXISTS idx_rate_contract_lookup ON ops.rate_contract (hospital_id, vendor_id, item_code, status);
