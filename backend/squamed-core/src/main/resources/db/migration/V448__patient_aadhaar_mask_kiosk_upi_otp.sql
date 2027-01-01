-- V448: RPT-022 residual closure - kiosk UPI payment reference/status + kiosk OTP challenge.
-- Additive/idempotent only. Rollback: drop kiosk.otp_challenge and the added payment_receipt columns/indexes.
-- Patient Aadhaar read masking is response-side only; identifier storage/lookup stays unchanged.

CREATE SCHEMA IF NOT EXISTS kiosk;

ALTER TABLE kiosk.payment_receipt
    ADD COLUMN IF NOT EXISTS payment_reference VARCHAR(120),
    ADD COLUMN IF NOT EXISTS payment_status VARCHAR(30) NOT NULL DEFAULT 'completed';

CREATE TABLE IF NOT EXISTS kiosk.otp_challenge (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    patient_id                UUID NOT NULL,
    identifier_type           VARCHAR(30) NOT NULL,
    otp_hash                  VARCHAR(128) NOT NULL,
    otp_salt                  VARCHAR(64) NOT NULL,
    expires_at                TIMESTAMPTZ NOT NULL,
    attempts                  INTEGER NOT NULL DEFAULT 0,
    max_attempts              INTEGER NOT NULL DEFAULT 5,
    consumed_at               TIMESTAMPTZ,
    verified_at               TIMESTAMPTZ,
    verification_token_hash   VARCHAR(128),
    verification_expires_at   TIMESTAMPTZ,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_kiosk_otp_challenge_hospital_patient
    ON kiosk.otp_challenge (hospital_id, patient_id);

CREATE INDEX IF NOT EXISTS idx_kiosk_otp_challenge_token
    ON kiosk.otp_challenge (verification_token_hash)
    WHERE verification_token_hash IS NOT NULL;
