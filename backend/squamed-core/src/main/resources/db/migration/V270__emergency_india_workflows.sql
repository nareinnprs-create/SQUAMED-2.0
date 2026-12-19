-- V270: Indian emergency / medico-legal end-to-end schema (additive, idempotent).
-- Covers MLC statutory workflow, brought-dead/DOA, emergency protocols + stock/equipment checks,
-- EMS ambulance dispatch/tracking, cashless/deposit waiver and mass-casualty activation worklists.
-- Rollback note: drop the added emergency tables/columns and indexes.

ALTER TABLE emergency.emergency_registration
    ADD COLUMN IF NOT EXISTS brought_dead BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE emergency.mlc_record
    ADD COLUMN IF NOT EXISTS admission_id UUID,
    ADD COLUMN IF NOT EXISTS police_officer_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS police_officer_phone VARCHAR(40),
    ADD COLUMN IF NOT EXISTS police_station_address VARCHAR(300),
    ADD COLUMN IF NOT EXISTS age_estimation_years INTEGER,
    ADD COLUMN IF NOT EXISTS age_estimation_basis VARCHAR(200),
    ADD COLUMN IF NOT EXISTS age_estimation_notes TEXT,
    ADD COLUMN IF NOT EXISTS age_estimated_by UUID,
    ADD COLUMN IF NOT EXISTS age_estimated_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS injury_report TEXT,
    ADD COLUMN IF NOT EXISTS injury_report_by UUID,
    ADD COLUMN IF NOT EXISTS injury_report_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS fir_copy_file_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS fir_copy_content_type VARCHAR(100),
    ADD COLUMN IF NOT EXISTS fir_copy_size_bytes BIGINT,
    ADD COLUMN IF NOT EXISTS fir_copy_checksum VARCHAR(64),
    ADD COLUMN IF NOT EXISTS fir_copy_data BYTEA,
    ADD COLUMN IF NOT EXISTS fir_copy_uploaded_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS fir_copy_uploaded_by UUID;

CREATE INDEX IF NOT EXISTS idx_emergency_mlc_number ON emergency.mlc_record (hospital_id, mlc_number);

ALTER TABLE emergency.ems_handover
    ADD COLUMN IF NOT EXISTS dispatch_id UUID,
    ADD COLUMN IF NOT EXISTS ambulance_id UUID,
    ADD COLUMN IF NOT EXISTS emt_id UUID;

ALTER TABLE emergency.trauma_registry
    ADD COLUMN IF NOT EXISTS mass_casualty_incident_id UUID,
    ADD COLUMN IF NOT EXISTS triage_color VARCHAR(10),
    ADD COLUMN IF NOT EXISTS bed_id UUID,
    ADD COLUMN IF NOT EXISTS admission_id UUID,
    ADD COLUMN IF NOT EXISTS ot_schedule_id UUID,
    ADD COLUMN IF NOT EXISTS ot_requested BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS blood_group VARCHAR(5),
    ADD COLUMN IF NOT EXISTS blood_units_required INTEGER,
    ADD COLUMN IF NOT EXISTS blood_reservation_id UUID,
    ADD COLUMN IF NOT EXISTS billing_activated BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS billing_charge_id UUID;

CREATE INDEX IF NOT EXISTS idx_emergency_trauma_mci ON emergency.trauma_registry (hospital_id, mass_casualty_incident_id);

CREATE TABLE IF NOT EXISTS emergency.brought_dead_record (
    id                           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                  UUID NOT NULL,
    registration_id              UUID,
    patient_id                   UUID NOT NULL,
    record_type                  VARCHAR(30) NOT NULL DEFAULT 'brought_dead',
    brought_by_name              VARCHAR(160),
    brought_from                 VARCHAR(240),
    brought_by_phone             VARCHAR(40),
    declared_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    declared_by                  UUID,
    police_case                  BOOLEAN NOT NULL DEFAULT FALSE,
    mlc_record_id                UUID,
    death_register_id            UUID,
    death_certificate_number     VARCHAR(80),
    death_certificate_issued_at  TIMESTAMPTZ,
    death_certificate_issued_by  UUID,
    mrd_reference                VARCHAR(80),
    mrd_status                   VARCHAR(20) NOT NULL DEFAULT 'pending',
    mrd_notified_at              TIMESTAMPTZ,
    mrd_notified_by              UUID,
    cause_of_death               VARCHAR(255),
    antecedent_cause             VARCHAR(255),
    manner                       VARCHAR(40),
    informant                    VARCHAR(160),
    notes                        TEXT,
    status                       VARCHAR(20) NOT NULL DEFAULT 'open',
    created_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                   UUID,
    updated_by                   UUID,
    version                      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_brought_dead_hospital ON emergency.brought_dead_record (hospital_id, declared_at DESC);
CREATE INDEX IF NOT EXISTS idx_emergency_brought_dead_reg ON emergency.brought_dead_record (registration_id);

CREATE TABLE IF NOT EXISTS emergency.protocol (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID,
    code                  VARCHAR(60) NOT NULL,
    name                  VARCHAR(200) NOT NULL,
    category              VARCHAR(80),
    summary               TEXT,
    steps                 TEXT,
    linked_order_set_code VARCHAR(60),
    stock_keywords        VARCHAR(400),
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_protocol_code ON emergency.protocol (code);
CREATE INDEX IF NOT EXISTS idx_emergency_protocol_hospital ON emergency.protocol (hospital_id, is_active);

CREATE TABLE IF NOT EXISTS emergency.protocol_application (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    protocol_id           UUID NOT NULL,
    registration_id       UUID,
    patient_id            UUID,
    encounter_id          UUID,
    linked_order_set_id   UUID,
    linked_order_set_code VARCHAR(60),
    orders_placed         INTEGER NOT NULL DEFAULT 0,
    applied_by            UUID,
    applied_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_protocol_app_hospital ON emergency.protocol_application (hospital_id, applied_at DESC);

CREATE TABLE IF NOT EXISTS emergency.stock_alert (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    alert_key         VARCHAR(120) NOT NULL,
    alert_type        VARCHAR(40) NOT NULL,
    item_keyword      VARCHAR(120),
    stock_id          UUID,
    drug_name         VARCHAR(255),
    quantity_on_hand  INTEGER NOT NULL DEFAULT 0,
    reorder_level     INTEGER NOT NULL DEFAULT 0,
    status            VARCHAR(20) NOT NULL DEFAULT 'open',
    acknowledged_by   UUID,
    acknowledged_at   TIMESTAMPTZ,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, alert_key)
);

CREATE TABLE IF NOT EXISTS emergency.equipment_check (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    equipment_type    VARCHAR(40) NOT NULL,
    equipment_name    VARCHAR(200) NOT NULL,
    location          VARCHAR(160),
    status            VARCHAR(20) NOT NULL DEFAULT 'ok',
    checklist_items   TEXT,
    findings          TEXT,
    corrective_action TEXT,
    checked_by        UUID,
    checked_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    next_due_at       TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_equipment_check ON emergency.equipment_check (hospital_id, equipment_type, checked_at DESC);

CREATE TABLE IF NOT EXISTS emergency.ambulance (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    vehicle_number      VARCHAR(40) NOT NULL,
    call_sign           VARCHAR(60),
    type                VARCHAR(40) NOT NULL DEFAULT 'BLS',
    make_model          VARCHAR(120),
    capacity            INTEGER,
    status              VARCHAR(30) NOT NULL DEFAULT 'available',
    driver_name         VARCHAR(120),
    driver_phone        VARCHAR(40),
    last_lat            DOUBLE PRECISION,
    last_lng            DOUBLE PRECISION,
    last_location_label VARCHAR(240),
    last_location_at    TIMESTAMPTZ,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, vehicle_number)
);

CREATE TABLE IF NOT EXISTS emergency.emt (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    full_name            VARCHAR(160) NOT NULL,
    role                 VARCHAR(40) NOT NULL DEFAULT 'EMT',
    certification_no     VARCHAR(80),
    certification_expiry DATE,
    phone                VARCHAR(40),
    status               VARCHAR(20) NOT NULL DEFAULT 'active',
    ambulance_id         UUID,
    notes                TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_emt_hospital ON emergency.emt (hospital_id, status);

CREATE TABLE IF NOT EXISTS emergency.ambulance_dispatch (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    dispatch_number       VARCHAR(50) NOT NULL,
    ambulance_id          UUID NOT NULL,
    emt_lead_id           UUID,
    call_type             VARCHAR(30) NOT NULL DEFAULT 'emergency',
    priority              VARCHAR(20) NOT NULL DEFAULT 'routine',
    patient_id            UUID,
    registration_id       UUID,
    pickup_location       VARCHAR(300),
    pickup_lat            DOUBLE PRECISION,
    pickup_lng            DOUBLE PRECISION,
    drop_location         VARCHAR(300),
    destination_hospital  VARCHAR(200),
    request_source        VARCHAR(80),
    requester_name        VARCHAR(160),
    requester_phone       VARCHAR(40),
    status                VARCHAR(30) NOT NULL DEFAULT 'requested',
    dispatched_at         TIMESTAMPTZ,
    en_route_at           TIMESTAMPTZ,
    on_scene_at           TIMESTAMPTZ,
    patient_picked_at     TIMESTAMPTZ,
    arrived_at            TIMESTAMPTZ,
    handover_at           TIMESTAMPTZ,
    cancelled_at          TIMESTAMPTZ,
    current_lat           DOUBLE PRECISION,
    current_lng           DOUBLE PRECISION,
    last_ping_at          TIMESTAMPTZ,
    tracking_label        VARCHAR(240),
    handover_id           UUID,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, dispatch_number)
);
CREATE INDEX IF NOT EXISTS idx_emergency_dispatch_hospital ON emergency.ambulance_dispatch (hospital_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS emergency.cashless_authorization (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    registration_id       UUID,
    patient_id            UUID NOT NULL,
    scheme_type           VARCHAR(30) NOT NULL DEFAULT 'pmjay',
    scheme_name           VARCHAR(160),
    scheme_code           VARCHAR(60),
    beneficiary_id        VARCHAR(120),
    package_code          VARCHAR(80),
    package_name          VARCHAR(200),
    preauth_reference     VARCHAR(120),
    requested_amount_inr  NUMERIC(12, 2) NOT NULL DEFAULT 0,
    approved_amount_inr   NUMERIC(12, 2),
    status                VARCHAR(20) NOT NULL DEFAULT 'requested',
    requested_by          UUID,
    requested_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_by            UUID,
    decided_at            TIMESTAMPTZ,
    decision_notes        TEXT,
    valid_until           TIMESTAMPTZ,
    documents_notes       TEXT,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_cashless_hospital ON emergency.cashless_authorization (hospital_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS emergency.deposit_waiver (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    registration_id    UUID,
    patient_id         UUID NOT NULL,
    amount_inr         NUMERIC(12, 2) NOT NULL DEFAULT 0,
    waiver_type        VARCHAR(40) NOT NULL DEFAULT 'emergency_free_treatment',
    reason             VARCHAR(400),
    status             VARCHAR(20) NOT NULL DEFAULT 'requested',
    requested_by       UUID,
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_by        UUID,
    approved_at        TIMESTAMPTZ,
    linked_cashless_id UUID,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_deposit_waiver_hospital ON emergency.deposit_waiver (hospital_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS emergency.activation_worklist (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    incident_id     UUID,
    trauma_id       UUID,
    registration_id UUID,
    patient_id      UUID,
    action_type     VARCHAR(30) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'pending',
    reference_id    UUID,
    notes           TEXT,
    error_message   TEXT,
    triggered_by    UUID,
    triggered_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_activation_worklist ON emergency.activation_worklist (hospital_id, status, triggered_at DESC);
CREATE INDEX IF NOT EXISTS idx_emergency_activation_trauma ON emergency.activation_worklist (trauma_id);
