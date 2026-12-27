-- V416: Front Desk Counter Workflow - search, registration, tokens, advance collection and prints
CREATE SCHEMA IF NOT EXISTS frontdeskflow;

CREATE TABLE IF NOT EXISTS frontdeskflow.counter_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    counter_code VARCHAR(40) NOT NULL,
    staff_id UUID,
    opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_session_hospital
    ON frontdeskflow.counter_session (hospital_id, status, opened_at DESC);

CREATE TABLE IF NOT EXISTS frontdeskflow.patient_search_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    query_text VARCHAR(200) NOT NULL,
    query_type VARCHAR(20) NOT NULL CHECK (query_type IN ('PHONE', 'ABHA', 'NAME', 'MRN', 'AADHAAR')),
    result_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'SEARCHED',
    searched_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_search_hospital
    ON frontdeskflow.patient_search_log (hospital_id, query_type, searched_at DESC);

CREATE TABLE IF NOT EXISTS frontdeskflow.registration_draft (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    phone VARCHAR(30),
    abha_address VARCHAR(100),
    gender VARCHAR(20),
    age_years INT,
    address TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'REGISTERED', 'ABANDONED')),
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_draft_hospital
    ON frontdeskflow.registration_draft (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_frontdeskflow_draft_patient
    ON frontdeskflow.registration_draft (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS frontdeskflow.token_issue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    department VARCHAR(120) NOT NULL,
    token_no VARCHAR(40) NOT NULL,
    counter_code VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'CALLED', 'COMPLETED', 'CANCELLED')),
    issued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    called_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_token_hospital
    ON frontdeskflow.token_issue (hospital_id, status, issued_at DESC);
CREATE INDEX IF NOT EXISTS idx_frontdeskflow_token_patient
    ON frontdeskflow.token_issue (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS frontdeskflow.advance_collection (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    cash_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (cash_inr >= 0),
    upi_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (upi_inr >= 0),
    card_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (card_inr >= 0),
    receipt_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'COLLECTED' CHECK (status IN ('COLLECTED', 'REFUNDED')),
    collected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_advance_hospital
    ON frontdeskflow.advance_collection (hospital_id, status, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_frontdeskflow_advance_patient
    ON frontdeskflow.advance_collection (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS frontdeskflow.counter_print_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    print_type VARCHAR(30) NOT NULL CHECK (print_type IN ('TOKEN', 'REGISTRATION', 'ADVANCE_RECEIPT', 'PASS')),
    reference_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    printed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_frontdeskflow_print_hospital
    ON frontdeskflow.counter_print_job (hospital_id, status, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'frontdeskflow', 'read', 'counter', 'Read front desk counter sessions, search logs, registration drafts, tokens, advances and print jobs'),
    (gen_random_uuid(), 'frontdeskflow', 'write', 'counter', 'Manage front desk search logs, registrations, tokens, advances and print jobs'),
    (gen_random_uuid(), 'frontdeskflow', 'manage', 'session', 'Open and close front desk counter sessions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'frontdeskflow:read:counter'),
        ('SYSTEM_ADMIN', 'frontdeskflow:write:counter'),
        ('SYSTEM_ADMIN', 'frontdeskflow:manage:session'),
        ('HOSPITAL_ADMIN', 'frontdeskflow:read:counter'),
        ('HOSPITAL_ADMIN', 'frontdeskflow:write:counter'),
        ('HOSPITAL_ADMIN', 'frontdeskflow:manage:session'),
        ('RECEPTIONIST', 'frontdeskflow:read:counter'),
        ('RECEPTIONIST', 'frontdeskflow:write:counter'),
        ('RECEPTIONIST', 'frontdeskflow:manage:session'),
        ('FRONT_DESK', 'frontdeskflow:read:counter'),
        ('FRONT_DESK', 'frontdeskflow:write:counter'),
        ('FRONT_DESK', 'frontdeskflow:manage:session'),
        ('PATIENT_EXPERIENCE_OFFICER', 'frontdeskflow:read:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'frontdeskflow:write:counter'),
        ('PATIENT_EXPERIENCE_OFFICER', 'frontdeskflow:manage:session')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
