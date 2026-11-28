-- V115: insurance / TPA v1 (chunk-03 section 03.04, platform side)
-- Payer registry, policy capture, cashless pre-auth with quota tracking, claim assembly from an
-- invoice, status history and denial capture. The payer-facing artefacts - the byte-stable
-- TPA / PM-JAY / CGHS claim files and the bank-recon statement format - are external formats and
-- are NOT modelled here.
-- Rollback note: additive only - drop schema insurance; delete the two permissions.

CREATE SCHEMA IF NOT EXISTS insurance;

CREATE TABLE IF NOT EXISTS insurance.payer (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    code         VARCHAR(40) NOT NULL,
    name         VARCHAR(200) NOT NULL,
    payer_type   VARCHAR(20) NOT NULL,
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_insurance_payer_code ON insurance.payer (hospital_id, code);

CREATE TABLE IF NOT EXISTS insurance.policy (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    payer_id        UUID NOT NULL REFERENCES insurance.payer (id),
    policy_number   VARCHAR(80) NOT NULL,
    valid_from      DATE NOT NULL,
    valid_to        DATE,
    coverage_limit  NUMERIC(12, 2) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_insurance_policy_number ON insurance.policy (hospital_id, policy_number);
CREATE INDEX IF NOT EXISTS idx_insurance_policy_patient ON insurance.policy (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS insurance.preauth (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    policy_id         UUID NOT NULL REFERENCES insurance.policy (id),
    patient_id        UUID NOT NULL,
    encounter_id      UUID,
    requested_amount  NUMERIC(12, 2) NOT NULL,
    approved_amount   NUMERIC(12, 2),
    status            VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    reason            VARCHAR(400),
    requested_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_insurance_preauth_policy ON insurance.preauth (policy_id, requested_at DESC);

CREATE TABLE IF NOT EXISTS insurance.claim (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    policy_id       UUID NOT NULL REFERENCES insurance.policy (id),
    patient_id      UUID NOT NULL,
    payer_id        UUID NOT NULL REFERENCES insurance.payer (id),
    invoice_id      UUID NOT NULL,
    claim_number    VARCHAR(40) NOT NULL,
    total_amount    NUMERIC(12, 2) NOT NULL,
    settled_amount  NUMERIC(12, 2),
    status          VARCHAR(20) NOT NULL DEFAULT 'ASSEMBLED',
    submitted_at    TIMESTAMPTZ,
    settled_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_insurance_claim_number ON insurance.claim (hospital_id, claim_number);
CREATE UNIQUE INDEX IF NOT EXISTS uq_insurance_claim_invoice ON insurance.claim (invoice_id);
CREATE INDEX IF NOT EXISTS idx_insurance_claim_status ON insurance.claim (hospital_id, status);

CREATE TABLE IF NOT EXISTS insurance.claim_line (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id      UUID NOT NULL REFERENCES insurance.claim (id) ON DELETE CASCADE,
    ordinal       INTEGER NOT NULL,
    description   VARCHAR(255) NOT NULL,
    quantity      INTEGER NOT NULL DEFAULT 1,
    unit_price    NUMERIC(12, 2) NOT NULL,
    total_amount  NUMERIC(12, 2) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_insurance_claim_line ON insurance.claim_line (claim_id, ordinal);

CREATE TABLE IF NOT EXISTS insurance.claim_status_history (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id    UUID NOT NULL REFERENCES insurance.claim (id) ON DELETE CASCADE,
    status      VARCHAR(20) NOT NULL,
    note        VARCHAR(400),
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_insurance_claim_history ON insurance.claim_status_history (claim_id, changed_at);

CREATE TABLE IF NOT EXISTS insurance.denial (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id    UUID NOT NULL REFERENCES insurance.claim (id) ON DELETE CASCADE,
    code        VARCHAR(40) NOT NULL,
    reason      VARCHAR(400) NOT NULL,
    resolved    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_insurance_denial_claim ON insurance.denial (claim_id, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'insurance', 'read', 'claim', 'Read payers, policies, pre-auths and claims'),
    (gen_random_uuid(), 'insurance', 'manage', 'claim', 'Capture policies, decide pre-auths, assemble and submit claims')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'insurance'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'BILLING_STAFF')
ON CONFLICT DO NOTHING;
