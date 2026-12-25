-- V325: India Oncology depth (CLN-15 / IND-07 / HBCR / NCRP) - protocols, chemo cycles,
-- extravasation events, tumour board, cancer registry and palliative visits.
-- Additive and idempotent. Rollback note: drop schema oncologyops cascade and delete oncologyops grants.

CREATE SCHEMA IF NOT EXISTS oncologyops;

CREATE TABLE IF NOT EXISTS oncologyops.chemo_protocol (
    code                VARCHAR(60) PRIMARY KEY,
    name                VARCHAR(255) NOT NULL,
    cancer_type         VARCHAR(150),
    regimen             VARCHAR(255),
    drugs               JSONB NOT NULL DEFAULT '[]'::jsonb,
    cycles              INT,
    cycle_days          INT,
    emetogenic_level    VARCHAR(20),
    extravasation_risk  VARCHAR(20),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order          INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS oncologyops.chemo_cycle (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                UUID NOT NULL,
    patient_id                 UUID NOT NULL,
    protocol_code              VARCHAR(60) NOT NULL REFERENCES oncologyops.chemo_protocol (code),
    cycle_number               INT NOT NULL,
    planned_date               DATE,
    administered_date          DATE,
    status                     VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    bsa                        DOUBLE PRECISION,
    dose_modification_reason   TEXT,
    premedication_given        BOOLEAN NOT NULL DEFAULT FALSE,
    notes                      TEXT,
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                 UUID,
    updated_by                 UUID,
    version                    BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_oncologyops_cycle_status CHECK (status IN ('PLANNED', 'ADMINISTERED', 'DELAYED', 'CANCELLED')),
    CONSTRAINT chk_oncologyops_cycle_number CHECK (cycle_number >= 1)
);

CREATE INDEX IF NOT EXISTS idx_oncologyops_cycle_hospital_patient
    ON oncologyops.chemo_cycle (hospital_id, patient_id, planned_date DESC);
CREATE INDEX IF NOT EXISTS idx_oncologyops_cycle_hospital_status
    ON oncologyops.chemo_cycle (hospital_id, status);

CREATE TABLE IF NOT EXISTS oncologyops.extravasation_event (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    chemo_cycle_id   UUID REFERENCES oncologyops.chemo_cycle (id),
    drug_name        VARCHAR(255) NOT NULL,
    site             VARCHAR(120),
    severity         VARCHAR(20) NOT NULL DEFAULT 'MILD',
    symptoms         TEXT,
    antidote_given   BOOLEAN NOT NULL DEFAULT FALSE,
    action_taken     TEXT,
    reported_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_oncologyops_extravasation_severity CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE')),
    CONSTRAINT chk_oncologyops_extravasation_status CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_oncologyops_extravasation_hospital_status
    ON oncologyops.extravasation_event (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_oncologyops_extravasation_patient
    ON oncologyops.extravasation_event (hospital_id, patient_id, reported_at DESC);

CREATE TABLE IF NOT EXISTS oncologyops.tumor_board (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    meeting_date    DATE NOT NULL DEFAULT CURRENT_DATE,
    diagnosis       TEXT,
    staging         VARCHAR(120),
    attendees       TEXT,
    recommendation  TEXT,
    decision        TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_oncologyops_tumor_board_status CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_oncologyops_tumor_board_hospital_status
    ON oncologyops.tumor_board (hospital_id, status, meeting_date DESC);

CREATE TABLE IF NOT EXISTS oncologyops.cancer_registry (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    patient_id        UUID NOT NULL,
    registry_type     VARCHAR(20) NOT NULL DEFAULT 'HOSPITAL',
    cancer_site       VARCHAR(255) NOT NULL,
    icd_code          VARCHAR(20),
    histology         VARCHAR(255),
    stage             VARCHAR(60),
    diagnosis_date    DATE,
    treatment_status  VARCHAR(120),
    follow_up_date    DATE,
    notified          BOOLEAN NOT NULL DEFAULT FALSE,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_oncologyops_registry_type CHECK (registry_type IN ('HBCR', 'NCRP', 'HOSPITAL'))
);

CREATE INDEX IF NOT EXISTS idx_oncologyops_registry_hospital_type
    ON oncologyops.cancer_registry (hospital_id, registry_type, notified);
CREATE INDEX IF NOT EXISTS idx_oncologyops_registry_patient
    ON oncologyops.cancer_registry (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS oncologyops.palliative_visit (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    visit_date          DATE NOT NULL DEFAULT CURRENT_DATE,
    pain_score          INT,
    symptoms            TEXT,
    performance_status  VARCHAR(40),
    plan                TEXT,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_oncologyops_palliative_pain CHECK (pain_score IS NULL OR pain_score BETWEEN 0 AND 10)
);

CREATE INDEX IF NOT EXISTS idx_oncologyops_palliative_hospital_patient
    ON oncologyops.palliative_visit (hospital_id, patient_id, visit_date DESC);

INSERT INTO oncologyops.chemo_protocol (code, name, cancer_type, regimen, drugs, cycles, cycle_days, emetogenic_level, extravasation_risk, is_active, sort_order)
VALUES
    ('CHOP', 'CHOP', 'Non-Hodgkin lymphoma', 'Cyclophosphamide + Doxorubicin + Vincristine + Prednisone',
     '[{"drug":"Cyclophosphamide","dose":"750 mg/m2","day":"D1"},{"drug":"Doxorubicin","dose":"50 mg/m2","day":"D1"},{"drug":"Vincristine","dose":"1.4 mg/m2","day":"D1"},{"drug":"Prednisone","dose":"100 mg","day":"D1-5"}]'::jsonb,
     6, 21, 'HIGH', 'VESICANT', TRUE, 1),
    ('RCHOP', 'R-CHOP', 'Diffuse large B-cell lymphoma', 'Rituximab + Cyclophosphamide + Doxorubicin + Vincristine + Prednisone',
     '[{"drug":"Rituximab","dose":"375 mg/m2","day":"D1"},{"drug":"Cyclophosphamide","dose":"750 mg/m2","day":"D1"},{"drug":"Doxorubicin","dose":"50 mg/m2","day":"D1"},{"drug":"Vincristine","dose":"1.4 mg/m2","day":"D1"},{"drug":"Prednisone","dose":"100 mg","day":"D1-5"}]'::jsonb,
     6, 21, 'HIGH', 'VESICANT', TRUE, 2),
    ('FOLFOX', 'FOLFOX', 'Colorectal cancer', 'Oxaliplatin + Leucovorin + 5-Fluorouracil',
     '[{"drug":"Oxaliplatin","dose":"85 mg/m2","day":"D1"},{"drug":"Leucovorin","dose":"400 mg/m2","day":"D1"},{"drug":"5-Fluorouracil","dose":"400 mg/m2 bolus + 2400 mg/m2 46h","day":"D1-2"}]'::jsonb,
     12, 14, 'MODERATE', 'IRRITANT', TRUE, 3),
    ('AC', 'AC', 'Breast cancer', 'Doxorubicin + Cyclophosphamide',
     '[{"drug":"Doxorubicin","dose":"60 mg/m2","day":"D1"},{"drug":"Cyclophosphamide","dose":"600 mg/m2","day":"D1"}]'::jsonb,
     4, 21, 'HIGH', 'VESICANT', TRUE, 4),
    ('DOCETAXEL', 'Docetaxel', 'Breast / lung / prostate cancer', 'Docetaxel',
     '[{"drug":"Docetaxel","dose":"75 mg/m2","day":"D1"}]'::jsonb,
     4, 21, 'MODERATE', 'IRRITANT', TRUE, 5),
    ('CISPLATIN', 'Cisplatin', 'Solid tumours (lung / bladder / testis)', 'Cisplatin',
     '[{"drug":"Cisplatin","dose":"75 mg/m2","day":"D1"}]'::jsonb,
     4, 21, 'HIGH', 'IRRITANT', TRUE, 6),
    ('CARBOPLATIN_PACLITAXEL', 'Carboplatin + Paclitaxel', 'NSCLC / ovarian cancer', 'Carboplatin + Paclitaxel',
     '[{"drug":"Carboplatin","dose":"AUC 6","day":"D1"},{"drug":"Paclitaxel","dose":"175 mg/m2","day":"D1"}]'::jsonb,
     6, 21, 'MODERATE', 'IRRITANT', TRUE, 7),
    ('BEP', 'BEP', 'Testicular germ cell tumour', 'Bleomycin + Etoposide + Cisplatin',
     '[{"drug":"Bleomycin","dose":"30 IU","day":"D1, D8, D15"},{"drug":"Etoposide","dose":"100 mg/m2","day":"D1-5"},{"drug":"Cisplatin","dose":"20 mg/m2","day":"D1-5"}]'::jsonb,
     4, 21, 'HIGH', 'IRRITANT', TRUE, 8)
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'oncologyops', 'read',   'case',     'View oncology protocols, chemo cycles, extravasation, tumour board, registry and palliative visits'),
    (gen_random_uuid(), 'oncologyops', 'write',  'case',     'Record chemo cycles, extravasation events, tumour board cases and palliative visits'),
    (gen_random_uuid(), 'oncologyops', 'manage', 'registry', 'Create and notify HBCR / NCRP / hospital cancer registry cases')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'oncologyops:read:case'),
        ('SYSTEM_ADMIN', 'oncologyops:write:case'),
        ('SYSTEM_ADMIN', 'oncologyops:manage:registry'),
        ('HOSPITAL_ADMIN', 'oncologyops:read:case'),
        ('HOSPITAL_ADMIN', 'oncologyops:write:case'),
        ('HOSPITAL_ADMIN', 'oncologyops:manage:registry'),
        ('DOCTOR', 'oncologyops:read:case'),
        ('DOCTOR', 'oncologyops:write:case'),
        ('DOCTOR', 'oncologyops:manage:registry'),
        ('NURSE', 'oncologyops:read:case'),
        ('NURSE', 'oncologyops:write:case'),
        ('ONCOLOGIST', 'oncologyops:read:case'),
        ('ONCOLOGIST', 'oncologyops:write:case'),
        ('ONCOLOGIST', 'oncologyops:manage:registry'),
        ('ONCOLOGY_NURSE', 'oncologyops:read:case'),
        ('ONCOLOGY_NURSE', 'oncologyops:write:case'),
        ('ONCOLOGY_PHARMACIST', 'oncologyops:read:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
