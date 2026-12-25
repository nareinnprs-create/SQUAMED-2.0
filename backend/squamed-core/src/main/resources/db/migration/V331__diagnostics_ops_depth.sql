-- V331: India Diagnostics depth module (IND-10 / CLN-01 / CLN-21).
-- Schema diagnosticsops: eqas_record, home_collection, outsourced_lab, analyzer_amc,
-- sample_traceability, critical_result_closure.
-- Additive and idempotent. Rollback note: drop schema diagnosticsops cascade and delete the
-- diagnosticsops:* permissions and role grants below.

CREATE SCHEMA IF NOT EXISTS diagnosticsops;

CREATE TABLE IF NOT EXISTS diagnosticsops.eqas_record (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    lab_section            VARCHAR(100) NOT NULL,
    analyte                VARCHAR(120) NOT NULL,
    cycle_period           VARCHAR(60) NOT NULL,
    result_value           DOUBLE PRECISION,
    target_value           DOUBLE PRECISION,
    deviation_pct          DOUBLE PRECISION,
    status                 VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by            UUID,
    reviewed_at            TIMESTAMPTZ,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_eqas_status CHECK (status IN ('ACCEPTABLE', 'UNACCEPTABLE', 'PENDING'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_eqas_hospital_status
    ON diagnosticsops.eqas_record (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_eqas_hospital_section
    ON diagnosticsops.eqas_record (hospital_id, lab_section);

CREATE TABLE IF NOT EXISTS diagnosticsops.home_collection (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    order_id               UUID,
    collector_name         VARCHAR(150) NOT NULL,
    address                VARCHAR(400),
    city                   VARCHAR(100),
    pincode                VARCHAR(12),
    scheduled_at           TIMESTAMPTZ,
    collected_at           TIMESTAMPTZ,
    status                 VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    specimen_count         INT,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_home_collection_status CHECK (status IN ('SCHEDULED', 'COLLECTED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_home_hospital_status
    ON diagnosticsops.home_collection (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_home_hospital_scheduled
    ON diagnosticsops.home_collection (hospital_id, scheduled_at);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_home_patient
    ON diagnosticsops.home_collection (patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsops.outsourced_lab (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    order_id               UUID,
    partner_lab_name       VARCHAR(200) NOT NULL,
    test_name              VARCHAR(200) NOT NULL,
    sent_at                TIMESTAMPTZ,
    expected_at            TIMESTAMPTZ,
    received_at            TIMESTAMPTZ,
    status                 VARCHAR(20) NOT NULL DEFAULT 'SENT',
    report_reference       VARCHAR(200),
    cost_inr               DOUBLE PRECISION,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_outsourced_status CHECK (status IN ('SENT', 'IN_TRANSIT', 'RECEIVED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_outsourced_hospital_status
    ON diagnosticsops.outsourced_lab (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_outsourced_patient
    ON diagnosticsops.outsourced_lab (patient_id);

CREATE TABLE IF NOT EXISTS diagnosticsops.analyzer_amc (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    analyzer_name          VARCHAR(200) NOT NULL,
    serial_number          VARCHAR(120),
    vendor_name            VARCHAR(200) NOT NULL,
    amc_start              DATE,
    amc_end                DATE,
    status                 VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_pm_date           DATE,
    next_pm_date           DATE,
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_amc_status CHECK (status IN ('ACTIVE', 'EXPIRING', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_amc_hospital_status
    ON diagnosticsops.analyzer_amc (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_amc_hospital_end
    ON diagnosticsops.analyzer_amc (hospital_id, amc_end);

CREATE TABLE IF NOT EXISTS diagnosticsops.sample_traceability (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    barcode                VARCHAR(100) NOT NULL,
    order_id               UUID,
    specimen_type          VARCHAR(100),
    collected_by           VARCHAR(150),
    collected_at           TIMESTAMPTZ,
    received_at            TIMESTAMPTZ,
    processed_at           TIMESTAMPTZ,
    reported_at            TIMESTAMPTZ,
    status                 VARCHAR(20) NOT NULL DEFAULT 'COLLECTED',
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_traceability_status CHECK (status IN ('COLLECTED', 'RECEIVED', 'PROCESSED', 'REPORTED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_traceability_hospital_status
    ON diagnosticsops.sample_traceability (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_traceability_hospital_barcode
    ON diagnosticsops.sample_traceability (hospital_id, barcode);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_traceability_order
    ON diagnosticsops.sample_traceability (order_id);

CREATE TABLE IF NOT EXISTS diagnosticsops.critical_result_closure (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    order_id               UUID,
    test_name              VARCHAR(200) NOT NULL,
    result_value           VARCHAR(120),
    critical_flag          BOOLEAN NOT NULL DEFAULT FALSE,
    called_to              VARCHAR(200),
    called_at              TIMESTAMPTZ,
    acknowledged_by        VARCHAR(200),
    acknowledged_at        TIMESTAMPTZ,
    status                 VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_diagnosticsops_critical_status CHECK (status IN ('OPEN', 'CALLED', 'ACKNOWLEDGED', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_diagnosticsops_critical_hospital_status
    ON diagnosticsops.critical_result_closure (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_diagnosticsops_critical_patient
    ON diagnosticsops.critical_result_closure (patient_id);

-- Permissions (domain:action:resource => diagnosticsops:read:case, diagnosticsops:write:case,
-- diagnosticsops:manage:quality).
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'diagnosticsops', 'read',   'case',    'View EQAS, home collection, outsourced lab, AMC, traceability and critical result closure records'),
    (gen_random_uuid(), 'diagnosticsops', 'write',  'case',    'Record diagnostics operations workflows'),
    (gen_random_uuid(), 'diagnosticsops', 'manage', 'quality', 'Review EQAS results and quality sign-off')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    SELECT r.role_name, p.perm
    FROM (VALUES
        ('SYSTEM_ADMIN'),
        ('HOSPITAL_ADMIN'),
        ('LAB_TECHNICIAN'),
        ('PATHOLOGIST'),
        ('RADIOLOGIST'),
        ('RADIOLOGY_TECHNICIAN'),
        ('PHLEBOTOMIST'),
        ('QMS_OFFICER')
    ) AS r(role_name)
    CROSS JOIN (VALUES
        ('diagnosticsops:read:case'),
        ('diagnosticsops:write:case'),
        ('diagnosticsops:manage:quality')
    ) AS p(perm)
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
