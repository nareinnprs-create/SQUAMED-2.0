-- V253: G7 ADT/resource operations, M14 pharmacy depth, M15 biomedical/engineering.
-- Additive and idempotent. Rollback note: drop the tables created below.

-- ---------------- G7: ADT + resource operations ----------------
CREATE TABLE IF NOT EXISTS ipd.bed_housekeeping (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    bed_id             UUID NOT NULL,
    admission_id       UUID,
    status             VARCHAR(20) NOT NULL DEFAULT 'DIRTY',
    priority           VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    assigned_to        UUID,
    notes              VARCHAR(400),
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    started_at         TIMESTAMPTZ,
    completed_at       TIMESTAMPTZ,
    turnaround_minutes INTEGER,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_housekeeping_hospital ON ipd.bed_housekeeping (hospital_id, status);

CREATE TABLE IF NOT EXISTS ipd.bed_reservation (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    bed_id         UUID NOT NULL,
    patient_id     UUID NOT NULL,
    admission_id   UUID,
    reserved_from  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reserved_until TIMESTAMPTZ,
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    reason         VARCHAR(400),
    reserved_by    UUID,
    released_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_reservation_hospital ON ipd.bed_reservation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipd_reservation_bed ON ipd.bed_reservation (bed_id, status);

CREATE TABLE IF NOT EXISTS ipd.discharge_clearance (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    admission_id     UUID NOT NULL UNIQUE,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    pharmacy_cleared BOOLEAN NOT NULL DEFAULT FALSE,
    billing_cleared  BOOLEAN NOT NULL DEFAULT FALSE,
    nursing_cleared  BOOLEAN NOT NULL DEFAULT FALSE,
    diet_cleared     BOOLEAN NOT NULL DEFAULT FALSE,
    records_cleared  BOOLEAN NOT NULL DEFAULT FALSE,
    admin_cleared    BOOLEAN NOT NULL DEFAULT FALSE,
    notes            VARCHAR(600),
    cleared_by       UUID,
    cleared_at       TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_clearance_hospital ON ipd.discharge_clearance (hospital_id, status);

CREATE TABLE IF NOT EXISTS scheduling.ot_schedule (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    surgeon_id          UUID,
    anaesthetist_id     UUID,
    theatre             VARCHAR(80) NOT NULL,
    procedure_name      VARCHAR(200) NOT NULL,
    scheduled_start_at  TIMESTAMPTZ NOT NULL,
    scheduled_end_at    TIMESTAMPTZ,
    status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    priority            VARCHAR(20) NOT NULL DEFAULT 'ELECTIVE',
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ot_schedule_hospital ON scheduling.ot_schedule (hospital_id, scheduled_start_at);
CREATE INDEX IF NOT EXISTS idx_ot_schedule_theatre ON scheduling.ot_schedule (hospital_id, theatre, scheduled_start_at);

CREATE TABLE IF NOT EXISTS scheduling.equipment_booking (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    equipment_name VARCHAR(200) NOT NULL,
    equipment_code VARCHAR(80),
    asset_id       UUID,
    ot_schedule_id UUID,
    patient_id     UUID,
    booked_from    TIMESTAMPTZ NOT NULL,
    booked_until   TIMESTAMPTZ,
    status         VARCHAR(20) NOT NULL DEFAULT 'BOOKED',
    notes          VARCHAR(400),
    booked_by      UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_equipment_booking_hospital ON scheduling.equipment_booking (hospital_id, booked_from);

-- ---------------- M14: pharmacy depth ----------------
CREATE TABLE IF NOT EXISTS pharmacy.ipd_medication_order (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    admission_id  UUID NOT NULL,
    patient_id    UUID NOT NULL,
    drug_id       UUID,
    drug_name     VARCHAR(255) NOT NULL,
    dose          VARCHAR(100),
    route         VARCHAR(60),
    frequency     VARCHAR(60),
    quantity      INTEGER NOT NULL DEFAULT 1,
    status        VARCHAR(20) NOT NULL DEFAULT 'PRESCRIBED',
    prescribed_by UUID,
    verified_by   UUID,
    verified_at   TIMESTAMPTZ,
    dispensed_by  UUID,
    dispensed_at  TIMESTAMPTZ,
    notes         VARCHAR(600),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipd_med_order_hospital ON pharmacy.ipd_medication_order (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_ipd_med_order_admission ON pharmacy.ipd_medication_order (admission_id);

CREATE TABLE IF NOT EXISTS pharmacy.iv_admixture (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID NOT NULL,
    admission_id  UUID,
    order_id      UUID,
    base_fluid    VARCHAR(120) NOT NULL,
    volume_ml     INTEGER NOT NULL DEFAULT 100,
    additives     VARCHAR(600),
    diluent       VARCHAR(120),
    rate_ml_hr    NUMERIC(8,2),
    status        VARCHAR(20) NOT NULL DEFAULT 'PREPARED',
    prepared_by   UUID,
    prepared_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    checked_by    UUID,
    checked_at    TIMESTAMPTZ,
    beyond_use_at TIMESTAMPTZ,
    notes         VARCHAR(600),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_iv_admixture_hospital ON pharmacy.iv_admixture (hospital_id, status);

CREATE TABLE IF NOT EXISTS pharmacy.ndps_register (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    drug_id          UUID,
    drug_name        VARCHAR(255) NOT NULL,
    batch_number     VARCHAR(100),
    transaction_type VARCHAR(20) NOT NULL,
    quantity_in      INTEGER NOT NULL DEFAULT 0,
    quantity_out     INTEGER NOT NULL DEFAULT 0,
    balance_after    INTEGER NOT NULL DEFAULT 0,
    patient_id       UUID,
    prescriber       VARCHAR(200),
    witness_name     VARCHAR(200),
    reference_number VARCHAR(120),
    occurred_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    recorded_by      UUID,
    notes            VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ndps_register_hospital ON pharmacy.ndps_register (hospital_id, drug_name, occurred_at DESC);

CREATE TABLE IF NOT EXISTS pharmacy.cold_chain_log (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    location          VARCHAR(120) NOT NULL,
    equipment_name    VARCHAR(120),
    temperature_c     NUMERIC(6,2) NOT NULL,
    min_c             NUMERIC(6,2) NOT NULL DEFAULT 2.00,
    max_c             NUMERIC(6,2) NOT NULL DEFAULT 8.00,
    humidity_pct      NUMERIC(5,2),
    status            VARCHAR(20) NOT NULL DEFAULT 'OK',
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    recorded_by       UUID,
    corrective_action VARCHAR(600),
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_cold_chain_hospital ON pharmacy.cold_chain_log (hospital_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS pharmacy.auto_reorder_rule (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    drug_id           UUID,
    drug_name         VARCHAR(255) NOT NULL,
    stock_id          UUID,
    threshold_qty     INTEGER NOT NULL,
    reorder_qty       INTEGER NOT NULL,
    enabled           BOOLEAN NOT NULL DEFAULT TRUE,
    lead_days         INTEGER NOT NULL DEFAULT 3,
    last_triggered_at TIMESTAMPTZ,
    notes             VARCHAR(400),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_auto_reorder_rule_hospital ON pharmacy.auto_reorder_rule (hospital_id, enabled);

CREATE TABLE IF NOT EXISTS pharmacy.substitution_rule (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    from_drug_id   UUID,
    from_drug_name VARCHAR(255) NOT NULL,
    to_drug_id     UUID,
    to_drug_name   VARCHAR(255) NOT NULL,
    reason         VARCHAR(400),
    approved       BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by    UUID,
    approved_at    TIMESTAMPTZ,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    notes          VARCHAR(400),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_substitution_rule_hospital ON pharmacy.substitution_rule (hospital_id, active);

CREATE TABLE IF NOT EXISTS pharmacy.prescription_audit (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    prescription_id  UUID,
    dispensation_id  UUID,
    patient_id       UUID,
    audit_type       VARCHAR(30) NOT NULL DEFAULT 'CLINICAL',
    severity         VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    finding          VARCHAR(600) NOT NULL,
    recommendation   VARCHAR(600),
    status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    auditor_id       UUID,
    audited_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at      TIMESTAMPTZ,
    resolution_notes VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_rx_audit_hospital ON pharmacy.prescription_audit (hospital_id, status, audited_at DESC);

-- ---------------- M15: biomedical / engineering ----------------
CREATE TABLE IF NOT EXISTS ops.asset_pm_schedule (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    asset_id       UUID NOT NULL,
    schedule_type  VARCHAR(30) NOT NULL DEFAULT 'PM',
    frequency_days INTEGER NOT NULL DEFAULT 90,
    last_done_on   DATE,
    next_due_on    DATE NOT NULL,
    vendor_id      UUID,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_asset_pm_hospital ON ops.asset_pm_schedule (hospital_id, next_due_on);

CREATE TABLE IF NOT EXISTS ops.asset_downtime (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    asset_id         UUID NOT NULL,
    work_order_id    UUID,
    reason           VARCHAR(400) NOT NULL,
    started_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ended_at         TIMESTAMPTZ,
    downtime_minutes INTEGER,
    impact           VARCHAR(30) NOT NULL DEFAULT 'MEDIUM',
    notes            VARCHAR(600),
    recorded_by      UUID,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_asset_downtime_hospital ON ops.asset_downtime (hospital_id, started_at DESC);

CREATE TABLE IF NOT EXISTS ops.vendor_sla (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    vendor_id          UUID NOT NULL,
    contract_ref       VARCHAR(120),
    response_hours     INTEGER NOT NULL DEFAULT 4,
    resolution_hours   INTEGER NOT NULL DEFAULT 24,
    uptime_target_pct  NUMERIC(5,2) NOT NULL DEFAULT 98.00,
    penalty_pct        NUMERIC(5,2) NOT NULL DEFAULT 0.00,
    starts_on          DATE,
    ends_on            DATE,
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes              VARCHAR(600),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendor_sla_hospital ON ops.vendor_sla (hospital_id, vendor_id);

CREATE TABLE IF NOT EXISTS ops.safety_check (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    check_type      VARCHAR(30) NOT NULL DEFAULT 'FIRE',
    location        VARCHAR(160) NOT NULL,
    checklist_item  VARCHAR(300) NOT NULL,
    frequency       VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    due_on          DATE,
    performed_on    DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    result_notes    VARCHAR(600),
    performed_by    UUID,
    certificate_ref VARCHAR(120),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_safety_check_hospital ON ops.safety_check (hospital_id, check_type, status);
