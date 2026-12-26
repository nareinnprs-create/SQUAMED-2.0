-- V365: Blood Bank & Transfusion Plus.
-- Donor camps, appointments, components, NAT, crossmatch, issue, return, reactions,
-- hemovigilance, e-RaktKosh submissions and blood bank licence register. Additive and idempotent.
-- Rollback note: drop schema bloodbankplus cascade and the bloodbankplus:*:* permissions/grants below.
CREATE SCHEMA IF NOT EXISTS bloodbankplus;

CREATE TABLE IF NOT EXISTS bloodbankplus.donor_camp (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    camp_name VARCHAR(200) NOT NULL,
    location VARCHAR(255),
    camp_date DATE NOT NULL,
    organizer VARCHAR(200),
    target_units INT,
    collected_units INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_camp_hospital
    ON bloodbankplus.donor_camp (hospital_id, status, camp_date);

CREATE TABLE IF NOT EXISTS bloodbankplus.donor_appointment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    camp_id UUID REFERENCES bloodbankplus.donor_camp (id) ON DELETE SET NULL,
    donor_name VARCHAR(160) NOT NULL,
    blood_group VARCHAR(10) NOT NULL,
    phone VARCHAR(20),
    appointment_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'BOOKED' CHECK (status IN ('BOOKED', 'DONATED', 'CANCELLED', 'NO_SHOW')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_appointment_hospital
    ON bloodbankplus.donor_appointment (hospital_id, status, appointment_at);
CREATE INDEX IF NOT EXISTS idx_bloodbankplus_appointment_camp
    ON bloodbankplus.donor_appointment (hospital_id, camp_id);

CREATE TABLE IF NOT EXISTS bloodbankplus.blood_component (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    component_code VARCHAR(80) NOT NULL,
    blood_group VARCHAR(10) NOT NULL,
    component_type VARCHAR(20) NOT NULL CHECK (component_type IN ('PRBC', 'FFP', 'PLATELETS', 'CRYO')),
    expiry_date DATE NOT NULL,
    storage_location VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'RESERVED', 'ISSUED', 'EXPIRED', 'DISCARDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_component_hospital
    ON bloodbankplus.blood_component (hospital_id, status, component_type);
CREATE INDEX IF NOT EXISTS idx_bloodbankplus_component_code
    ON bloodbankplus.blood_component (hospital_id, component_code);

CREATE TABLE IF NOT EXISTS bloodbankplus.nat_test (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    component_id UUID REFERENCES bloodbankplus.blood_component (id) ON DELETE SET NULL,
    test_type VARCHAR(20) NOT NULL CHECK (test_type IN ('HIV', 'HBV', 'HCV', 'MALARIA', 'SYPHILIS')),
    result VARCHAR(20) NOT NULL CHECK (result IN ('NON_REACTIVE', 'REACTIVE')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'NON_REACTIVE', 'REACTIVE')),
    tested_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_nat_hospital
    ON bloodbankplus.nat_test (hospital_id, status, test_type);
CREATE INDEX IF NOT EXISTS idx_bloodbankplus_nat_component
    ON bloodbankplus.nat_test (hospital_id, component_id);

CREATE TABLE IF NOT EXISTS bloodbankplus.crossmatch (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    component_id UUID REFERENCES bloodbankplus.blood_component (id) ON DELETE SET NULL,
    compatibility VARCHAR(20) NOT NULL CHECK (compatibility IN ('COMPATIBLE', 'INCOMPATIBLE')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPATIBLE', 'INCOMPATIBLE')),
    performed_by UUID,
    performed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_crossmatch_hospital
    ON bloodbankplus.crossmatch (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_bloodbankplus_crossmatch_component
    ON bloodbankplus.crossmatch (hospital_id, component_id);

CREATE TABLE IF NOT EXISTS bloodbankplus.blood_issue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    component_id UUID REFERENCES bloodbankplus.blood_component (id) ON DELETE SET NULL,
    crossmatch_id UUID REFERENCES bloodbankplus.crossmatch (id) ON DELETE SET NULL,
    issued_by UUID,
    issued_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'TRANSFUSED', 'RETURNED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_issue_hospital
    ON bloodbankplus.blood_issue (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_bloodbankplus_issue_component
    ON bloodbankplus.blood_issue (hospital_id, component_id);

CREATE TABLE IF NOT EXISTS bloodbankplus.blood_return (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    issue_id UUID REFERENCES bloodbankplus.blood_issue (id) ON DELETE SET NULL,
    reason VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'ACCEPTED', 'REJECTED')),
    received_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_return_hospital
    ON bloodbankplus.blood_return (hospital_id, status);

CREATE TABLE IF NOT EXISTS bloodbankplus.transfusion_reaction_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    issue_id UUID REFERENCES bloodbankplus.blood_issue (id) ON DELETE SET NULL,
    reaction_type VARCHAR(120),
    severity VARCHAR(20) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REPORTED' CHECK (status IN ('REPORTED', 'UNDER_REVIEW', 'CLOSED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_reaction_hospital
    ON bloodbankplus.transfusion_reaction_report (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS bloodbankplus.hemovigilance_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    reaction_id UUID REFERENCES bloodbankplus.transfusion_reaction_report (id) ON DELETE SET NULL,
    authority_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_hemovigilance_hospital
    ON bloodbankplus.hemovigilance_report (hospital_id, status);

CREATE TABLE IF NOT EXISTS bloodbankplus.eraktkosh_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    submission_type VARCHAR(80) NOT NULL,
    period VARCHAR(40) NOT NULL,
    units_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUBMITTED', 'ACCEPTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_eraktkosh_hospital
    ON bloodbankplus.eraktkosh_submission (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS bloodbankplus.blood_licence_register (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    licence_no VARCHAR(120) NOT NULL,
    valid_until DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'VALID' CHECK (status IN ('VALID', 'EXPIRING', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_bloodbankplus_licence_hospital
    ON bloodbankplus.blood_licence_register (hospital_id, status, valid_until);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'bloodbankplus', 'read', 'case', 'Read blood bank camps, donors, components, NAT, crossmatch, issues, returns, reactions, hemovigilance, e-RaktKosh and licence register'),
    (gen_random_uuid(), 'bloodbankplus', 'write', 'case', 'Manage blood bank camps, donors, components, NAT, crossmatch, issues, returns, e-RaktKosh and licence register'),
    (gen_random_uuid(), 'bloodbankplus', 'manage', 'hemovigilance', 'Manage transfusion reaction reports and hemovigilance submissions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'bloodbankplus:read:case'),
        ('SYSTEM_ADMIN', 'bloodbankplus:write:case'),
        ('SYSTEM_ADMIN', 'bloodbankplus:manage:hemovigilance'),
        ('HOSPITAL_ADMIN', 'bloodbankplus:read:case'),
        ('HOSPITAL_ADMIN', 'bloodbankplus:write:case'),
        ('HOSPITAL_ADMIN', 'bloodbankplus:manage:hemovigilance'),
        ('RECEPTIONIST', 'bloodbankplus:read:case'),
        ('RECEPTIONIST', 'bloodbankplus:write:case'),
        ('RECEPTIONIST', 'bloodbankplus:manage:hemovigilance'),
        ('FRONT_DESK', 'bloodbankplus:read:case'),
        ('FRONT_DESK', 'bloodbankplus:write:case'),
        ('FRONT_DESK', 'bloodbankplus:manage:hemovigilance'),
        ('PATIENT_EXPERIENCE_OFFICER', 'bloodbankplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'bloodbankplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'bloodbankplus:manage:hemovigilance'),
        ('DOCTOR', 'bloodbankplus:read:case'),
        ('DOCTOR', 'bloodbankplus:write:case'),
        ('DOCTOR', 'bloodbankplus:manage:hemovigilance'),
        ('NURSE', 'bloodbankplus:read:case'),
        ('NURSE', 'bloodbankplus:write:case'),
        ('NURSE', 'bloodbankplus:manage:hemovigilance'),
        ('DPO', 'bloodbankplus:read:case'),
        ('DPO', 'bloodbankplus:write:case'),
        ('DPO', 'bloodbankplus:manage:hemovigilance')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
