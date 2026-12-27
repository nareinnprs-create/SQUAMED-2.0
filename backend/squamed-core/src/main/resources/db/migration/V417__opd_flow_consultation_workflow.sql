-- V417: OPD Flow - Today List, Consult, Orders, Results, Rx, Follow-up
CREATE SCHEMA IF NOT EXISTS opdflow;

CREATE TABLE IF NOT EXISTS opdflow.opd_visit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL,
    doctor_id UUID,
    visit_date DATE NOT NULL,
    token_no VARCHAR(40),
    chief_complaint TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'IN_CONSULT', 'COMPLETED', 'CANCELLED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_opdflow_visit_hospital
    ON opdflow.opd_visit (hospital_id, visit_date, status);
CREATE INDEX IF NOT EXISTS idx_opdflow_visit_patient
    ON opdflow.opd_visit (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS opdflow.opd_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    visit_id UUID,
    patient_id UUID,
    subjective TEXT,
    objective TEXT,
    assessment TEXT,
    plan TEXT,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SIGNED')),
    signed_by UUID,
    signed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_opdflow_note_visit FOREIGN KEY (visit_id) REFERENCES opdflow.opd_visit (id)
);

CREATE INDEX IF NOT EXISTS idx_opdflow_note_hospital
    ON opdflow.opd_note (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_opdflow_note_visit
    ON opdflow.opd_note (hospital_id, visit_id);
CREATE INDEX IF NOT EXISTS idx_opdflow_note_patient
    ON opdflow.opd_note (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS opdflow.opd_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    visit_id UUID,
    patient_id UUID,
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('LAB', 'RADIOLOGY', 'DRUG', 'PROCEDURE', 'REFERRAL')),
    item_name VARCHAR(200) NOT NULL,
    details TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED' CHECK (status IN ('ORDERED', 'ACKNOWLEDGED', 'COMPLETED', 'CANCELLED')),
    ordered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_opdflow_order_visit FOREIGN KEY (visit_id) REFERENCES opdflow.opd_visit (id)
);

CREATE INDEX IF NOT EXISTS idx_opdflow_order_hospital
    ON opdflow.opd_order (hospital_id, status, order_type);
CREATE INDEX IF NOT EXISTS idx_opdflow_order_visit
    ON opdflow.opd_order (hospital_id, visit_id);
CREATE INDEX IF NOT EXISTS idx_opdflow_order_patient
    ON opdflow.opd_order (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS opdflow.opd_result_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    visit_id UUID,
    order_id UUID,
    result_summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REVIEWED', 'ESCALATED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_opdflow_result_visit FOREIGN KEY (visit_id) REFERENCES opdflow.opd_visit (id),
    CONSTRAINT fk_opdflow_result_order FOREIGN KEY (order_id) REFERENCES opdflow.opd_order (id)
);

CREATE INDEX IF NOT EXISTS idx_opdflow_result_hospital
    ON opdflow.opd_result_link (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_opdflow_result_visit
    ON opdflow.opd_result_link (hospital_id, visit_id);
CREATE INDEX IF NOT EXISTS idx_opdflow_result_order
    ON opdflow.opd_result_link (hospital_id, order_id);

CREATE TABLE IF NOT EXISTS opdflow.opd_prescription (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    visit_id UUID,
    patient_id UUID,
    drug_name VARCHAR(200) NOT NULL,
    dose VARCHAR(80),
    frequency VARCHAR(80),
    duration_days INT,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'DISPENSED', 'CANCELLED')),
    issued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_opdflow_prescription_visit FOREIGN KEY (visit_id) REFERENCES opdflow.opd_visit (id)
);

CREATE INDEX IF NOT EXISTS idx_opdflow_prescription_hospital
    ON opdflow.opd_prescription (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_opdflow_prescription_visit
    ON opdflow.opd_prescription (hospital_id, visit_id);
CREATE INDEX IF NOT EXISTS idx_opdflow_prescription_patient
    ON opdflow.opd_prescription (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS opdflow.opd_followup (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    visit_id UUID,
    patient_id UUID,
    follow_up_date DATE,
    instructions TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'MISSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_opdflow_followup_visit FOREIGN KEY (visit_id) REFERENCES opdflow.opd_visit (id)
);

CREATE INDEX IF NOT EXISTS idx_opdflow_followup_hospital
    ON opdflow.opd_followup (hospital_id, status, follow_up_date);
CREATE INDEX IF NOT EXISTS idx_opdflow_followup_visit
    ON opdflow.opd_followup (hospital_id, visit_id);
CREATE INDEX IF NOT EXISTS idx_opdflow_followup_patient
    ON opdflow.opd_followup (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'opdflow', 'read', 'opd', 'Read OPD visits, notes, orders, results, prescriptions and follow-ups'),
    (gen_random_uuid(), 'opdflow', 'write', 'opd', 'Manage OPD visits, notes, orders, results, prescriptions and follow-ups'),
    (gen_random_uuid(), 'opdflow', 'sign', 'note', 'Sign OPD consultation notes')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'opdflow:read:opd'),
        ('SYSTEM_ADMIN', 'opdflow:write:opd'),
        ('SYSTEM_ADMIN', 'opdflow:sign:note'),
        ('HOSPITAL_ADMIN', 'opdflow:read:opd'),
        ('HOSPITAL_ADMIN', 'opdflow:write:opd'),
        ('HOSPITAL_ADMIN', 'opdflow:sign:note'),
        ('RECEPTIONIST', 'opdflow:read:opd'),
        ('RECEPTIONIST', 'opdflow:write:opd'),
        ('FRONT_DESK', 'opdflow:read:opd'),
        ('FRONT_DESK', 'opdflow:write:opd'),
        ('DOCTOR', 'opdflow:read:opd'),
        ('DOCTOR', 'opdflow:write:opd'),
        ('DOCTOR', 'opdflow:sign:note'),
        ('NURSE', 'opdflow:read:opd'),
        ('NURSE', 'opdflow:write:opd'),
        ('NURSE', 'opdflow:sign:note'),
        ('PATIENT_EXPERIENCE_OFFICER', 'opdflow:read:opd'),
        ('DPO', 'opdflow:read:opd')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
