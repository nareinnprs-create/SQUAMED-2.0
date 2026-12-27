-- V421: Pharmacy Counter Flow - queue, scan, FEFO, substitution, label, bill, ward indent and NDPS log
CREATE SCHEMA IF NOT EXISTS pharmacycounter;

CREATE TABLE IF NOT EXISTS pharmacycounter.dispense_queue_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    prescription_ref VARCHAR(120),
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'CALLED', 'DISPENSING', 'COMPLETED')),
    queued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_queue_hospital
    ON pharmacycounter.dispense_queue_item (hospital_id, status, queued_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_queue_patient
    ON pharmacycounter.dispense_queue_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS pharmacycounter.dispense_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    queue_id UUID REFERENCES pharmacycounter.dispense_queue_item(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    drug_name VARCHAR(200) NOT NULL,
    dose VARCHAR(80),
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    batch_no VARCHAR(80),
    expiry_date DATE,
    barcode VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'DISPENSED', 'OUT_OF_STOCK')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_item_hospital
    ON pharmacycounter.dispense_item (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_item_queue
    ON pharmacycounter.dispense_item (hospital_id, queue_id);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_item_barcode
    ON pharmacycounter.dispense_item (hospital_id, barcode);

CREATE TABLE IF NOT EXISTS pharmacycounter.fefo_allocation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dispense_item_id UUID REFERENCES pharmacycounter.dispense_item(id) ON DELETE SET NULL,
    batch_no VARCHAR(80) NOT NULL,
    expiry_date DATE NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ALLOCATED' CHECK (status IN ('ALLOCATED', 'CONSUMED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_fefo_hospital
    ON pharmacycounter.fefo_allocation (hospital_id, status, expiry_date);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_fefo_item
    ON pharmacycounter.fefo_allocation (hospital_id, dispense_item_id);

CREATE TABLE IF NOT EXISTS pharmacycounter.substitution_prompt (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dispense_item_id UUID REFERENCES pharmacycounter.dispense_item(id) ON DELETE SET NULL,
    original_drug VARCHAR(200) NOT NULL,
    generic_drug VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUGGESTED' CHECK (status IN ('SUGGESTED', 'ACCEPTED', 'REJECTED')),
    accepted_by UUID,
    accepted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_substitution_hospital
    ON pharmacycounter.substitution_prompt (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_substitution_item
    ON pharmacycounter.substitution_prompt (hospital_id, dispense_item_id);

CREATE TABLE IF NOT EXISTS pharmacycounter.label_print_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    queue_id UUID REFERENCES pharmacycounter.dispense_queue_item(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    label_text TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_label_hospital
    ON pharmacycounter.label_print_job (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_label_queue
    ON pharmacycounter.label_print_job (hospital_id, queue_id);

CREATE TABLE IF NOT EXISTS pharmacycounter.counter_bill_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    queue_id UUID REFERENCES pharmacycounter.dispense_queue_item(id) ON DELETE SET NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    invoice_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'BILLED', 'FAILED')),
    billed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_bill_hospital
    ON pharmacycounter.counter_bill_link (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_bill_queue
    ON pharmacycounter.counter_bill_link (hospital_id, queue_id);

CREATE TABLE IF NOT EXISTS pharmacycounter.ward_indent (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ward VARCHAR(120) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'FULFILLED', 'CANCELLED')),
    fulfilled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_ward_indent_hospital
    ON pharmacycounter.ward_indent (hospital_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS pharmacycounter.ndps_dispense_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    drug_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    witness_name VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'VERIFIED')),
    dispensed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pharmacycounter_ndps_hospital
    ON pharmacycounter.ndps_dispense_log (hospital_id, status, dispensed_at DESC);
CREATE INDEX IF NOT EXISTS idx_pharmacycounter_ndps_patient
    ON pharmacycounter.ndps_dispense_log (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'pharmacycounter', 'read', 'counter', 'Read pharmacy counter queue, dispense items, FEFO allocations, substitutions, labels, bills, ward indents and NDPS logs'),
    (gen_random_uuid(), 'pharmacycounter', 'write', 'counter', 'Manage pharmacy counter queue, dispense items, FEFO allocations, substitutions, labels, bills and ward indents'),
    (gen_random_uuid(), 'pharmacycounter', 'manage', 'ndps', 'Record and verify NDPS dispense logs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'pharmacycounter:read:counter'),
        ('SYSTEM_ADMIN', 'pharmacycounter:write:counter'),
        ('SYSTEM_ADMIN', 'pharmacycounter:manage:ndps'),
        ('HOSPITAL_ADMIN', 'pharmacycounter:read:counter'),
        ('HOSPITAL_ADMIN', 'pharmacycounter:write:counter'),
        ('HOSPITAL_ADMIN', 'pharmacycounter:manage:ndps'),
        ('PHARMACIST', 'pharmacycounter:read:counter'),
        ('PHARMACIST', 'pharmacycounter:write:counter'),
        ('PHARMACIST', 'pharmacycounter:manage:ndps'),
        ('RECEPTIONIST', 'pharmacycounter:read:counter'),
        ('RECEPTIONIST', 'pharmacycounter:write:counter'),
        ('RECEPTIONIST', 'pharmacycounter:manage:ndps'),
        ('FRONT_DESK', 'pharmacycounter:read:counter'),
        ('FRONT_DESK', 'pharmacycounter:write:counter'),
        ('FRONT_DESK', 'pharmacycounter:manage:ndps'),
        ('PATIENT_EXPERIENCE_OFFICER', 'pharmacycounter:read:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'pharmacycounter:write:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'pharmacycounter:manage:ndps'),
        ('DOCTOR', 'pharmacycounter:read:counter'),
        ('DOCTOR', 'pharmacycounter:write:counter'),
        ('DOCTOR', 'pharmacycounter:manage:ndps'),
        ('NURSE', 'pharmacycounter:read:counter'),
        ('NURSE', 'pharmacycounter:write:counter'),
        ('NURSE', 'pharmacycounter:manage:ndps'),
        ('DPO', 'pharmacycounter:read:counter'),
        ('DPO', 'pharmacycounter:write:counter'),
        ('DPO', 'pharmacycounter:manage:ndps')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
