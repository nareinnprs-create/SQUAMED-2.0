-- V397: DICOM Viewer & Image Rendering
-- DICOM series, instances, window presets, annotations, layouts and viewer session events.
CREATE SCHEMA IF NOT EXISTS dicomview;

CREATE TABLE IF NOT EXISTS dicomview.dicom_series (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID,
    study_uid VARCHAR(200) NOT NULL,
    series_uid VARCHAR(200) NOT NULL,
    modality VARCHAR(20),
    body_part VARCHAR(80),
    image_count INT NOT NULL DEFAULT 0 CHECK (image_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'LOADED' CHECK (status IN ('LOADED', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_series_hospital
    ON dicomview.dicom_series (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dicomview_series_patient
    ON dicomview.dicom_series (hospital_id, patient_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dicomview_series_uid
    ON dicomview.dicom_series (hospital_id, series_uid);

CREATE TABLE IF NOT EXISTS dicomview.dicom_instance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    series_id UUID REFERENCES dicomview.dicom_series (id) ON DELETE SET NULL,
    sop_instance_uid VARCHAR(200) NOT NULL,
    instance_number INT NOT NULL DEFAULT 1,
    image_url VARCHAR(600),
    thumbnail_url VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'MISSING')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_instance_hospital
    ON dicomview.dicom_instance (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dicomview_instance_series
    ON dicomview.dicom_instance (hospital_id, series_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dicomview_instance_uid
    ON dicomview.dicom_instance (hospital_id, sop_instance_uid);

CREATE TABLE IF NOT EXISTS dicomview.window_preset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    preset_code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    window_width INT NOT NULL CHECK (window_width > 0),
    window_level INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_preset_hospital
    ON dicomview.window_preset (hospital_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dicomview_preset_code
    ON dicomview.window_preset (hospital_id, preset_code);

CREATE TABLE IF NOT EXISTS dicomview.viewer_annotation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    series_id UUID REFERENCES dicomview.dicom_series (id) ON DELETE SET NULL,
    patient_id UUID,
    annotation_type VARCHAR(20) NOT NULL CHECK (annotation_type IN ('ARROW', 'CIRCLE', 'TEXT', 'MEASUREMENT')),
    coordinates TEXT,
    note TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_annotation_hospital
    ON dicomview.viewer_annotation (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_dicomview_annotation_series
    ON dicomview.viewer_annotation (hospital_id, series_id);
CREATE INDEX IF NOT EXISTS idx_dicomview_annotation_patient
    ON dicomview.viewer_annotation (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS dicomview.viewer_layout (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    layout_code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    rows INT NOT NULL CHECK (rows > 0),
    cols INT NOT NULL CHECK (cols > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_layout_hospital
    ON dicomview.viewer_layout (hospital_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dicomview_layout_code
    ON dicomview.viewer_layout (hospital_id, layout_code);

CREATE TABLE IF NOT EXISTS dicomview.viewer_session_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    session_id UUID,
    event_type VARCHAR(60) NOT NULL,
    detail TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dicomview_session_event_hospital
    ON dicomview.viewer_session_event (hospital_id, event_type, occurred_at);
CREATE INDEX IF NOT EXISTS idx_dicomview_session_event_session
    ON dicomview.viewer_session_event (hospital_id, session_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dicomview', 'read', 'viewer', 'View DICOM series, instances, presets, annotations, layouts and viewer session events'),
    (gen_random_uuid(), 'dicomview', 'write', 'viewer', 'Manage DICOM series, instances, annotations, layouts and viewer session events'),
    (gen_random_uuid(), 'dicomview', 'manage', 'preset', 'Manage DICOM window presets')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'dicomview:read:viewer'),
        ('SYSTEM_ADMIN', 'dicomview:write:viewer'),
        ('SYSTEM_ADMIN', 'dicomview:manage:preset'),
        ('HOSPITAL_ADMIN', 'dicomview:read:viewer'),
        ('HOSPITAL_ADMIN', 'dicomview:write:viewer'),
        ('HOSPITAL_ADMIN', 'dicomview:manage:preset'),
        ('DOCTOR', 'dicomview:read:viewer'),
        ('DOCTOR', 'dicomview:write:viewer'),
        ('NURSE', 'dicomview:read:viewer'),
        ('NURSE', 'dicomview:write:viewer'),
        ('RADIOLOGIST', 'dicomview:read:viewer'),
        ('RADIOLOGIST', 'dicomview:write:viewer'),
        ('DPO', 'dicomview:read:viewer')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
