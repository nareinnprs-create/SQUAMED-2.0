-- V158: H3.3 ABDM consent artefacts.
-- The gateway (HIP/HIU callbacks) is external; the consent lifecycle and the care-context bundle are
-- ours, so the hospital can prove what it would send and to whom before the sandbox opens.
-- Rollback note: additive only - drop schema abdm.

CREATE SCHEMA IF NOT EXISTS abdm;

CREATE TABLE IF NOT EXISTS abdm.consent_artefact (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    request_id    VARCHAR(80) NOT NULL,
    requester     VARCHAR(160) NOT NULL,
    purpose       VARCHAR(40) NOT NULL,
    hi_types      VARCHAR(200) NOT NULL,
    date_from     TIMESTAMPTZ NOT NULL,
    date_to       TIMESTAMPTZ NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    decided_at    TIMESTAMPTZ,
    expires_at    TIMESTAMPTZ,
    decision_note VARCHAR(400),
    created_by    UUID,
    updated_by    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS consent_artefact_hospital_idx ON abdm.consent_artefact (hospital_id, created_at DESC);
