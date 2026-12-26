-- V373: India Emergency Protocol Workflows (snake bite/rabies/poisoning, triage, ED observation,
-- disaster activation and medico-legal case records).
-- Additive and idempotent. Rollback note: drop schema emergproto cascade and delete emergproto:* permissions/grants.
CREATE SCHEMA IF NOT EXISTS emergproto;

CREATE TABLE IF NOT EXISTS emergproto.protocol_case (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID REFERENCES patient.patient_record(id),
    protocol_code   VARCHAR(40) NOT NULL CHECK (protocol_code IN (
        'SNAKE_BITE', 'RABIES', 'POISONING', 'HEATSTROKE', 'DROWNING', 'ELECTROCUTION',
        'TRAUMA', 'STROKE', 'STEMI', 'OBSTETRIC_EMERGENCY', 'NEONATAL_EMERGENCY'
    )),
    severity        VARCHAR(20),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CLOSED', 'REFERRED')),
    started_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at       TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_case_hospital_status
    ON emergproto.protocol_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_case_hospital_code
    ON emergproto.protocol_case (hospital_id, protocol_code);
CREATE INDEX IF NOT EXISTS idx_emergproto_case_patient
    ON emergproto.protocol_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergproto.protocol_step_log (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    protocol_case_id UUID REFERENCES emergproto.protocol_case(id),
    step_code        VARCHAR(60) NOT NULL,
    step_name        VARCHAR(200) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'SKIPPED')),
    performed_by     UUID,
    performed_at     TIMESTAMPTZ,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_step_hospital_status
    ON emergproto.protocol_step_log (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_step_case
    ON emergproto.protocol_step_log (hospital_id, protocol_case_id);

CREATE TABLE IF NOT EXISTS emergproto.antivenom_arv_record (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    protocol_case_id UUID REFERENCES emergproto.protocol_case(id),
    patient_id       UUID REFERENCES patient.patient_record(id),
    product_type     VARCHAR(20) NOT NULL CHECK (product_type IN ('ASV', 'ARV', 'ANTIDOTE')),
    dose             VARCHAR(120),
    batch_no         VARCHAR(80),
    administered_by  UUID,
    administered_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status           VARCHAR(20) NOT NULL DEFAULT 'GIVEN' CHECK (status IN ('GIVEN', 'HELD', 'ADVERSE_REACTION')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_antivenom_hospital_status
    ON emergproto.antivenom_arv_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_antivenom_case
    ON emergproto.antivenom_arv_record (hospital_id, protocol_case_id);

CREATE TABLE IF NOT EXISTS emergproto.triage_esi_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID REFERENCES patient.patient_record(id),
    esi_level       INTEGER NOT NULL CHECK (esi_level BETWEEN 1 AND 5),
    chief_complaint TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'TRIAGED' CHECK (status IN ('TRIAGED', 'IN_TREATMENT', 'DISPOSITIONED')),
    triaged_by      UUID,
    triaged_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_triage_hospital_status
    ON emergproto.triage_esi_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_triage_patient
    ON emergproto.triage_esi_record (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergproto.ed_observation_chart (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id       UUID REFERENCES patient.patient_record(id),
    protocol_case_id UUID REFERENCES emergproto.protocol_case(id),
    vitals_summary   TEXT,
    gcs              INTEGER CHECK (gcs IS NULL OR (gcs BETWEEN 3 AND 15)),
    status           VARCHAR(20) NOT NULL DEFAULT 'OBSERVING' CHECK (status IN ('OBSERVING', 'ADMITTED', 'DISCHARGED', 'TRANSFERRED')),
    recorded_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_obs_hospital_status
    ON emergproto.ed_observation_chart (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_obs_patient
    ON emergproto.ed_observation_chart (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS emergproto.disaster_activation (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    activation_code VARCHAR(80) NOT NULL,
    incident_type   VARCHAR(120) NOT NULL,
    declared_by     UUID,
    declared_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DEACTIVATED')),
    deactivated_at  TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_disaster_hospital_status
    ON emergproto.disaster_activation (hospital_id, status);

CREATE TABLE IF NOT EXISTS emergproto.mlc_record (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL REFERENCES hospital_config.hospital(id),
    patient_id      UUID REFERENCES patient.patient_record(id),
    mlc_no          VARCHAR(80) NOT NULL,
    police_station  VARCHAR(160),
    fir_no          VARCHAR(80),
    injury_type     VARCHAR(120),
    status          VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' CHECK (status IN ('REGISTERED', 'REPORTED', 'CLOSED')),
    reported_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_emergproto_mlc_hospital_status
    ON emergproto.mlc_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_emergproto_mlc_patient
    ON emergproto.mlc_record (hospital_id, patient_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'emergproto', 'read', 'case', 'Read India emergency protocol cases, steps, antivenom/ARV, triage, observation, disaster and MLC records'),
    (gen_random_uuid(), 'emergproto', 'write', 'case', 'Manage India emergency protocol cases, steps, antivenom/ARV, triage, observation and MLC records'),
    (gen_random_uuid(), 'emergproto', 'manage', 'disaster', 'Declare and deactivate emergency disaster activations')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'emergproto:read:case'),
        ('SYSTEM_ADMIN', 'emergproto:write:case'),
        ('SYSTEM_ADMIN', 'emergproto:manage:disaster'),
        ('HOSPITAL_ADMIN', 'emergproto:read:case'),
        ('HOSPITAL_ADMIN', 'emergproto:write:case'),
        ('HOSPITAL_ADMIN', 'emergproto:manage:disaster'),
        ('DOCTOR', 'emergproto:read:case'),
        ('DOCTOR', 'emergproto:write:case'),
        ('DOCTOR', 'emergproto:manage:disaster'),
        ('NURSE', 'emergproto:read:case'),
        ('NURSE', 'emergproto:write:case'),
        ('EMERGENCY_PHYSICIAN', 'emergproto:read:case'),
        ('EMERGENCY_PHYSICIAN', 'emergproto:write:case'),
        ('EMERGENCY_PHYSICIAN', 'emergproto:manage:disaster'),
        ('RECEPTIONIST', 'emergproto:read:case'),
        ('RECEPTIONIST', 'emergproto:write:case'),
        ('FRONT_DESK', 'emergproto:read:case'),
        ('FRONT_DESK', 'emergproto:write:case')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
