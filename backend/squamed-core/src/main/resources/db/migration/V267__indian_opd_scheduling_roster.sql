-- V267: Indian OPD scheduling - doctor OPD days/sessions, token caps, visiting consultants,
-- department-wise OPD calendar and emergency duty roster. Additive and idempotent.
-- Rollback note: drop scheduling.emergency_duty_roster, scheduling.opd_session,
-- scheduling.visiting_consultant; drop queue.queue_entry.opd_session_id; remove new scheduling perms/grants.

CREATE TABLE IF NOT EXISTS scheduling.visiting_consultant (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    doctor_id           UUID,
    full_name           VARCHAR(160) NOT NULL,
    registration_number VARCHAR(60),
    qualification       VARCHAR(160),
    specialty           VARCHAR(120),
    department_id       UUID,
    phone               VARCHAR(30),
    email               VARCHAR(150),
    visit_fee_inr       NUMERIC(12,2) NOT NULL DEFAULT 0,
    commission_percent  NUMERIC(5,2) NOT NULL DEFAULT 0,
    active              BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_visiting_consultant_fees CHECK (visit_fee_inr >= 0 AND commission_percent >= 0)
);

CREATE INDEX IF NOT EXISTS idx_visiting_consultant_lookup
    ON scheduling.visiting_consultant (hospital_id, active, full_name);

CREATE TABLE IF NOT EXISTS scheduling.opd_session (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    doctor_id               UUID,
    visiting_consultant_id  UUID REFERENCES scheduling.visiting_consultant(id),
    department_id           UUID,
    weekday                 INTEGER NOT NULL, -- ISO 1=Monday .. 7=Sunday
    -- morning | evening
    session                 VARCHAR(20) NOT NULL DEFAULT 'morning',
    start_time              TIME NOT NULL,
    end_time                TIME NOT NULL,
    token_cap               INTEGER NOT NULL DEFAULT 30,
    room_number             VARCHAR(40),
    -- regular | visiting
    consultant_type         VARCHAR(20) NOT NULL DEFAULT 'regular',
    valid_from              DATE,
    valid_to                DATE,
    active                  BOOLEAN NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_opd_session_weekday CHECK (weekday BETWEEN 1 AND 7),
    CONSTRAINT ck_opd_session_name CHECK (session IN ('morning', 'evening')),
    CONSTRAINT ck_opd_session_window CHECK (end_time > start_time),
    CONSTRAINT ck_opd_session_token_cap CHECK (token_cap > 0),
    CONSTRAINT ck_opd_session_consultant_type CHECK (consultant_type IN ('regular', 'visiting'))
);

CREATE INDEX IF NOT EXISTS idx_opd_session_lookup
    ON scheduling.opd_session (hospital_id, weekday, session, active);
CREATE INDEX IF NOT EXISTS idx_opd_session_doctor
    ON scheduling.opd_session (hospital_id, doctor_id, weekday);
CREATE INDEX IF NOT EXISTS idx_opd_session_department
    ON scheduling.opd_session (hospital_id, department_id, weekday);

CREATE TABLE IF NOT EXISTS scheduling.emergency_duty_roster (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    duty_date     DATE NOT NULL,
    -- morning | evening | night | full_day
    shift         VARCHAR(20) NOT NULL DEFAULT 'morning',
    doctor_id     UUID,
    staff_name    VARCHAR(160),
    department_id UUID,
    duty_role     VARCHAR(60) NOT NULL DEFAULT 'duty_doctor',
    phone         VARCHAR(30),
    notes         VARCHAR(500),
    active        BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_emergency_roster_shift CHECK (shift IN ('morning', 'evening', 'night', 'full_day'))
);

CREATE INDEX IF NOT EXISTS idx_emergency_roster_lookup
    ON scheduling.emergency_duty_roster (hospital_id, duty_date, shift, active);
CREATE INDEX IF NOT EXISTS idx_emergency_roster_department
    ON scheduling.emergency_duty_roster (hospital_id, department_id, duty_date);

ALTER TABLE queue.queue_entry
    ADD COLUMN IF NOT EXISTS opd_session_id UUID;

CREATE INDEX IF NOT EXISTS idx_queue_entry_opd_session
    ON queue.queue_entry (hospital_id, opd_session_id, queue_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'scheduling', 'read',   'opd',    'Read OPD sessions, visiting consultant schedule and OPD calendar'),
    (gen_random_uuid(), 'scheduling', 'write',  'opd',    'Manage doctor OPD sessions and visiting consultants'),
    (gen_random_uuid(), 'scheduling', 'manage', 'roster', 'Manage emergency duty roster')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'scheduling:read:opd'),
        ('SYSTEM_ADMIN', 'scheduling:write:opd'),
        ('SYSTEM_ADMIN', 'scheduling:manage:roster'),
        ('HOSPITAL_ADMIN', 'scheduling:read:opd'),
        ('HOSPITAL_ADMIN', 'scheduling:write:opd'),
        ('HOSPITAL_ADMIN', 'scheduling:manage:roster'),
        ('DEPARTMENT_ADMIN', 'scheduling:read:opd'),
        ('DEPARTMENT_ADMIN', 'scheduling:write:opd'),
        ('DEPARTMENT_ADMIN', 'scheduling:manage:roster'),
        ('RECEPTIONIST', 'scheduling:read:opd'),
        ('RECEPTIONIST', 'scheduling:write:opd'),
        ('RECEPTIONIST', 'scheduling:manage:roster'),
        ('PATIENT_EXPERIENCE_OFFICER', 'scheduling:read:opd'),
        ('PATIENT_EXPERIENCE_OFFICER', 'scheduling:write:opd'),
        ('PATIENT_EXPERIENCE_OFFICER', 'scheduling:manage:roster'),
        ('CONTACT_CENTRE_AGENT', 'scheduling:read:opd'),
        ('CONTACT_CENTRE_AGENT', 'scheduling:write:opd'),
        ('DOCTOR', 'scheduling:read:opd'),
        ('SURGEON', 'scheduling:read:opd'),
        ('ANAESTHESIOLOGIST', 'scheduling:read:opd'),
        ('CMO', 'scheduling:read:opd'),
        ('CMO', 'scheduling:manage:roster'),
        ('COO', 'scheduling:read:opd'),
        ('NURSE', 'scheduling:read:opd'),
        ('READ_ONLY_VIEWER', 'scheduling:read:opd')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
