-- V226: ABDM sandbox ABHA links + dedicated ABDM permissions.
-- ABHA verify/link runs in sandbox simulation unless live gateway credentials are configured.
-- Rollback note: additive only - drop table abdm.abha_link and the two permissions.

CREATE TABLE IF NOT EXISTS abdm.abha_link (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    abha_number  VARCHAR(40),
    abha_address VARCHAR(120),
    display_name VARCHAR(200),
    status       VARCHAR(20) NOT NULL DEFAULT 'LINKED',
    mode         VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    verified_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, patient_id)
);

CREATE INDEX IF NOT EXISTS abha_link_hospital_idx ON abdm.abha_link (hospital_id, created_at DESC);

ALTER TABLE abdm.consent_artefact
    ADD COLUMN IF NOT EXISTS consent_artefact_id VARCHAR(120);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'abdm', 'read',  'abdm', 'Read ABDM ABHA links, consent artefacts, care context and pushes'),
    (gen_random_uuid(), 'abdm', 'write', 'abdm', 'Manage ABDM ABHA links, consent lifecycle, callbacks and HIU pushes')
ON CONFLICT DO NOTHING;

-- Preserve existing access: every role that could read/write patients can read/write ABDM.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT DISTINCT rp.role_id, ap.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission pp ON pp.id = rp.permission_id AND pp.domain = 'patient' AND pp.action = 'read' AND pp.resource = 'patient'
JOIN identity.permission ap ON ap.domain = 'abdm' AND ap.action = 'read' AND ap.resource = 'abdm'
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT DISTINCT rp.role_id, ap.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission pp ON pp.id = rp.permission_id AND pp.domain = 'patient' AND pp.action = 'write' AND pp.resource = 'patient'
JOIN identity.permission ap ON ap.domain = 'abdm' AND ap.action = 'write' AND ap.resource = 'abdm'
ON CONFLICT DO NOTHING;

-- Quality officers run the ABDM consent console from the quality workspace.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'abdm'
WHERE r.name = 'QMS_OFFICER'
ON CONFLICT DO NOTHING;
