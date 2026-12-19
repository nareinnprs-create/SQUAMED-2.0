-- V247: Specialty depth (M6 maternity, M7 dialysis, M8 oncology, M9 IPC, M10 blood bank, M13 emergency).
-- Additive only and idempotent. Rollback note: drop the new tables and added columns.

-- M6: Labour stages, CTG tracing and NICU flowsheets.
CREATE TABLE IF NOT EXISTS maternity.labour_stage (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    labour_admission_id UUID NOT NULL,
    patient_id          UUID NOT NULL,
    stage               VARCHAR(20) NOT NULL,
    started_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ended_at            TIMESTAMPTZ,
    duration_min        INTEGER,
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_labour_stage_admission ON maternity.labour_stage (labour_admission_id, started_at);

CREATE TABLE IF NOT EXISTS maternity.ctg_tracing (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    labour_admission_id     UUID NOT NULL,
    patient_id              UUID NOT NULL,
    recorded_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    baseline_fhr            INTEGER,
    variability             VARCHAR(20),
    accelerations           INTEGER,
    decelerations           VARCHAR(60),
    contractions_per_10min  INTEGER,
    category                VARCHAR(10),
    notes                   TEXT,
    recorded_by             UUID,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ctg_tracing_admission ON maternity.ctg_tracing (labour_admission_id, recorded_at);

CREATE TABLE IF NOT EXISTS maternity.nicu_flowsheet (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    nicu_admission_id   UUID NOT NULL,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    shift               VARCHAR(20),
    intake_ml           DOUBLE PRECISION,
    output_ml           DOUBLE PRECISION,
    urine_ml            DOUBLE PRECISION,
    stool_ml            DOUBLE PRECISION,
    phototherapy        VARCHAR(60),
    oxygen_support      VARCHAR(60),
    weight_kg           DOUBLE PRECISION,
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_nicu_flowsheet_admission ON maternity.nicu_flowsheet (nicu_admission_id, recorded_at);

-- M7: Dialysis machine flowsheets, reuse, water quality, anaemia and vascular access.
CREATE TABLE IF NOT EXISTS dialysis.machine_flowsheet (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    session_id              UUID NOT NULL,
    patient_id              UUID NOT NULL,
    recorded_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    blood_flow_ml_min       INTEGER,
    dialysate_flow_ml_min   INTEGER,
    arterial_pressure       INTEGER,
    venous_pressure         INTEGER,
    tmp_mmhg                INTEGER,
    uf_removed_ml           INTEGER,
    conductivity            DOUBLE PRECISION,
    dialysate_temp_c        DOUBLE PRECISION,
    alarms                  VARCHAR(200),
    notes                   TEXT,
    recorded_by             UUID,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dialysis_machine_flowsheet ON dialysis.machine_flowsheet (session_id, recorded_at);

CREATE TABLE IF NOT EXISTS dialysis.dialyzer_reuse (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    session_id            UUID,
    patient_id            UUID,
    dialyzer_serial       VARCHAR(80) NOT NULL,
    reuse_number          INTEGER NOT NULL DEFAULT 1,
    reuse_date            DATE NOT NULL DEFAULT CURRENT_DATE,
    disinfectant          VARCHAR(60),
    residual_test_result  VARCHAR(60),
    passed                BOOLEAN NOT NULL DEFAULT TRUE,
    performed_by          UUID,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dialysis_reuse_hospital ON dialysis.dialyzer_reuse (hospital_id, reuse_date DESC);

CREATE TABLE IF NOT EXISTS dialysis.water_quality_log (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    log_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    sample_point   VARCHAR(80) NOT NULL,
    test_type      VARCHAR(60) NOT NULL,
    result_value   DOUBLE PRECISION,
    unit           VARCHAR(20),
    limit_value    DOUBLE PRECISION,
    passed         BOOLEAN NOT NULL DEFAULT TRUE,
    action_taken   TEXT,
    recorded_by    UUID,
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dialysis_water_quality ON dialysis.water_quality_log (hospital_id, log_date DESC);

CREATE TABLE IF NOT EXISTS dialysis.anemia_tracking (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    patient_id            UUID NOT NULL,
    recorded_date         DATE NOT NULL DEFAULT CURRENT_DATE,
    hemoglobin            DOUBLE PRECISION,
    hematocrit            DOUBLE PRECISION,
    ferritin              DOUBLE PRECISION,
    tsat                  DOUBLE PRECISION,
    esa_dose              VARCHAR(80),
    iron_dose             VARCHAR(80),
    transfusion_required  BOOLEAN NOT NULL DEFAULT FALSE,
    notes                 TEXT,
    recorded_by           UUID,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dialysis_anemia_patient ON dialysis.anemia_tracking (hospital_id, patient_id, recorded_date DESC);

CREATE TABLE IF NOT EXISTS dialysis.vascular_access (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    patient_id              UUID NOT NULL,
    access_type             VARCHAR(40) NOT NULL,
    site                    VARCHAR(80),
    insertion_date          DATE,
    status                  VARCHAR(20) NOT NULL DEFAULT 'active',
    last_cannulation_date   DATE,
    complications           TEXT,
    notes                   TEXT,
    recorded_by             UUID,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dialysis_access_patient ON dialysis.vascular_access (hospital_id, patient_id, status);

-- M8: Oncology tumour board, chemo safety, extravasation, protocols, staging trends, trials.
CREATE TABLE IF NOT EXISTS oncology.tumour_board_case (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    diagnosis_id     UUID,
    board_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    presentation     TEXT,
    staging_summary  TEXT,
    recommendation   TEXT,
    decision         VARCHAR(40),
    attendees        TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'scheduled',
    presented_by     UUID,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_oncology_tumour_board ON oncology.tumour_board_case (hospital_id, board_date DESC);

CREATE TABLE IF NOT EXISTS oncology.chemo_safety_check (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                 UUID NOT NULL,
    patient_id                  UUID NOT NULL,
    order_id                    UUID NOT NULL,
    height_weight_verified      BOOLEAN NOT NULL DEFAULT FALSE,
    bsa_verified                BOOLEAN NOT NULL DEFAULT FALSE,
    drug_dose_verified          BOOLEAN NOT NULL DEFAULT FALSE,
    protocol_verified           BOOLEAN NOT NULL DEFAULT FALSE,
    allergy_check               BOOLEAN NOT NULL DEFAULT FALSE,
    consent_verified            BOOLEAN NOT NULL DEFAULT FALSE,
    extravasation_kit_ready     BOOLEAN NOT NULL DEFAULT FALSE,
    checked_by                  UUID,
    checked_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                       TEXT,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  UUID,
    updated_by                  UUID,
    version                     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_oncology_safety_order ON oncology.chemo_safety_check (order_id, checked_at DESC);

CREATE TABLE IF NOT EXISTS oncology.extravasation_record (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    infusion_record_id  UUID,
    chemo_order_id      UUID,
    drug_name           VARCHAR(255) NOT NULL,
    site                VARCHAR(100),
    occurred_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    grade               VARCHAR(20),
    symptoms            TEXT,
    antidote_given      VARCHAR(200),
    actions_taken       TEXT,
    outcome             TEXT,
    reported_by         UUID,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_oncology_extravasation ON oncology.extravasation_record (hospital_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS oncology.protocol_template (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    code         VARCHAR(50) NOT NULL,
    name         VARCHAR(200) NOT NULL,
    cancer_type  VARCHAR(150),
    drugs        TEXT,
    cycle_days   INTEGER,
    notes        TEXT,
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, code)
);

CREATE TABLE IF NOT EXISTS oncology.staging_assessment (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    diagnosis_id    UUID,
    assessed_on     DATE NOT NULL DEFAULT CURRENT_DATE,
    staging_system  VARCHAR(30),
    tnm_t           VARCHAR(20),
    tnm_n           VARCHAR(20),
    tnm_m           VARCHAR(20),
    overall_stage   VARCHAR(30),
    grade           VARCHAR(20),
    notes           TEXT,
    recorded_by     UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_oncology_staging_patient ON oncology.staging_assessment (hospital_id, patient_id, assessed_on DESC);

CREATE TABLE IF NOT EXISTS oncology.clinical_trial_flag (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    diagnosis_id       UUID,
    trial_code         VARCHAR(80) NOT NULL,
    trial_name         VARCHAR(200),
    phase              VARCHAR(20),
    status             VARCHAR(20) NOT NULL DEFAULT 'screening',
    eligibility_notes  TEXT,
    flagged_by         UUID,
    flagged_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_oncology_trial_patient ON oncology.clinical_trial_flag (hospital_id, patient_id);

-- M9: Infection control / HAI surveillance, isolation and antimicrobial stewardship.
CREATE SCHEMA IF NOT EXISTS ipc;

CREATE TABLE IF NOT EXISTS ipc.hai_surveillance (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    admission_id        UUID,
    infection_type      VARCHAR(60) NOT NULL,
    site                VARCHAR(80),
    organism            VARCHAR(120),
    multidrug_resistant BOOLEAN NOT NULL DEFAULT FALSE,
    device_associated   BOOLEAN NOT NULL DEFAULT FALSE,
    device_type         VARCHAR(60),
    identified_on       DATE NOT NULL DEFAULT CURRENT_DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'active',
    resolved_on         DATE,
    isolation_required  BOOLEAN NOT NULL DEFAULT FALSE,
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipc_hai_hospital ON ipc.hai_surveillance (hospital_id, status, identified_on DESC);

CREATE TABLE IF NOT EXISTS ipc.isolation_management (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    admission_id    UUID,
    isolation_type  VARCHAR(30) NOT NULL,
    reason          VARCHAR(200),
    start_date      DATE NOT NULL DEFAULT CURRENT_DATE,
    end_date        DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'active',
    bed_label       VARCHAR(60),
    precautions     TEXT,
    notes           TEXT,
    recorded_by     UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipc_isolation_hospital ON ipc.isolation_management (hospital_id, status);

CREATE TABLE IF NOT EXISTS ipc.antibiotic_stewardship (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    antibiotic        VARCHAR(150) NOT NULL,
    indication        VARCHAR(200),
    dose              VARCHAR(80),
    route             VARCHAR(30),
    start_date        DATE NOT NULL DEFAULT CURRENT_DATE,
    planned_end_date  DATE,
    actual_end_date   DATE,
    culture_sent      BOOLEAN NOT NULL DEFAULT FALSE,
    culture_result    VARCHAR(200),
    de_escalation     VARCHAR(200),
    approval_status   VARCHAR(20) NOT NULL DEFAULT 'pending',
    approved_by       UUID,
    review_notes      TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'active',
    recorded_by       UUID,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ipc_stewardship_hospital ON ipc.antibiotic_stewardship (hospital_id, status, start_date DESC);

-- M10: Blood bank donor camps/screening, component separation, antibody screen, haemovigilance.
ALTER TABLE bloodbank.blood_donor ADD COLUMN IF NOT EXISTS donor_camp_id UUID;

CREATE TABLE IF NOT EXISTS bloodbank.donor_camp (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    camp_code       VARCHAR(40) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    location        VARCHAR(200),
    camp_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    start_time      VARCHAR(10),
    end_time        VARCHAR(10),
    organizer       VARCHAR(150),
    contact_person  VARCHAR(120),
    contact_phone   VARCHAR(30),
    target_units    INTEGER,
    collected_units INTEGER NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'planned',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, camp_code)
);
CREATE INDEX IF NOT EXISTS idx_bloodbank_camp_hospital ON bloodbank.donor_camp (hospital_id, camp_date DESC);

CREATE TABLE IF NOT EXISTS bloodbank.donor_screening (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    donor_id            UUID NOT NULL,
    screening_date      DATE NOT NULL DEFAULT CURRENT_DATE,
    hemoglobin          DOUBLE PRECISION,
    weight_kg           DOUBLE PRECISION,
    bp_systolic         INTEGER,
    bp_diastolic        INTEGER,
    pulse               INTEGER,
    temperature_c       DOUBLE PRECISION,
    questionnaire_clear BOOLEAN NOT NULL DEFAULT TRUE,
    eligible            BOOLEAN NOT NULL DEFAULT TRUE,
    deferral_reason     VARCHAR(400),
    screened_by         UUID,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bloodbank_screening_donor ON bloodbank.donor_screening (hospital_id, donor_id, screening_date DESC);

CREATE TABLE IF NOT EXISTS bloodbank.component_separation (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    parent_unit_id  UUID NOT NULL,
    separated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    method          VARCHAR(60),
    prbc_unit_id    UUID,
    ffp_unit_id     UUID,
    platelet_unit_id UUID,
    cryo_unit_id    UUID,
    notes           TEXT,
    performed_by    UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bloodbank_separation_parent ON bloodbank.component_separation (hospital_id, parent_unit_id);

CREATE TABLE IF NOT EXISTS bloodbank.antibody_screen (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    patient_id           UUID NOT NULL,
    screen_date          DATE NOT NULL DEFAULT CURRENT_DATE,
    result               VARCHAR(30) NOT NULL,
    antibody_identified  VARCHAR(200),
    autocontrol          VARCHAR(30),
    notes                TEXT,
    performed_by         UUID,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bloodbank_antibody_patient ON bloodbank.antibody_screen (hospital_id, patient_id, screen_date DESC);

CREATE TABLE IF NOT EXISTS bloodbank.hemovigilance_report (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    reaction_id              UUID NOT NULL,
    transfusion_record_id    UUID NOT NULL,
    patient_id               UUID NOT NULL,
    report_date              DATE NOT NULL DEFAULT CURRENT_DATE,
    reporter_name            VARCHAR(150),
    imputability             VARCHAR(30),
    severity_grade           VARCHAR(30),
    outcome                  VARCHAR(80),
    investigation_summary    TEXT,
    blood_bank_comment       TEXT,
    reported_to_authority    BOOLEAN NOT NULL DEFAULT FALSE,
    authority_ref            VARCHAR(80),
    status                   VARCHAR(20) NOT NULL DEFAULT 'open',
    closed_at                TIMESTAMPTZ,
    recorded_by              UUID,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bloodbank_hemovigilance ON bloodbank.hemovigilance_report (hospital_id, status, report_date DESC);

-- M13: Emergency trauma registry, mass-casualty incident command, EMS handover and MLC workflow.
ALTER TABLE emergency.emergency_registration ADD COLUMN IF NOT EXISTS mass_casualty_incident_id UUID;

CREATE TABLE IF NOT EXISTS emergency.trauma_registry (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    registration_id        UUID,
    mechanism              VARCHAR(120),
    injury_type            VARCHAR(120),
    body_region            VARCHAR(120),
    injury_severity_score  INTEGER,
    glasgow_coma_scale     INTEGER,
    trauma_team_activated  BOOLEAN NOT NULL DEFAULT FALSE,
    date_of_injury         TIMESTAMPTZ,
    arrival_time           TIMESTAMPTZ,
    outcome                VARCHAR(60),
    disposition            VARCHAR(60),
    notes                  TEXT,
    recorded_by            UUID,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_trauma_registry ON emergency.trauma_registry (hospital_id, arrival_time DESC);

CREATE TABLE IF NOT EXISTS emergency.mass_casualty_incident (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    incident_code      VARCHAR(40) NOT NULL,
    title              VARCHAR(200) NOT NULL,
    incident_type      VARCHAR(60),
    declared_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    declared_by        UUID,
    status             VARCHAR(20) NOT NULL DEFAULT 'active',
    command_lead       VARCHAR(150),
    triage_zone        VARCHAR(80),
    total_casualties   INTEGER NOT NULL DEFAULT 0,
    red_count          INTEGER NOT NULL DEFAULT 0,
    yellow_count       INTEGER NOT NULL DEFAULT 0,
    green_count        INTEGER NOT NULL DEFAULT 0,
    black_count        INTEGER NOT NULL DEFAULT 0,
    beds_required      INTEGER,
    notes              TEXT,
    stood_down_at      TIMESTAMPTZ,
    stood_down_by      UUID,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, incident_code)
);
CREATE INDEX IF NOT EXISTS idx_emergency_mci_hospital ON emergency.mass_casualty_incident (hospital_id, status, declared_at DESC);

CREATE TABLE IF NOT EXISTS emergency.ems_handover (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    registration_id     UUID,
    patient_id          UUID,
    agency              VARCHAR(120),
    ambulance_unit      VARCHAR(60),
    crew_lead           VARCHAR(120),
    eta                 TIMESTAMPTZ,
    handover_at         TIMESTAMPTZ,
    prehospital_vitals  TEXT,
    interventions       TEXT,
    gcs                 INTEGER,
    mechanism           VARCHAR(120),
    status              VARCHAR(20) NOT NULL DEFAULT 'incoming',
    notes               TEXT,
    recorded_by         UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_ems_handover ON emergency.ems_handover (hospital_id, status, eta);

CREATE TABLE IF NOT EXISTS emergency.mlc_record (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID NOT NULL,
    registration_id       UUID NOT NULL,
    patient_id            UUID NOT NULL,
    mlc_number            VARCHAR(60),
    incident_type         VARCHAR(80),
    police_station        VARCHAR(120),
    fir_number            VARCHAR(60),
    informed_officer      VARCHAR(120),
    informed_at           TIMESTAMPTZ,
    injury_description    TEXT,
    samples_collected     BOOLEAN NOT NULL DEFAULT FALSE,
    samples_handed_over_at TIMESTAMPTZ,
    handed_over_to        VARCHAR(120),
    court_requisition     BOOLEAN NOT NULL DEFAULT FALSE,
    status                VARCHAR(20) NOT NULL DEFAULT 'open',
    notes                 TEXT,
    recorded_by           UUID,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergency_mlc_record ON emergency.mlc_record (hospital_id, status, created_at DESC);
