-- V447: RPT-021 residual compliance depth.
-- Additive/idempotent only. Rollback: drop the new columns/tables/indexes listed below.
-- 1. Deposit partial application + refund tracking.
ALTER TABLE billing.deposit
    ADD COLUMN IF NOT EXISTS applied_amount_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS refunded_amount_qar NUMERIC(12, 2) NOT NULL DEFAULT 0;

-- 2. Charge admission context (surgery/IPD charge attribution).
ALTER TABLE billing.charge
    ADD COLUMN IF NOT EXISTS admission_id UUID;

-- 3. Admission encounter/visit context for downstream charge capture.
ALTER TABLE ipd.admission
    ADD COLUMN IF NOT EXISTS encounter_id UUID,
    ADD COLUMN IF NOT EXISTS visit_id UUID;

-- 4. Scheme/TPA settlement terms.
ALTER TABLE insurance.scheme_rule
    ADD COLUMN IF NOT EXISTS co_pay_pct NUMERIC(5, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS deductible_qar NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS sub_limit_qar NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS room_rent_cap_qar NUMERIC(12, 2);

ALTER TABLE insurance.claim
    ADD COLUMN IF NOT EXISTS gross_amount NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS patient_share_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;

-- 5. PCPNDT Form F linkage to USG radiology order/study.
ALTER TABLE statutory.pcpndt_register
    ADD COLUMN IF NOT EXISTS radiology_order_id UUID,
    ADD COLUMN IF NOT EXISTS study_id UUID;

CREATE INDEX IF NOT EXISTS idx_pcpndt_radiology_order
    ON statutory.pcpndt_register (hospital_id, radiology_order_id)
    WHERE radiology_order_id IS NOT NULL;

-- 6. OPD sale prescription id duplicate guard.
ALTER TABLE pharmacy.opd_sale
    ADD COLUMN IF NOT EXISTS prescription_id UUID;

CREATE INDEX IF NOT EXISTS idx_opd_sale_prescription_id
    ON pharmacy.opd_sale (hospital_id, prescription_id)
    WHERE prescription_id IS NOT NULL;

-- 7. Schedule H / H1 / X / NDPS OPD sale register.
CREATE TABLE IF NOT EXISTS pharmacy.schedule_h_register (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    sale_id               UUID NOT NULL,
    sale_line_id          UUID,
    drug_id               UUID,
    drug_name             VARCHAR(255) NOT NULL,
    batch_number          VARCHAR(100),
    schedule              VARCHAR(10) NOT NULL,
    quantity              INTEGER NOT NULL,
    patient_id            UUID,
    patient_name          VARCHAR(200),
    prescription_number   VARCHAR(80),
    prescriber_name       VARCHAR(200),
    prescriber_reg_no     VARCHAR(80),
    dispensed_by          UUID,
    second_authorizer_id  UUID,
    dispensed_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_schedule_h_register_sale
    ON pharmacy.schedule_h_register (hospital_id, dispensed_at DESC);
