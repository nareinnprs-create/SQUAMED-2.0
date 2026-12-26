-- V369: Clinical Chart & Patient 360 Depth
-- Chart notes, clinical orders, patient alerts, care team, chart documents,
-- discharge checklists and referral letters.
CREATE SCHEMA IF NOT EXISTS clinicalchart;

CREATE TABLE IF NOT EXISTS clinicalchart.chart_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    encounter_id UUID,
    note_type VARCHAR(20) NOT NULL CHECK (note_type IN ('PROGRESS', 'CONSULT', 'DISCHARGE', 'REFERRAL', 'DEATH')),
    specialty VARCHAR(120),
    content TEXT,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SIGNED', 'AMENDED')),
    authored_by UUID,
    authored_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    signed_by UUID,
    signed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_note_hospital
    ON clinicalchart.chart_note (hospital_id, status, note_type);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_note_patient
    ON clinicalchart.chart_note (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.clinical_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    encounter_id UUID,
    order_type VARCHAR(20) NOT NULL CHECK (order_type IN ('DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET', 'REFERRAL')),
    item_name VARCHAR(200) NOT NULL,
    details TEXT,
    priority VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED' CHECK (status IN ('ORDERED', 'ACKNOWLEDGED', 'COMPLETED', 'CANCELLED')),
    ordered_by UUID,
    ordered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_order_hospital
    ON clinicalchart.clinical_order (hospital_id, status, order_type);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_order_patient
    ON clinicalchart.clinical_order (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.patient_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    alert_type VARCHAR(20) NOT NULL CHECK (alert_type IN ('ALLERGY', 'ISOLATION', 'FALL_RISK', 'DNR', 'CRITICAL')),
    severity VARCHAR(20) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RESOLVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_alert_hospital
    ON clinicalchart.patient_alert (hospital_id, status, alert_type);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_alert_patient
    ON clinicalchart.patient_alert (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.care_team_member (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    staff_id UUID,
    staff_name VARCHAR(160) NOT NULL,
    role_code VARCHAR(40) NOT NULL,
    specialty VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_care_team_hospital
    ON clinicalchart.care_team_member (hospital_id, status, role_code);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_care_team_patient
    ON clinicalchart.care_team_member (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.chart_document (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    document_type VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    reference_ref VARCHAR(160),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'REQUESTED', 'DELIVERED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_document_hospital
    ON clinicalchart.chart_document (hospital_id, status, document_type);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_document_patient
    ON clinicalchart.chart_document (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.discharge_checklist (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    admission_id UUID,
    item_name VARCHAR(200) NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_discharge_hospital
    ON clinicalchart.discharge_checklist (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_discharge_patient
    ON clinicalchart.discharge_checklist (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS clinicalchart.referral_letter (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    referred_to VARCHAR(200) NOT NULL,
    reason TEXT,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'SENT')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinicalchart_referral_hospital
    ON clinicalchart.referral_letter (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clinicalchart_referral_patient
    ON clinicalchart.referral_letter (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'clinicalchart', 'read', 'chart', 'Read clinical chart notes, orders, alerts, care team, documents, discharge checklist, referrals and timeline'),
    (gen_random_uuid(), 'clinicalchart', 'write', 'chart', 'Manage clinical chart notes, orders, alerts, care team, documents, discharge checklist and referrals'),
    (gen_random_uuid(), 'clinicalchart', 'sign', 'note', 'Sign clinical chart notes')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clinicalchart:read:chart'),
        ('SYSTEM_ADMIN', 'clinicalchart:write:chart'),
        ('SYSTEM_ADMIN', 'clinicalchart:sign:note'),
        ('HOSPITAL_ADMIN', 'clinicalchart:read:chart'),
        ('HOSPITAL_ADMIN', 'clinicalchart:write:chart'),
        ('HOSPITAL_ADMIN', 'clinicalchart:sign:note'),
        ('RECEPTIONIST', 'clinicalchart:read:chart'),
        ('RECEPTIONIST', 'clinicalchart:write:chart'),
        ('FRONT_DESK', 'clinicalchart:read:chart'),
        ('FRONT_DESK', 'clinicalchart:write:chart'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicalchart:read:chart'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clinicalchart:write:chart'),
        ('DOCTOR', 'clinicalchart:read:chart'),
        ('DOCTOR', 'clinicalchart:write:chart'),
        ('DOCTOR', 'clinicalchart:sign:note'),
        ('NURSE', 'clinicalchart:read:chart'),
        ('NURSE', 'clinicalchart:write:chart'),
        ('DPO', 'clinicalchart:read:chart'),
        ('DPO', 'clinicalchart:write:chart')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
