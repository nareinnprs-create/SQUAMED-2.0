-- V370: Clinical Pathways, Order Sets & Safety Case
-- Clinical pathways and steps, order sets and lines, CDS rules and override log,
-- clinical safety cases, hazard log, post-market surveillance and note templates.
CREATE SCHEMA IF NOT EXISTS clinicalpath;

CREATE TABLE IF NOT EXISTS clinicalpath.clinical_pathway (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    pathway_code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    version VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    lock_version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_pathway_hospital
    ON clinicalpath.clinical_pathway (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalpath_pathway_code
    ON clinicalpath.clinical_pathway (hospital_id, pathway_code);

CREATE TABLE IF NOT EXISTS clinicalpath.pathway_step (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    pathway_id UUID REFERENCES clinicalpath.clinical_pathway(id),
    step_order INT NOT NULL,
    step_name VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_step_hospital
    ON clinicalpath.pathway_step (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalpath_step_pathway
    ON clinicalpath.pathway_step (hospital_id, pathway_id, step_order);

CREATE TABLE IF NOT EXISTS clinicalpath.order_set_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_order_set_hospital
    ON clinicalpath.order_set_template (hospital_id, status);

CREATE TABLE IF NOT EXISTS clinicalpath.order_set_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    order_set_template_id UUID REFERENCES clinicalpath.order_set_template(id),
    order_type VARCHAR(40) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    dose VARCHAR(120),
    route VARCHAR(80),
    frequency VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_order_line_hospital
    ON clinicalpath.order_set_line (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalpath_order_line_template
    ON clinicalpath.order_set_line (hospital_id, order_set_template_id);

CREATE TABLE IF NOT EXISTS clinicalpath.cds_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    rule_code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    trigger_type VARCHAR(80),
    condition_summary TEXT,
    action_summary TEXT,
    severity VARCHAR(20) NOT NULL DEFAULT 'INFO',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_cds_rule_hospital
    ON clinicalpath.cds_rule (hospital_id, status);

CREATE TABLE IF NOT EXISTS clinicalpath.cds_override_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    cds_rule_id UUID REFERENCES clinicalpath.cds_rule(id),
    override_reason TEXT,
    overridden_by UUID,
    overridden_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'LOGGED' CHECK (status IN ('LOGGED', 'REVIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_override_hospital
    ON clinicalpath.cds_override_log (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalpath_override_rule
    ON clinicalpath.cds_override_log (hospital_id, cds_rule_id);
CREATE INDEX IF NOT EXISTS idx_clinicalpath_override_patient
    ON clinicalpath.cds_override_log (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalpath.clinical_safety_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    hazard_summary TEXT,
    mitigation TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'RETIRED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_safety_case_hospital
    ON clinicalpath.clinical_safety_case (hospital_id, status);

CREATE TABLE IF NOT EXISTS clinicalpath.hazard_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    hazard_code VARCHAR(60) NOT NULL,
    description TEXT,
    severity VARCHAR(20) NOT NULL,
    likelihood VARCHAR(20),
    risk_score INT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'MITIGATED', 'CLOSED')),
    owner VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_hazard_hospital
    ON clinicalpath.hazard_log (hospital_id, status, severity);

CREATE TABLE IF NOT EXISTS clinicalpath.post_market_surveillance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    product_or_module VARCHAR(200) NOT NULL,
    period VARCHAR(40) NOT NULL,
    adverse_events INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'REVIEWED')),
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_pms_hospital
    ON clinicalpath.post_market_surveillance (hospital_id, status);

CREATE TABLE IF NOT EXISTS clinicalpath.note_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalpath_note_template_hospital
    ON clinicalpath.note_template (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'clinicalpath', 'read', 'case', 'Read clinical pathways, order sets, CDS rules, overrides, safety cases, hazards, surveillance and note templates'),
    (gen_random_uuid(), 'clinicalpath', 'write', 'case', 'Manage clinical pathways, order sets, CDS rules, overrides, safety cases, hazards, surveillance and note templates'),
    (gen_random_uuid(), 'clinicalpath', 'approve', 'pathway', 'Approve or retire clinical pathways')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clinicalpath:read:case'),
        ('SYSTEM_ADMIN', 'clinicalpath:write:case'),
        ('SYSTEM_ADMIN', 'clinicalpath:approve:pathway'),
        ('HOSPITAL_ADMIN', 'clinicalpath:read:case'),
        ('HOSPITAL_ADMIN', 'clinicalpath:write:case'),
        ('HOSPITAL_ADMIN', 'clinicalpath:approve:pathway'),
        ('RECEPTIONIST', 'clinicalpath:read:case'),
        ('RECEPTIONIST', 'clinicalpath:write:case'),
        ('FRONT_DESK', 'clinicalpath:read:case'),
        ('FRONT_DESK', 'clinicalpath:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicalpath:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicalpath:write:case'),
        ('DOCTOR', 'clinicalpath:read:case'),
        ('DOCTOR', 'clinicalpath:write:case'),
        ('DOCTOR', 'clinicalpath:approve:pathway'),
        ('NURSE', 'clinicalpath:read:case'),
        ('NURSE', 'clinicalpath:write:case'),
        ('DPO', 'clinicalpath:read:case'),
        ('DPO', 'clinicalpath:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
