-- V326: AI Clinical Copilot & Governance (AI-01 / AI-02 / AI-05 / AI-12 / AI-13).
-- Deterministic rule-based drafts with PHI redaction, human approval, evaluation registry and audit trail.
-- Additive and idempotent. Rollback note: drop schema aiclinical cascade and the aiclinical:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS aiclinical;

CREATE TABLE IF NOT EXISTS aiclinical.clinical_ai_draft (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    encounter_id        UUID,
    draft_type          VARCHAR(30) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    source_text         TEXT,
    output              JSONB NOT NULL DEFAULT '{}'::jsonb,
    model_name          VARCHAR(100),
    confidence          DOUBLE PRECISION,
    phi_redacted        BOOLEAN NOT NULL DEFAULT FALSE,
    human_reviewed_by   UUID,
    reviewed_at         TIMESTAMPTZ,
    notes               VARCHAR(1000),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_clinical_ai_draft_type
        CHECK (draft_type IN ('AMBIENT_NOTE', 'DISCHARGE_SUMMARY', 'CLAIM_SCRUB', 'PRIOR_AUTH', 'REFERRAL')),
    CONSTRAINT chk_clinical_ai_draft_status
        CHECK (status IN ('DRAFT', 'PENDING_REVIEW', 'APPROVED', 'REJECTED'))
);
CREATE INDEX IF NOT EXISTS idx_clinical_ai_draft_lookup
    ON aiclinical.clinical_ai_draft (hospital_id, status, draft_type, patient_id);

CREATE TABLE IF NOT EXISTS aiclinical.ai_evaluation (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    model_name          VARCHAR(100) NOT NULL,
    task_type           VARCHAR(50) NOT NULL,
    dataset_reference   VARCHAR(255),
    accuracy            DOUBLE PRECISION,
    precision_score     DOUBLE PRECISION,
    recall_score        DOUBLE PRECISION,
    f1_score            DOUBLE PRECISION,
    sample_size         INTEGER,
    evaluated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status              VARCHAR(20) NOT NULL DEFAULT 'REVIEW',
    notes               VARCHAR(1000),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_evaluation_status
        CHECK (status IN ('PASS', 'FAIL', 'REVIEW'))
);
CREATE INDEX IF NOT EXISTS idx_ai_evaluation_lookup
    ON aiclinical.ai_evaluation (hospital_id, status, task_type);

CREATE TABLE IF NOT EXISTS aiclinical.ai_audit_event (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    draft_id            UUID,
    event_type          VARCHAR(30) NOT NULL,
    actor_id            UUID,
    model_name          VARCHAR(100),
    details             JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ai_audit_event_type
        CHECK (event_type IN ('GENERATED', 'EDITED', 'APPROVED', 'REJECTED', 'REDACTED'))
);
CREATE INDEX IF NOT EXISTS idx_ai_audit_event_lookup
    ON aiclinical.ai_audit_event (hospital_id, draft_id, event_type, occurred_at);

-- Permissions (domain:action:resource => aiclinical:read:draft, aiclinical:write:draft, aiclinical:approve:draft).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('aiclinical', 'read', 'draft', 'Read AI clinical drafts, evaluations and audit events'),
    ('aiclinical', 'write', 'draft', 'Generate and edit AI clinical drafts and record evaluations'),
    ('aiclinical', 'approve', 'draft', 'Approve or reject AI clinical drafts')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'aiclinical:read:draft'),
        ('SYSTEM_ADMIN', 'aiclinical:write:draft'),
        ('SYSTEM_ADMIN', 'aiclinical:approve:draft'),
        ('HOSPITAL_ADMIN', 'aiclinical:read:draft'),
        ('HOSPITAL_ADMIN', 'aiclinical:write:draft'),
        ('HOSPITAL_ADMIN', 'aiclinical:approve:draft'),
        ('DOCTOR', 'aiclinical:read:draft'),
        ('DOCTOR', 'aiclinical:write:draft'),
        ('DOCTOR', 'aiclinical:approve:draft'),
        ('CMO', 'aiclinical:read:draft'),
        ('CMO', 'aiclinical:write:draft'),
        ('CMO', 'aiclinical:approve:draft'),
        ('QMS_OFFICER', 'aiclinical:read:draft'),
        ('QMS_OFFICER', 'aiclinical:write:draft'),
        ('DPO', 'aiclinical:read:draft'),
        ('DPO', 'aiclinical:write:draft')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
