-- V266: Indian OPD counter, printable documents, fee rules, patient card and external referrals.
-- Additive and idempotent. Rollback note: drop reception.external_referral_commission,
-- reception.external_referral, reception.opd_case_paper, reception.opd_fee_rule; drop the added
-- reception.visit_registration columns; remove the new reception/patient permissions and grants.

CREATE TABLE IF NOT EXISTS reception.opd_fee_rule (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    department_id         UUID,
    doctor_id             UUID,
    -- new_case | old_case | follow_up
    case_type             VARCHAR(20) NOT NULL DEFAULT 'new_case',
    consultation_fee_inr  NUMERIC(12,2) NOT NULL DEFAULT 0,
    case_paper_fee_inr    NUMERIC(12,2) NOT NULL DEFAULT 0,
    free_follow_up_days   INTEGER,
    active                BOOLEAN NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_opd_fee_rule_case_type CHECK (case_type IN ('new_case', 'old_case', 'follow_up')),
    CONSTRAINT ck_opd_fee_rule_fees CHECK (consultation_fee_inr >= 0 AND case_paper_fee_inr >= 0),
    CONSTRAINT ck_opd_fee_rule_free_days CHECK (free_follow_up_days IS NULL OR free_follow_up_days >= 0)
);

CREATE INDEX IF NOT EXISTS idx_opd_fee_rule_lookup
    ON reception.opd_fee_rule (hospital_id, active, case_type);
CREATE INDEX IF NOT EXISTS idx_opd_fee_rule_department
    ON reception.opd_fee_rule (hospital_id, department_id);
CREATE INDEX IF NOT EXISTS idx_opd_fee_rule_doctor
    ON reception.opd_fee_rule (hospital_id, doctor_id);

ALTER TABLE reception.visit_registration
    ADD COLUMN IF NOT EXISTS case_type VARCHAR(20) NOT NULL DEFAULT 'new_case',
    ADD COLUMN IF NOT EXISTS consultation_fee_inr NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS case_paper_fee_inr NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS total_fee_inr NUMERIC(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS fee_rule_id UUID,
    ADD COLUMN IF NOT EXISTS opd_session_id UUID;

CREATE INDEX IF NOT EXISTS idx_recep_visit_case_type
    ON reception.visit_registration (hospital_id, case_type);
CREATE INDEX IF NOT EXISTS idx_recep_visit_opd_session
    ON reception.visit_registration (hospital_id, opd_session_id);

-- Idempotent starter fee for any hospital already present at migration time; admins can override
-- with department/doctor-specific rules from the reception fee-rules panel.
INSERT INTO reception.opd_fee_rule
    (hospital_id, department_id, doctor_id, case_type, consultation_fee_inr, case_paper_fee_inr, free_follow_up_days)
SELECT h.id, NULL, NULL, 'new_case', 300.00, 50.00, 7
FROM hospital_config.hospital h
WHERE NOT EXISTS (
    SELECT 1 FROM reception.opd_fee_rule r
    WHERE r.hospital_id = h.id AND r.department_id IS NULL AND r.doctor_id IS NULL AND r.case_type = 'new_case'
);

CREATE TABLE IF NOT EXISTS reception.opd_case_paper (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    visit_id               UUID NOT NULL,
    patient_id             UUID NOT NULL,
    doctor_id              UUID,
    department_id          UUID,
    chief_complaint        TEXT,
    history                TEXT,
    examination            TEXT,
    diagnosis              TEXT,
    advice                 TEXT,
    investigations         TEXT,
    follow_up_date         DATE,
    follow_up_instructions TEXT,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, visit_id)
);

CREATE INDEX IF NOT EXISTS idx_opd_case_paper_patient
    ON reception.opd_case_paper (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS reception.external_referral (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                 UUID NOT NULL,
    patient_id                  UUID NOT NULL,
    visit_id                    UUID,
    referral_number             VARCHAR(40) NOT NULL,
    referral_date               DATE NOT NULL DEFAULT CURRENT_DATE,
    referring_doctor_name       VARCHAR(160) NOT NULL,
    referring_doctor_registration VARCHAR(60),
    referring_hospital          VARCHAR(200),
    referring_phone             VARCHAR(30),
    referring_email             VARCHAR(150),
    referred_to_department_id   UUID,
    referred_to_doctor_name     VARCHAR(160),
    referred_to_facility        VARCHAR(200),
    diagnosis                   TEXT,
    reason                      TEXT,
    referral_letter             TEXT,
    -- received | scheduled | consulted | closed | cancelled
    status                      VARCHAR(20) NOT NULL DEFAULT 'received',
    tracking_notes              TEXT,
    closed_at                   TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  UUID,
    updated_by                  UUID,
    version                     BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, referral_number),
    CONSTRAINT ck_external_referral_status CHECK (status IN ('received', 'scheduled', 'consulted', 'closed', 'cancelled'))
);

CREATE INDEX IF NOT EXISTS idx_external_referral_lookup
    ON reception.external_referral (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_external_referral_patient
    ON reception.external_referral (hospital_id, patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS reception.external_referral_commission (
    id                             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                    UUID NOT NULL,
    referral_id                    UUID NOT NULL REFERENCES reception.external_referral(id) ON DELETE CASCADE,
    referring_doctor_name          VARCHAR(160) NOT NULL,
    referring_doctor_registration  VARCHAR(60),
    referring_hospital             VARCHAR(200),
    -- fixed | percentage
    commission_type                VARCHAR(20) NOT NULL DEFAULT 'fixed',
    commission_value               NUMERIC(12,2) NOT NULL DEFAULT 0,
    base_amount_inr                NUMERIC(12,2),
    commission_amount_inr          NUMERIC(12,2) NOT NULL DEFAULT 0,
    -- pending | approved | paid | cancelled
    payout_status                  VARCHAR(20) NOT NULL DEFAULT 'pending',
    payout_date                    DATE,
    payout_reference               VARCHAR(80),
    notes                          TEXT,
    created_at                     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                     UUID,
    updated_by                     UUID,
    version                        BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_ext_ref_commission_type CHECK (commission_type IN ('fixed', 'percentage')),
    CONSTRAINT ck_ext_ref_commission_status CHECK (payout_status IN ('pending', 'approved', 'paid', 'cancelled')),
    CONSTRAINT ck_ext_ref_commission_amount CHECK (commission_amount_inr >= 0 AND commission_value >= 0)
);

CREATE INDEX IF NOT EXISTS idx_ext_ref_commission_referral
    ON reception.external_referral_commission (hospital_id, referral_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ext_ref_commission_status
    ON reception.external_referral_commission (hospital_id, payout_status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'reception', 'read',   'opd',            'Read OPD counter fee rules, case papers and printable documents'),
    (gen_random_uuid(), 'reception', 'write',  'opd',            'Manage OPD case papers and counter documents'),
    (gen_random_uuid(), 'reception', 'read',   'fee',            'Read OPD consultation fee rules'),
    (gen_random_uuid(), 'reception', 'manage', 'fee',            'Create and update OPD consultation fee rules'),
    (gen_random_uuid(), 'reception', 'read',   'referral',       'Read external referral doctor workflow'),
    (gen_random_uuid(), 'reception', 'write',  'referral',       'Create and track external referrals'),
    (gen_random_uuid(), 'reception', 'read',   'referralpayout', 'Read external referral commission and payout records'),
    (gen_random_uuid(), 'reception', 'manage', 'referralpayout', 'Record and settle external referral commission payouts'),
    (gen_random_uuid(), 'patient',   'print',  'card',           'Print patient identity cards')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'reception:read:visit'),
        ('SYSTEM_ADMIN', 'reception:write:visit'),
        ('SYSTEM_ADMIN', 'reception:read:opd'),
        ('SYSTEM_ADMIN', 'reception:write:opd'),
        ('SYSTEM_ADMIN', 'reception:read:fee'),
        ('SYSTEM_ADMIN', 'reception:manage:fee'),
        ('SYSTEM_ADMIN', 'reception:read:referral'),
        ('SYSTEM_ADMIN', 'reception:write:referral'),
        ('SYSTEM_ADMIN', 'reception:read:referralpayout'),
        ('SYSTEM_ADMIN', 'reception:manage:referralpayout'),
        ('SYSTEM_ADMIN', 'patient:print:card'),
        ('HOSPITAL_ADMIN', 'reception:read:visit'),
        ('HOSPITAL_ADMIN', 'reception:write:visit'),
        ('HOSPITAL_ADMIN', 'reception:read:opd'),
        ('HOSPITAL_ADMIN', 'reception:write:opd'),
        ('HOSPITAL_ADMIN', 'reception:read:fee'),
        ('HOSPITAL_ADMIN', 'reception:manage:fee'),
        ('HOSPITAL_ADMIN', 'reception:read:referral'),
        ('HOSPITAL_ADMIN', 'reception:write:referral'),
        ('HOSPITAL_ADMIN', 'reception:read:referralpayout'),
        ('HOSPITAL_ADMIN', 'reception:manage:referralpayout'),
        ('HOSPITAL_ADMIN', 'patient:print:card'),
        ('DEPARTMENT_ADMIN', 'reception:read:visit'),
        ('DEPARTMENT_ADMIN', 'reception:write:visit'),
        ('DEPARTMENT_ADMIN', 'reception:read:opd'),
        ('DEPARTMENT_ADMIN', 'reception:write:opd'),
        ('DEPARTMENT_ADMIN', 'reception:read:fee'),
        ('DEPARTMENT_ADMIN', 'reception:manage:fee'),
        ('DEPARTMENT_ADMIN', 'reception:read:referral'),
        ('DEPARTMENT_ADMIN', 'reception:write:referral'),
        ('DEPARTMENT_ADMIN', 'reception:read:referralpayout'),
        ('DEPARTMENT_ADMIN', 'reception:manage:referralpayout'),
        ('DEPARTMENT_ADMIN', 'patient:print:card'),
        ('RECEPTIONIST', 'reception:read:visit'),
        ('RECEPTIONIST', 'reception:write:visit'),
        ('RECEPTIONIST', 'reception:read:opd'),
        ('RECEPTIONIST', 'reception:write:opd'),
        ('RECEPTIONIST', 'reception:read:fee'),
        ('RECEPTIONIST', 'reception:manage:fee'),
        ('RECEPTIONIST', 'reception:read:referral'),
        ('RECEPTIONIST', 'reception:write:referral'),
        ('RECEPTIONIST', 'reception:read:referralpayout'),
        ('RECEPTIONIST', 'reception:manage:referralpayout'),
        ('RECEPTIONIST', 'patient:print:card'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:read:visit'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:write:visit'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:read:opd'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:write:opd'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:read:fee'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:manage:fee'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:read:referral'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:write:referral'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:read:referralpayout'),
        ('PATIENT_EXPERIENCE_OFFICER', 'reception:manage:referralpayout'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patient:print:card'),
        ('DOCTOR', 'reception:read:visit'),
        ('DOCTOR', 'reception:read:opd'),
        ('DOCTOR', 'reception:read:fee'),
        ('DOCTOR', 'reception:read:referral'),
        ('DOCTOR', 'reception:write:referral'),
        ('DOCTOR', 'patient:print:card'),
        ('SURGEON', 'reception:read:visit'),
        ('SURGEON', 'reception:read:opd'),
        ('SURGEON', 'reception:read:fee'),
        ('SURGEON', 'reception:read:referral'),
        ('SURGEON', 'reception:write:referral'),
        ('SURGEON', 'patient:print:card'),
        ('ANAESTHESIOLOGIST', 'reception:read:visit'),
        ('ANAESTHESIOLOGIST', 'reception:read:opd'),
        ('ANAESTHESIOLOGIST', 'reception:read:fee'),
        ('ANAESTHESIOLOGIST', 'reception:read:referral'),
        ('ANAESTHESIOLOGIST', 'reception:write:referral'),
        ('ANAESTHESIOLOGIST', 'patient:print:card'),
        ('CMO', 'reception:read:visit'),
        ('CMO', 'reception:read:opd'),
        ('CMO', 'reception:read:fee'),
        ('CMO', 'reception:read:referral'),
        ('CMO', 'reception:write:referral'),
        ('CMO', 'reception:read:referralpayout'),
        ('CMO', 'patient:print:card'),
        ('COO', 'reception:read:visit'),
        ('COO', 'reception:read:opd'),
        ('COO', 'reception:read:fee'),
        ('COO', 'reception:read:referral'),
        ('COO', 'reception:read:referralpayout'),
        ('NURSE', 'reception:read:visit'),
        ('NURSE', 'reception:read:opd'),
        ('NURSE', 'reception:read:referral'),
        ('READ_ONLY_VIEWER', 'reception:read:visit'),
        ('READ_ONLY_VIEWER', 'reception:read:opd'),
        ('READ_ONLY_VIEWER', 'reception:read:fee'),
        ('READ_ONLY_VIEWER', 'reception:read:referral'),
        ('READ_ONLY_VIEWER', 'reception:read:referralpayout'),
        ('READ_ONLY_VIEWER', 'patient:print:card'),
        ('KIOSK', 'patient:print:card'),
        ('BILLING_STAFF', 'reception:read:referralpayout'),
        ('BILLING_SUPERVISOR', 'reception:read:referralpayout'),
        ('BILLING_SUPERVISOR', 'reception:manage:referralpayout'),
        ('FINANCE_MANAGER', 'reception:read:referralpayout'),
        ('FINANCE_MANAGER', 'reception:manage:referralpayout')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
