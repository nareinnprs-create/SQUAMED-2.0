-- V190: ED arrival EMS/ambulance details and police/MLC intimation flag.
-- Rollback note: additive only - drop the added emergency_registration columns and index.

ALTER TABLE emergency.emergency_registration
    ADD COLUMN IF NOT EXISTS ems_agency VARCHAR(120),
    ADD COLUMN IF NOT EXISTS ems_unit VARCHAR(60),
    ADD COLUMN IF NOT EXISTS ems_contact VARCHAR(40),
    ADD COLUMN IF NOT EXISTS mlc_flag BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS mlc_notes VARCHAR(400),
    ADD COLUMN IF NOT EXISTS police_intimated_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_emergency_reg_mlc ON emergency.emergency_registration (hospital_id, mlc_flag);
