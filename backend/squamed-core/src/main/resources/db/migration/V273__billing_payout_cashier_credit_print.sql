-- V273: billing audit depth - automatic consultant payouts/TDS 194J/GST, payout payment records,
-- counter-wise cashier shift close, patient credit ledger/aging/follow-ups/reminders.
-- Additive and idempotent. Rollback: drop the new tables/columns and delete the new permission grants.

ALTER TABLE billing.doctor_share_rule
    ADD COLUMN IF NOT EXISTS consultant_gstin VARCHAR(20),
    ADD COLUMN IF NOT EXISTS gst_rate_pct NUMERIC(5, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS gst_applicable BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE billing.doctor_payout
    ADD COLUMN IF NOT EXISTS source_type VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN IF NOT EXISTS source_id UUID,
    ADD COLUMN IF NOT EXISTS consultation_id UUID,
    ADD COLUMN IF NOT EXISTS tds_section VARCHAR(20) NOT NULL DEFAULT '194J',
    ADD COLUMN IF NOT EXISTS consultant_gstin VARCHAR(20),
    ADD COLUMN IF NOT EXISTS gst_rate_pct NUMERIC(5, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS gst_amount_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS tds_record_id UUID;

CREATE UNIQUE INDEX IF NOT EXISTS uq_doctor_payout_source
    ON billing.doctor_payout (hospital_id, source_type, source_id, doctor_id)
    WHERE source_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS billing.doctor_payout_payment (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    payout_id      UUID NOT NULL REFERENCES billing.doctor_payout(id) ON DELETE CASCADE,
    amount_qar     NUMERIC(12, 2) NOT NULL CHECK (amount_qar > 0),
    method         VARCHAR(30) NOT NULL DEFAULT 'bank',
    reference      VARCHAR(120),
    paid_on        DATE NOT NULL DEFAULT CURRENT_DATE,
    note           VARCHAR(400),
    paid_by        UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_doctor_payout_payment_payout ON billing.doctor_payout_payment (payout_id, paid_on DESC);

-- Counter on payments and cashier shifts, plus shift method breakdown for UPI/card/cash close.
ALTER TABLE billing.payment
    ADD COLUMN IF NOT EXISTS counter_code VARCHAR(30),
    ADD COLUMN IF NOT EXISTS counter_name VARCHAR(80);

ALTER TABLE billing.shift_cashup
    ADD COLUMN IF NOT EXISTS counter_code VARCHAR(30),
    ADD COLUMN IF NOT EXISTS counter_name VARCHAR(80),
    ADD COLUMN IF NOT EXISTS total_collected_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS method_breakdown JSONB;

CREATE INDEX IF NOT EXISTS idx_payment_counter_period ON billing.payment (received_at, counter_code);

-- Patient credit ledger manual entries (invoices/payments/refunds/credit notes/deposits are derived live).
CREATE TABLE IF NOT EXISTS billing.patient_credit_entry (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    entry_type     VARCHAR(20) NOT NULL CHECK (entry_type IN ('CREDIT', 'DEBIT', 'ADJUSTMENT')),
    source_type    VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    source_id      UUID,
    invoice_id     UUID,
    amount_qar     NUMERIC(12, 2) NOT NULL CHECK (amount_qar > 0),
    reason         VARCHAR(400) NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient_credit_entry_patient ON billing.patient_credit_entry (hospital_id, patient_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS billing.credit_follow_up (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    invoice_id          UUID,
    owner_id            UUID,
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CONTACTED', 'PROMISED', 'ESCALATED', 'RESOLVED')),
    promised_amount_qar NUMERIC(12, 2),
    promised_date       DATE,
    next_follow_up_date DATE,
    last_contact_at     TIMESTAMPTZ,
    notes               VARCHAR(400),
    resolution_note     VARCHAR(400),
    resolved_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_credit_follow_up_hospital ON billing.credit_follow_up (hospital_id, status, next_follow_up_date);

CREATE TABLE IF NOT EXISTS billing.collection_reminder (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    invoice_id     UUID,
    channel        VARCHAR(20) NOT NULL DEFAULT 'SMS' CHECK (channel IN ('SMS', 'WHATSAPP', 'CALL', 'EMAIL', 'LETTER')),
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SENT', 'CANCELLED')),
    due_date       DATE,
    amount_due_qar NUMERIC(12, 2),
    message        VARCHAR(500) NOT NULL,
    sent_at        TIMESTAMPTZ,
    sent_by        UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_collection_reminder_hospital ON billing.collection_reminder (hospital_id, status, due_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'billing', 'manage', 'credit', 'Manage patient credit adjustments, collection follow-ups and reminders')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'billing:manage:credit'),
        ('HOSPITAL_ADMIN', 'billing:manage:credit'),
        ('BILLING_SUPERVISOR', 'billing:manage:credit'),
        ('BILLING_STAFF', 'billing:manage:credit'),
        ('CASHIER', 'billing:manage:credit'),
        ('CFO', 'billing:manage:credit'),
        ('FINANCE_MANAGER', 'billing:manage:credit')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
