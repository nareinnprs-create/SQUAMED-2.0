-- V155: H2.2 denial prediction.
-- A claim carries the risk score computed when it was assembled, so the desk can sort by what is
-- most likely to come back before it is submitted.
-- Rollback note: additive only - drop insurance.claim.denial_risk.

ALTER TABLE insurance.claim
    ADD COLUMN IF NOT EXISTS denial_risk INTEGER NOT NULL DEFAULT 0;
