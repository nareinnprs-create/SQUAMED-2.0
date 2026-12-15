-- V163: the outbound half of ABDM and eSanjeevani.
-- A consented bundle is pushed to the HIU that asked for it (its URL travels with the consent), and a
-- referral is posted to the eSanjeevani endpoint. Both record what the target answered, so an operator
-- can see a refused push instead of a silent one.
-- Rollback note: additive only - drop the push log, the two referral columns and the requester_url.

ALTER TABLE abdm.consent_artefact
    ADD COLUMN IF NOT EXISTS requester_url VARCHAR(400);

CREATE TABLE IF NOT EXISTS abdm.push_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    consent_id    UUID NOT NULL,
    target_url    VARCHAR(400) NOT NULL,
    http_status   INTEGER,
    ok            BOOLEAN NOT NULL DEFAULT FALSE,
    detail        VARCHAR(500),
    created_by    UUID,
    updated_by    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS push_log_consent_idx ON abdm.push_log (consent_id, created_at DESC);

ALTER TABLE telemedicine.esanjeevani_referral
    ADD COLUMN IF NOT EXISTS endpoint_url VARCHAR(400),
    ADD COLUMN IF NOT EXISTS last_attempt_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_attempt_status INTEGER,
    ADD COLUMN IF NOT EXISTS last_attempt_detail VARCHAR(500);
