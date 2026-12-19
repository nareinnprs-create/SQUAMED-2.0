-- V254: M20 procurement P2P depth, M21 HR depth, E7 self-service permissions.
-- Additive and idempotent. Rollback note: drop the tables created below and the hr:self grants.

-- ---------------- M20: procurement P2P ----------------
CREATE TABLE IF NOT EXISTS ops.vendor_invoice (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    vendor_id       UUID NOT NULL,
    po_id           UUID,
    grn_id          UUID,
    invoice_number  VARCHAR(80) NOT NULL,
    invoice_date    DATE NOT NULL,
    subtotal        NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount      NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount    NUMERIC(14,2) NOT NULL,
    matched_amount  NUMERIC(14,2),
    match_status    VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    mismatch_reason VARCHAR(600),
    approved_by     UUID,
    approved_at     TIMESTAMPTZ,
    paid_amount     NUMERIC(14,2) NOT NULL DEFAULT 0,
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendor_invoice_hospital ON ops.vendor_invoice (hospital_id, match_status);

CREATE TABLE IF NOT EXISTS ops.vendor_scorecard (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    vendor_id     UUID NOT NULL,
    period_start  DATE NOT NULL,
    period_end    DATE NOT NULL,
    quality_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    delivery_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    price_score   NUMERIC(5,2) NOT NULL DEFAULT 0,
    service_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    overall_score NUMERIC(5,2) NOT NULL DEFAULT 0,
    orders_count  INTEGER NOT NULL DEFAULT 0,
    on_time_count INTEGER NOT NULL DEFAULT 0,
    defect_count  INTEGER NOT NULL DEFAULT 0,
    notes         VARCHAR(600),
    scored_by     UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendor_scorecard_hospital ON ops.vendor_scorecard (hospital_id, vendor_id, period_end DESC);

CREATE TABLE IF NOT EXISTS ops.rate_contract (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    vendor_id     UUID NOT NULL,
    contract_ref  VARCHAR(120),
    item_code     VARCHAR(60) NOT NULL,
    item_name     VARCHAR(200) NOT NULL,
    rate          NUMERIC(14,2) NOT NULL,
    unit          VARCHAR(30) NOT NULL DEFAULT 'UNIT',
    min_quantity  INTEGER NOT NULL DEFAULT 0,
    valid_from    DATE NOT NULL,
    valid_to      DATE NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes         VARCHAR(600),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_rate_contract_hospital ON ops.rate_contract (hospital_id, status);

CREATE TABLE IF NOT EXISTS ops.tender (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    tender_number       VARCHAR(60) NOT NULL,
    title               VARCHAR(240) NOT NULL,
    description         VARCHAR(1000),
    category            VARCHAR(100),
    estimated_value     NUMERIC(14,2),
    publish_date        DATE,
    submission_deadline DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    awarded_vendor_id   UUID,
    awarded_amount      NUMERIC(14,2),
    award_notes         VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_tender_hospital ON ops.tender (hospital_id, status);

CREATE TABLE IF NOT EXISTS ops.tender_bid (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    tender_id       UUID NOT NULL,
    vendor_id       UUID NOT NULL,
    bid_amount      NUMERIC(14,2) NOT NULL,
    technical_score NUMERIC(5,2),
    commercial_score NUMERIC(5,2),
    status          VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    notes           VARCHAR(600),
    submitted_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_tender_bid_tender ON ops.tender_bid (tender_id);

CREATE TABLE IF NOT EXISTS ops.stock_transfer (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    transfer_number VARCHAR(60) NOT NULL,
    from_location   VARCHAR(120) NOT NULL,
    to_location     VARCHAR(120) NOT NULL,
    requested_by    UUID,
    status          VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    notes           VARCHAR(600),
    shipped_at      TIMESTAMPTZ,
    received_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_stock_transfer_hospital ON ops.stock_transfer (hospital_id, status);

CREATE TABLE IF NOT EXISTS ops.stock_transfer_line (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_id   UUID NOT NULL,
    item_code     VARCHAR(60) NOT NULL,
    item_name     VARCHAR(200) NOT NULL,
    quantity      INTEGER NOT NULL,
    batch_number  VARCHAR(100),
    expiry_date   DATE,
    notes         VARCHAR(300),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_stock_transfer_line_transfer ON ops.stock_transfer_line (transfer_id);

CREATE TABLE IF NOT EXISTS ops.stock_tag (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    item_code       VARCHAR(60) NOT NULL,
    item_name       VARCHAR(200) NOT NULL,
    tag_type        VARCHAR(20) NOT NULL DEFAULT 'BARCODE',
    tag_value       VARCHAR(160) NOT NULL,
    batch_number    VARCHAR(100),
    expiry_date     DATE,
    location        VARCHAR(120),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    assigned_to     UUID,
    last_scanned_at TIMESTAMPTZ,
    notes           VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_stock_tag_hospital ON ops.stock_tag (hospital_id, tag_value);

-- ---------------- M21: HR depth ----------------
CREATE TABLE IF NOT EXISTS hr.statutory_setting (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    state               VARCHAR(100) NOT NULL DEFAULT 'DEFAULT',
    pf_rate             NUMERIC(5,2) NOT NULL DEFAULT 12.00,
    pf_wage_ceiling     NUMERIC(12,2) NOT NULL DEFAULT 15000.00,
    esi_rate_employee   NUMERIC(5,2) NOT NULL DEFAULT 0.75,
    esi_rate_employer   NUMERIC(5,2) NOT NULL DEFAULT 3.25,
    esi_wage_limit      NUMERIC(12,2) NOT NULL DEFAULT 21000.00,
    pt_amount           NUMERIC(10,2) NOT NULL DEFAULT 200.00,
    pt_threshold        NUMERIC(12,2) NOT NULL DEFAULT 15000.00,
    effective_from      DATE NOT NULL DEFAULT CURRENT_DATE,
    active              BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_statutory_setting_hospital ON hr.statutory_setting (hospital_id, active);

CREATE TABLE IF NOT EXISTS hr.payroll_run (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    period_start      DATE NOT NULL,
    period_end        DATE NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_gross       NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_deductions  NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_net         NUMERIC(14,2) NOT NULL DEFAULT 0,
    approved_by       UUID,
    approved_at       TIMESTAMPTZ,
    paid_at           TIMESTAMPTZ,
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_payroll_run_hospital ON hr.payroll_run (hospital_id, period_start DESC);

CREATE TABLE IF NOT EXISTS hr.payroll_line (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    payroll_run_id   UUID NOT NULL,
    employee_id      UUID NOT NULL,
    basic            NUMERIC(12,2) NOT NULL DEFAULT 0,
    allowances       NUMERIC(12,2) NOT NULL DEFAULT 0,
    gross            NUMERIC(12,2) NOT NULL DEFAULT 0,
    pf_employee      NUMERIC(12,2) NOT NULL DEFAULT 0,
    pf_employer      NUMERIC(12,2) NOT NULL DEFAULT 0,
    esi_employee     NUMERIC(12,2) NOT NULL DEFAULT 0,
    esi_employer     NUMERIC(12,2) NOT NULL DEFAULT 0,
    professional_tax NUMERIC(12,2) NOT NULL DEFAULT 0,
    tds              NUMERIC(12,2) NOT NULL DEFAULT 0,
    other_deductions NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_deductions NUMERIC(12,2) NOT NULL DEFAULT 0,
    net_pay          NUMERIC(12,2) NOT NULL DEFAULT 0,
    days_present     INTEGER NOT NULL DEFAULT 0,
    days_absent      INTEGER NOT NULL DEFAULT 0,
    status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_payroll_line_run ON hr.payroll_line (payroll_run_id);
CREATE INDEX IF NOT EXISTS idx_payroll_line_employee ON hr.payroll_line (hospital_id, employee_id);

CREATE TABLE IF NOT EXISTS hr.biometric_punch (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    device_id    VARCHAR(100) NOT NULL,
    employee_id  UUID NOT NULL,
    biometric_id VARCHAR(120),
    punched_at   TIMESTAMPTZ NOT NULL,
    direction    VARCHAR(10) NOT NULL DEFAULT 'IN',
    source       VARCHAR(30) NOT NULL DEFAULT 'BIOMETRIC',
    raw_payload  VARCHAR(1000),
    processed    BOOLEAN NOT NULL DEFAULT FALSE,
    attendance_id UUID,
    notes        VARCHAR(400),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_biometric_punch_hospital ON hr.biometric_punch (hospital_id, punched_at DESC);

CREATE TABLE IF NOT EXISTS hr.privilege (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    employee_id    UUID NOT NULL,
    privilege_code VARCHAR(80) NOT NULL,
    privilege_name VARCHAR(200) NOT NULL,
    scope          VARCHAR(200),
    department     VARCHAR(100),
    granted_on     DATE,
    expires_on     DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_by   UUID,
    approved_by    UUID,
    approved_at    TIMESTAMPTZ,
    evidence_ref   VARCHAR(200),
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_privilege_hospital ON hr.privilege (hospital_id, employee_id, status);

CREATE TABLE IF NOT EXISTS hr.training_program (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    title            VARCHAR(240) NOT NULL,
    category         VARCHAR(100),
    mandatory        BOOLEAN NOT NULL DEFAULT FALSE,
    description      VARCHAR(1000),
    duration_hours   NUMERIC(6,2) NOT NULL DEFAULT 1.00,
    provider         VARCHAR(160),
    valid_for_months INTEGER,
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_training_program_hospital ON hr.training_program (hospital_id, active);

CREATE TABLE IF NOT EXISTS hr.training_assignment (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    program_id      UUID NOT NULL,
    employee_id     UUID NOT NULL,
    assigned_on     DATE NOT NULL DEFAULT CURRENT_DATE,
    due_on          DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    completed_on    DATE,
    score           NUMERIC(5,2),
    certificate_ref VARCHAR(160),
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_training_assignment_hospital ON hr.training_assignment (hospital_id, employee_id, status);

CREATE TABLE IF NOT EXISTS hr.appraisal (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    employee_id       UUID NOT NULL,
    reviewer_id       UUID,
    period_label      VARCHAR(100) NOT NULL,
    period_start      DATE,
    period_end        DATE,
    goals_score       NUMERIC(5,2),
    competency_score  NUMERIC(5,2),
    behaviour_score   NUMERIC(5,2),
    overall_score     NUMERIC(5,2),
    strengths         VARCHAR(1000),
    improvements      VARCHAR(1000),
    comments          VARCHAR(1000),
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    submitted_at      TIMESTAMPTZ,
    reviewed_at       TIMESTAMPTZ,
    acknowledged_at   TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_appraisal_hospital ON hr.appraisal (hospital_id, employee_id, status);

-- E7 self-service permissions, granted to every clinical/administrative role.
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'hr', 'read',  'self', 'Read own profile, roster, leave, attendance, payslips, training and appraisals'),
    (gen_random_uuid(), 'hr', 'write', 'self', 'Self-service leave requests, training completion and appraisal acknowledgement')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
CROSS JOIN identity.permission p
WHERE p.domain = 'hr' AND p.resource = 'self' AND p.action IN ('read', 'write')
ON CONFLICT DO NOTHING;

-- Default statutory setting for each hospital that has none.
INSERT INTO hr.statutory_setting (hospital_id, state)
SELECT h.id, 'DEFAULT'
FROM hospital_config.hospital h
WHERE NOT EXISTS (SELECT 1 FROM hr.statutory_setting s WHERE s.hospital_id = h.id AND s.state = 'DEFAULT');
