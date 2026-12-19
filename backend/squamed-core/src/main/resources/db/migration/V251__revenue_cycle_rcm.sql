-- V251: production revenue-cycle flows (G6, M16-M18, H4 billing).
-- Claim scrubbing, denial worklist, AR follow-up, remittance/EOB posting, settlement reconciliation,
-- payer-specific price lists, package inclusions/exclusions, doctor payouts/consultant share,
-- split billing, final-bill audit, refund approval matrix, cashier handover, e-way bills, HSN/SAC
-- master and recon resolution.
-- Rollback note: additive only - drop the new tables/columns and delete the new permission rows.

-- M16: package builder content (inclusions/exclusions/description/type).
ALTER TABLE billing.billing_package
    ADD COLUMN IF NOT EXISTS description VARCHAR(400),
    ADD COLUMN IF NOT EXISTS inclusions TEXT,
    ADD COLUMN IF NOT EXISTS exclusions TEXT,
    ADD COLUMN IF NOT EXISTS package_type VARCHAR(30) DEFAULT 'GENERAL';

-- G6: state-scheme payer class joins the rate-card check constraint.
ALTER TABLE billing.rate_card DROP CONSTRAINT IF EXISTS rate_card_payer_class_check;
ALTER TABLE billing.rate_card
    ADD CONSTRAINT rate_card_payer_class_check
    CHECK (payer_class IN ('general', 'cghs', 'esic', 'tpa', 'corporate', 'pmjay', 'state_scheme'));

-- M16: payer/scheme-specific price lists and procedure prices.
CREATE TABLE IF NOT EXISTS billing.price_list (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    payer_id       UUID,
    payer_class    VARCHAR(30),
    scheme         VARCHAR(40),
    name           VARCHAR(200) NOT NULL,
    effective_from DATE,
    effective_to   DATE,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_price_list_name ON billing.price_list (hospital_id, name);

CREATE TABLE IF NOT EXISTS billing.price_list_item (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    price_list_id  UUID NOT NULL REFERENCES billing.price_list(id) ON DELETE CASCADE,
    code           VARCHAR(50) NOT NULL,
    name           VARCHAR(255) NOT NULL,
    category       VARCHAR(100),
    procedure_code VARCHAR(50),
    package_id     UUID REFERENCES billing.billing_package(id),
    price_qar      NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (price_qar >= 0),
    hsn_sac        VARCHAR(12),
    tax_category   VARCHAR(20) NOT NULL DEFAULT 'EXEMPT_SERVICE',
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_price_list_item_code ON billing.price_list_item (price_list_id, code);

-- M18: doctor consultant share rules and payouts.
CREATE TABLE IF NOT EXISTS billing.doctor_share_rule (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    doctor_id     UUID NOT NULL,
    doctor_name   VARCHAR(200),
    service_code  VARCHAR(50),
    category      VARCHAR(100),
    share_pct     NUMERIC(5, 2) NOT NULL CHECK (share_pct >= 0 AND share_pct <= 100),
    tds_pct       NUMERIC(5, 2) NOT NULL DEFAULT 10 CHECK (tds_pct >= 0 AND tds_pct <= 100),
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_doctor_share_rule_doctor ON billing.doctor_share_rule (hospital_id, doctor_id, is_active);

CREATE TABLE IF NOT EXISTS billing.doctor_payout (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    doctor_id       UUID NOT NULL,
    doctor_name     VARCHAR(200) NOT NULL,
    period          VARCHAR(7),
    invoice_id      UUID,
    charge_id       UUID,
    gross_amount_qar NUMERIC(12, 2) NOT NULL CHECK (gross_amount_qar >= 0),
    share_pct       NUMERIC(5, 2) NOT NULL CHECK (share_pct >= 0 AND share_pct <= 100),
    share_amount_qar NUMERIC(12, 2) NOT NULL CHECK (share_amount_qar >= 0),
    tds_pct         NUMERIC(5, 2) NOT NULL DEFAULT 0,
    tds_amount_qar  NUMERIC(12, 2) NOT NULL DEFAULT 0,
    net_payout_qar  NUMERIC(12, 2) NOT NULL CHECK (net_payout_qar >= 0),
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID', 'CANCELLED')),
    approved_by     UUID,
    approved_at     TIMESTAMPTZ,
    paid_at         TIMESTAMPTZ,
    note            VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_doctor_payout_hospital ON billing.doctor_payout (hospital_id, period, status);

-- M18: split billing allocations across payers.
CREATE TABLE IF NOT EXISTS billing.split_bill_allocation (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    invoice_id    UUID NOT NULL REFERENCES billing.invoice(id) ON DELETE CASCADE,
    payer_type    VARCHAR(30) NOT NULL,
    payer_name    VARCHAR(200),
    payer_id      UUID,
    amount_qar    NUMERIC(12, 2) NOT NULL CHECK (amount_qar > 0),
    percentage    NUMERIC(5, 2),
    status        VARCHAR(20) NOT NULL DEFAULT 'ALLOCATED',
    note          VARCHAR(400),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_split_bill_invoice ON billing.split_bill_allocation (invoice_id);

-- M18: final-bill audit with checklist and findings.
CREATE TABLE IF NOT EXISTS billing.final_bill_audit (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    invoice_id  UUID NOT NULL REFERENCES billing.invoice(id) ON DELETE CASCADE,
    status      VARCHAR(20) NOT NULL CHECK (status IN ('PASSED', 'FLAGGED', 'APPROVED')),
    score       INTEGER NOT NULL DEFAULT 100,
    findings    JSONB NOT NULL DEFAULT '[]'::jsonb,
    checklist   JSONB NOT NULL DEFAULT '[]'::jsonb,
    audited_by  UUID,
    audited_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    note        VARCHAR(400),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_final_bill_audit_invoice ON billing.final_bill_audit (invoice_id, audited_at DESC);

-- M18: refund approval matrix (amount tier -> required permission).
CREATE TABLE IF NOT EXISTS billing.refund_approval_rule (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    min_amount_qar      NUMERIC(12, 2) NOT NULL DEFAULT 0,
    max_amount_qar      NUMERIC(12, 2),
    required_permission VARCHAR(80) NOT NULL,
    level               INTEGER NOT NULL DEFAULT 1,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

INSERT INTO billing.refund_approval_rule (hospital_id, min_amount_qar, max_amount_qar, required_permission, level)
SELECT h.id, r.min_amount, r.max_amount, r.perm, r.lvl
FROM hospital_config.hospital h
CROSS JOIN (
    VALUES
        (0.00, 10000.00, 'billing:approve:creditnote', 1),
        (10000.01, 50000.00, 'billing:approve:discount', 2),
        (50000.01, NULL::numeric, 'finance:close:finance', 3)
) AS r(min_amount, max_amount, perm, lvl)
WHERE NOT EXISTS (
    SELECT 1 FROM billing.refund_approval_rule x
    WHERE x.hospital_id = h.id AND x.required_permission = r.perm
);

-- M19: cashier shift handover.
CREATE TABLE IF NOT EXISTS billing.cashier_handover (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    cashup_id       UUID REFERENCES billing.shift_cashup(id),
    from_cashier_id UUID NOT NULL,
    to_cashier_id   UUID NOT NULL,
    cash_handed_qar NUMERIC(12, 2) NOT NULL CHECK (cash_handed_qar >= 0),
    denominations   JSONB,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACKNOWLEDGED', 'DISPUTED')),
    handed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at TIMESTAMPTZ,
    note            VARCHAR(400),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cashier_handover_hospital ON billing.cashier_handover (hospital_id, status);

-- H4: e-way bill records.
CREATE TABLE IF NOT EXISTS billing.eway_bill (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    invoice_id        UUID NOT NULL REFERENCES billing.invoice(id),
    eway_bill_no      VARCHAR(40),
    transporter_name  VARCHAR(200),
    transporter_gstin VARCHAR(20),
    vehicle_no        VARCHAR(30),
    distance_km       INTEGER,
    supply_type       VARCHAR(20) NOT NULL DEFAULT 'OUTWARD',
    document_no       VARCHAR(60) NOT NULL,
    document_date     DATE NOT NULL,
    taxable_value_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total_value_qar   NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status            VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    valid_until       TIMESTAMPTZ,
    payload           JSONB,
    generated_by      UUID,
    generated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    cancelled_at      TIMESTAMPTZ,
    cancel_reason     VARCHAR(400),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_eway_bill_invoice ON billing.eway_bill (invoice_id);

-- H4: GST/HSN/SAC master for validation.
CREATE TABLE IF NOT EXISTS billing.hsn_sac_code (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(12) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    code_type   VARCHAR(10) NOT NULL,
    gst_rate_pct NUMERIC(5, 2) NOT NULL DEFAULT 0,
    is_exempt   BOOLEAN NOT NULL DEFAULT FALSE,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

INSERT INTO billing.hsn_sac_code (code, description, code_type, gst_rate_pct, is_exempt)
VALUES
    ('9993', 'Health, medical and allied services (SAC)', 'SAC', 0, TRUE),
    ('999311', 'Inpatient hospital services', 'SAC', 0, TRUE),
    ('999312', 'Outpatient medical services', 'SAC', 0, TRUE),
    ('999313', 'Diagnostic and laboratory services', 'SAC', 0, TRUE),
    ('999314', 'Radiology and imaging services', 'SAC', 0, TRUE),
    ('999315', 'Ambulance services', 'SAC', 0, TRUE),
    ('3002', 'Blood and blood products', 'HSN', 5, FALSE),
    ('3004', 'Medicaments', 'HSN', 5, FALSE),
    ('9018', 'Medical and surgical instruments and appliances', 'HSN', 12, FALSE),
    ('9019', 'Mechano-therapy and physiotherapy appliances', 'HSN', 12, FALSE),
    ('9021', 'Orthopaedic appliances', 'HSN', 12, FALSE)
ON CONFLICT (code) DO NOTHING;

-- M17: payment recon resolution columns.
ALTER TABLE billing.recon_statement
    ADD COLUMN IF NOT EXISTS resolution_note VARCHAR(400),
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS resolved_by UUID;

-- G6/M17: insurance payer scheme metadata + denial worklist columns.
ALTER TABLE insurance.payer
    ADD COLUMN IF NOT EXISTS scheme_code VARCHAR(40),
    ADD COLUMN IF NOT EXISTS empanelment_id VARCHAR(80),
    ADD COLUMN IF NOT EXISTS state_code VARCHAR(4),
    ADD COLUMN IF NOT EXISTS contact_email VARCHAR(160);

ALTER TABLE insurance.denial
    ADD COLUMN IF NOT EXISTS hospital_id UUID,
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN IF NOT EXISTS priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    ADD COLUMN IF NOT EXISTS assigned_to UUID,
    ADD COLUMN IF NOT EXISTS due_date DATE,
    ADD COLUMN IF NOT EXISTS notes VARCHAR(400),
    ADD COLUMN IF NOT EXISTS resolution_note VARCHAR(400),
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ;

-- M17: claim scrubbing runs.
CREATE TABLE IF NOT EXISTS insurance.claim_scrub_run (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    claim_id    UUID NOT NULL REFERENCES insurance.claim(id) ON DELETE CASCADE,
    status      VARCHAR(20) NOT NULL CHECK (status IN ('PASSED', 'WARN', 'FAILED')),
    score       INTEGER NOT NULL DEFAULT 100,
    issues      JSONB NOT NULL DEFAULT '[]'::jsonb,
    scrubbed_by UUID,
    scrubbed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_claim_scrub_claim ON insurance.claim_scrub_run (claim_id, scrubbed_at DESC);

-- M17: AR follow-up worklist.
CREATE TABLE IF NOT EXISTS insurance.ar_follow_up (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    claim_id             UUID REFERENCES insurance.claim(id),
    invoice_id           UUID,
    payer_id             UUID,
    owner_id             UUID,
    status               VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    promised_amount_qar  NUMERIC(12, 2),
    next_follow_up_date  DATE,
    last_contact_at      TIMESTAMPTZ,
    notes                VARCHAR(400),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ar_follow_up_hospital ON insurance.ar_follow_up (hospital_id, status, next_follow_up_date);

-- M17: remittance batches and EOB lines.
CREATE TABLE IF NOT EXISTS insurance.remittance_batch (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    payer_id              UUID,
    batch_number          VARCHAR(50) NOT NULL,
    remittance_date       DATE NOT NULL,
    total_billed_qar      NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total_allowed_qar     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total_paid_qar        NUMERIC(12, 2) NOT NULL DEFAULT 0,
    total_patient_resp_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status                VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    source_reference      VARCHAR(120),
    notes                 VARCHAR(400),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_remittance_batch_number ON insurance.remittance_batch (hospital_id, batch_number);

CREATE TABLE IF NOT EXISTS insurance.remittance_line (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    batch_id                 UUID NOT NULL REFERENCES insurance.remittance_batch(id) ON DELETE CASCADE,
    claim_id                 UUID REFERENCES insurance.claim(id),
    claim_number             VARCHAR(60),
    invoice_id               UUID,
    billed_amount_qar        NUMERIC(12, 2) NOT NULL DEFAULT 0,
    allowed_amount_qar       NUMERIC(12, 2) NOT NULL DEFAULT 0,
    paid_amount_qar          NUMERIC(12, 2) NOT NULL DEFAULT 0,
    patient_responsibility_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    denial_code              VARCHAR(40),
    denial_reason            VARCHAR(400),
    status                   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    posted_at                TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_remittance_line_batch ON insurance.remittance_line (batch_id);

-- M17: settlement reconciliation.
CREATE TABLE IF NOT EXISTS insurance.settlement_recon (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    payer_id            UUID,
    period_start        DATE NOT NULL,
    period_end          DATE NOT NULL,
    expected_amount_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    posted_amount_qar   NUMERIC(12, 2) NOT NULL DEFAULT 0,
    variance_qar        NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL CHECK (status IN ('MATCHED', 'VARIANCE')),
    notes               VARCHAR(400),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_settlement_recon_hospital ON insurance.settlement_recon (hospital_id, period_end DESC);

-- New permissions + grants for the revenue-cycle flows.
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'billing', 'manage', 'payout', 'Manage doctor share rules and consultant payouts'),
    (gen_random_uuid(), 'billing', 'manage', 'compliance', 'Manage e-way bills and billing compliance records'),
    (gen_random_uuid(), 'insurance', 'manage', 'rcm', 'Run claim scrubbing, denial worklist, AR follow-up, remittances and settlement reconciliation')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'billing:manage:payout'),
        ('SYSTEM_ADMIN', 'billing:manage:compliance'),
        ('SYSTEM_ADMIN', 'insurance:manage:rcm'),
        ('HOSPITAL_ADMIN', 'billing:manage:payout'),
        ('HOSPITAL_ADMIN', 'billing:manage:compliance'),
        ('HOSPITAL_ADMIN', 'insurance:manage:rcm'),
        ('BILLING_SUPERVISOR', 'billing:manage:payout'),
        ('BILLING_SUPERVISOR', 'billing:manage:compliance'),
        ('BILLING_SUPERVISOR', 'insurance:manage:rcm'),
        ('BILLING_STAFF', 'billing:manage:compliance'),
        ('BILLING_STAFF', 'insurance:manage:rcm'),
        ('CASHIER', 'billing:manage:compliance'),
        ('CFO', 'billing:manage:payout'),
        ('FINANCE_MANAGER', 'billing:manage:payout')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
