-- V429: Billable Event & Charge Capture Engine
-- Event catalogue, captured charges, postings, reversals, payer rules and daily reconciliation.
CREATE SCHEMA IF NOT EXISTS chargeengine;

CREATE TABLE IF NOT EXISTS chargeengine.billable_event_type (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    event_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    default_price_inr NUMERIC(14, 2),
    tax_pct NUMERIC(5, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_chargeengine_event_type_code UNIQUE (hospital_id, event_code)
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_event_type_hospital
    ON chargeengine.billable_event_type (hospital_id, status);

CREATE TABLE IF NOT EXISTS chargeengine.charge_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    encounter_id UUID,
    event_code VARCHAR(60) NOT NULL,
    source_ref VARCHAR(160),
    quantity NUMERIC(12, 2) NOT NULL DEFAULT 1,
    unit_price_inr NUMERIC(14, 2) NOT NULL,
    total_inr NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CAPTURED' CHECK (status IN ('CAPTURED', 'POSTED', 'REVERSED')),
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_event_hospital
    ON chargeengine.charge_event (hospital_id, status, captured_at);
CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_event_patient
    ON chargeengine.charge_event (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_event_code
    ON chargeengine.charge_event (hospital_id, event_code);

CREATE TABLE IF NOT EXISTS chargeengine.charge_posting (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    charge_event_id UUID REFERENCES chargeengine.charge_event(id),
    invoice_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('POSTED', 'FAILED')),
    posted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_posting_hospital
    ON chargeengine.charge_posting (hospital_id, status, posted_at);
CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_posting_event
    ON chargeengine.charge_posting (charge_event_id);

CREATE TABLE IF NOT EXISTS chargeengine.charge_reversal (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    charge_event_id UUID REFERENCES chargeengine.charge_event(id),
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('POSTED', 'FAILED')),
    reversed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_reversal_hospital
    ON chargeengine.charge_reversal (hospital_id, status, reversed_at);
CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_reversal_event
    ON chargeengine.charge_reversal (charge_event_id);

CREATE TABLE IF NOT EXISTS chargeengine.charge_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    event_code VARCHAR(60) NOT NULL,
    payer_code VARCHAR(60),
    price_inr NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_charge_rule_hospital
    ON chargeengine.charge_rule (hospital_id, status, event_code);

CREATE TABLE IF NOT EXISTS chargeengine.charge_reconciliation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    business_date DATE NOT NULL,
    total_charges_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total_billed_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    variance_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RECONCILED', 'VARIANCE')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chargeengine_reconciliation_hospital
    ON chargeengine.charge_reconciliation (hospital_id, status, business_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'chargeengine', 'read', 'charge', 'Read charge engine event types, charge events, postings, reversals, rules and reconciliation'),
    (gen_random_uuid(), 'chargeengine', 'write', 'charge', 'Capture billable events, postings, rules and reconciliation'),
    (gen_random_uuid(), 'chargeengine', 'reverse', 'charge', 'Reverse posted charges and manage charge reversals')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'chargeengine:read:charge'),
        ('SYSTEM_ADMIN', 'chargeengine:write:charge'),
        ('SYSTEM_ADMIN', 'chargeengine:reverse:charge'),
        ('HOSPITAL_ADMIN', 'chargeengine:read:charge'),
        ('HOSPITAL_ADMIN', 'chargeengine:write:charge'),
        ('HOSPITAL_ADMIN', 'chargeengine:reverse:charge'),
        ('RECEPTIONIST', 'chargeengine:read:charge'),
        ('RECEPTIONIST', 'chargeengine:write:charge'),
        ('FRONT_DESK', 'chargeengine:read:charge'),
        ('FRONT_DESK', 'chargeengine:write:charge'),
        ('DOCTOR', 'chargeengine:read:charge'),
        ('DOCTOR', 'chargeengine:write:charge'),
        ('NURSE', 'chargeengine:read:charge'),
        ('NURSE', 'chargeengine:write:charge')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
