-- V305: encounter-centric cross-department handoff tasks (ED->IPD, OP->diagnostics/pharmacy,
-- ward->OT, OT->ICU/ward, diagnostics->billing) with explicit ownership and SLA.
CREATE TABLE IF NOT EXISTS workflow.handoff_task (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    patient_id         UUID NOT NULL,
    encounter_id       UUID,
    source_department  VARCHAR(60) NOT NULL,
    target_department  VARCHAR(60) NOT NULL,
    source_type        VARCHAR(40) NOT NULL DEFAULT 'OP',
    target_type        VARCHAR(40) NOT NULL DEFAULT 'IPD',
    title              VARCHAR(200) NOT NULL,
    summary            TEXT,
    priority           VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    payload            JSONB NOT NULL DEFAULT '{}'::jsonb,
    requested_by       UUID,
    requested_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    accepted_by        UUID,
    accepted_at        TIMESTAMPTZ,
    rejected_by        UUID,
    rejected_at        TIMESTAMPTZ,
    rejection_reason   VARCHAR(400),
    completed_by       UUID,
    completed_at       TIMESTAMPTZ,
    cancelled_by       UUID,
    cancelled_at       TIMESTAMPTZ,
    sla_due_at         TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_handoff_hospital_status
    ON workflow.handoff_task (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_handoff_target_dept
    ON workflow.handoff_task (hospital_id, target_department, status);
CREATE INDEX IF NOT EXISTS idx_handoff_patient
    ON workflow.handoff_task (hospital_id, patient_id, created_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'workflow', 'read', 'handoff', 'Read cross-department handoff tasks'),
    (gen_random_uuid(), 'workflow', 'write', 'handoff', 'Create and cancel cross-department handoff tasks'),
    (gen_random_uuid(), 'workflow', 'accept', 'handoff', 'Accept, reject or complete cross-department handoff tasks')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'workflow:read:handoff'),
        ('SYSTEM_ADMIN', 'workflow:write:handoff'),
        ('SYSTEM_ADMIN', 'workflow:accept:handoff'),
        ('HOSPITAL_ADMIN', 'workflow:read:handoff'),
        ('HOSPITAL_ADMIN', 'workflow:write:handoff'),
        ('HOSPITAL_ADMIN', 'workflow:accept:handoff'),
        ('DOCTOR', 'workflow:read:handoff'),
        ('DOCTOR', 'workflow:write:handoff'),
        ('DOCTOR', 'workflow:accept:handoff'),
        ('NURSE', 'workflow:read:handoff'),
        ('NURSE', 'workflow:write:handoff'),
        ('NURSE', 'workflow:accept:handoff'),
        ('EMERGENCY_PHYSICIAN', 'workflow:read:handoff'),
        ('EMERGENCY_PHYSICIAN', 'workflow:write:handoff'),
        ('EMERGENCY_PHYSICIAN', 'workflow:accept:handoff'),
        ('EMERGENCY_NURSE', 'workflow:read:handoff'),
        ('EMERGENCY_NURSE', 'workflow:write:handoff'),
        ('EMERGENCY_NURSE', 'workflow:accept:handoff'),
        ('RECEPTIONIST', 'workflow:read:handoff'),
        ('RECEPTIONIST', 'workflow:write:handoff'),
        ('FRONT_DESK_EXECUTIVE', 'workflow:read:handoff'),
        ('FRONT_DESK_EXECUTIVE', 'workflow:write:handoff'),
        ('LAB_TECHNICIAN', 'workflow:read:handoff'),
        ('LAB_TECHNICIAN', 'workflow:accept:handoff'),
        ('PATHOLOGIST', 'workflow:read:handoff'),
        ('PATHOLOGIST', 'workflow:accept:handoff'),
        ('RADIOLOGIST', 'workflow:read:handoff'),
        ('RADIOLOGY_TECHNICIAN', 'workflow:read:handoff'),
        ('RADIOLOGY_TECHNICIAN', 'workflow:accept:handoff'),
        ('PHARMACIST', 'workflow:read:handoff'),
        ('PHARMACIST', 'workflow:accept:handoff'),
        ('CASHIER', 'workflow:read:handoff'),
        ('BILLING_STAFF', 'workflow:read:handoff'),
        ('BILLING_STAFF', 'workflow:accept:handoff'),
        ('TPA_INSURANCE_DESK', 'workflow:read:handoff'),
        ('SURGEON', 'workflow:read:handoff'),
        ('SURGEON', 'workflow:write:handoff'),
        ('SURGEON', 'workflow:accept:handoff'),
        ('OT_TECHNICIAN', 'workflow:read:handoff'),
        ('OT_TECHNICIAN', 'workflow:accept:handoff'),
        ('ICU_PHYSICIAN', 'workflow:read:handoff'),
        ('ICU_PHYSICIAN', 'workflow:accept:handoff'),
        ('ICU_NURSE', 'workflow:read:handoff'),
        ('ICU_NURSE', 'workflow:accept:handoff'),
        ('READ_ONLY_VIEWER', 'workflow:read:handoff')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
