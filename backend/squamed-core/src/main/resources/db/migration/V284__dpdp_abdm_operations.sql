-- V284: DPDP operational depth (portal rights, consent-manager hook, retention job, breach escalation)
-- and ABDM production onboarding, care-context linking and consent exchange connectors.
-- Additive and idempotent. Rollback note: drop the new tables/columns and delete the new permissions.

ALTER TABLE dpdp.request
    ADD COLUMN IF NOT EXISTS response_payload JSONB,
    ADD COLUMN IF NOT EXISTS channel VARCHAR(40) DEFAULT 'STAFF';

ALTER TABLE dpdp.breach_notification
    ADD COLUMN IF NOT EXISTS dpo_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS dpo_email VARCHAR(200),
    ADD COLUMN IF NOT EXISTS dpo_contact VARCHAR(120),
    ADD COLUMN IF NOT EXISTS escalated_to_dpo_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS escalation_level VARCHAR(30) NOT NULL DEFAULT 'NONE',
    ADD COLUMN IF NOT EXISTS due_to_authority_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS due_to_principals_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS notified_authority_ref VARCHAR(120),
    ADD COLUMN IF NOT EXISTS notified_principals_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS root_cause TEXT,
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS dpdp.breach_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    breach_id    UUID NOT NULL,
    event_type   VARCHAR(40) NOT NULL,
    detail       VARCHAR(600),
    actor_id     UUID,
    occurred_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_breach_event_breach ON dpdp.breach_event (breach_id, occurred_at);

CREATE TABLE IF NOT EXISTS dpdp.retention_run (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    rule_id       UUID,
    record_type   VARCHAR(120) NOT NULL,
    disposition   VARCHAR(200) NOT NULL,
    cutoff_date   TIMESTAMPTZ,
    candidates    INTEGER NOT NULL DEFAULT 0,
    processed     INTEGER NOT NULL DEFAULT 0,
    status        VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    detail        VARCHAR(600),
    triggered_by  VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    run_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_retention_run_hospital ON dpdp.retention_run (hospital_id, run_at DESC);

CREATE TABLE IF NOT EXISTS dpdp.consent_manager_sync (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    consent_id    UUID NOT NULL,
    patient_id    UUID NOT NULL,
    external_ref  VARCHAR(120),
    action        VARCHAR(30) NOT NULL DEFAULT 'REGISTER',
    status        VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    mode          VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    http_status   INTEGER,
    detail        VARCHAR(600),
    synced_at     TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_consent_manager_sync_consent ON dpdp.consent_manager_sync (hospital_id, consent_id, synced_at DESC);

CREATE TABLE IF NOT EXISTS abdm.facility_onboarding (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    facility_name      VARCHAR(200) NOT NULL,
    hfr_facility_id    VARCHAR(120),
    hip_id             VARCHAR(120),
    status             VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    mode               VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    registration_no    VARCHAR(120),
    submitted_at       TIMESTAMPTZ,
    verified_at        TIMESTAMPTZ,
    response_detail    TEXT,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_abdm_onboarding_hospital ON abdm.facility_onboarding (hospital_id, created_at DESC);

CREATE TABLE IF NOT EXISTS abdm.care_context_link (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    abha_link_id     UUID,
    care_context_id  VARCHAR(120) NOT NULL,
    display          VARCHAR(200) NOT NULL,
    link_type        VARCHAR(30) NOT NULL DEFAULT 'OPD',
    encounter_id     UUID,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    mode             VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    linked_at        TIMESTAMPTZ,
    last_synced_at   TIMESTAMPTZ,
    detail           VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_abdm_care_context ON abdm.care_context_link (hospital_id, care_context_id);
CREATE INDEX IF NOT EXISTS idx_abdm_care_context_patient ON abdm.care_context_link (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS abdm.consent_exchange (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    artefact_id      UUID,
    direction        VARCHAR(30) NOT NULL,
    action           VARCHAR(40) NOT NULL,
    target_url       VARCHAR(500),
    mode             VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    status           VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    http_status      INTEGER,
    request_payload  TEXT,
    response_detail  TEXT,
    occurred_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_abdm_exchange_hospital ON abdm.consent_exchange (hospital_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_abdm_exchange_artefact ON abdm.consent_exchange (artefact_id);

-- Permissions + role grants
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dpdp', 'manage', 'retention', 'Run the DPDP retention deletion/anonymisation job'),
    (gen_random_uuid(), 'abdm', 'manage', 'onboarding', 'Manage ABDM facility onboarding (HFR/HIP registration)')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'dpdp:manage:retention'),
        ('HOSPITAL_ADMIN', 'dpdp:manage:retention'),
        ('DPO', 'dpdp:manage:retention'),
        ('QMS_OFFICER', 'dpdp:manage:retention'),
        ('SYSTEM_ADMIN', 'abdm:manage:onboarding'),
        ('HOSPITAL_ADMIN', 'abdm:manage:onboarding'),
        ('QMS_OFFICER', 'abdm:manage:onboarding'),
        ('CMO', 'abdm:manage:onboarding'),
        ('DOCTOR', 'abdm:manage:onboarding'),
        ('NURSE', 'abdm:manage:onboarding')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
