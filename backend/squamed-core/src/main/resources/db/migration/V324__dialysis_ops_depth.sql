-- V324: India Dialysis depth module (CLN-14 / IND-08 / PMNDP).
-- Schema dialysisops: dialysis_session, dialysis_prescription, dialysis_water_quality,
-- dialysis_access, dialysis_lab.
-- Additive and idempotent. Rollback note: drop schema dialysisops cascade and delete the
-- dialysisops:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS dialysisops;

CREATE TABLE IF NOT EXISTS dialysisops.dialysis_session (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    admission_id           UUID,
    session_date           DATE NOT NULL DEFAULT CURRENT_DATE,
    shift                  VARCHAR(20) NOT NULL,
    pre_weight_kg          DOUBLE PRECISION,
    post_weight_kg         DOUBLE PRECISION,
    pre_bp_sys             INT,
    pre_bp_dia             INT,
    post_bp_sys            INT,
    post_bp_dia            INT,
    uf_goal_ml             INT,
    uf_achieved_ml         INT,
    blood_flow_ml_min      INT,
    dialysate_flow_ml_min  INT,
    duration_min           INT,
    access_type            VARCHAR(20) NOT NULL,
    dialyzer_reuse_count   INT,
    status                 VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dialysisops_session_shift CHECK (shift IN ('MORNING', 'EVENING', 'NIGHT')),
    CONSTRAINT chk_dialysisops_session_access CHECK (access_type IN ('AV_FISTULA', 'AV_GRAFT', 'CATHETER')),
    CONSTRAINT chk_dialysisops_session_status CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_dialysisops_session_hospital_date
    ON dialysisops.dialysis_session (hospital_id, session_date DESC);
CREATE INDEX IF NOT EXISTS idx_dialysisops_session_patient_date
    ON dialysisops.dialysis_session (patient_id, session_date DESC);
CREATE INDEX IF NOT EXISTS idx_dialysisops_session_hospital_status
    ON dialysisops.dialysis_session (hospital_id, status);

CREATE TABLE IF NOT EXISTS dialysisops.dialysis_prescription (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    dry_weight_kg          DOUBLE PRECISION,
    dialysate_potassium    DOUBLE PRECISION,
    dialysate_calcium      DOUBLE PRECISION,
    dialysate_bicarbonate  DOUBLE PRECISION,
    blood_flow_ml_min      INT,
    duration_min           INT,
    dialyzer_type          VARCHAR(100),
    target_uf_ml           INT,
    active                 BOOLEAN NOT NULL DEFAULT TRUE,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisops_prescription_hospital_active
    ON dialysisops.dialysis_prescription (hospital_id, active);
CREATE INDEX IF NOT EXISTS idx_dialysisops_prescription_patient
    ON dialysisops.dialysis_prescription (patient_id, active);

CREATE TABLE IF NOT EXISTS dialysisops.dialysis_water_quality (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    test_date              DATE NOT NULL DEFAULT CURRENT_DATE,
    sample_point           VARCHAR(120) NOT NULL,
    total_chlorine_mg_l    DOUBLE PRECISION,
    hardness_mg_l          DOUBLE PRECISION,
    bacterial_cfu_ml       DOUBLE PRECISION,
    endotoxin_eu_ml        DOUBLE PRECISION,
    status                 VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    action_taken           TEXT,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dialysisops_water_status CHECK (status IN ('PASS', 'FAIL', 'PENDING'))
);

CREATE INDEX IF NOT EXISTS idx_dialysisops_water_hospital_date
    ON dialysisops.dialysis_water_quality (hospital_id, test_date DESC);
CREATE INDEX IF NOT EXISTS idx_dialysisops_water_hospital_status
    ON dialysisops.dialysis_water_quality (hospital_id, status);

CREATE TABLE IF NOT EXISTS dialysisops.dialysis_access (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    access_type            VARCHAR(20) NOT NULL,
    site                   VARCHAR(120),
    created_date           DATE NOT NULL DEFAULT CURRENT_DATE,
    status                 VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_cannulation_date  DATE,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dialysisops_access_type CHECK (access_type IN ('AV_FISTULA', 'AV_GRAFT', 'CATHETER')),
    CONSTRAINT chk_dialysisops_access_status CHECK (status IN ('ACTIVE', 'FAILED', 'THROMBOSED', 'REVISED'))
);

CREATE INDEX IF NOT EXISTS idx_dialysisops_access_hospital_status
    ON dialysisops.dialysis_access (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dialysisops_access_patient
    ON dialysisops.dialysis_access (patient_id, status);

CREATE TABLE IF NOT EXISTS dialysisops.dialysis_lab (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    session_id             UUID,
    test_date              DATE NOT NULL DEFAULT CURRENT_DATE,
    hemoglobin_g_dl        DOUBLE PRECISION,
    potassium_meq_l        DOUBLE PRECISION,
    creatinine_mg_dl       DOUBLE PRECISION,
    urea_mg_dl             DOUBLE PRECISION,
    albumin_g_dl           DOUBLE PRECISION,
    calcium_mg_dl          DOUBLE PRECISION,
    phosphorus_mg_dl       DOUBLE PRECISION,
    pth_pg_ml              DOUBLE PRECISION,
    epo_dose               VARCHAR(100),
    iron_dose              VARCHAR(100),
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dialysisops_lab_hospital_date
    ON dialysisops.dialysis_lab (hospital_id, test_date DESC);
CREATE INDEX IF NOT EXISTS idx_dialysisops_lab_patient_date
    ON dialysisops.dialysis_lab (patient_id, test_date DESC);

-- Permissions (domain:action:resource => dialysisops:read:case, dialysisops:write:case).
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dialysisops', 'read',  'case', 'View dialysis sessions, prescriptions, water quality, access and labs'),
    (gen_random_uuid(), 'dialysisops', 'write', 'case', 'Record dialysis sessions, prescriptions, water quality, access and labs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    SELECT r.role_name, p.perm
    FROM (VALUES
        ('SYSTEM_ADMIN'),
        ('HOSPITAL_ADMIN'),
        ('DOCTOR'),
        ('NURSE'),
        ('DIALYSIS_NURSE'),
        ('DIALYSIS_TECHNICIAN'),
        ('NEPHROLOGIST')
    ) AS r(role_name)
    CROSS JOIN (VALUES
        ('dialysisops:read:case'),
        ('dialysisops:write:case')
    ) AS p(perm)
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
