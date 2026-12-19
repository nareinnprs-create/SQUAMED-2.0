-- V287: payroll/statutory (state-wise PT slabs, statutory profiles, filing outputs),
-- biometric device config/enrolment, ward coverage linkage, staff health/immunization,
-- indemnity insurance and exit clearance. Additive and idempotent.
-- Rollback note: drop the hr.* tables/columns created below.

ALTER TABLE hr.attendance
    ADD COLUMN IF NOT EXISTS ward_id UUID,
    ADD COLUMN IF NOT EXISTS roster_id UUID,
    ADD COLUMN IF NOT EXISTS shift_id UUID;

CREATE INDEX IF NOT EXISTS idx_hr_attendance_ward_day ON hr.attendance (hospital_id, ward_id, work_date);

-- ---------------- payroll / statutory ----------------
CREATE TABLE IF NOT EXISTS hr.employee_statutory_profile (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    employee_id          UUID NOT NULL,
    state                VARCHAR(100) NOT NULL DEFAULT 'DEFAULT',
    pf_uan               VARCHAR(30),
    pf_member            BOOLEAN NOT NULL DEFAULT TRUE,
    pf_exempt            BOOLEAN NOT NULL DEFAULT FALSE,
    esi_ip_number        VARCHAR(40),
    esi_eligible         BOOLEAN NOT NULL DEFAULT TRUE,
    pan                  VARCHAR(20),
    aadhaar_last4        VARCHAR(4),
    bank_account_number  VARCHAR(40),
    bank_ifsc            VARCHAR(20),
    bank_name            VARCHAR(120),
    account_holder_name  VARCHAR(200),
    tds_194j_applicable  BOOLEAN NOT NULL DEFAULT FALSE,
    tds_rate             NUMERIC(5,2) NOT NULL DEFAULT 10,
    biometric_id         VARCHAR(120),
    date_of_joining      DATE,
    exit_date            DATE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_employee_statutory_profile UNIQUE (hospital_id, employee_id)
);
CREATE INDEX IF NOT EXISTS idx_employee_statutory_biometric ON hr.employee_statutory_profile (hospital_id, biometric_id);

CREATE TABLE IF NOT EXISTS hr.professional_tax_slab (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    state          VARCHAR(100) NOT NULL,
    gender         VARCHAR(20) NOT NULL DEFAULT 'ALL',
    min_amount     NUMERIC(12,2) NOT NULL DEFAULT 0,
    max_amount     NUMERIC(12,2),
    monthly_pt     NUMERIC(10,2) NOT NULL DEFAULT 0,
    effective_from DATE NOT NULL DEFAULT DATE '2026-04-01',
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    notes          VARCHAR(400),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pt_slab_scope
    ON hr.professional_tax_slab (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), state, gender, min_amount, effective_from);

CREATE TABLE IF NOT EXISTS hr.statutory_filing (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    payroll_run_id UUID,
    filing_type    VARCHAR(30) NOT NULL,
    period_from    DATE,
    period_to      DATE,
    format         VARCHAR(20) NOT NULL DEFAULT 'CSV',
    file_name      VARCHAR(200),
    content        TEXT,
    employee_count INTEGER NOT NULL DEFAULT 0,
    total_amount   NUMERIC(14,2) NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    reference_no   VARCHAR(80),
    generated_by   UUID,
    generated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_statutory_filing_lookup ON hr.statutory_filing (hospital_id, payroll_run_id, filing_type);

-- ---------------- biometric devices / enrolment ----------------
CREATE TABLE IF NOT EXISTS hr.biometric_device (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    device_code           VARCHAR(80) NOT NULL,
    name                  VARCHAR(200) NOT NULL,
    vendor                VARCHAR(120),
    model                 VARCHAR(120),
    serial_number         VARCHAR(120),
    ip_address            VARCHAR(60),
    port                  INTEGER,
    protocol              VARCHAR(40) NOT NULL DEFAULT 'PUSH_API',
    api_key               VARCHAR(200),
    location              VARCHAR(160),
    ward_id               UUID,
    sync_interval_minutes INTEGER NOT NULL DEFAULT 15,
    direction_mode        VARCHAR(20) NOT NULL DEFAULT 'BOTH',
    active                BOOLEAN NOT NULL DEFAULT TRUE,
    last_sync_at          TIMESTAMPTZ,
    last_punch_at         TIMESTAMPTZ,
    last_sync_status      VARCHAR(30),
    notes                 VARCHAR(600),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_biometric_device_code UNIQUE (hospital_id, device_code)
);
CREATE INDEX IF NOT EXISTS idx_biometric_device_hospital ON hr.biometric_device (hospital_id, active);

CREATE TABLE IF NOT EXISTS hr.biometric_enrollment (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    employee_id  UUID NOT NULL,
    biometric_id VARCHAR(120) NOT NULL,
    device_id    UUID,
    finger_label VARCHAR(40),
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    enrolled_on  DATE NOT NULL DEFAULT CURRENT_DATE,
    notes        VARCHAR(400),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_biometric_enrollment_lookup ON hr.biometric_enrollment (hospital_id, biometric_id, active);

-- ---------------- staff health / immunization / indemnity ----------------
CREATE TABLE IF NOT EXISTS hr.staff_health_check (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    employee_id     UUID NOT NULL,
    check_type      VARCHAR(60) NOT NULL DEFAULT 'ANNUAL_MEDICAL',
    checked_on      DATE NOT NULL,
    valid_until     DATE,
    fitness_status  VARCHAR(30) NOT NULL DEFAULT 'FIT',
    findings        VARCHAR(1000),
    doctor_name     VARCHAR(160),
    facility        VARCHAR(160),
    certificate_ref VARCHAR(160),
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staff_health_hospital ON hr.staff_health_check (hospital_id, employee_id, checked_on DESC);

CREATE TABLE IF NOT EXISTS hr.staff_immunization (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    employee_id     UUID NOT NULL,
    vaccine_name    VARCHAR(120) NOT NULL,
    dose_number     INTEGER NOT NULL DEFAULT 1,
    administered_on DATE NOT NULL,
    next_due_on     DATE,
    batch_number    VARCHAR(80),
    administered_by VARCHAR(160),
    facility        VARCHAR(160),
    certificate_ref VARCHAR(160),
    status          VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_staff_immunization_hospital ON hr.staff_immunization (hospital_id, employee_id, next_due_on);

CREATE TABLE IF NOT EXISTS hr.indemnity_insurance (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    employee_id     UUID NOT NULL,
    policy_number   VARCHAR(100) NOT NULL,
    insurer         VARCHAR(200) NOT NULL,
    policy_type     VARCHAR(40) NOT NULL DEFAULT 'PROFESSIONAL_INDEMNITY',
    sum_insured     NUMERIC(14,2) NOT NULL DEFAULT 0,
    premium_amount  NUMERIC(12,2) NOT NULL DEFAULT 0,
    coverage_start  DATE NOT NULL,
    coverage_end    DATE NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    certificate_ref VARCHAR(160),
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_indemnity_hospital ON hr.indemnity_insurance (hospital_id, employee_id, coverage_end);

-- ---------------- exit clearance ----------------
CREATE TABLE IF NOT EXISTS hr.exit_clearance (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    employee_id          UUID NOT NULL,
    resignation_date     DATE,
    last_working_date    DATE,
    reason               VARCHAR(400),
    status               VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    full_and_final_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes                VARCHAR(600),
    completed_by         UUID,
    completed_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_exit_clearance_hospital ON hr.exit_clearance (hospital_id, employee_id, status);

CREATE TABLE IF NOT EXISTS hr.exit_clearance_item (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    exit_clearance_id UUID NOT NULL,
    department       VARCHAR(80) NOT NULL,
    item_name        VARCHAR(200) NOT NULL,
    mandatory        BOOLEAN NOT NULL DEFAULT TRUE,
    cleared          BOOLEAN NOT NULL DEFAULT FALSE,
    cleared_by       UUID,
    cleared_at       TIMESTAMPTZ,
    remarks          VARCHAR(400),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_exit_clearance_item_clearance ON hr.exit_clearance_item (hospital_id, exit_clearance_id);

-- ---------------- seed Indian state-wise professional tax slabs (global defaults) ----------------
INSERT INTO hr.professional_tax_slab (hospital_id, state, gender, min_amount, max_amount, monthly_pt, effective_from, active, notes)
SELECT NULL, v.state, v.gender, v.min_amount, v.max_amount, v.monthly_pt, DATE '2026-04-01', TRUE, v.notes
FROM (VALUES
    ('MAHARASHTRA', 'MALE',   0,        10000,    0,    'Maharashtra male: nil up to Rs 10,000/month'),
    ('MAHARASHTRA', 'MALE',   10000.01, 15000,    150,  'Maharashtra male: Rs 150/month'),
    ('MAHARASHTRA', 'MALE',   15000.01, NULL,     200,  'Maharashtra male: Rs 200/month'),
    ('MAHARASHTRA', 'FEMALE', 0,        25000,    0,    'Maharashtra female: nil up to Rs 25,000/month'),
    ('MAHARASHTRA', 'FEMALE', 25000.01, NULL,     200,  'Maharashtra female: Rs 200/month'),
    ('KARNATAKA', 'ALL',      0,        15000,    0,    'Karnataka: nil up to Rs 15,000/month'),
    ('KARNATAKA', 'ALL',      15000.01, NULL,     200,  'Karnataka: Rs 200/month'),
    ('TAMIL_NADU', 'ALL',     0,        21000,    0,    'Tamil Nadu: nil up to Rs 21,000/month'),
    ('TAMIL_NADU', 'ALL',     21000.01, 30000,    60,   'Tamil Nadu: Rs 60/month'),
    ('TAMIL_NADU', 'ALL',     30000.01, 45000,    150,  'Tamil Nadu: Rs 150/month'),
    ('TAMIL_NADU', 'ALL',     45000.01, 60000,    300,  'Tamil Nadu: Rs 300/month'),
    ('TAMIL_NADU', 'ALL',     60000.01, NULL,     1090, 'Tamil Nadu: Rs 1,090/month'),
    ('TELANGANA', 'ALL',      0,        15000,    0,    'Telangana: nil up to Rs 15,000/month'),
    ('TELANGANA', 'ALL',      15000.01, NULL,     200,  'Telangana: Rs 200/month'),
    ('ANDHRA_PRADESH', 'ALL', 0,        15000,    0,    'Andhra Pradesh: nil up to Rs 15,000/month'),
    ('ANDHRA_PRADESH', 'ALL', 15000.01, NULL,     200,  'Andhra Pradesh: Rs 200/month'),
    ('GUJARAT', 'ALL',        0,        12000,    0,    'Gujarat: nil up to Rs 12,000/month'),
    ('GUJARAT', 'ALL',        12000.01, NULL,     200,  'Gujarat: Rs 200/month'),
    ('WEST_BENGAL', 'ALL',    0,        10000,    0,    'West Bengal: nil up to Rs 10,000/month'),
    ('WEST_BENGAL', 'ALL',    10000.01, 15000,    110,  'West Bengal: Rs 110/month'),
    ('WEST_BENGAL', 'ALL',    15000.01, 25000,    130,  'West Bengal: Rs 130/month'),
    ('WEST_BENGAL', 'ALL',    25000.01, NULL,     150,  'West Bengal: Rs 150/month'),
    ('KERALA', 'ALL',         0,        12500,    0,    'Kerala: nil up to Rs 12,500/month'),
    ('KERALA', 'ALL',         12500.01, NULL,     200,  'Kerala: Rs 200/month'),
    ('DELHI', 'ALL',          0,        NULL,     0,    'Delhi: no professional tax'),
    ('MADHYA_PRADESH', 'ALL', 0,        18750,    0,    'Madhya Pradesh: nil up to Rs 18,750/month'),
    ('MADHYA_PRADESH', 'ALL', 18750.01, 25000,    125,  'Madhya Pradesh: Rs 125/month'),
    ('MADHYA_PRADESH', 'ALL', 25000.01, 33333,    167,  'Madhya Pradesh: Rs 167/month'),
    ('MADHYA_PRADESH', 'ALL', 33333.01, NULL,     208,  'Madhya Pradesh: Rs 208/month'),
    ('ODISHA', 'ALL',         0,        16000,    0,    'Odisha: nil up to Rs 16,000/month'),
    ('ODISHA', 'ALL',         16000.01, 30000,    150,  'Odisha: Rs 150/month'),
    ('ODISHA', 'ALL',         30000.01, NULL,     200,  'Odisha: Rs 200/month'),
    ('PUNJAB', 'ALL',         0,        15000,    0,    'Punjab: nil up to Rs 15,000/month'),
    ('PUNJAB', 'ALL',         15000.01, NULL,     200,  'Punjab: Rs 200/month'),
    ('HARYANA', 'ALL',        0,        15000,    0,    'Haryana: nil up to Rs 15,000/month'),
    ('HARYANA', 'ALL',        15000.01, NULL,     200,  'Haryana: Rs 200/month'),
    ('RAJASTHAN', 'ALL',      0,        15000,    0,    'Rajasthan: nil up to Rs 15,000/month'),
    ('RAJASTHAN', 'ALL',      15000.01, NULL,     200,  'Rajasthan: Rs 200/month'),
    ('ASSAM', 'ALL',          0,        10000,    0,    'Assam: nil up to Rs 10,000/month'),
    ('ASSAM', 'ALL',          10000.01, 15000,    150,  'Assam: Rs 150/month'),
    ('ASSAM', 'ALL',          15000.01, NULL,     200,  'Assam: Rs 200/month'),
    ('BIHAR', 'ALL',          0,        12500,    0,    'Bihar: nil up to Rs 12,500/month'),
    ('BIHAR', 'ALL',          12500.01, NULL,     200,  'Bihar: Rs 200/month'),
    ('DEFAULT', 'ALL',        0,        15000,    0,    'Default fallback: nil up to Rs 15,000/month'),
    ('DEFAULT', 'ALL',        15000.01, NULL,     200,  'Default fallback: Rs 200/month')
) AS v(state, gender, min_amount, max_amount, monthly_pt, notes)
WHERE NOT EXISTS (
    SELECT 1 FROM hr.professional_tax_slab s
    WHERE s.hospital_id IS NULL AND s.state = v.state AND s.gender = v.gender
      AND s.min_amount = v.min_amount AND s.effective_from = DATE '2026-04-01'
);

-- Per-hospital state-wise statutory settings so each branch can vary PT.
INSERT INTO hr.statutory_setting (hospital_id, state)
SELECT h.id, s.state
FROM hospital_config.hospital h
CROSS JOIN (VALUES ('MAHARASHTRA'), ('KARNATAKA'), ('TAMIL_NADU'), ('TELANGANA'), ('ANDHRA_PRADESH'), ('GUJARAT'), ('WEST_BENGAL'), ('KERALA'), ('DELHI'), ('DEFAULT')) AS s(state)
WHERE NOT EXISTS (
    SELECT 1 FROM hr.statutory_setting x WHERE x.hospital_id = h.id AND x.state = s.state
);

-- Starter biometric device for the demo hospital.
INSERT INTO hr.biometric_device (hospital_id, device_code, name, vendor, model, location, protocol, active)
SELECT h.id, 'BIO-MAIN-01', 'Main Gate Biometric Reader', 'eSSL', 'X990', 'Main Entrance', 'PUSH_API', TRUE
FROM hospital_config.hospital h
WHERE h.code = 'DEMO'
  AND NOT EXISTS (SELECT 1 FROM hr.biometric_device d WHERE d.hospital_id = h.id AND d.device_code = 'BIO-MAIN-01');
