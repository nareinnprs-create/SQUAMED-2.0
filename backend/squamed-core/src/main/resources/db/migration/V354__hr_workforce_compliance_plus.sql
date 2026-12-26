-- V354: HR Workforce Compliance Plus
-- Duty roster, duty hours, credentialing, training, employee health, biometric attendance and payroll runs.
CREATE SCHEMA IF NOT EXISTS hrplus;

CREATE TABLE IF NOT EXISTS hrplus.duty_roster (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    department VARCHAR(120) NOT NULL,
    role_code VARCHAR(40),
    shift_date DATE NOT NULL,
    shift_code VARCHAR(20) NOT NULL CHECK (shift_code IN ('MORNING', 'EVENING', 'NIGHT', 'GENERAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'PUBLISHED', 'COVERED', 'ABSENT')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_duty_roster_hospital
    ON hrplus.duty_roster (hospital_id, shift_date, status);
CREATE INDEX IF NOT EXISTS idx_hrplus_duty_roster_staff
    ON hrplus.duty_roster (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.duty_hours_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    work_date DATE NOT NULL,
    hours_worked NUMERIC(5, 2) NOT NULL CHECK (hours_worked >= 0),
    overtime_hours NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (overtime_hours >= 0),
    night_shift BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'APPROVED', 'FLAGGED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_duty_hours_hospital
    ON hrplus.duty_hours_log (hospital_id, work_date, status);
CREATE INDEX IF NOT EXISTS idx_hrplus_duty_hours_staff
    ON hrplus.duty_hours_log (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.credentialing_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    council_reg_no VARCHAR(80),
    qualification VARCHAR(160),
    specialty VARCHAR(120),
    privileges TEXT,
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'VERIFIED', 'SUSPENDED', 'EXPIRED')),
    verified_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_credentialing_hospital
    ON hrplus.credentialing_record (hospital_id, status, valid_until);
CREATE INDEX IF NOT EXISTS idx_hrplus_credentialing_staff
    ON hrplus.credentialing_record (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.training_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    category VARCHAR(80),
    completed_on DATE,
    score_pct INT CHECK (score_pct IS NULL OR (score_pct >= 0 AND score_pct <= 100)),
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED', 'COMPLETED', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_training_hospital
    ON hrplus.training_record (hospital_id, status, category);
CREATE INDEX IF NOT EXISTS idx_hrplus_training_staff
    ON hrplus.training_record (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.employee_health_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    record_type VARCHAR(20) NOT NULL CHECK (record_type IN ('IMMUNISATION', 'NEEDLE_STICK', 'FITNESS')),
    details TEXT,
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLEARED', 'FOLLOW_UP')),
    cleared_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    cleared_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_employee_health_hospital
    ON hrplus.employee_health_record (hospital_id, status, record_type);
CREATE INDEX IF NOT EXISTS idx_hrplus_employee_health_staff
    ON hrplus.employee_health_record (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.biometric_attendance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    staff_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    staff_name VARCHAR(160) NOT NULL,
    punch_in TIMESTAMPTZ NOT NULL,
    punch_out TIMESTAMPTZ,
    device_code VARCHAR(60),
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT' CHECK (status IN ('PRESENT', 'ABSENT', 'HALF_DAY')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_biometric_hospital
    ON hrplus.biometric_attendance (hospital_id, punch_in, status);
CREATE INDEX IF NOT EXISTS idx_hrplus_biometric_staff
    ON hrplus.biometric_attendance (hospital_id, staff_id);

CREATE TABLE IF NOT EXISTS hrplus.payroll_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    period_month VARCHAR(7) NOT NULL,
    total_gross_inr NUMERIC(14, 2) NOT NULL CHECK (total_gross_inr >= 0),
    total_pf_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_pf_inr >= 0),
    total_esi_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_esi_inr >= 0),
    total_pt_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_pt_inr >= 0),
    total_tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_tds_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrplus_payroll_run_hospital
    ON hrplus.payroll_run (hospital_id, status, period_month);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'hrplus', 'read', 'case', 'Read HR workforce compliance roster, duty hours, credentialing, training, employee health, biometric attendance and payroll runs'),
    (gen_random_uuid(), 'hrplus', 'write', 'case', 'Manage HR workforce compliance roster, duty hours, credentialing, training, employee health and biometric attendance'),
    (gen_random_uuid(), 'hrplus', 'manage', 'payroll', 'Create, approve and mark payroll runs as paid')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'hrplus:read:case'),
        ('SYSTEM_ADMIN', 'hrplus:write:case'),
        ('SYSTEM_ADMIN', 'hrplus:manage:payroll'),
        ('HOSPITAL_ADMIN', 'hrplus:read:case'),
        ('HOSPITAL_ADMIN', 'hrplus:write:case'),
        ('HOSPITAL_ADMIN', 'hrplus:manage:payroll'),
        ('HR_ADMIN', 'hrplus:read:case'),
        ('HR_ADMIN', 'hrplus:write:case'),
        ('HR_ADMIN', 'hrplus:manage:payroll'),
        ('DEPARTMENT_ADMIN', 'hrplus:read:case'),
        ('DEPARTMENT_ADMIN', 'hrplus:write:case'),
        ('DOCTOR', 'hrplus:read:case'),
        ('NURSE', 'hrplus:read:case'),
        ('READ_ONLY_VIEWER', 'hrplus:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
