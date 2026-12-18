-- V167: write-form permission gaps found by the modal-form audit.
-- Clinicians record allergies/NKA from the consultation and patient screens, which need patient:write:patient;
-- therapists run AI scribe sessions, which capture a consent.

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM (
    VALUES
        ('DOCTOR', 'patient:write:patient'),
        ('SURGEON', 'patient:write:patient'),
        ('ANAESTHESIOLOGIST', 'patient:write:patient'),
        ('THERAPIST', 'patient:write:patient'),
        ('THERAPIST', 'consent:manage:consent')
) AS g(role_name, perm)
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
