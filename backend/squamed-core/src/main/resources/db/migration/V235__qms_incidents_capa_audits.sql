-- V235: QMS incident -> CAPA workflow, audit checklists and committee meetings.
-- Rollback note: additive only - drop the three new tables and the added qms.capa columns.

ALTER TABLE qms.capa
    ADD COLUMN IF NOT EXISTS corrective_action VARCHAR(600);
ALTER TABLE qms.capa
    ADD COLUMN IF NOT EXISTS preventive_action VARCHAR(600);
ALTER TABLE qms.capa
    ADD COLUMN IF NOT EXISTS severity VARCHAR(20);
ALTER TABLE qms.capa
    ADD COLUMN IF NOT EXISTS incident_id UUID;

CREATE TABLE IF NOT EXISTS qms.incident (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    code               VARCHAR(40) NOT NULL,
    title              VARCHAR(200) NOT NULL,
    description        TEXT,
    incident_type      VARCHAR(60),
    severity           VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    occurred_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    location           VARCHAR(160),
    patient_id         UUID,
    reported_by        UUID,
    status             VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    root_cause         VARCHAR(1000),
    corrective_action  VARCHAR(1000),
    preventive_action  VARCHAR(1000),
    capa_id            UUID,
    closed_at          TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, code)
);

CREATE INDEX IF NOT EXISTS idx_qms_incident_hospital ON qms.incident (hospital_id, status, occurred_at DESC);

CREATE TABLE IF NOT EXISTS qms.audit_checklist_item (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    audit_id    UUID NOT NULL,
    item        VARCHAR(300) NOT NULL,
    compliant   BOOLEAN,
    finding     VARCHAR(800),
    action      VARCHAR(800),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_qms_audit_checklist_audit ON qms.audit_checklist_item (audit_id);

CREATE TABLE IF NOT EXISTS qms.committee_meeting (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    title        VARCHAR(200) NOT NULL,
    committee    VARCHAR(120),
    scheduled_on DATE NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    agenda       TEXT,
    minutes      TEXT,
    action_items TEXT,
    closed_at    TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_qms_committee_meeting_hospital ON qms.committee_meeting (hospital_id, scheduled_on DESC);

-- Read-only viewers see quality without being able to write; QMS officers already hold both via V97.
WITH grants(role_name, perm) AS (
  VALUES
    ('READ_ONLY_VIEWER', 'qms:read:qms'),
    ('HOSPITAL_ADMIN', 'qms:read:qms'),
    ('HOSPITAL_ADMIN', 'qms:write:qms'),
    ('QMS_OFFICER', 'qms:read:qms'),
    ('QMS_OFFICER', 'qms:write:qms'),
    ('CMO', 'qms:read:qms'),
    ('COO', 'qms:read:qms')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
