-- V286: Indian hospital organogram/seats, visiting consultant contracts/sessions/payouts,
-- credentialing enforcement policy + audit log. Additive and idempotent.
-- Rollback note: drop the hr.organogram_*, hr.consultant*, credentialing.* tables and new roles.

CREATE SCHEMA IF NOT EXISTS credentialing;

-- New Indian hospital seats that did not exist as roles before.
INSERT INTO identity.role (name, display_name, description, is_system)
VALUES
    ('TPA_INSURANCE_DESK', 'TPA / Insurance Desk', 'TPA and insurer coordination, pre-authorisation and claim follow-up', TRUE),
    ('MRD_OFFICER', 'MRD / Medical Records Officer', 'Medical records, coding queries, record retrieval and statutory registers', TRUE),
    ('RMO', 'RMO / Duty Doctor', 'Resident Medical Officer and duty doctor cover for wards and emergency', TRUE),
    ('RESIDENT_DOCTOR', 'Resident / Junior Doctor', 'Junior doctor working under a consultant or RMO', TRUE),
    ('VISITING_CONSULTANT', 'Visiting Consultant', 'Visiting consultant OPD sessions, prescribing and consultation share', TRUE),
    ('ADMISSION_DISCHARGE_DESK', 'Admission / Discharge Desk', 'Admission, bed allocation and discharge clearance desk', TRUE),
    ('PHARMACY_ASSISTANT', 'Pharmacy Assistant', 'Dispensing support, stock handling and pharmacy billing support', TRUE),
    ('PHLEBOTOMIST', 'Phlebotomist', 'Sample collection, phlebotomy and lab handover', TRUE),
    ('OT_TECHNICIAN', 'OT Technician', 'Operation theatre preparation, equipment and case support', TRUE),
    ('BIOMEDICAL_ENGINEER', 'Biomedical Engineer', 'Biomedical equipment maintenance, calibration and safety checks', TRUE),
    ('SECURITY_OFFICER', 'Security Officer', 'Hospital security, access control and incident response', TRUE),
    ('AMBULANCE_EMT', 'Ambulance EMT', 'Ambulance emergency medical technician and patient transport', TRUE),
    ('HOUSEKEEPING_SUPERVISOR', 'Housekeeping Supervisor', 'Housekeeping, bed turnaround and infection-control cleaning supervision', TRUE),
    ('INFECTION_CONTROL_NURSE', 'Infection Control Nurse', 'HAI surveillance, isolation and hand-hygiene compliance', TRUE),
    ('TRANSPLANT_COORDINATOR', 'Transplant Coordinator', 'Organ/tissue transplant coordination, consent and registry', TRUE),
    ('BLOOD_BANK_TECHNICIAN', 'Blood Bank Technician', 'Blood bank grouping, cross-match, issue and cold-chain records', TRUE)
ON CONFLICT (name) DO NOTHING;

-- ---------------- organogram / seats ----------------
CREATE TABLE IF NOT EXISTS hr.organogram_seat (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    code               VARCHAR(80) NOT NULL,
    title              VARCHAR(200) NOT NULL,
    department         VARCHAR(120),
    cadre              VARCHAR(40) NOT NULL DEFAULT 'ADMIN',
    role_name          VARCHAR(100) NOT NULL,
    reports_to_seat_id UUID,
    level_no           INTEGER NOT NULL DEFAULT 1,
    employment_type    VARCHAR(30) NOT NULL DEFAULT 'FULL_TIME',
    headcount          INTEGER NOT NULL DEFAULT 1,
    nabh_required      BOOLEAN NOT NULL DEFAULT FALSE,
    critical_role      BOOLEAN NOT NULL DEFAULT FALSE,
    description        VARCHAR(600),
    active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_organogram_seat_code UNIQUE (hospital_id, code)
);
CREATE INDEX IF NOT EXISTS idx_organogram_seat_hospital ON hr.organogram_seat (hospital_id, level_no, title);
CREATE INDEX IF NOT EXISTS idx_organogram_seat_reports ON hr.organogram_seat (hospital_id, reports_to_seat_id);

CREATE TABLE IF NOT EXISTS hr.organogram_assignment (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    seat_id            UUID NOT NULL,
    employee_id        UUID NOT NULL,
    user_id            UUID,
    effective_from     DATE NOT NULL DEFAULT CURRENT_DATE,
    effective_to       DATE,
    primary_assignment BOOLEAN NOT NULL DEFAULT TRUE,
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes              VARCHAR(600),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_organogram_assignment_seat ON hr.organogram_assignment (hospital_id, seat_id, status);
CREATE INDEX IF NOT EXISTS idx_organogram_assignment_employee ON hr.organogram_assignment (hospital_id, employee_id, status);

-- ---------------- visiting consultants ----------------
CREATE TABLE IF NOT EXISTS hr.consultant (
    id                                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                         UUID NOT NULL,
    employee_id                         UUID,
    user_id                             UUID,
    doctor_name                         VARCHAR(200) NOT NULL,
    registration_number                 VARCHAR(80),
    qualification                       VARCHAR(255),
    specialty                           VARCHAR(160),
    department                          VARCHAR(120),
    department_id                       UUID,
    consultant_type                     VARCHAR(30) NOT NULL DEFAULT 'VISITING',
    opd_days                            VARCHAR(120),
    sessions_per_week                   INTEGER NOT NULL DEFAULT 2,
    session_fee                         NUMERIC(12,2) NOT NULL DEFAULT 0,
    consultation_share_pct              NUMERIC(5,2) NOT NULL DEFAULT 0,
    tds_pct                             NUMERIC(5,2) NOT NULL DEFAULT 10,
    tds_section                         VARCHAR(20) NOT NULL DEFAULT '194J',
    billing_service_code                VARCHAR(80),
    schedule_template_id                UUID,
    scheduling_visiting_consultant_id   UUID,
    contract_ref                        VARCHAR(120),
    contract_start                      DATE,
    contract_end                        DATE,
    onboarding_status                   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    pan                                 VARCHAR(20),
    bank_account_number                 VARCHAR(40),
    bank_ifsc                           VARCHAR(20),
    bank_name                           VARCHAR(120),
    phone                               VARCHAR(30),
    email                               VARCHAR(150),
    status                              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes                               VARCHAR(600),
    created_at                          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                          UUID,
    updated_by                          UUID,
    version                             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_consultant_hospital ON hr.consultant (hospital_id, status, doctor_name);
CREATE INDEX IF NOT EXISTS idx_consultant_employee ON hr.consultant (hospital_id, employee_id);

CREATE TABLE IF NOT EXISTS hr.consultant_session (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    consultant_id       UUID NOT NULL,
    schedule_template_id UUID,
    opd_session_id      UUID,
    department_id       UUID,
    session_date        DATE NOT NULL,
    weekday             INTEGER,
    start_time          TIME NOT NULL,
    end_time            TIME NOT NULL,
    session_type        VARCHAR(30) NOT NULL DEFAULT 'OPD',
    room                VARCHAR(80),
    token_cap           INTEGER NOT NULL DEFAULT 30,
    fee_amount          NUMERIC(12,2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    notes               VARCHAR(400),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_consultant_session_lookup ON hr.consultant_session (hospital_id, consultant_id, session_date);

CREATE TABLE IF NOT EXISTS hr.consultant_onboarding_item (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    consultant_id  UUID NOT NULL,
    item_code      VARCHAR(60) NOT NULL,
    item_name      VARCHAR(200) NOT NULL,
    mandatory      BOOLEAN NOT NULL DEFAULT TRUE,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    due_on         DATE,
    completed_on   DATE,
    verified_by    UUID,
    document_ref   VARCHAR(200),
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_consultant_onboarding_item UNIQUE (consultant_id, item_code)
);
CREATE INDEX IF NOT EXISTS idx_consultant_onboarding_consultant ON hr.consultant_onboarding_item (hospital_id, consultant_id, status);

CREATE TABLE IF NOT EXISTS hr.consultant_payout (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    consultant_id             UUID NOT NULL,
    period_start              DATE NOT NULL,
    period_end                DATE NOT NULL,
    sessions_count            INTEGER NOT NULL DEFAULT 0,
    session_fee_total         NUMERIC(14,2) NOT NULL DEFAULT 0,
    consultation_gross        NUMERIC(14,2) NOT NULL DEFAULT 0,
    consultation_share_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    tds_section               VARCHAR(20) NOT NULL DEFAULT '194J',
    tds_rate                  NUMERIC(5,2) NOT NULL DEFAULT 0,
    tds_amount                NUMERIC(14,2) NOT NULL DEFAULT 0,
    other_deductions          NUMERIC(14,2) NOT NULL DEFAULT 0,
    net_payout                NUMERIC(14,2) NOT NULL DEFAULT 0,
    status                    VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    invoice_ref               VARCHAR(120),
    billing_ref               UUID,
    notes                     VARCHAR(600),
    approved_by               UUID,
    approved_at               TIMESTAMPTZ,
    paid_at                   TIMESTAMPTZ,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_consultant_payout_lookup ON hr.consultant_payout (hospital_id, consultant_id, period_start DESC);

-- ---------------- credentialing enforcement ----------------
CREATE TABLE IF NOT EXISTS credentialing.policy (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    enforce_scheduling BOOLEAN NOT NULL DEFAULT TRUE,
    enforce_prescribing BOOLEAN NOT NULL DEFAULT TRUE,
    enforce_ot_booking BOOLEAN NOT NULL DEFAULT TRUE,
    strict_mode        BOOLEAN NOT NULL DEFAULT FALSE,
    grace_days         INTEGER NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_credentialing_policy_hospital UNIQUE (hospital_id)
);

CREATE TABLE IF NOT EXISTS credentialing.enforcement_log (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    actor_user_id   UUID,
    subject_user_id UUID,
    employee_id     UUID,
    action          VARCHAR(40) NOT NULL,
    endpoint        VARCHAR(240),
    allowed         BOOLEAN NOT NULL,
    reason          VARCHAR(120) NOT NULL,
    privilege_id    UUID,
    credential_id   UUID,
    context_ref     VARCHAR(200),
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_credentialing_log_hospital ON credentialing.enforcement_log (hospital_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_credentialing_log_subject ON credentialing.enforcement_log (hospital_id, subject_user_id, action, occurred_at DESC);
