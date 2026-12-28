-- V442: Billing / pharmacy charge integrity (Phase 2).
-- 1. Line-level discount so invoice GST is computed on discounted taxable value.
-- 2. Lookup indexes for idempotent charge capture (source entity reference) and encounter-scoped
--    invoicing.
-- 3. Pharmacy prescription-number indexes for cross-path duplicate dispense/sale guards.
-- Rollback note: additive only - drop the new column and indexes to revert.

ALTER TABLE billing.invoice_line
    ADD COLUMN IF NOT EXISTS discount_qar NUMERIC(12, 2) NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_charge_reference
    ON billing.charge (reference_type, reference_id)
    WHERE reference_type IS NOT NULL AND reference_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_charge_encounter
    ON billing.charge (hospital_id, encounter_id)
    WHERE encounter_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_dispensation_prescription_number
    ON pharmacy.dispensation (hospital_id, prescription_number)
    WHERE prescription_number IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_opd_sale_prescription_number
    ON pharmacy.opd_sale (hospital_id, prescription_number)
    WHERE prescription_number IS NOT NULL;
