-- V315: India revenue integrity and daily reconciliation (IND-16 / REV-03 / REV-04 / REV-15 / MISS-06)
-- Additive and idempotent: new revenue schema/tables and permissions only.
CREATE SCHEMA IF NOT EXISTS revenue;

CREATE TABLE IF NOT EXISTS revenue.daily_reconciliation (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    business_date             DATE NOT NULL,
    status                    VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'CLOSED', 'CLOSED_WITH_VARIANCE')),
    billed_total_inr          NUMERIC(14, 2) NOT NULL DEFAULT 0,
    collected_total_inr       NUMERIC(14, 2) NOT NULL DEFAULT 0,
    stock_consumed_value_inr  NUMERIC(14, 2) NOT NULL DEFAULT 0,
    variance_inr              NUMERIC(14, 2) NOT NULL DEFAULT 0,
    stock_bill_variance_inr   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    cash_variance_inr         NUMERIC(14, 2) NOT NULL DEFAULT 0,
    opened_by                 UUID,
    opened_at                 TIMESTAMPTZ,
    closed_by                 UUID,
    closed_at                 TIMESTAMPTZ,
    notes                     TEXT,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_revenue_daily_reconciliation_hospital_date UNIQUE (hospital_id, business_date)
);

CREATE INDEX IF NOT EXISTS idx_revenue_daily_reconciliation_hospital_status
    ON revenue.daily_reconciliation (hospital_id, status, business_date DESC);

CREATE TABLE IF NOT EXISTS revenue.waiver_request (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    invoice_id        UUID,
    amount_inr        NUMERIC(14, 2) NOT NULL,
    reason_category   VARCHAR(20) NOT NULL
        CHECK (reason_category IN ('CHARITY', 'INDIGENT', 'SCHEME', 'GOODWILL', 'OTHER')),
    reason            TEXT NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_by      UUID,
    requested_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_by       UUID,
    approved_at       TIMESTAMPTZ,
    approval_notes    TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_revenue_waiver_hospital_status
    ON revenue.waiver_request (hospital_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_revenue_waiver_hospital_patient
    ON revenue.waiver_request (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS revenue.leakage_alert (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    alert_type      VARCHAR(30) NOT NULL
        CHECK (alert_type IN ('UNCHARGED_DISPENSE', 'UNBILLED_CONSUMABLE', 'STOCK_BILL_MISMATCH', 'DUPLICATE_CHARGE', 'PAYMENT_MISMATCH')),
    severity        VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),
    reference_type  VARCHAR(40) NOT NULL,
    reference_id    UUID,
    patient_id      UUID,
    amount_inr      NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED', 'IGNORED')),
    detail          TEXT,
    detected_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_by     UUID,
    resolved_at     TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_revenue_leakage_alert_hospital_status
    ON revenue.leakage_alert (hospital_id, status, severity, detected_at DESC);
CREATE INDEX IF NOT EXISTS idx_revenue_leakage_alert_ref
    ON revenue.leakage_alert (hospital_id, alert_type, reference_type, reference_id);

CREATE TABLE IF NOT EXISTS revenue.scheme_deduction (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    invoice_id      UUID NOT NULL,
    scheme_code     VARCHAR(60) NOT NULL,
    deduction_type  VARCHAR(30) NOT NULL
        CHECK (deduction_type IN ('TPA_DEDUCTION', 'SCHEME_CEILING', 'PACKAGE_EXCESS', 'DISALLOWANCE')),
    amount_inr      NUMERIC(14, 2) NOT NULL,
    reason          TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'RECORDED'
        CHECK (status IN ('RECORDED', 'ADJUSTED')),
    recorded_by     UUID,
    recorded_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_revenue_scheme_deduction_hospital_invoice
    ON revenue.scheme_deduction (hospital_id, invoice_id, recorded_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'revenue', 'read', 'reconciliation', 'Read daily revenue reconciliation, waivers, leakage alerts and scheme deductions'),
    (gen_random_uuid(), 'revenue', 'write', 'reconciliation', 'Open/close daily reconciliation, request waivers, scan leakage and record deductions'),
    (gen_random_uuid(), 'revenue', 'approve', 'waiver', 'Approve or reject revenue waiver requests')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'revenue:read:reconciliation'),
        ('SYSTEM_ADMIN', 'revenue:write:reconciliation'),
        ('SYSTEM_ADMIN', 'revenue:approve:waiver'),
        ('HOSPITAL_ADMIN', 'revenue:read:reconciliation'),
        ('HOSPITAL_ADMIN', 'revenue:write:reconciliation'),
        ('HOSPITAL_ADMIN', 'revenue:approve:waiver'),
        ('BILLING_STAFF', 'revenue:read:reconciliation'),
        ('BILLING_STAFF', 'revenue:write:reconciliation'),
        ('BILLING_SUPERVISOR', 'revenue:read:reconciliation'),
        ('BILLING_SUPERVISOR', 'revenue:write:reconciliation'),
        ('BILLING_SUPERVISOR', 'revenue:approve:waiver'),
        ('CASHIER', 'revenue:read:reconciliation'),
        ('CASHIER', 'revenue:write:reconciliation'),
        ('FINANCE_MANAGER', 'revenue:read:reconciliation'),
        ('FINANCE_MANAGER', 'revenue:write:reconciliation'),
        ('FINANCE_MANAGER', 'revenue:approve:waiver'),
        ('TPA_INSURANCE_DESK', 'revenue:read:reconciliation'),
        ('TPA_INSURANCE_DESK', 'revenue:write:reconciliation')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
