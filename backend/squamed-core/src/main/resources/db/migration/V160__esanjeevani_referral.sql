-- V160: H3.5 eSanjeevani referral.
-- The national service exposes an API only to onboarded states/institutions; this table is the
-- hospital's side of the referral so the patient is not lost while the connection is pending.
-- Rollback note: additive only - drop telemedicine.esanjeevani_referral.

CREATE TABLE IF NOT EXISTS telemedicine.esanjeevani_referral (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    consult_id    UUID,
    specialty     VARCHAR(80) NOT NULL,
    reason        VARCHAR(500) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    external_ref  VARCHAR(120),
    referred_by   UUID,
    created_by    UUID,
    updated_by    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS esanjeevani_referral_hospital_idx ON telemedicine.esanjeevani_referral (hospital_id, created_at DESC);
