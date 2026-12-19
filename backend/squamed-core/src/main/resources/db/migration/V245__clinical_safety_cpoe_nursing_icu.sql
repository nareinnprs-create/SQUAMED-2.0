-- V245: G5 + M1-M5 clinical safety, CPOE/order sets, BCMA pump, early warning and ICU depth.
-- Rollback note: additive only - drop the new tables and delete the clinicalsafety permission grants.

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'clinicalsafety', 'read',  'clinicalsafety', 'Read clinical safety, CPOE, context and audit workflows'),
    (gen_random_uuid(), 'clinicalsafety', 'write', 'clinicalsafety', 'Manage clinical safety, CPOE, context and audit workflows')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clinicalsafety:read:clinicalsafety'),
        ('SYSTEM_ADMIN', 'clinicalsafety:write:clinicalsafety'),
        ('HOSPITAL_ADMIN', 'clinicalsafety:read:clinicalsafety'),
        ('HOSPITAL_ADMIN', 'clinicalsafety:write:clinicalsafety'),
        ('DEPARTMENT_ADMIN', 'clinicalsafety:read:clinicalsafety'),
        ('DEPARTMENT_ADMIN', 'clinicalsafety:write:clinicalsafety'),
        ('DOCTOR', 'clinicalsafety:read:clinicalsafety'),
        ('DOCTOR', 'clinicalsafety:write:clinicalsafety'),
        ('SURGEON', 'clinicalsafety:read:clinicalsafety'),
        ('SURGEON', 'clinicalsafety:write:clinicalsafety'),
        ('ANAESTHESIOLOGIST', 'clinicalsafety:read:clinicalsafety'),
        ('ANAESTHESIOLOGIST', 'clinicalsafety:write:clinicalsafety'),
        ('NURSE', 'clinicalsafety:read:clinicalsafety'),
        ('NURSE', 'clinicalsafety:write:clinicalsafety'),
        ('PHARMACIST', 'clinicalsafety:read:clinicalsafety'),
        ('PHARMACIST', 'clinicalsafety:write:clinicalsafety'),
        ('QMS_OFFICER', 'clinicalsafety:read:clinicalsafety'),
        ('QMS_OFFICER', 'clinicalsafety:write:clinicalsafety'),
        ('READ_ONLY_VIEWER', 'clinicalsafety:read:clinicalsafety')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- M1: structured problem list and medical/surgical/family/social history.
CREATE TABLE IF NOT EXISTS clinical.problem_list (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    encounter_id UUID,
    code         VARCHAR(50),
    system       VARCHAR(20) NOT NULL DEFAULT 'ICD-10',
    description  VARCHAR(400) NOT NULL,
    onset_date   DATE,
    status       VARCHAR(20) NOT NULL DEFAULT 'active',
    priority     VARCHAR(20) NOT NULL DEFAULT 'primary',
    notes        TEXT,
    resolved_at  TIMESTAMPTZ,
    recorded_by  UUID,
    recorded_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_problem_list_patient ON clinical.problem_list (patient_id, status);

CREATE TABLE IF NOT EXISTS clinical.patient_history_entry (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    history_type VARCHAR(20) NOT NULL,
    category     VARCHAR(100),
    description  VARCHAR(800) NOT NULL,
    onset_date   DATE,
    status       VARCHAR(20) NOT NULL DEFAULT 'active',
    notes        TEXT,
    recorded_by  UUID,
    recorded_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient_history_entry_patient ON clinical.patient_history_entry (patient_id, history_type);

-- M2: order sets + clinical pathway templates.
CREATE TABLE IF NOT EXISTS clinical.order_set_template (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID,
    code        VARCHAR(60) NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description VARCHAR(800),
    category    VARCHAR(80),
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_order_set_template_code ON clinical.order_set_template (code);

CREATE TABLE IF NOT EXISTS clinical.order_set_item (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    template_id         UUID NOT NULL REFERENCES clinical.order_set_template(id) ON DELETE CASCADE,
    order_type          VARCHAR(30) NOT NULL,
    order_code          VARCHAR(50),
    order_name          VARCHAR(255) NOT NULL,
    default_priority    VARCHAR(20) NOT NULL DEFAULT 'routine',
    default_instructions TEXT,
    sort_order          INTEGER NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_order_set_item_template ON clinical.order_set_item (template_id, sort_order);

CREATE TABLE IF NOT EXISTS clinical.pathway_template (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    code           VARCHAR(60) NOT NULL,
    name           VARCHAR(200) NOT NULL,
    description    VARCHAR(800),
    condition_name VARCHAR(200),
    steps_json     TEXT NOT NULL,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_pathway_template_code ON clinical.pathway_template (code);

-- G5: clinical audit / peer review + critical result escalation log.
CREATE TABLE IF NOT EXISTS clinical.clinical_audit (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID,
    encounter_id    UUID,
    review_type     VARCHAR(20) NOT NULL DEFAULT 'audit',
    title           VARCHAR(255) NOT NULL,
    criteria        TEXT,
    findings        TEXT,
    recommendations TEXT,
    score           INTEGER,
    outcome         VARCHAR(30) NOT NULL DEFAULT 'open',
    reviewer_id     UUID,
    reviewed_at     TIMESTAMPTZ,
    due_date        DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clinical_audit_hospital ON clinical.clinical_audit (hospital_id, outcome, created_at DESC);

CREATE TABLE IF NOT EXISTS clinical.critical_result_escalation (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    critical_result_id UUID NOT NULL,
    patient_id         UUID NOT NULL,
    level              INTEGER NOT NULL DEFAULT 1,
    action             VARCHAR(30) NOT NULL,
    notified_to        VARCHAR(200),
    channel            VARCHAR(40),
    notes              TEXT,
    actor_id           UUID,
    occurred_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_critical_result_escalation_cr ON clinical.critical_result_escalation (critical_result_id, occurred_at);

-- M3: infusion pump record hooked from BCMA administration.
CREATE TABLE IF NOT EXISTS nursing.infusion_pump_record (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    admission_id      UUID,
    mar_id            UUID,
    device_id         VARCHAR(80) NOT NULL,
    drug_name         VARCHAR(255) NOT NULL,
    dose              VARCHAR(100),
    rate_ml_per_hour  DOUBLE PRECISION,
    volume_ml         DOUBLE PRECISION,
    route             VARCHAR(30),
    status            VARCHAR(20) NOT NULL DEFAULT 'running',
    started_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    stopped_at        TIMESTAMPTZ,
    recorded_by       UUID,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_infusion_pump_patient ON nursing.infusion_pump_record (patient_id, started_at DESC);

-- M4: NEWS/MEWS early-warning scores + deterioration/sepsis bundles.
CREATE TABLE IF NOT EXISTS nursing.early_warning_score (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    admission_id        UUID,
    score_type          VARCHAR(10) NOT NULL DEFAULT 'NEWS2',
    respiratory_rate    INTEGER,
    oxygen_saturation   INTEGER,
    supplemental_oxygen BOOLEAN NOT NULL DEFAULT FALSE,
    systolic            INTEGER,
    heart_rate          INTEGER,
    temperature         DOUBLE PRECISION,
    consciousness       VARCHAR(30),
    gcs                 INTEGER,
    score               INTEGER NOT NULL,
    risk_level          VARCHAR(20) NOT NULL,
    escalation          VARCHAR(400),
    bundle_triggered    BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_by         UUID,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_early_warning_patient ON nursing.early_warning_score (patient_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS nursing.deterioration_bundle (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    admission_id   UUID,
    trigger_type   VARCHAR(30) NOT NULL DEFAULT 'sepsis',
    status         VARCHAR(20) NOT NULL DEFAULT 'open',
    checklist_json TEXT NOT NULL,
    notes          TEXT,
    opened_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at      TIMESTAMPTZ,
    recorded_by    UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_deterioration_bundle_patient ON nursing.deterioration_bundle (patient_id, status);

-- M5: APACHE score trend + code-blue / rapid-response logs.
CREATE TABLE IF NOT EXISTS icu.apache_score (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id               UUID NOT NULL,
    patient_id                UUID NOT NULL,
    admission_id              UUID,
    age_years                 INTEGER,
    temperature               DOUBLE PRECISION,
    mean_arterial_pressure    DOUBLE PRECISION,
    heart_rate                INTEGER,
    respiratory_rate          INTEGER,
    fio2                      DOUBLE PRECISION,
    pao2                      DOUBLE PRECISION,
    ph                        DOUBLE PRECISION,
    sodium                    DOUBLE PRECISION,
    potassium                 DOUBLE PRECISION,
    creatinine                DOUBLE PRECISION,
    hematocrit                DOUBLE PRECISION,
    wbc                       DOUBLE PRECISION,
    gcs                       INTEGER,
    chronic_health_points     INTEGER NOT NULL DEFAULT 0,
    acute_physiology_score    INTEGER NOT NULL DEFAULT 0,
    age_points                INTEGER NOT NULL DEFAULT 0,
    chronic_points            INTEGER NOT NULL DEFAULT 0,
    total                     INTEGER NOT NULL DEFAULT 0,
    risk_of_death_percent     DOUBLE PRECISION,
    inputs_json               TEXT,
    recorded_by               UUID,
    recorded_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                UUID,
    updated_by                UUID,
    version                   BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_apache_score_patient ON icu.apache_score (patient_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS icu.code_team_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID,
    admission_id UUID,
    event_type   VARCHAR(30) NOT NULL,
    location     VARCHAR(200),
    called_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    responded_at TIMESTAMPTZ,
    team_lead    VARCHAR(200),
    outcome      VARCHAR(80),
    notes        TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'active',
    recorded_by  UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_code_team_event_hospital ON icu.code_team_event (hospital_id, status, called_at DESC);
