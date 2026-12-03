-- 00.02 follow-up: the patient search does `lower(col) like '%term%'`, which a btree index cannot serve.
-- With ~22k patients that was 7 s for a single-character query. Trigram indexes make it a bitmap scan.
CREATE INDEX IF NOT EXISTS idx_pat_first_trgm ON patient.patient_record USING gin (lower(first_name) gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_pat_last_trgm ON patient.patient_record USING gin (lower(last_name) gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_pat_phone_trgm ON patient.patient_record USING gin (phone gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_pat_email_trgm ON patient.patient_record USING gin (lower(email) gin_trgm_ops);

-- The notification list filters by recipient and orders by created_at; the existing index only covers
-- (recipient_id, read_at), so every read sorted the recipient's whole history.
CREATE INDEX IF NOT EXISTS idx_notification_recipient_created
  ON notifications.notification (recipient_id, created_at DESC);
