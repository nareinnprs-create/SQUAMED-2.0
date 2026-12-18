-- V220: tenant-bind developer apps.
-- An app without a hospital got an API-key principal with hospital_id = null, which could read
-- across tenants, and its agents could never pass the hospital-keyed eval gate. Backfill existing
-- rows to the primary hospital, then require a hospital on new rows.
-- Rollback note: drop the NOT NULL constraint; the backfilled values are valid hospital ids.

UPDATE ecosystem.app_registration
SET hospital_id = (
    SELECT h.id
    FROM hospital_config.hospital h
    ORDER BY h.created_at ASC, h.id ASC
    LIMIT 1
)
WHERE hospital_id IS NULL;

ALTER TABLE ecosystem.app_registration
    ALTER COLUMN hospital_id SET NOT NULL;
