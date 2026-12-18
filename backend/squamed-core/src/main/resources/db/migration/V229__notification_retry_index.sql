-- V229: retry + lookup indexes for notification dispatch logs.
-- Rollback note: drop the two indexes.

CREATE INDEX IF NOT EXISTS idx_notification_request_retry
    ON notifications.notification_request (status, next_attempt_at);

CREATE INDEX IF NOT EXISTS idx_notification_request_template
    ON notifications.notification_request (hospital_id, template_code);
