-- V269: IPD discharge workflow - TPA preauth closure, claim packet, insurer/patient split,
-- deductions/short-payment, final-bill reconciliation, adverse discharge workflows and print support.
-- Additive and idempotent. Rollback note: drop the new tables/columns; delete the new permissions.

ALTER TABLE ipd.discharge_checklist
    ADD COLUMN IF NOT EXISTS preauth_closure_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS preauth_closure_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS summary_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS summary_submitted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS claim_packet_assembled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS claim_packet_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS share_split_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS share_split_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS final_bill_reconciled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS final_bill_reconciled_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS risk_consent_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS risk_consent_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS death_summary_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS death_summary_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS body_handover_done BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS body_handover_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS attendant_pass_returned BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS attendant_pass_returned_at TIMESTAMPTZ;

ALTER TABLE ipd.discharge_summary
    ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS submitted_by UUID;

CREATE TABLE IF NOT EXISTS ipd.discharge_claim_packet (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    admission_id             UUID NOT NULL,
    patient_id               UUID NOT NULL,
    packet_number            VARCHAR(50) NOT NULL,
    policy_id                UUID,
    preauth_id               UUID,
    preauth_closure_status   VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    preauth_closure_ref      VARCHAR(120),
    preauth_closure_amount   NUMERIC(12, 2),
    preauth_closure_at       TIMESTAMPTZ,
    claim_id                 UUID,
    invoice_id               UUID,
    gross_amount             NUMERIC(12, 2) NOT NULL DEFAULT 0,
    package_amount           NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deduction_amount         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    short_payment_amount     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    insurer_share            NUMERIC(12, 2) NOT NULL DEFAULT 0,
    patient_share            NUMERIC(12, 2) NOT NULL DEFAULT 0,
    net_payable              NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status                   VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    payload_json             TEXT,
    notes                    VARCHAR(400),
    assembled_by             UUID,
    assembled_at             TIMESTAMPTZ,
    submitted_at             TIMESTAMPTZ,
    settled_at               TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_discharge_claim_packet_admission ON ipd.discharge_claim_packet (admission_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_discharge_claim_packet_number ON ipd.discharge_claim_packet (hospital_id, packet_number);

CREATE TABLE IF NOT EXISTS ipd.claim_deduction (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    admission_id     UUID NOT NULL,
    packet_id        UUID,
    entry_type       VARCHAR(20) NOT NULL DEFAULT 'DEDUCTION',
    code             VARCHAR(40),
    reason           VARCHAR(400) NOT NULL,
    amount           NUMERIC(12, 2) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'RECORDED',
    recorded_by      UUID,
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_by      UUID,
    resolved_at      TIMESTAMPTZ,
    resolution_note  VARCHAR(400),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_claim_deduction_admission ON ipd.claim_deduction (admission_id, entry_type, status);
CREATE INDEX IF NOT EXISTS idx_ipd_claim_deduction_packet ON ipd.claim_deduction (packet_id);

CREATE TABLE IF NOT EXISTS ipd.final_bill_reconciliation (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    admission_id        UUID NOT NULL,
    patient_id          UUID NOT NULL,
    invoice_id          UUID,
    packet_id           UUID,
    gross_amount        NUMERIC(12, 2) NOT NULL DEFAULT 0,
    package_amount      NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deviation_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deduction_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0,
    short_payment_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    insurer_share       NUMERIC(12, 2) NOT NULL DEFAULT 0,
    patient_share       NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deposit_held        NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deposit_applied     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    amount_paid         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    balance_due         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes               VARCHAR(400),
    reconciled_by       UUID,
    reconciled_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_final_bill_recon_admission ON ipd.final_bill_reconciliation (admission_id);

CREATE TABLE IF NOT EXISTS ipd.discharge_exception (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                 UUID NOT NULL,
    admission_id                UUID NOT NULL,
    patient_id                  UUID NOT NULL,
    discharge_type              VARCHAR(30) NOT NULL,
    risk_consent_signed         BOOLEAN NOT NULL DEFAULT FALSE,
    risk_consent_by             VARCHAR(200),
    risk_consent_relationship   VARCHAR(80),
    risk_consent_witness        VARCHAR(200),
    risk_consent_at             TIMESTAMPTZ,
    risk_consent_notes          TEXT,
    death_summary               TEXT,
    cause_of_death              VARCHAR(255),
    death_datetime              TIMESTAMPTZ,
    brought_dead                BOOLEAN NOT NULL DEFAULT FALSE,
    brought_dead_at             TIMESTAMPTZ,
    mlc_number                  VARCHAR(80),
    body_handover_to            VARCHAR(200),
    body_handover_relationship  VARCHAR(80),
    body_handover_id_proof      VARCHAR(100),
    body_handover_at            TIMESTAMPTZ,
    body_handover_by            UUID,
    statutory_death_record_id   UUID,
    notes                       TEXT,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  UUID,
    updated_by                  UUID,
    version                     BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_discharge_exception_admission ON ipd.discharge_exception (admission_id);

-- Discharge workflow permissions.
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'ipd', 'write', 'discharge', 'Run TPA preauth closure, discharge summary submission, claim packet, deductions and final-bill reconciliation'),
    (gen_random_uuid(), 'ipd', 'approve', 'deviation', 'Approve and post package deviation charges')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ipd:write:discharge'), ('SYSTEM_ADMIN', 'ipd:approve:deviation'),
        ('HOSPITAL_ADMIN', 'ipd:write:discharge'), ('HOSPITAL_ADMIN', 'ipd:approve:deviation'),
        ('RECEPTIONIST', 'ipd:write:discharge'),
        ('DOCTOR', 'ipd:write:discharge'), ('SURGEON', 'ipd:write:discharge'),
        ('ANAESTHESIOLOGIST', 'ipd:write:discharge'), ('NURSE', 'ipd:write:discharge'),
        ('BILLING_STAFF', 'ipd:write:discharge'), ('BILLING_SUPERVISOR', 'ipd:write:discharge'),
        ('BILLING_SUPERVISOR', 'ipd:approve:deviation'),
        ('CMO', 'ipd:approve:deviation')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
