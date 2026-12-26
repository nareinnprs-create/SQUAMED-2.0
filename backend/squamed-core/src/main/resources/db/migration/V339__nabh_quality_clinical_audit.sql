-- V339: NABH / JCI Continuous Quality & Clinical Audit module (IND-20 / QSR-01 / QSR-02 / CLN-25).
-- Schema qualityops: quality indicators, indicator values, clinical audits, CAPA actions,
-- mock surveys and patient safety events. Additive and idempotent.
-- Rollback note: drop schema qualityops cascade and delete the qualityops:* permissions and grants below.

CREATE SCHEMA IF NOT EXISTS qualityops;

CREATE TABLE IF NOT EXISTS qualityops.quality_indicator (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    indicator_code  VARCHAR(80) NOT NULL,
    indicator_name  VARCHAR(240) NOT NULL,
    category        VARCHAR(30) NOT NULL,
    target_value    DOUBLE PRECISION,
    unit            VARCHAR(40),
    frequency       VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_indicator_category CHECK (category IN ('CLINICAL', 'INFECTION', 'SAFETY', 'PATIENT_EXPERIENCE', 'OPERATIONAL')),
    CONSTRAINT chk_qualityops_indicator_frequency CHECK (frequency IN ('MONTHLY', 'QUARTERLY')),
    CONSTRAINT chk_qualityops_indicator_target CHECK (target_value IS NULL OR target_value >= 0)
);
CREATE INDEX IF NOT EXISTS idx_qualityops_indicator_hospital_category
    ON qualityops.quality_indicator (hospital_id, category, is_active);
CREATE UNIQUE INDEX IF NOT EXISTS uq_qualityops_indicator_code
    ON qualityops.quality_indicator (hospital_id, indicator_code);

CREATE TABLE IF NOT EXISTS qualityops.indicator_value (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    indicator_id  UUID NOT NULL REFERENCES qualityops.quality_indicator (id),
    period        VARCHAR(20) NOT NULL,
    numerator     INT,
    denominator   INT,
    value         DOUBLE PRECISION,
    status        VARCHAR(20) NOT NULL DEFAULT 'NO_DATA',
    recorded_by   UUID,
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_value_status CHECK (status IN ('ON_TARGET', 'OFF_TARGET', 'NO_DATA')),
    CONSTRAINT chk_qualityops_value_numerator CHECK (numerator IS NULL OR numerator >= 0),
    CONSTRAINT chk_qualityops_value_denominator CHECK (denominator IS NULL OR denominator >= 0)
);
CREATE INDEX IF NOT EXISTS idx_qualityops_value_hospital_period
    ON qualityops.indicator_value (hospital_id, period, status);
CREATE INDEX IF NOT EXISTS idx_qualityops_value_indicator
    ON qualityops.indicator_value (hospital_id, indicator_id);

CREATE TABLE IF NOT EXISTS qualityops.clinical_audit (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    audit_type       VARCHAR(30) NOT NULL,
    audit_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    department       VARCHAR(120),
    total_cases      INT NOT NULL DEFAULT 0,
    compliant_cases  INT NOT NULL DEFAULT 0,
    compliance_pct   DOUBLE PRECISION,
    findings         TEXT,
    recommendations  TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    audited_by       UUID,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_audit_type CHECK (audit_type IN ('MORTALITY', 'MORBIDITY', 'ANTIBIOTIC', 'TRANSFUSION', 'PRESCRIPTION', 'CASE_RECORD', 'OTHER')),
    CONSTRAINT chk_qualityops_audit_status CHECK (status IN ('DRAFT', 'COMPLETED', 'CLOSED')),
    CONSTRAINT chk_qualityops_audit_cases CHECK (total_cases >= 0 AND compliant_cases >= 0 AND compliant_cases <= total_cases),
    CONSTRAINT chk_qualityops_audit_pct CHECK (compliance_pct IS NULL OR (compliance_pct >= 0 AND compliance_pct <= 100))
);
CREATE INDEX IF NOT EXISTS idx_qualityops_audit_hospital_date
    ON qualityops.clinical_audit (hospital_id, audit_date DESC, status);

CREATE TABLE IF NOT EXISTS qualityops.capa_action (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    source_type         VARCHAR(20) NOT NULL,
    source_reference    VARCHAR(240),
    root_cause          TEXT,
    corrective_action   TEXT,
    preventive_action   TEXT,
    owner               VARCHAR(160),
    due_date            DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    closed_at           TIMESTAMPTZ,
    evidence_reference  VARCHAR(240),
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_capa_source CHECK (source_type IN ('AUDIT', 'INCIDENT', 'INSPECTION', 'INDICATOR')),
    CONSTRAINT chk_qualityops_capa_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'VERIFIED', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_qualityops_capa_hospital_status
    ON qualityops.capa_action (hospital_id, status, due_date);

CREATE TABLE IF NOT EXISTS qualityops.mock_survey (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    standard     VARCHAR(20) NOT NULL,
    survey_date  DATE NOT NULL DEFAULT CURRENT_DATE,
    score        DOUBLE PRECISION,
    max_score    DOUBLE PRECISION,
    status       VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    assessor     VARCHAR(160),
    findings     TEXT,
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_survey_standard CHECK (standard IN ('NABH', 'JCI', 'NABL')),
    CONSTRAINT chk_qualityops_survey_status CHECK (status IN ('PLANNED', 'COMPLETED', 'FOLLOW_UP', 'CLOSED')),
    CONSTRAINT chk_qualityops_survey_score CHECK (
        (score IS NULL OR score >= 0)
        AND (max_score IS NULL OR max_score > 0)
        AND (score IS NULL OR max_score IS NULL OR score <= max_score)
    )
);
CREATE INDEX IF NOT EXISTS idx_qualityops_survey_hospital_status
    ON qualityops.mock_survey (hospital_id, standard, status);

CREATE TABLE IF NOT EXISTS qualityops.patient_safety_event (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID,
    event_type   VARCHAR(30) NOT NULL,
    severity     VARCHAR(20) NOT NULL,
    description  TEXT NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'REPORTED',
    reported_by  UUID,
    reported_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_qualityops_event_type CHECK (event_type IN ('FALL', 'MEDICATION_ERROR', 'PRESSURE_ULCER', 'SUICIDE_ATTEMPT', 'WRONG_SITE', 'OTHER')),
    CONSTRAINT chk_qualityops_event_severity CHECK (severity IN ('NEAR_MISS', 'MINOR', 'MODERATE', 'MAJOR', 'SENTINEL')),
    CONSTRAINT chk_qualityops_event_status CHECK (status IN ('REPORTED', 'UNDER_REVIEW', 'RCA_DONE', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_qualityops_event_hospital_status
    ON qualityops.patient_safety_event (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_qualityops_event_patient
    ON qualityops.patient_safety_event (hospital_id, patient_id);

-- Permissions (domain:action:resource => qualityops:read:indicator, qualityops:write:indicator, qualityops:manage:audit).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('qualityops', 'read', 'indicator', 'View quality indicators, clinical audits, CAPA, mock surveys and patient safety events'),
    ('qualityops', 'write', 'indicator', 'Record quality indicators, indicator values and patient safety events'),
    ('qualityops', 'manage', 'audit', 'Manage clinical audits, CAPA actions, mock surveys and safety event review workflow')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'qualityops:read:indicator'),
        ('SYSTEM_ADMIN', 'qualityops:write:indicator'),
        ('SYSTEM_ADMIN', 'qualityops:manage:audit'),
        ('HOSPITAL_ADMIN', 'qualityops:read:indicator'),
        ('HOSPITAL_ADMIN', 'qualityops:write:indicator'),
        ('HOSPITAL_ADMIN', 'qualityops:manage:audit'),
        ('QMS_OFFICER', 'qualityops:read:indicator'),
        ('QMS_OFFICER', 'qualityops:write:indicator'),
        ('QMS_OFFICER', 'qualityops:manage:audit'),
        ('NABH_COORDINATOR', 'qualityops:read:indicator'),
        ('NABH_COORDINATOR', 'qualityops:write:indicator'),
        ('NABH_COORDINATOR', 'qualityops:manage:audit'),
        ('CMO', 'qualityops:read:indicator'),
        ('CMO', 'qualityops:write:indicator'),
        ('CMO', 'qualityops:manage:audit'),
        ('DOCTOR', 'qualityops:read:indicator'),
        ('DOCTOR', 'qualityops:write:indicator'),
        ('NURSE', 'qualityops:read:indicator'),
        ('NURSE', 'qualityops:write:indicator')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
