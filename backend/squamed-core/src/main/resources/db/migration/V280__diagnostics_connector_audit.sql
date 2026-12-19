-- V280: Indian hospital audit - diagnostics connector check logs and final role grants.
-- Rollback note: additive only - drop the two check-log tables and the added grants.

CREATE TABLE IF NOT EXISTS laboratory.analyzer_check_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID,
    protocol    VARCHAR(20) NOT NULL,
    mode        VARCHAR(20) NOT NULL,
    status      VARCHAR(20) NOT NULL,
    issues      JSONB NOT NULL DEFAULT '[]'::jsonb,
    detail      VARCHAR(1000),
    checked_by  UUID,
    checked_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_analyzer_check_hospital
    ON laboratory.analyzer_check_log (hospital_id, checked_at DESC);

CREATE TABLE IF NOT EXISTS radiology.connector_check_log (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    connector_type VARCHAR(20) NOT NULL,
    mode           VARCHAR(20) NOT NULL,
    status         VARCHAR(20) NOT NULL,
    issues         JSONB NOT NULL DEFAULT '[]'::jsonb,
    detail         VARCHAR(1000),
    checked_by     UUID,
    checked_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_connector_check_hospital
    ON radiology.connector_check_log (hospital_id, connector_type, checked_at DESC);

CREATE INDEX IF NOT EXISTS idx_lab_order_collection_mode
    ON laboratory.lab_order (hospital_id, collection_mode, status);
CREATE INDEX IF NOT EXISTS idx_rad_order_contrast
    ON radiology.rad_order (hospital_id, contrast_required);

INSERT INTO notifications.template (hospital_id, code, name, subject, body)
VALUES
    (NULL, 'lab_report_ready', 'Lab report ready', 'Your lab report is ready',
     'Dear {{patientName}}, your laboratory report {{orderNumber}} is ready at {{hospitalName}}. Please collect it or view it in the patient portal.'),
    (NULL, 'radiology_critical_alert', 'Radiology critical finding alert', 'Urgent imaging finding',
     'Dear {{patientName}}, an urgent imaging finding ({{finding}}) needs attention. Please contact {{hospitalName}} immediately.')
ON CONFLICT DO NOTHING;

-- Demo role grants for collection workflows (nurses and doctors can collect specimens at a
-- collection centre / home visit when the lab desk is not the collector).
WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'laboratory:collect:lab'),
        ('HOSPITAL_ADMIN', 'laboratory:collect:lab'),
        ('DOCTOR', 'laboratory:collect:lab'),
        ('NURSE', 'laboratory:collect:lab'),
        ('LAB_TECHNICIAN', 'laboratory:collect:lab'),
        ('SYSTEM_ADMIN', 'laboratory:manage:collection'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:collection'),
        ('LAB_TECHNICIAN', 'laboratory:manage:collection'),
        ('NURSE', 'laboratory:manage:collection'),
        ('SYSTEM_ADMIN', 'radiology:manage:connector'),
        ('HOSPITAL_ADMIN', 'radiology:manage:connector'),
        ('RADIOLOGIST', 'radiology:manage:connector'),
        ('RADIOLOGY_TECHNICIAN', 'radiology:manage:connector'),
        ('SYSTEM_ADMIN', 'laboratory:manage:analyzer'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:analyzer'),
        ('LAB_TECHNICIAN', 'laboratory:manage:analyzer')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
