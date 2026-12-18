-- V200: pharmacy depth (ward indents issue/return, partial returns, schedule snapshot, expiry alerts).
-- Rollback note: additive only - drop the added columns on pharmacy.dispensation, pharmacy.indent,
-- pharmacy.controlled_register and the two indexes to revert.

ALTER TABLE pharmacy.dispensation
    ADD COLUMN IF NOT EXISTS returned_quantity INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS schedule VARCHAR(10);

ALTER TABLE pharmacy.indent
    ADD COLUMN IF NOT EXISTS ward VARCHAR(100),
    ADD COLUMN IF NOT EXISTS quantity_issued INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS quantity_returned INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS issued_by UUID,
    ADD COLUMN IF NOT EXISTS issued_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS returned_at TIMESTAMPTZ;

ALTER TABLE pharmacy.controlled_register
    ADD COLUMN IF NOT EXISTS schedule VARCHAR(10),
    ADD COLUMN IF NOT EXISTS patient_id UUID;

CREATE INDEX IF NOT EXISTS idx_pharm_stock_expiry ON pharmacy.pharmacy_stock (hospital_id, expiry_date);
CREATE INDEX IF NOT EXISTS idx_pharm_indent_ward ON pharmacy.indent (hospital_id, ward, status);
