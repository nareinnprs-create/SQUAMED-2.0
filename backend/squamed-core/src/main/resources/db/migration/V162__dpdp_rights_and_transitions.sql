-- V162: H3.7 DPDP data-principal rights and the care-transition log (flows F-G).
-- A data principal can ask for their data or its erasure; the hospital records the request, fulfils it
-- and keeps the clinical record (erasure anonymises the person, it does not delete care).
-- Rollback note: additive only - drop schema dpdp.

CREATE SCHEMA IF NOT EXISTS dpdp;

CREATE TABLE IF NOT EXISTS dpdp.request (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    request_type VARCHAR(20) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    note         VARCHAR(400),
    fulfilled_at TIMESTAMPTZ,
    created_by   UUID,
    updated_by   UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS dpdp_request_hospital_idx ON dpdp.request (hospital_id, created_at DESC);

CREATE TABLE IF NOT EXISTS dpdp.care_transition (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    from_flow    VARCHAR(20) NOT NULL,
    to_flow      VARCHAR(20) NOT NULL,
    reason       VARCHAR(400),
    created_by   UUID,
    updated_by   UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS care_transition_hospital_idx ON dpdp.care_transition (hospital_id, created_at DESC);
