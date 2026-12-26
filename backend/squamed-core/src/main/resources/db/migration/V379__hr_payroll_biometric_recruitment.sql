-- V379: HR Payroll, Biometric, Credentialing & Recruitment
-- Payroll runs, payslips, biometric devices, attendance, credential privileges,
-- visiting consultants, recruitment openings, candidate applications and competency training.
CREATE SCHEMA IF NOT EXISTS hrpay;

CREATE TABLE IF NOT EXISTS hrpay.payroll_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    period_month VARCHAR(20) NOT NULL,
    total_gross_inr NUMERIC(14, 2) NOT NULL CHECK (total_gross_inr >= 0),
    total_pf_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_pf_inr >= 0),
    total_esi_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_esi_inr >= 0),
    total_pt_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_pt_inr >= 0),
    total_tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_tds_inr >= 0),
    total_gratuity_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_gratuity_inr >= 0),
    total_bonus_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_bonus_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_payroll_run_hospital
    ON hrpay.payroll_run (hospital_id, status, period_month);

CREATE TABLE IF NOT EXISTS hrpay.payslip_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    payroll_run_id UUID,
    staff_name VARCHAR(160) NOT NULL,
    gross_inr NUMERIC(14, 2) NOT NULL CHECK (gross_inr >= 0),
    pf_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (pf_inr >= 0),
    esi_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (esi_inr >= 0),
    pt_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (pt_inr >= 0),
    tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tds_inr >= 0),
    net_inr NUMERIC(14, 2) NOT NULL CHECK (net_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPUTED' CHECK (status IN ('COMPUTED', 'APPROVED', 'PAID')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_hrpay_payslip_payroll_run FOREIGN KEY (payroll_run_id) REFERENCES hrpay.payroll_run (id)
);

CREATE INDEX IF NOT EXISTS idx_hrpay_payslip_hospital
    ON hrpay.payslip_line (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_hrpay_payslip_payroll_run
    ON hrpay.payslip_line (payroll_run_id);

CREATE TABLE IF NOT EXISTS hrpay.biometric_device (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    device_code VARCHAR(80) NOT NULL,
    location VARCHAR(160) NOT NULL,
    last_sync_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SYNCED', 'OFFLINE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_biometric_device_hospital
    ON hrpay.biometric_device (hospital_id, status);

CREATE TABLE IF NOT EXISTS hrpay.attendance_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    work_date DATE NOT NULL,
    punch_in TIMESTAMPTZ,
    punch_out TIMESTAMPTZ,
    hours_worked NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT' CHECK (status IN ('PRESENT', 'ABSENT', 'HALF_DAY')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_attendance_hospital
    ON hrpay.attendance_record (hospital_id, status, work_date);
CREATE INDEX IF NOT EXISTS idx_hrpay_attendance_staff
    ON hrpay.attendance_record (hospital_id, staff_name);

CREATE TABLE IF NOT EXISTS hrpay.credential_privilege (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    council_reg_no VARCHAR(80),
    specialty VARCHAR(120),
    privileges TEXT,
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'VERIFIED', 'SUSPENDED', 'EXPIRED')),
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_credential_hospital
    ON hrpay.credential_privilege (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_hrpay_credential_staff
    ON hrpay.credential_privilege (hospital_id, staff_name);

CREATE TABLE IF NOT EXISTS hrpay.visiting_consultant (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    consultant_name VARCHAR(160) NOT NULL,
    specialty VARCHAR(120),
    payout_model VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_visiting_consultant_hospital
    ON hrpay.visiting_consultant (hospital_id, status);

CREATE TABLE IF NOT EXISTS hrpay.recruitment_opening (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    position VARCHAR(160) NOT NULL,
    department VARCHAR(120),
    vacancies INT NOT NULL DEFAULT 1 CHECK (vacancies >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_recruitment_opening_hospital
    ON hrpay.recruitment_opening (hospital_id, status);

CREATE TABLE IF NOT EXISTS hrpay.candidate_application (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    opening_id UUID,
    candidate_name VARCHAR(160) NOT NULL,
    stage VARCHAR(20) NOT NULL DEFAULT 'APPLIED' CHECK (stage IN ('APPLIED', 'SCREENED', 'INTERVIEWED', 'OFFERED', 'HIRED', 'REJECTED')),
    status VARCHAR(20) NOT NULL DEFAULT 'APPLIED' CHECK (status IN ('APPLIED', 'SCREENED', 'INTERVIEWED', 'OFFERED', 'HIRED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_hrpay_application_opening FOREIGN KEY (opening_id) REFERENCES hrpay.recruitment_opening (id)
);

CREATE INDEX IF NOT EXISTS idx_hrpay_application_hospital
    ON hrpay.candidate_application (hospital_id, status, stage);
CREATE INDEX IF NOT EXISTS idx_hrpay_application_opening
    ON hrpay.candidate_application (opening_id);

CREATE TABLE IF NOT EXISTS hrpay.competency_training (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED' CHECK (status IN ('ASSIGNED', 'COMPLETED', 'OVERDUE')),
    completed_on DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hrpay_training_hospital
    ON hrpay.competency_training (hospital_id, status, due_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'hrpay', 'read', 'case', 'Read HR payroll runs, payslips, biometric devices, attendance, credentials, consultants, recruitment and training'),
    (gen_random_uuid(), 'hrpay', 'write', 'case', 'Manage HR biometric devices, attendance, credentials, consultants, recruitment and training'),
    (gen_random_uuid(), 'hrpay', 'manage', 'payroll', 'Create and approve/paid HR payroll runs and payslips')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'hrpay:read:case'),
        ('SYSTEM_ADMIN', 'hrpay:write:case'),
        ('SYSTEM_ADMIN', 'hrpay:manage:payroll'),
        ('HOSPITAL_ADMIN', 'hrpay:read:case'),
        ('HOSPITAL_ADMIN', 'hrpay:write:case'),
        ('HOSPITAL_ADMIN', 'hrpay:manage:payroll'),
        ('HR_ADMIN', 'hrpay:read:case'),
        ('HR_ADMIN', 'hrpay:write:case'),
        ('HR_ADMIN', 'hrpay:manage:payroll'),
        ('DEPARTMENT_ADMIN', 'hrpay:read:case'),
        ('DEPARTMENT_ADMIN', 'hrpay:write:case'),
        ('FINANCE_MANAGER', 'hrpay:read:case'),
        ('FINANCE_MANAGER', 'hrpay:manage:payroll'),
        ('DOCTOR', 'hrpay:read:case'),
        ('NURSE', 'hrpay:read:case'),
        ('READ_ONLY_VIEWER', 'hrpay:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
