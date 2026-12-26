-- V374: Nursing Plus - Shift Census, Tasks & Acuity
-- Ward shift census, nursing tasks, patient assignments, acuity scoring, handovers,
-- bed turnover and nursing quality checks.
CREATE SCHEMA IF NOT EXISTS nurseplus;

CREATE TABLE IF NOT EXISTS nurseplus.shift_census (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ward VARCHAR(120) NOT NULL,
    shift VARCHAR(20) NOT NULL CHECK (shift IN ('MORNING', 'EVENING', 'NIGHT')),
    census_date DATE NOT NULL,
    total_beds INT NOT NULL CHECK (total_beds >= 0),
    occupied_beds INT NOT NULL CHECK (occupied_beds >= 0),
    admissions INT NOT NULL DEFAULT 0 CHECK (admissions >= 0),
    discharges INT NOT NULL DEFAULT 0 CHECK (discharges >= 0),
    transfers INT NOT NULL DEFAULT 0 CHECK (transfers >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED')),
    submitted_by UUID,
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_census_hospital
    ON nurseplus.shift_census (hospital_id, census_date, shift);
CREATE INDEX IF NOT EXISTS idx_nurseplus_census_ward
    ON nurseplus.shift_census (hospital_id, ward, status);

CREATE TABLE IF NOT EXISTS nurseplus.nursing_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    ward VARCHAR(120),
    task_type VARCHAR(20) NOT NULL CHECK (task_type IN ('MEDICATION', 'VITALS', 'DRESSING', 'ASSESSMENT', 'COLLECTION', 'OTHER')),
    title VARCHAR(200) NOT NULL,
    due_at TIMESTAMPTZ,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'DONE', 'ESCALATED')),
    assigned_to UUID,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_task_hospital
    ON nurseplus.nursing_task (hospital_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_nurseplus_task_patient
    ON nurseplus.nursing_task (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_nurseplus_task_ward
    ON nurseplus.nursing_task (hospital_id, ward, status);

CREATE TABLE IF NOT EXISTS nurseplus.patient_assignment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    ward VARCHAR(120) NOT NULL,
    bed_code VARCHAR(40),
    nurse_name VARCHAR(160) NOT NULL,
    shift VARCHAR(20) NOT NULL CHECK (shift IN ('MORNING', 'EVENING', 'NIGHT')),
    acuity VARCHAR(20) NOT NULL CHECK (acuity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RELEASED')),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_assignment_hospital
    ON nurseplus.patient_assignment (hospital_id, ward, shift, status);
CREATE INDEX IF NOT EXISTS idx_nurseplus_assignment_patient
    ON nurseplus.patient_assignment (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS nurseplus.acuity_score (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    ward VARCHAR(120),
    score INT NOT NULL CHECK (score >= 0),
    level VARCHAR(20) NOT NULL CHECK (level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'REVIEWED')),
    recorded_by UUID,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_acuity_hospital
    ON nurseplus.acuity_score (hospital_id, level, status);
CREATE INDEX IF NOT EXISTS idx_nurseplus_acuity_patient
    ON nurseplus.acuity_score (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS nurseplus.handover_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    ward VARCHAR(120) NOT NULL,
    shift VARCHAR(20) NOT NULL CHECK (shift IN ('MORNING', 'EVENING', 'NIGHT')),
    summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    accepted_by UUID,
    accepted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_handover_hospital
    ON nurseplus.handover_item (hospital_id, ward, shift, status);
CREATE INDEX IF NOT EXISTS idx_nurseplus_handover_patient
    ON nurseplus.handover_item (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS nurseplus.bed_turnover_task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ward VARCHAR(120) NOT NULL,
    bed_code VARCHAR(40) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'HIGH' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
    assigned_to UUID,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_turnover_hospital
    ON nurseplus.bed_turnover_task (hospital_id, ward, status, priority);

CREATE TABLE IF NOT EXISTS nurseplus.nursing_quality_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    ward VARCHAR(120) NOT NULL,
    check_type VARCHAR(120) NOT NULL,
    result VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (result IN ('PASS', 'FAIL')),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'ACTION_REQUIRED')),
    checked_by UUID,
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_nurseplus_quality_hospital
    ON nurseplus.nursing_quality_check (hospital_id, ward, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'nurseplus', 'read', 'ward', 'Read nursing plus shift census, tasks, assignments, acuity, handovers, bed turnover and quality checks'),
    (gen_random_uuid(), 'nurseplus', 'write', 'ward', 'Manage nursing plus tasks, assignments, acuity, handovers, bed turnover and quality checks'),
    (gen_random_uuid(), 'nurseplus', 'manage', 'census', 'Manage nursing plus shift census submission and approval')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'nurseplus:read:ward'),
        ('SYSTEM_ADMIN', 'nurseplus:write:ward'),
        ('SYSTEM_ADMIN', 'nurseplus:manage:census'),
        ('HOSPITAL_ADMIN', 'nurseplus:read:ward'),
        ('HOSPITAL_ADMIN', 'nurseplus:write:ward'),
        ('HOSPITAL_ADMIN', 'nurseplus:manage:census'),
        ('RECEPTIONIST', 'nurseplus:read:ward'),
        ('RECEPTIONIST', 'nurseplus:write:ward'),
        ('RECEPTIONIST', 'nurseplus:manage:census'),
        ('FRONT_DESK', 'nurseplus:read:ward'),
        ('FRONT_DESK', 'nurseplus:write:ward'),
        ('FRONT_DESK', 'nurseplus:manage:census'),
        ('PATIENT_EXPERIENCE_OFFICER', 'nurseplus:read:ward'),
        ('PATIENT_EXPERIENCE_OFFICER', 'nurseplus:write:ward'),
        ('PATIENT_EXPERIENCE_OFFICER', 'nurseplus:manage:census'),
        ('DOCTOR', 'nurseplus:read:ward'),
        ('DOCTOR', 'nurseplus:write:ward'),
        ('DOCTOR', 'nurseplus:manage:census'),
        ('NURSE', 'nurseplus:read:ward'),
        ('NURSE', 'nurseplus:write:ward'),
        ('NURSE', 'nurseplus:manage:census'),
        ('DPO', 'nurseplus:read:ward'),
        ('DPO', 'nurseplus:write:ward'),
        ('DPO', 'nurseplus:manage:census')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
