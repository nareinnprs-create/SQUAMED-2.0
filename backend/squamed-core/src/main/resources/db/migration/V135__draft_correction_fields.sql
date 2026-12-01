-- 05.02: a clinician's edit of an AI draft is eval data, but only "N characters changed" was recorded, so
-- the critical-field gate could not tell a corrected dose from a reworded sentence. Record which SOAP
-- sections changed, and whether the change touched a dose or a measurement.
ALTER TABLE scribe.draft_correction
  ADD COLUMN IF NOT EXISTS changed_sections TEXT,
  ADD COLUMN IF NOT EXISTS critical BOOLEAN NOT NULL DEFAULT false;
