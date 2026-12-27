-- V424: Billing Counter Flow - estimate, split payment, refund/waiver, cash handover and prints
CREATE SCHEMA IF NOT EXISTS billingcounter;

CREATE TABLE IF NOT EXISTS billingcounter.counter_bill (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    visit_ref VARCHAR(120),
    gross_inr NUMERIC(14, 2) NOT NULL CHECK (gross_inr >= 0),
    discount_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (discount_inr >= 0),
    net_inr NUMERIC(14, 2) NOT NULL CHECK (net_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'PAID', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_bill_hospital
    ON billingcounter.counter_bill (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_billingcounter_bill_patient
    ON billingcounter.counter_bill (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS billingcounter.split_payment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    bill_id UUID REFERENCES billingcounter.counter_bill(id) ON DELETE SET NULL,
    cash_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (cash_inr >= 0),
    upi_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (upi_inr >= 0),
    card_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (card_inr >= 0),
    total_paid_inr NUMERIC(14, 2) NOT NULL CHECK (total_paid_inr >= 0),
    receipt_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_split_hospital
    ON billingcounter.split_payment (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_billingcounter_split_bill
    ON billingcounter.split_payment (hospital_id, bill_id);

CREATE TABLE IF NOT EXISTS billingcounter.counter_estimate (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    package_name VARCHAR(200),
    estimated_inr NUMERIC(14, 2) NOT NULL CHECK (estimated_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'ACCEPTED', 'EXPIRED')),
    valid_until DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_estimate_hospital
    ON billingcounter.counter_estimate (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_billingcounter_estimate_patient
    ON billingcounter.counter_estimate (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS billingcounter.refund_waiver_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    bill_id UUID REFERENCES billingcounter.counter_bill(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    request_type VARCHAR(20) NOT NULL CHECK (request_type IN ('REFUND', 'WAIVER', 'DISCOUNT')),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'PAID')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_refund_hospital
    ON billingcounter.refund_waiver_request (hospital_id, status, request_type, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_billingcounter_refund_bill
    ON billingcounter.refund_waiver_request (hospital_id, bill_id);
CREATE INDEX IF NOT EXISTS idx_billingcounter_refund_patient
    ON billingcounter.refund_waiver_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS billingcounter.cash_handover (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cashier_name VARCHAR(160) NOT NULL,
    shift_code VARCHAR(40) NOT NULL,
    expected_cash_inr NUMERIC(14, 2) NOT NULL CHECK (expected_cash_inr >= 0),
    counted_cash_inr NUMERIC(14, 2) CHECK (counted_cash_inr IS NULL OR counted_cash_inr >= 0),
    variance_inr NUMERIC(14, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED', 'VARIANCE')),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_handover_hospital
    ON billingcounter.cash_handover (hospital_id, status, shift_code, created_at DESC);

CREATE TABLE IF NOT EXISTS billingcounter.counter_print (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    bill_id UUID REFERENCES billingcounter.counter_bill(id) ON DELETE SET NULL,
    print_type VARCHAR(20) NOT NULL CHECK (print_type IN ('INVOICE', 'RECEIPT', 'ESTIMATE')),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_billingcounter_print_hospital
    ON billingcounter.counter_print (hospital_id, status, print_type, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_billingcounter_print_bill
    ON billingcounter.counter_print (hospital_id, bill_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'billingcounter', 'read', 'counter', 'Read billing counter bills, split payments, estimates, refunds, cash handovers and prints'),
    (gen_random_uuid(), 'billingcounter', 'write', 'counter', 'Manage billing counter bills, split payments, estimates, refund requests, cash handovers and prints'),
    (gen_random_uuid(), 'billingcounter', 'approve', 'refund', 'Approve, reject and mark paid billing counter refunds, waivers and discounts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'billingcounter:read:counter'),
        ('SYSTEM_ADMIN', 'billingcounter:write:counter'),
        ('SYSTEM_ADMIN', 'billingcounter:approve:refund'),
        ('HOSPITAL_ADMIN', 'billingcounter:read:counter'),
        ('HOSPITAL_ADMIN', 'billingcounter:write:counter'),
        ('HOSPITAL_ADMIN', 'billingcounter:approve:refund'),
        ('FINANCE_MANAGER', 'billingcounter:read:counter'),
        ('FINANCE_MANAGER', 'billingcounter:write:counter'),
        ('FINANCE_MANAGER', 'billingcounter:approve:refund'),
        ('BILLING_SUPERVISOR', 'billingcounter:read:counter'),
        ('BILLING_SUPERVISOR', 'billingcounter:write:counter'),
        ('BILLING_SUPERVISOR', 'billingcounter:approve:refund'),
        ('BILLING_STAFF', 'billingcounter:read:counter'),
        ('BILLING_STAFF', 'billingcounter:write:counter'),
        ('CASHIER', 'billingcounter:read:counter'),
        ('CASHIER', 'billingcounter:write:counter'),
        ('RECEPTIONIST', 'billingcounter:read:counter'),
        ('RECEPTIONIST', 'billingcounter:write:counter'),
        ('FRONT_DESK', 'billingcounter:read:counter'),
        ('FRONT_DESK', 'billingcounter:write:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'billingcounter:read:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'billingcounter:write:counter')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
