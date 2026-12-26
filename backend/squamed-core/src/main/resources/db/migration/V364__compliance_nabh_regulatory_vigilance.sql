-- V364: Compliance, NABH Evidence, Regulatory & Vigilance (Wave 13/14).
-- Schema complianceplus: NABH evidence packs, compliance calendar, M&M cases, outcome registry,
-- PV/device vigilance, rule versions, regulatory alerts, statutory submissions, PCPNDT, MTP,
-- birth/death reports and inspection evidence. Additive and idempotent.
-- Rollback note: drop schema complianceplus cascade and delete the complianceplus:*:* permissions/grants below.
CREATE SCHEMA IF NOT EXISTS complianceplus;

CREATE TABLE IF NOT EXISTS complianceplus.nabh_evidence_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    standard_code VARCHAR(80) NOT NULL,
    chapter VARCHAR(120),
    period VARCHAR(40) NOT NULL,
    evidence_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_nabh_hospital
    ON complianceplus.nabh_evidence_pack (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS complianceplus.compliance_calendar (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    compliance_code VARCHAR(80) NOT NULL,
    title VARCHAR(255) NOT NULL,
    due_date DATE NOT NULL,
    owner VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'OVERDUE')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_calendar_hospital
    ON complianceplus.compliance_calendar (hospital_id, status, due_date);

CREATE TABLE IF NOT EXISTS complianceplus.mm_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    case_date DATE NOT NULL,
    diagnosis TEXT,
    discussion_summary TEXT,
    action_items TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'CLOSED')),
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_mm_hospital
    ON complianceplus.mm_case (hospital_id, status, case_date DESC);
CREATE INDEX IF NOT EXISTS idx_complianceplus_mm_patient
    ON complianceplus.mm_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.outcome_registry_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    registry_code VARCHAR(80) NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    procedure_or_condition VARCHAR(255) NOT NULL,
    outcome VARCHAR(255),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'FOLLOW_UP', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_registry_hospital
    ON complianceplus.outcome_registry_entry (hospital_id, registry_code, status);
CREATE INDEX IF NOT EXISTS idx_complianceplus_registry_patient
    ON complianceplus.outcome_registry_entry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.pv_adverse_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    drug_or_device VARCHAR(255) NOT NULL,
    event_type VARCHAR(30) NOT NULL CHECK (event_type IN ('ADR', 'DEVICE_VIGILANCE')),
    severity VARCHAR(40) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'REPORTED' CHECK (status IN ('REPORTED', 'UNDER_REVIEW', 'SUBMITTED', 'CLOSED')),
    reported_to_authority BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_pv_hospital
    ON complianceplus.pv_adverse_event (hospital_id, status, event_type);
CREATE INDEX IF NOT EXISTS idx_complianceplus_pv_patient
    ON complianceplus.pv_adverse_event (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.regulatory_rule_version (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(80) NOT NULL,
    title VARCHAR(255) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUPERSEDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_complianceplus_rule_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_rule_hospital
    ON complianceplus.regulatory_rule_version (hospital_id, rule_code, status);

CREATE TABLE IF NOT EXISTS complianceplus.regulatory_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(80),
    title VARCHAR(255) NOT NULL,
    impact_assessment TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'CLOSED')),
    acknowledged_by UUID,
    acknowledged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_alert_hospital
    ON complianceplus.regulatory_alert (hospital_id, status, rule_code);

CREATE TABLE IF NOT EXISTS complianceplus.statutory_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    submission_type VARCHAR(30) NOT NULL CHECK (submission_type IN ('PCPNDT', 'BMW', 'NDPS', 'AERB', 'IDSP', 'BIRTH_DEATH', 'NABH', 'GST')),
    period VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUBMITTED', 'ACCEPTED', 'REJECTED')),
    submitted_at TIMESTAMPTZ,
    reference_no VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_submission_hospital
    ON complianceplus.statutory_submission (hospital_id, submission_type, status, period);

CREATE TABLE IF NOT EXISTS complianceplus.pcpndt_form (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    form_type VARCHAR(10) NOT NULL CHECK (form_type IN ('F', 'III')),
    registration_no VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_pcpndt_hospital
    ON complianceplus.pcpndt_form (hospital_id, status, form_type);
CREATE INDEX IF NOT EXISTS idx_complianceplus_pcpndt_patient
    ON complianceplus.pcpndt_form (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.mtp_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    gestation_weeks INTEGER,
    approval_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'COMPLETED', 'REJECTED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_complianceplus_mtp_gestation CHECK (gestation_weeks IS NULL OR gestation_weeks >= 0)
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_mtp_hospital
    ON complianceplus.mtp_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_complianceplus_mtp_patient
    ON complianceplus.mtp_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.birth_death_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id UUID REFERENCES patient.patient_record(id),
    report_type VARCHAR(10) NOT NULL CHECK (report_type IN ('BIRTH', 'DEATH')),
    municipal_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REPORTED', 'REGISTERED')),
    reported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_birthdeath_hospital
    ON complianceplus.birth_death_report (hospital_id, report_type, status);
CREATE INDEX IF NOT EXISTS idx_complianceplus_birthdeath_patient
    ON complianceplus.birth_death_report (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS complianceplus.inspection_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    licence_type VARCHAR(120) NOT NULL,
    evidence_ref VARCHAR(200),
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'VALID' CHECK (status IN ('VALID', 'EXPIRING', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_complianceplus_inspection_hospital
    ON complianceplus.inspection_evidence (hospital_id, status, valid_until);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'complianceplus', 'read', 'compliance', 'Read compliance, NABH evidence, regulatory and vigilance records'),
    (gen_random_uuid(), 'complianceplus', 'write', 'compliance', 'Manage compliance calendar, NABH evidence, M&M, registry, PV, PCPNDT, MTP, birth-death and inspection records'),
    (gen_random_uuid(), 'complianceplus', 'manage', 'regulatory', 'Manage regulatory rule versions, alerts and statutory submissions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'complianceplus:read:compliance'),
        ('SYSTEM_ADMIN', 'complianceplus:write:compliance'),
        ('SYSTEM_ADMIN', 'complianceplus:manage:regulatory'),
        ('HOSPITAL_ADMIN', 'complianceplus:read:compliance'),
        ('HOSPITAL_ADMIN', 'complianceplus:write:compliance'),
        ('HOSPITAL_ADMIN', 'complianceplus:manage:regulatory'),
        ('DOCTOR', 'complianceplus:read:compliance'),
        ('DOCTOR', 'complianceplus:write:compliance'),
        ('DOCTOR', 'complianceplus:manage:regulatory'),
        ('NURSE', 'complianceplus:read:compliance'),
        ('NURSE', 'complianceplus:write:compliance'),
        ('PHARMACIST', 'complianceplus:read:compliance'),
        ('PHARMACIST', 'complianceplus:write:compliance'),
        ('DPO', 'complianceplus:read:compliance'),
        ('DPO', 'complianceplus:write:compliance')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
