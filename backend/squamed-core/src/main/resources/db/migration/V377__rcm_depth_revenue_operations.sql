-- V377: RCM Depth - Estimates, Cashier, Refunds, GST/e-Invoice, Payouts, Cost
-- Patient estimates, cashier shifts, refund/waiver approvals, GST invoice exports,
-- doctor payouts, cost allocations and daily reconciliation.
CREATE SCHEMA IF NOT EXISTS rcmdepth;

CREATE TABLE IF NOT EXISTS rcmdepth.patient_estimate (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    package_name VARCHAR(160),
    estimated_amount_inr NUMERIC(14, 2) NOT NULL CHECK (estimated_amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'ACCEPTED', 'EXPIRED')),
    valid_until DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_estimate_hospital
    ON rcmdepth.patient_estimate (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmdepth_estimate_patient
    ON rcmdepth.patient_estimate (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS rcmdepth.cashier_shift (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cashier_name VARCHAR(160) NOT NULL,
    shift_code VARCHAR(40) NOT NULL,
    opening_cash_inr NUMERIC(14, 2) NOT NULL CHECK (opening_cash_inr >= 0),
    closing_cash_inr NUMERIC(14, 2) CHECK (closing_cash_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED', 'RECONCILED')),
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_cashier_shift_hospital
    ON rcmdepth.cashier_shift (hospital_id, status, opened_at);

CREATE TABLE IF NOT EXISTS rcmdepth.refund_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    invoice_ref VARCHAR(120),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    reason VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'PAID')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_refund_hospital
    ON rcmdepth.refund_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmdepth_refund_patient
    ON rcmdepth.refund_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS rcmdepth.waiver_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    invoice_ref VARCHAR(120),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    category VARCHAR(20) NOT NULL CHECK (category IN ('CHARITY', 'WAIVER', 'DISCOUNT')),
    reason VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_waiver_hospital
    ON rcmdepth.waiver_request (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_rcmdepth_waiver_patient
    ON rcmdepth.waiver_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS rcmdepth.gst_invoice_export (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    invoice_ref VARCHAR(120) NOT NULL,
    hsn_sac VARCHAR(20),
    taxable_inr NUMERIC(14, 2) NOT NULL CHECK (taxable_inr >= 0),
    gst_inr NUMERIC(14, 2) NOT NULL CHECK (gst_inr >= 0),
    irn VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'EXPORTED', 'FAILED')),
    exported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_gst_export_hospital
    ON rcmdepth.gst_invoice_export (hospital_id, status);

CREATE TABLE IF NOT EXISTS rcmdepth.doctor_payout (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    doctor_name VARCHAR(160) NOT NULL,
    period VARCHAR(40) NOT NULL,
    gross_inr NUMERIC(14, 2) NOT NULL CHECK (gross_inr >= 0),
    tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tds_inr >= 0),
    net_inr NUMERIC(14, 2) NOT NULL CHECK (net_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_doctor_payout_hospital
    ON rcmdepth.doctor_payout (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS rcmdepth.cost_allocation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cost_center VARCHAR(160) NOT NULL,
    period VARCHAR(40) NOT NULL,
    total_cost_inr NUMERIC(14, 2) NOT NULL CHECK (total_cost_inr >= 0),
    allocation_basis VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ALLOCATED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_cost_allocation_hospital
    ON rcmdepth.cost_allocation (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS rcmdepth.daily_reconciliation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    business_date DATE NOT NULL,
    cash_collected_inr NUMERIC(14, 2) NOT NULL CHECK (cash_collected_inr >= 0),
    stock_value_inr NUMERIC(14, 2) NOT NULL CHECK (stock_value_inr >= 0),
    billed_inr NUMERIC(14, 2) NOT NULL CHECK (billed_inr >= 0),
    variance_inr NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RECONCILED', 'VARIANCE')),
    closed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rcmdepth_reconciliation_hospital
    ON rcmdepth.daily_reconciliation (hospital_id, status, business_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'rcmdepth', 'read', 'revenue', 'Read RCM depth estimates, cashier shifts, refunds, waivers, GST exports, payouts, cost allocations and reconciliation'),
    (gen_random_uuid(), 'rcmdepth', 'write', 'revenue', 'Manage RCM depth estimates, cashier shifts, refunds, waivers, GST exports, payouts, cost allocations and reconciliation'),
    (gen_random_uuid(), 'rcmdepth', 'approve', 'refund', 'Approve or reject RCM depth refund and waiver requests')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'rcmdepth:read:revenue'),
        ('SYSTEM_ADMIN', 'rcmdepth:write:revenue'),
        ('SYSTEM_ADMIN', 'rcmdepth:approve:refund'),
        ('HOSPITAL_ADMIN', 'rcmdepth:read:revenue'),
        ('HOSPITAL_ADMIN', 'rcmdepth:write:revenue'),
        ('HOSPITAL_ADMIN', 'rcmdepth:approve:refund'),
        ('BILLING_STAFF', 'rcmdepth:read:revenue'),
        ('BILLING_STAFF', 'rcmdepth:write:revenue'),
        ('BILLING_STAFF', 'rcmdepth:approve:refund'),
        ('CASHIER', 'rcmdepth:read:revenue'),
        ('CASHIER', 'rcmdepth:write:revenue'),
        ('RECEPTIONIST', 'rcmdepth:read:revenue'),
        ('FRONT_DESK', 'rcmdepth:read:revenue')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
