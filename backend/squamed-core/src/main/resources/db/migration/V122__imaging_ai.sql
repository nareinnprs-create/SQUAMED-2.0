-- V122: imaging AI routing (chunk-08 section 08.07)
-- A third-party imaging-AI listing gets a route per modality. When a study is completed the platform
-- queues a dispatch for the installed connector; the connector performs the DICOM transfer and
-- reports the result. Squamed builds no imaging models and moves no pixels itself.
-- Rollback note: additive only - drop the two tables; delete the two permissions.

CREATE SCHEMA IF NOT EXISTS imaging;

CREATE TABLE IF NOT EXISTS imaging.ai_route (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    listing_id        UUID NOT NULL REFERENCES ecosystem.marketplace_listing (id),
    modality          VARCHAR(16) NOT NULL,
    destination_ae    VARCHAR(64) NOT NULL,
    destination_host  VARCHAR(120) NOT NULL,
    destination_port  INTEGER NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_imaging_ai_route ON imaging.ai_route (hospital_id, modality, listing_id);

CREATE TABLE IF NOT EXISTS imaging.ai_dispatch (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    rad_order_id  UUID NOT NULL,
    route_id      UUID NOT NULL REFERENCES imaging.ai_route (id),
    status        VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    detail        VARCHAR(400),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_imaging_ai_dispatch_order ON imaging.ai_dispatch (rad_order_id);
CREATE INDEX IF NOT EXISTS idx_imaging_ai_dispatch_status ON imaging.ai_dispatch (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'imaging', 'read', 'ai', 'Read imaging-AI routes and dispatches'),
    (gen_random_uuid(), 'imaging', 'manage', 'ai', 'Configure imaging-AI routes and report dispatches')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'imaging'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'RADIOLOGIST')
ON CONFLICT DO NOTHING;
