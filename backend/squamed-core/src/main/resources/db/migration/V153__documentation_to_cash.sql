-- V153: H2.1 documentation-to-cash chain.
-- A signed AI scribe draft becomes a narrative clinical note (body), and a claim carries the ICD
-- codes the coder assigned so the payer sees the documented diagnosis, not just the invoice.
-- Rollback note: additive only - drop insurance.claim.icd_codes and clinical.clinical_note.body.

ALTER TABLE clinical.clinical_note
    ADD COLUMN IF NOT EXISTS body TEXT;

ALTER TABLE insurance.claim
    ADD COLUMN IF NOT EXISTS icd_codes VARCHAR(200);
