-- V344: CPOE, eMAR, BCMA & Critical Result Closed Loop (cpoeops)
-- Order sets, CPOE orders, eMAR administrations, BCMA scans and critical result acknowledgement/escalation.
-- Additive and idempotent. Rollback: drop schema cpoeops cascade and delete cpoeops:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS cpoeops;

CREATE TABLE IF NOT EXISTS cpoeops.order_set (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cpoeops_order_set_code
    ON cpoeops.order_set (hospital_id, code);
CREATE INDEX IF NOT EXISTS idx_cpoeops_order_set_hospital
    ON cpoeops.order_set (hospital_id, active, specialty);

CREATE TABLE IF NOT EXISTS cpoeops.order_set_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    order_set_id UUID NOT NULL REFERENCES cpoeops.order_set (id) ON DELETE CASCADE,
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET')),
    item_name VARCHAR(200) NOT NULL,
    dose VARCHAR(80),
    route VARCHAR(60),
    frequency VARCHAR(60),
    duration_days INT CHECK (duration_days IS NULL OR duration_days >= 0),
    instructions TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cpoeops_order_set_item_set
    ON cpoeops.order_set_item (hospital_id, order_set_id);

CREATE TABLE IF NOT EXISTS cpoeops.cpoe_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    encounter_id UUID,
    order_set_id UUID REFERENCES cpoeops.order_set (id),
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET')),
    item_name VARCHAR(200) NOT NULL,
    dose VARCHAR(80),
    route VARCHAR(60),
    frequency VARCHAR(60),
    priority VARCHAR(20) NOT NULL DEFAULT 'ROUTINE' CHECK (priority IN ('ROUTINE', 'URGENT', 'STAT')),
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED' CHECK (status IN ('ORDERED', 'ACKNOWLEDGED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'HELD')),
    allergy_checked BOOLEAN NOT NULL DEFAULT FALSE,
    renal_checked BOOLEAN NOT NULL DEFAULT FALSE,
    paediatric_checked BOOLEAN NOT NULL DEFAULT FALSE,
    override_reason TEXT,
    ordered_by UUID,
    ordered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cpoeops_order_hospital
    ON cpoeops.cpoe_order (hospital_id, status, order_type);
CREATE INDEX IF NOT EXISTS idx_cpoeops_order_patient
    ON cpoeops.cpoe_order (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_cpoeops_order_set_ref
    ON cpoeops.cpoe_order (hospital_id, order_set_id);

CREATE TABLE IF NOT EXISTS cpoeops.emar_administration (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    cpoe_order_id UUID NOT NULL REFERENCES cpoeops.cpoe_order (id),
    patient_id UUID NOT NULL,
    administered_by UUID,
    administered_at TIMESTAMPTZ,
    dose VARCHAR(80),
    route VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE', 'ADMINISTERED', 'HELD', 'REFUSED', 'MISSED')),
    barcode_verified BOOLEAN NOT NULL DEFAULT FALSE,
    witness_id UUID,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cpoeops_emar_hospital
    ON cpoeops.emar_administration (hospital_id, status, patient_id);
CREATE INDEX IF NOT EXISTS idx_cpoeops_emar_order
    ON cpoeops.emar_administration (hospital_id, cpoe_order_id);

CREATE TABLE IF NOT EXISTS cpoeops.bcma_scan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    emar_administration_id UUID REFERENCES cpoeops.emar_administration (id),
    wristband_code VARCHAR(120) NOT NULL,
    drug_barcode VARCHAR(120) NOT NULL DEFAULT '',
    result VARCHAR(20) NOT NULL CHECK (result IN ('MATCH', 'MISMATCH')),
    scanned_by UUID,
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cpoeops_bcma_hospital
    ON cpoeops.bcma_scan (hospital_id, result, patient_id);
CREATE INDEX IF NOT EXISTS idx_cpoeops_bcma_emar
    ON cpoeops.bcma_scan (hospital_id, emar_administration_id);

CREATE TABLE IF NOT EXISTS cpoeops.critical_result_ack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET')),
    result_summary TEXT NOT NULL,
    critical_value VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'ESCALATED', 'CLOSED')),
    acknowledged_by UUID,
    acknowledged_at TIMESTAMPTZ,
    read_back_by UUID,
    escalated_to UUID,
    escalated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cpoeops_critical_hospital
    ON cpoeops.critical_result_ack (hospital_id, status, order_type);
CREATE INDEX IF NOT EXISTS idx_cpoeops_critical_patient
    ON cpoeops.critical_result_ack (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'cpoeops', 'read', 'order', 'Read CPOE order sets, orders, eMAR, BCMA and critical results'),
    (gen_random_uuid(), 'cpoeops', 'write', 'order', 'Manage CPOE order sets and orders'),
    (gen_random_uuid(), 'cpoeops', 'write', 'emar', 'Record eMAR administrations and BCMA scans'),
    (gen_random_uuid(), 'cpoeops', 'manage', 'critical', 'Acknowledge and escalate critical results')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'cpoeops:read:order'),
        ('SYSTEM_ADMIN', 'cpoeops:write:order'),
        ('SYSTEM_ADMIN', 'cpoeops:write:emar'),
        ('SYSTEM_ADMIN', 'cpoeops:manage:critical'),
        ('HOSPITAL_ADMIN', 'cpoeops:read:order'),
        ('HOSPITAL_ADMIN', 'cpoeops:write:order'),
        ('HOSPITAL_ADMIN', 'cpoeops:write:emar'),
        ('HOSPITAL_ADMIN', 'cpoeops:manage:critical'),
        ('DOCTOR', 'cpoeops:read:order'),
        ('DOCTOR', 'cpoeops:write:order'),
        ('DOCTOR', 'cpoeops:manage:critical'),
        ('NURSE', 'cpoeops:read:order'),
        ('NURSE', 'cpoeops:write:emar'),
        ('NURSE', 'cpoeops:manage:critical'),
        ('PHARMACIST', 'cpoeops:read:order'),
        ('PHARMACIST', 'cpoeops:write:order'),
        ('DEPARTMENT_ADMIN', 'cpoeops:read:order'),
        ('DEPARTMENT_ADMIN', 'cpoeops:write:order'),
        ('DEPARTMENT_ADMIN', 'cpoeops:manage:critical')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
