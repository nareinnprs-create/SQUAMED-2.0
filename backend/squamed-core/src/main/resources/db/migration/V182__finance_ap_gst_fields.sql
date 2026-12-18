-- V182: vendor GST details on AP invoices so the GST return can show an inward summary.
ALTER TABLE finance.ap_invoice
    ADD COLUMN IF NOT EXISTS vendor_gstin VARCHAR(20),
    ADD COLUMN IF NOT EXISTS taxable_value_qar NUMERIC(14, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS tax_qar NUMERIC(14, 2) NOT NULL DEFAULT 0;
