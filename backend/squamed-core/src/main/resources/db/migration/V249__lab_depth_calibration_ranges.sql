-- V249: lab depth (M11) - instrument calibration records, QC/calibration permission,
-- and pre-seeded reference ranges for common tests.
-- Rollback note: additive only - drop laboratory.calibration_record, delete the
-- laboratory:manage:calibration permission and its role grants, delete seeded ranges.

CREATE TABLE IF NOT EXISTS laboratory.calibration_record (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    instrument             VARCHAR(120) NOT NULL,
    test_code              VARCHAR(50) NOT NULL,
    calibration_type       VARCHAR(40) NOT NULL DEFAULT 'ROUTINE',
    standard_lot           VARCHAR(80),
    expected_value         NUMERIC(14, 4),
    measured_value         NUMERIC(14, 4),
    unit                   VARCHAR(30),
    acceptance_limit_pct   DOUBLE PRECISION NOT NULL DEFAULT 2.0,
    deviation_pct          DOUBLE PRECISION,
    result                 VARCHAR(10) NOT NULL CHECK (result IN ('PASS', 'FAIL')),
    notes                  VARCHAR(600),
    performed_by           UUID,
    performed_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    next_due_at            TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_calibration_record_lookup
    ON laboratory.calibration_record (hospital_id, instrument, test_code, performed_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'laboratory', 'manage', 'calibration', 'Record and review laboratory instrument calibrations')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'laboratory' AND p.action = 'manage' AND p.resource = 'calibration'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'LAB_TECHNICIAN', 'PATHOLOGIST')
ON CONFLICT DO NOTHING;

-- Pre-seed adult reference ranges for common tests as hospital-independent defaults
-- (hospital_id NULL) so fresh databases seeded before the first hospital still have them.
-- Hospitals can add their own overriding ranges; lookup prefers hospital-specific rows.
ALTER TABLE laboratory.lab_reference_range
    ALTER COLUMN hospital_id DROP NOT NULL;

-- Idempotent: keyed by test + sex + age window.
INSERT INTO laboratory.lab_reference_range
    (hospital_id, test_code, sex, age_min_years, age_max_years, range_text, low_value, high_value, is_active)
SELECT NULL, r.test_code, r.sex, r.age_min, r.age_max, r.range_text, r.low_value, r.high_value, TRUE
FROM (
    VALUES
        ('HGB',  'M',   18, 200, '13.0-17.0 g/dL',       13.0,  17.0),
        ('HGB',  'F',   18, 200, '12.0-15.0 g/dL',       12.0,  15.0),
        ('HB',   'M',   18, 200, '13.0-17.0 g/dL',       13.0,  17.0),
        ('HB',   'F',   18, 200, '12.0-15.0 g/dL',       12.0,  15.0),
        ('WBC',  'ANY', 18, 200, '4.0-11.0 x10^9/L',      4.0,  11.0),
        ('TLC',  'ANY', 18, 200, '4000-11000 /uL',        4000, 11000),
        ('PLT',  'ANY', 18, 200, '150-450 x10^9/L',       150,   450),
        ('RBC',  'M',   18, 200, '4.5-5.9 x10^12/L',      4.5,   5.9),
        ('RBC',  'F',   18, 200, '4.1-5.1 x10^12/L',      4.1,   5.1),
        ('HCT',  'M',   18, 200, '40-52 %',                40,    52),
        ('HCT',  'F',   18, 200, '36-46 %',                36,    46),
        ('MCV',  'ANY', 18, 200, '80-100 fL',              80,   100),
        ('GLU',  'ANY', 18, 200, '70-99 mg/dL (fasting)',  70,    99),
        ('FBS',  'ANY', 18, 200, '70-99 mg/dL',            70,    99),
        ('RBS',  'ANY', 18, 200, '70-140 mg/dL',           70,   140),
        ('PPBS', 'ANY', 18, 200, '70-140 mg/dL',           70,   140),
        ('HBA1C','ANY', 18, 200, '4.0-5.6 %',              4.0,   5.6),
        ('CREAT','M',   18, 200, '0.7-1.3 mg/dL',          0.7,   1.3),
        ('CREAT','F',   18, 200, '0.6-1.1 mg/dL',          0.6,   1.1),
        ('UREA', 'ANY', 18, 200, '7-20 mg/dL',             7,     20),
        ('NA',   'ANY', 18, 200, '135-145 mmol/L',         135,   145),
        ('K',    'ANY', 18, 200, '3.5-5.1 mmol/L',         3.5,   5.1),
        ('CL',   'ANY', 18, 200, '98-107 mmol/L',          98,    107),
        ('ALT',  'M',   18, 200, '7-55 U/L',               7,     55),
        ('ALT',  'F',   18, 200, '7-45 U/L',               7,     45),
        ('AST',  'M',   18, 200, '8-48 U/L',               8,     48),
        ('AST',  'F',   18, 200, '8-43 U/L',               8,     43),
        ('ALP',  'ANY', 18, 200, '40-129 U/L',             40,    129),
        ('TBIL', 'ANY', 18, 200, '0.2-1.2 mg/dL',          0.2,   1.2),
        ('TSH',  'ANY', 18, 200, '0.4-4.0 mIU/L',          0.4,   4.0),
        ('CHOL', 'ANY', 18, 200, '0-200 mg/dL',            0,     200),
        ('TRIG', 'ANY', 18, 200, '0-150 mg/dL',            0,     150),
        ('HDL',  'M',   18, 200, '40-90 mg/dL',            40,    90),
        ('HDL',  'F',   18, 200, '50-90 mg/dL',            50,    90),
        ('LDL',  'ANY', 18, 200, '0-100 mg/dL',            0,     100),
        ('CRP',  'ANY', 18, 200, '0-5 mg/L',               0,     5)
) AS r(test_code, sex, age_min, age_max, range_text, low_value, high_value)
WHERE NOT EXISTS (
    SELECT 1
    FROM laboratory.lab_reference_range x
    WHERE x.hospital_id IS NULL
      AND x.test_code = r.test_code
      AND x.sex = r.sex
      AND x.age_min_years = r.age_min
      AND x.age_max_years = r.age_max
);
