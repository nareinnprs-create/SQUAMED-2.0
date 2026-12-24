-- V312: separate India protocol application table to avoid sharing the legacy V270
-- emergency.protocol_application table/entity. Additive and idempotent.
CREATE TABLE IF NOT EXISTS emergency.india_protocol_application (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    registration_id   UUID,
    patient_id        UUID,
    protocol_code     VARCHAR(60) NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    steps_completed   JSONB NOT NULL DEFAULT '[]'::jsonb,
    applied_by        UUID,
    applied_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at      TIMESTAMPTZ,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_emergency_india_protocol_app_hospital_status
    ON emergency.india_protocol_application (hospital_id, status, applied_at DESC);
CREATE INDEX IF NOT EXISTS idx_emergency_india_protocol_app_code
    ON emergency.india_protocol_application (hospital_id, protocol_code);
