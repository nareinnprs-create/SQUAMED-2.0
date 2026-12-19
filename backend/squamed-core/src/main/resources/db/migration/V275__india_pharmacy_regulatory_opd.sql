-- V275: Indian hospital pharmacy/stores audit - drug regulatory workflow, Indian formulary,
-- ward/bin sub-stores, IPD billing link and OPD pharmacy sale counter.
-- Additive and idempotent. Rollback note: drop the new pharmacy tables/columns to revert.

-- ---------------- Indian drug master / formulary mapping ----------------
ALTER TABLE master_data.drug
    ADD COLUMN IF NOT EXISTS salt_composition VARCHAR(500),
    ADD COLUMN IF NOT EXISTS manufacturer VARCHAR(200),
    ADD COLUMN IF NOT EXISTS marketer VARCHAR(200),
    ADD COLUMN IF NOT EXISTS is_jan_aushadhi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS jan_aushadhi_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(12),
    ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    ADD COLUMN IF NOT EXISTS barcode VARCHAR(80);

CREATE INDEX IF NOT EXISTS idx_drug_salt ON master_data.drug (salt_composition);
CREATE INDEX IF NOT EXISTS idx_drug_jan_aushadhi ON master_data.drug (is_jan_aushadhi);
CREATE INDEX IF NOT EXISTS idx_drug_manufacturer ON master_data.drug (manufacturer);

ALTER TABLE pharmacy.formulary_entry
    ADD COLUMN IF NOT EXISTS is_generic_substitute_allowed BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS jan_aushadhi_available BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS substitution_requires_doctor_approval BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS brand_preferred VARCHAR(200);

-- ---------------- Stock: ward/bin sub-store, barcode, consignment ----------------
ALTER TABLE pharmacy.pharmacy_stock
    ADD COLUMN IF NOT EXISTS ward VARCHAR(100),
    ADD COLUMN IF NOT EXISTS bin_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS barcode VARCHAR(100),
    ADD COLUMN IF NOT EXISTS vendor_id UUID,
    ADD COLUMN IF NOT EXISTS consignment BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    ADD COLUMN IF NOT EXISTS hsn_code VARCHAR(12);

CREATE INDEX IF NOT EXISTS idx_pharm_stock_barcode ON pharmacy.pharmacy_stock (hospital_id, barcode);
CREATE INDEX IF NOT EXISTS idx_pharm_stock_ward ON pharmacy.pharmacy_stock (hospital_id, ward, bin_code);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pharm_stock_barcode ON pharmacy.pharmacy_stock (hospital_id, barcode) WHERE barcode IS NOT NULL;

-- ---------------- Dispensation: Schedule H/H1/X prescription enforcement, FEFO/barcode, substitution ----------------
ALTER TABLE pharmacy.dispensation
    ADD COLUMN IF NOT EXISTS prescription_number VARCHAR(80),
    ADD COLUMN IF NOT EXISTS prescriber_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS prescriber_reg_no VARCHAR(80),
    ADD COLUMN IF NOT EXISTS patient_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS patient_address VARCHAR(400),
    ADD COLUMN IF NOT EXISTS barcode VARCHAR(100),
    ADD COLUMN IF NOT EXISTS fefo_override_reason VARCHAR(400),
    ADD COLUMN IF NOT EXISTS doctor_approval_id UUID,
    ADD COLUMN IF NOT EXISTS is_jan_aushadhi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS charge_id UUID,
    ADD COLUMN IF NOT EXISTS invoice_id UUID,
    ADD COLUMN IF NOT EXISTS billed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS billed_at TIMESTAMPTZ;

-- ---------------- IPD medication order: ward/bin + final billing link ----------------
ALTER TABLE pharmacy.ipd_medication_order
    ADD COLUMN IF NOT EXISTS unit_price NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS total_price NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS billed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS charge_id UUID,
    ADD COLUMN IF NOT EXISTS invoice_id UUID,
    ADD COLUMN IF NOT EXISTS billed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS ward VARCHAR(100),
    ADD COLUMN IF NOT EXISTS bin_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS prescription_number VARCHAR(80),
    ADD COLUMN IF NOT EXISTS prescriber_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS prescriber_reg_no VARCHAR(80);

ALTER TABLE pharmacy.indent
    ADD COLUMN IF NOT EXISTS bin_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS stock_id UUID;

-- ---------------- Drug licence / premises compliance ----------------
CREATE TABLE IF NOT EXISTS pharmacy.drug_licence (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    licence_type         VARCHAR(40) NOT NULL DEFAULT 'RETAIL_20B_20C',
    licence_number       VARCHAR(100) NOT NULL,
    issued_by            VARCHAR(160) NOT NULL DEFAULT 'State Drugs Controller',
    premises_address     VARCHAR(600),
    premises_type        VARCHAR(60) NOT NULL DEFAULT 'HOSPITAL_PHARMACY',
    pharmacist_name      VARCHAR(200),
    pharmacist_reg_no    VARCHAR(80),
    valid_from           DATE NOT NULL,
    valid_to             DATE NOT NULL,
    status               VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes                VARCHAR(600),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_drug_licence_hospital ON pharmacy.drug_licence (hospital_id, status, valid_to);

-- ---------------- Expiry return / distributor return / recall ----------------
CREATE TABLE IF NOT EXISTS pharmacy.drug_recall (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    stock_id          UUID,
    drug_id           UUID,
    drug_name         VARCHAR(255) NOT NULL,
    batch_number      VARCHAR(100),
    recall_number     VARCHAR(80) NOT NULL,
    recall_type       VARCHAR(30) NOT NULL DEFAULT 'EXPIRY_RETURN',
    quantity          INTEGER NOT NULL DEFAULT 0,
    unit_price        NUMERIC(12,2) NOT NULL DEFAULT 0,
    credit_note_value NUMERIC(14,2) NOT NULL DEFAULT 0,
    vendor_id         UUID,
    credit_note_ref  VARCHAR(120),
    status            VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    reason            VARCHAR(600),
    initiated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    dispatched_at     TIMESTAMPTZ,
    completed_at      TIMESTAMPTZ,
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_drug_recall_hospital ON pharmacy.drug_recall (hospital_id, status, initiated_at DESC);

-- ---------------- Distributor credit terms / consignment ----------------
CREATE TABLE IF NOT EXISTS pharmacy.distributor_credit_term (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    vendor_id         UUID NOT NULL,
    credit_days       INTEGER NOT NULL DEFAULT 30,
    credit_limit      NUMERIC(14,2) NOT NULL DEFAULT 0,
    consignment       BOOLEAN NOT NULL DEFAULT FALSE,
    settlement_terms  VARCHAR(600),
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_distributor_credit_term ON pharmacy.distributor_credit_term (hospital_id, vendor_id);

-- ---------------- Jan Aushadhi / generic substitution tied to doctor approval ----------------
CREATE TABLE IF NOT EXISTS pharmacy.substitution_approval (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    prescription_id  UUID,
    dispensation_id  UUID,
    patient_id       UUID NOT NULL,
    from_drug_id     UUID,
    from_drug_name   VARCHAR(255) NOT NULL,
    to_drug_id       UUID,
    to_drug_name     VARCHAR(255) NOT NULL,
    is_jan_aushadhi  BOOLEAN NOT NULL DEFAULT FALSE,
    reason           VARCHAR(400),
    doctor_id        UUID,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decided_by       UUID,
    decided_at       TIMESTAMPTZ,
    notes            VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_sub_approval_hospital ON pharmacy.substitution_approval (hospital_id, patient_id, status);

-- ---------------- OPD pharmacy sale / return counter ----------------
CREATE TABLE IF NOT EXISTS pharmacy.opd_counter_shift (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    counter_name       VARCHAR(80) NOT NULL,
    cashier_id         UUID,
    opened_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at          TIMESTAMPTZ,
    opening_float      NUMERIC(12,2) NOT NULL DEFAULT 0,
    cash_collected     NUMERIC(12,2) NOT NULL DEFAULT 0,
    card_collected     NUMERIC(12,2) NOT NULL DEFAULT 0,
    upi_collected      NUMERIC(12,2) NOT NULL DEFAULT 0,
    other_collected    NUMERIC(12,2) NOT NULL DEFAULT 0,
    refunds            NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_collected    NUMERIC(12,2) NOT NULL DEFAULT 0,
    counted_cash       NUMERIC(12,2),
    variance           NUMERIC(12,2),
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    billing_handoff_ref VARCHAR(120),
    notes              VARCHAR(600),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_opd_shift_hospital ON pharmacy.opd_counter_shift (hospital_id, status, opened_at DESC);

CREATE TABLE IF NOT EXISTS pharmacy.opd_sale (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    receipt_number     VARCHAR(60) NOT NULL,
    counter_name       VARCHAR(80) NOT NULL DEFAULT 'MAIN',
    shift_id           UUID,
    patient_id         UUID,
    patient_name       VARCHAR(200),
    phone              VARCHAR(30),
    prescription_number VARCHAR(80),
    prescriber_name    VARCHAR(200),
    prescriber_reg_no  VARCHAR(80),
    sale_type          VARCHAR(20) NOT NULL DEFAULT 'OTC',
    subtotal           NUMERIC(12,2) NOT NULL DEFAULT 0,
    discount           NUMERIC(12,2) NOT NULL DEFAULT 0,
    tax_amount         NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_amount       NUMERIC(12,2) NOT NULL DEFAULT 0,
    payment_method     VARCHAR(30) NOT NULL DEFAULT 'CASH',
    paid_amount        NUMERIC(12,2) NOT NULL DEFAULT 0,
    change_amount      NUMERIC(12,2) NOT NULL DEFAULT 0,
    status             VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    charge_id          UUID,
    invoice_id         UUID,
    billed             BOOLEAN NOT NULL DEFAULT FALSE,
    notes              VARCHAR(600),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_opd_sale_receipt ON pharmacy.opd_sale (hospital_id, receipt_number);
CREATE INDEX IF NOT EXISTS idx_opd_sale_hospital ON pharmacy.opd_sale (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_opd_sale_shift ON pharmacy.opd_sale (shift_id);

CREATE TABLE IF NOT EXISTS pharmacy.opd_sale_line (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id        UUID NOT NULL,
    drug_id        UUID,
    stock_id       UUID,
    drug_name      VARCHAR(255) NOT NULL,
    batch_number   VARCHAR(100),
    expiry_date    DATE,
    barcode        VARCHAR(100),
    schedule       VARCHAR(10) NOT NULL DEFAULT 'OTC',
    quantity       INTEGER NOT NULL,
    unit_price     NUMERIC(12,2) NOT NULL DEFAULT 0,
    gst_rate       NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    tax_amount     NUMERIC(12,2) NOT NULL DEFAULT 0,
    line_total     NUMERIC(12,2) NOT NULL DEFAULT 0,
    returned_quantity INTEGER NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_opd_sale_line_sale ON pharmacy.opd_sale_line (sale_id);

CREATE TABLE IF NOT EXISTS pharmacy.opd_sale_return (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    sale_id         UUID NOT NULL,
    return_number   VARCHAR(60) NOT NULL,
    reason          VARCHAR(400) NOT NULL,
    refund_amount   NUMERIC(12,2) NOT NULL DEFAULT 0,
    refund_method   VARCHAR(30) NOT NULL DEFAULT 'CASH',
    restocked       BOOLEAN NOT NULL DEFAULT TRUE,
    shift_id        UUID,
    processed_by    UUID,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_opd_sale_return_sale ON pharmacy.opd_sale_return (sale_id);
