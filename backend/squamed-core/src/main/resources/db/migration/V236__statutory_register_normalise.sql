-- V236: statutory register status casing normalisation.
-- V156 seeded lowercase defaults ('open', 'notified') while the rest of QMS uses upper-case enums.
-- Rollback note: data normalisation only; no schema changes.

UPDATE statutory.mlc_case SET status = UPPER(status) WHERE status <> UPPER(status);
UPDATE statutory.idsp_notification SET status = UPPER(status) WHERE status <> UPPER(status);
ALTER TABLE statutory.mlc_case ALTER COLUMN status SET DEFAULT 'OPEN';
ALTER TABLE statutory.idsp_notification ALTER COLUMN status SET DEFAULT 'NOTIFIED';

CREATE INDEX IF NOT EXISTS statutory_mlc_case_hospital_status_idx ON statutory.mlc_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS statutory_idsp_hospital_status_idx ON statutory.idsp_notification (hospital_id, status);
