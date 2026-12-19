-- V268: Indian hospital admission / IPD revenue-cycle core.
-- Admission payer/scheme, policy/preauth references, package link, advance deposits, credit-patient
-- ledger, treating team, daily doctor visits, attendant passes, estimates and ward stock linkage.
-- Additive and idempotent. Rollback note: drop the new tables and columns; delete the new permissions.

ALTER TABLE ipd.admission
    ADD COLUMN IF NOT EXISTS payer_type VARCHAR(30) NOT NULL DEFAULT 'cash',
    ADD COLUMN IF NOT EXISTS payer_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS policy_id UUID,
    ADD COLUMN IF NOT EXISTS policy_number VARCHAR(100),
    ADD COLUMN IF NOT EXISTS member_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS preauth_id UUID,
    ADD COLUMN IF NOT EXISTS preauth_number VARCHAR(100),
    ADD COLUMN IF NOT EXISTS package_id UUID,
    ADD COLUMN IF NOT EXISTS package_version_id UUID,
    ADD COLUMN IF NOT EXISTS package_code VARCHAR(50),
    ADD COLUMN IF NOT EXISTS estimated_cost NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS advance_deposit NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS credit_limit NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS admitting_consultant_id UUID,
    ADD COLUMN IF NOT EXISTS treating_consultant_id UUID,
    ADD COLUMN IF NOT EXISTS room_category VARCHAR(50),
    ADD COLUMN IF NOT EXISTS admission_consent_signed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS admission_consent_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS admission_consent_by_name VARCHAR(200);

CREATE INDEX IF NOT EXISTS idx_ipd_admission_payer ON ipd.admission (hospital_id, payer_type);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_package ON ipd.admission (package_id);

CREATE TABLE IF NOT EXISTS ipd.admission_consent (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    admission_id        UUID NOT NULL,
    patient_id          UUID NOT NULL,
    consent_type        VARCHAR(40) NOT NULL DEFAULT 'admission',
    language            VARCHAR(10) NOT NULL DEFAULT 'en',
    signed_by_name      VARCHAR(200),
    relationship        VARCHAR(80),
    witness_name        VARCHAR(200),
    witness_relationship VARCHAR(80),
    signature_data      TEXT,
    notes               TEXT,
    signed_at           TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_consent_admission ON ipd.admission_consent (admission_id);

CREATE TABLE IF NOT EXISTS ipd.admission_package (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    admission_id             UUID NOT NULL,
    package_id               UUID,
    package_version_id       UUID,
    package_code             VARCHAR(50) NOT NULL,
    package_name             VARCHAR(200) NOT NULL,
    package_type             VARCHAR(30),
    scheme                   VARCHAR(20),
    package_price            NUMERIC(12, 2) NOT NULL DEFAULT 0,
    package_days             INTEGER NOT NULL DEFAULT 0,
    inclusions               TEXT,
    exclusions               TEXT,
    room_category            VARCHAR(50),
    allowed_room_categories  VARCHAR(200),
    status                   VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deviation_allowed        BOOLEAN NOT NULL DEFAULT FALSE,
    deviation_amount         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    deviation_reason         VARCHAR(400),
    selected_by              UUID,
    selected_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                    VARCHAR(400),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_package_admission ON ipd.admission_package (admission_id, status);

CREATE TABLE IF NOT EXISTS ipd.admission_deposit (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    admission_id        UUID NOT NULL,
    patient_id          UUID NOT NULL,
    deposit_id          UUID,
    receipt_number      VARCHAR(50) NOT NULL,
    amount              NUMERIC(12, 2) NOT NULL DEFAULT 0,
    method              VARCHAR(30) NOT NULL,
    reference           VARCHAR(120),
    status              VARCHAR(20) NOT NULL DEFAULT 'HELD',
    received_by         UUID,
    received_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    applied_invoice_id  UUID,
    applied_at          TIMESTAMPTZ,
    notes               VARCHAR(400),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_deposit_admission ON ipd.admission_deposit (admission_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_admission_deposit_receipt ON ipd.admission_deposit (hospital_id, receipt_number);

CREATE TABLE IF NOT EXISTS ipd.credit_patient (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    credit_limit    NUMERIC(12, 2) NOT NULL DEFAULT 0,
    outstanding     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    approved_by     UUID,
    approved_at     TIMESTAMPTZ,
    notes           VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_credit_patient ON ipd.credit_patient (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS ipd.credit_ledger_entry (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    credit_patient_id  UUID NOT NULL,
    patient_id         UUID NOT NULL,
    admission_id       UUID,
    entry_type         VARCHAR(20) NOT NULL,
    amount             NUMERIC(12, 2) NOT NULL,
    balance_after      NUMERIC(12, 2) NOT NULL DEFAULT 0,
    reference          VARCHAR(120),
    note               VARCHAR(400),
    recorded_by        UUID,
    recorded_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_credit_ledger_patient ON ipd.credit_ledger_entry (hospital_id, patient_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_ipd_credit_ledger_admission ON ipd.credit_ledger_entry (admission_id);

CREATE TABLE IF NOT EXISTS ipd.treating_team (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    admission_id      UUID NOT NULL,
    doctor_id         UUID NOT NULL,
    doctor_name       VARCHAR(200),
    role              VARCHAR(30) NOT NULL,
    department        VARCHAR(120),
    referral_from     VARCHAR(200),
    referral_reason   VARCHAR(400),
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    added_by          UUID,
    added_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_treating_team_admission ON ipd.treating_team (admission_id, active);

CREATE TABLE IF NOT EXISTS ipd.doctor_visit_charge (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    admission_id  UUID NOT NULL,
    patient_id    UUID NOT NULL,
    doctor_id     UUID,
    doctor_name   VARCHAR(200),
    visit_date    DATE NOT NULL,
    visit_type    VARCHAR(30) NOT NULL DEFAULT 'DAILY_ROUND',
    visit_charge  NUMERIC(12, 2) NOT NULL DEFAULT 0,
    charge_id     UUID,
    invoice_id    UUID,
    notes         VARCHAR(400),
    billed_by     UUID,
    billed_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_doctor_visit_admission ON ipd.doctor_visit_charge (admission_id, visit_date DESC);

CREATE TABLE IF NOT EXISTS ipd.attendant_pass (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    admission_id      UUID NOT NULL,
    patient_id        UUID NOT NULL,
    pass_number       VARCHAR(40) NOT NULL,
    attendant_name    VARCHAR(150) NOT NULL,
    relationship      VARCHAR(50),
    phone             VARCHAR(30),
    id_proof_type     VARCHAR(40),
    id_proof_number   VARCHAR(80),
    valid_from        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    valid_until       TIMESTAMPTZ,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    issued_by         UUID,
    issued_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    returned_at       TIMESTAMPTZ,
    returned_by       UUID,
    notes             VARCHAR(400),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_attendant_pass_admission ON ipd.attendant_pass (admission_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_attendant_pass_number ON ipd.attendant_pass (hospital_id, pass_number);

CREATE TABLE IF NOT EXISTS ipd.admission_billing_link (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    admission_id        UUID NOT NULL,
    patient_id          UUID NOT NULL,
    charge_id           UUID,
    invoice_id          UUID,
    package_version_id  UUID,
    category            VARCHAR(50),
    description         VARCHAR(255),
    amount              NUMERIC(12, 2) NOT NULL DEFAULT 0,
    included_in_package BOOLEAN NOT NULL DEFAULT FALSE,
    deviation           BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_billing_link_admission ON ipd.admission_billing_link (admission_id);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_billing_link_charge ON ipd.admission_billing_link (charge_id);

CREATE TABLE IF NOT EXISTS ipd.admission_estimate (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    admission_id    UUID NOT NULL,
    patient_id      UUID NOT NULL,
    estimate_number VARCHAR(50) NOT NULL,
    package_amount  NUMERIC(12, 2) NOT NULL DEFAULT 0,
    room_amount     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    doctor_amount   NUMERIC(12, 2) NOT NULL DEFAULT 0,
    other_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total           NUMERIC(12, 2) NOT NULL DEFAULT 0,
    items_json      TEXT,
    notes           VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_estimate_admission ON ipd.admission_estimate (admission_id, created_at DESC);

CREATE TABLE IF NOT EXISTS ipd.ward_stock_item (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    ward_id          UUID,
    item_code        VARCHAR(60) NOT NULL,
    item_name        VARCHAR(200) NOT NULL,
    category         VARCHAR(60),
    unit             VARCHAR(30) NOT NULL DEFAULT 'unit',
    quantity_on_hand INTEGER NOT NULL DEFAULT 0,
    reorder_level    INTEGER NOT NULL DEFAULT 0,
    is_active        BOOLEAN NOT NULL DEFAULT TRUE,
    notes            VARCHAR(400),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ipd_ward_stock_item ON ipd.ward_stock_item (hospital_id, ward_id, item_code);

CREATE TABLE IF NOT EXISTS ipd.ward_stock_issue (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    admission_id  UUID NOT NULL,
    ward_id       UUID,
    item_id       UUID NOT NULL,
    item_name     VARCHAR(200) NOT NULL,
    quantity      INTEGER NOT NULL DEFAULT 1,
    issued_by     UUID,
    issued_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes         VARCHAR(400),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_ward_stock_issue_admission ON ipd.ward_stock_issue (admission_id, issued_at DESC);

-- Admission RCM permissions.
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'ipd', 'read', 'rcm', 'Read admission payer, package, deposit, credit, team, pass and estimate details'),
    (gen_random_uuid(), 'ipd', 'write', 'payer', 'Capture or update admission payer, scheme, policy and preauth details'),
    (gen_random_uuid(), 'ipd', 'write', 'package', 'Select admission packages, rate-card context and regenerate estimates'),
    (gen_random_uuid(), 'ipd', 'collect', 'deposit', 'Collect admission advances/deposits and apply them to bills'),
    (gen_random_uuid(), 'ipd', 'manage', 'credit', 'Maintain credit-patient limits, ledger entries and outstanding'),
    (gen_random_uuid(), 'ipd', 'write', 'team', 'Maintain treating team, cross-referrals and doctor visit billing'),
    (gen_random_uuid(), 'ipd', 'write', 'pass', 'Issue and return attendant passes for admitted patients'),
    (gen_random_uuid(), 'ipd', 'write', 'ward-stock', 'Maintain ward stock items and issue stock to admitted patients')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ipd:read:rcm'), ('SYSTEM_ADMIN', 'ipd:write:payer'), ('SYSTEM_ADMIN', 'ipd:write:package'),
        ('SYSTEM_ADMIN', 'ipd:collect:deposit'), ('SYSTEM_ADMIN', 'ipd:manage:credit'), ('SYSTEM_ADMIN', 'ipd:write:team'),
        ('SYSTEM_ADMIN', 'ipd:write:pass'), ('SYSTEM_ADMIN', 'ipd:write:ward-stock'),
        ('HOSPITAL_ADMIN', 'ipd:read:rcm'), ('HOSPITAL_ADMIN', 'ipd:write:payer'), ('HOSPITAL_ADMIN', 'ipd:write:package'),
        ('HOSPITAL_ADMIN', 'ipd:collect:deposit'), ('HOSPITAL_ADMIN', 'ipd:manage:credit'), ('HOSPITAL_ADMIN', 'ipd:write:team'),
        ('HOSPITAL_ADMIN', 'ipd:write:pass'), ('HOSPITAL_ADMIN', 'ipd:write:ward-stock'),
        ('RECEPTIONIST', 'ipd:read:rcm'), ('RECEPTIONIST', 'ipd:write:payer'), ('RECEPTIONIST', 'ipd:write:package'),
        ('RECEPTIONIST', 'ipd:collect:deposit'), ('RECEPTIONIST', 'ipd:write:team'), ('RECEPTIONIST', 'ipd:write:pass'),
        ('DOCTOR', 'ipd:read:rcm'), ('DOCTOR', 'ipd:write:package'), ('DOCTOR', 'ipd:write:team'),
        ('SURGEON', 'ipd:read:rcm'), ('SURGEON', 'ipd:write:package'), ('SURGEON', 'ipd:write:team'),
        ('ANAESTHESIOLOGIST', 'ipd:read:rcm'), ('ANAESTHESIOLOGIST', 'ipd:write:team'),
        ('NURSE', 'ipd:read:rcm'), ('NURSE', 'ipd:write:pass'), ('NURSE', 'ipd:write:ward-stock'),
        ('BILLING_STAFF', 'ipd:read:rcm'), ('BILLING_STAFF', 'ipd:write:payer'), ('BILLING_STAFF', 'ipd:write:package'),
        ('BILLING_STAFF', 'ipd:collect:deposit'), ('BILLING_STAFF', 'ipd:manage:credit'),
        ('BILLING_SUPERVISOR', 'ipd:read:rcm'), ('BILLING_SUPERVISOR', 'ipd:write:payer'),
        ('BILLING_SUPERVISOR', 'ipd:write:package'), ('BILLING_SUPERVISOR', 'ipd:collect:deposit'),
        ('BILLING_SUPERVISOR', 'ipd:manage:credit'),
        ('CASHIER', 'ipd:read:rcm'), ('CASHIER', 'ipd:collect:deposit'),
        ('FINANCE_MANAGER', 'ipd:read:rcm'), ('FINANCE_MANAGER', 'ipd:manage:credit'),
        ('CFO', 'ipd:read:rcm'), ('CMO', 'ipd:read:rcm'), ('COO', 'ipd:read:rcm'),
        ('READ_ONLY_VIEWER', 'ipd:read:rcm')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
