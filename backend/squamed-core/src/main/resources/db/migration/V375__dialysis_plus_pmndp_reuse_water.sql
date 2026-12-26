-- V375: Dialysis Plus - PMNDP, dialyzer reuse, water quality, hepatitis isolation,
-- vascular access, anemia protocol, peritoneal dialysis and home dialysis visits.
CREATE SCHEMA IF NOT EXISTS dialysisplus;

CREATE TABLE IF NOT EXISTS dialysisplus.pmndp_claim (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    session_date DATE NOT NULL,
    package_code VARCHAR(80),
    amount_inr NUMERIC(14, 2) NOT NULL CHECK (amount_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'SETTLED', 'REJECTED')),
    submitted_at TIMESTAMPTZ,
    settled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_pmndp_hospital
    ON dialysisplus.pmndp_claim (hospital_id, status, session_date);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_pmndp_patient
    ON dialysisplus.pmndp_claim (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dialysisplus.dialyzer_reuse (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    dialyzer_code VARCHAR(80) NOT NULL,
    reuse_no INT NOT NULL CHECK (reuse_no > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'IN_USE' CHECK (status IN ('IN_USE', 'REPROCESSED', 'DISCARDED')),
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_reuse_hospital
    ON dialysisplus.dialyzer_reuse (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_reuse_code
    ON dialysisplus.dialyzer_reuse (hospital_id, dialyzer_code, reuse_no);

CREATE TABLE IF NOT EXISTS dialysisplus.water_quality_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    location VARCHAR(120) NOT NULL,
    test_type VARCHAR(20) NOT NULL CHECK (test_type IN ('TOC', 'BACTERIAL', 'ENDOTOXIN', 'CHLORINE')),
    result VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (status IN ('PASS', 'WARN', 'FAIL')),
    tested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_water_hospital
    ON dialysisplus.water_quality_log (hospital_id, status, tested_at);

CREATE TABLE IF NOT EXISTS dialysisplus.hepatitis_isolation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    machine_code VARCHAR(60) NOT NULL,
    isolation_type VARCHAR(20) NOT NULL CHECK (isolation_type IN ('HBSAG', 'HCV', 'HIV', 'NONE')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RELEASED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_isolation_hospital
    ON dialysisplus.hepatitis_isolation (hospital_id, status, isolation_type);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_isolation_patient
    ON dialysisplus.hepatitis_isolation (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dialysisplus.vascular_access (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    access_type VARCHAR(20) NOT NULL CHECK (access_type IN ('AV_FISTULA', 'AV_GRAFT', 'CVC', 'PD_CATHETER')),
    site VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'FUNCTIONAL' CHECK (status IN ('FUNCTIONAL', 'STENOSIS', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_access_hospital
    ON dialysisplus.vascular_access (hospital_id, status, access_type);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_access_patient
    ON dialysisplus.vascular_access (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dialysisplus.anemia_protocol (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    hemoglobin_gdl NUMERIC(4, 1) NOT NULL CHECK (hemoglobin_gdl >= 0),
    esa_dose VARCHAR(120),
    iron_status VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ADMINISTERED', 'REVIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_anemia_hospital
    ON dialysisplus.anemia_protocol (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_anemia_patient
    ON dialysisplus.anemia_protocol (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dialysisplus.peritoneal_dialysis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    exchange_type VARCHAR(20) NOT NULL CHECK (exchange_type IN ('CAPD', 'APD')),
    cycles_per_day INT NOT NULL CHECK (cycles_per_day > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED', 'STOPPED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_pd_hospital
    ON dialysisplus.peritoneal_dialysis (hospital_id, status, exchange_type);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_pd_patient
    ON dialysisplus.peritoneal_dialysis (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dialysisplus.home_dialysis_visit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    visit_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'MISSED')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisplus_home_visit_hospital
    ON dialysisplus.home_dialysis_visit (hospital_id, status, visit_date);
CREATE INDEX IF NOT EXISTS idx_dialysisplus_home_visit_patient
    ON dialysisplus.home_dialysis_visit (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dialysisplus', 'read', 'case', 'Read dialysis plus PMNDP, reuse, water, isolation, vascular access, anemia, PD and home visit records'),
    (gen_random_uuid(), 'dialysisplus', 'write', 'case', 'Manage dialysis plus PMNDP, reuse, isolation, vascular access, anemia, PD and home visit records'),
    (gen_random_uuid(), 'dialysisplus', 'manage', 'water', 'Manage dialysis water quality logs and failures')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'dialysisplus:read:case'),
        ('SYSTEM_ADMIN', 'dialysisplus:write:case'),
        ('SYSTEM_ADMIN', 'dialysisplus:manage:water'),
        ('HOSPITAL_ADMIN', 'dialysisplus:read:case'),
        ('HOSPITAL_ADMIN', 'dialysisplus:write:case'),
        ('HOSPITAL_ADMIN', 'dialysisplus:manage:water'),
        ('RECEPTIONIST', 'dialysisplus:read:case'),
        ('RECEPTIONIST', 'dialysisplus:write:case'),
        ('FRONT_DESK', 'dialysisplus:read:case'),
        ('FRONT_DESK', 'dialysisplus:write:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'dialysisplus:read:case'),
        ('PATIENT_EXPERIENCE_OFFICER', 'dialysisplus:write:case'),
        ('DOCTOR', 'dialysisplus:read:case'),
        ('DOCTOR', 'dialysisplus:write:case'),
        ('DOCTOR', 'dialysisplus:manage:water'),
        ('NURSE', 'dialysisplus:read:case'),
        ('NURSE', 'dialysisplus:write:case'),
        ('NURSE', 'dialysisplus:manage:water'),
        ('DPO', 'dialysisplus:read:case'),
        ('DPO', 'dialysisplus:write:case'),
        ('DPO', 'dialysisplus:manage:water')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
