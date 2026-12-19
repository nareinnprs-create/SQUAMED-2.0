-- V295: demo role grants for the Indian-hospital AI workflow, output audit and evidence permissions.
-- Additive and idempotent.

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ai:run:workflow'),
        ('SYSTEM_ADMIN', 'ai:read:output'),
        ('SYSTEM_ADMIN', 'ai:review:output'),
        ('SYSTEM_ADMIN', 'ai:manage:evidence'),
        ('HOSPITAL_ADMIN', 'ai:run:workflow'),
        ('HOSPITAL_ADMIN', 'ai:read:output'),
        ('HOSPITAL_ADMIN', 'ai:review:output'),
        ('HOSPITAL_ADMIN', 'ai:manage:evidence'),
        ('AI_AGENT', 'ai:run:workflow'),
        ('AI_AGENT', 'ai:read:output'),
        ('AI_AGENT', 'ai:review:output'),
        ('AI_AGENT', 'ai:manage:evidence'),
        ('DOCTOR', 'ai:run:workflow'),
        ('DOCTOR', 'ai:read:output'),
        ('DOCTOR', 'ai:review:output'),
        ('NURSE', 'ai:run:workflow'),
        ('NURSE', 'ai:read:output'),
        ('NURSE', 'ai:review:output'),
        ('CMO', 'ai:run:workflow'),
        ('CMO', 'ai:read:output'),
        ('CMO', 'ai:review:output'),
        ('CMO', 'ai:manage:evidence'),
        ('QMS_OFFICER', 'ai:run:workflow'),
        ('QMS_OFFICER', 'ai:read:output'),
        ('QMS_OFFICER', 'ai:review:output'),
        ('QMS_OFFICER', 'ai:manage:evidence'),
        ('MEDICAL_CODER', 'ai:run:workflow'),
        ('MEDICAL_CODER', 'ai:read:output'),
        ('MEDICAL_CODER', 'ai:review:output'),
        ('BILLING_SUPERVISOR', 'ai:run:workflow'),
        ('BILLING_SUPERVISOR', 'ai:read:output'),
        ('BILLING_SUPERVISOR', 'ai:review:output'),
        ('CFO', 'ai:run:workflow'),
        ('CFO', 'ai:read:output'),
        ('CFO', 'ai:review:output'),
        ('COO', 'ai:run:workflow'),
        ('COO', 'ai:read:output'),
        ('COO', 'ai:review:output'),
        ('PHARMACIST', 'ai:run:workflow'),
        ('PHARMACIST', 'ai:read:output'),
        ('CEO', 'ai:read:output'),
        ('GROUP_ADMIN', 'ai:read:output'),
        ('GROUP_AUDITOR', 'ai:read:output'),
        ('READ_ONLY_VIEWER', 'ai:read:output'),
        ('THERAPIST', 'ai:run:workflow'),
        ('THERAPIST', 'ai:read:output'),
        ('CFO', 'ai:read:agent'),
        ('COO', 'ai:read:agent')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Existing governance/registry readers should be able to use the new pickers and evidence endpoints.
WITH grants(role_name, perm) AS (
    VALUES
        ('DOCTOR', 'ai:read:agent'),
        ('NURSE', 'ai:read:agent'),
        ('CMO', 'ai:read:agent'),
        ('QMS_OFFICER', 'ai:read:agent')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
