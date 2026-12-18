-- V221: complete the HIM coding/query role wiring.
-- The coder seat must be able to code a completed encounter and raise queries; a clinician must be
-- able to open the queries list to answer the coder's questions (answer alone had no read path).
-- Rollback note: delete these grants from identity.role_permission.

WITH grants(role_name, perm) AS (
    VALUES
        ('MEDICAL_CODER', 'him:read:coding'),
        ('MEDICAL_CODER', 'him:code:encounter'),
        ('MEDICAL_CODER', 'him:query:clinician'),
        ('MEDICAL_CODER', 'him:answer:query'),
        ('MEDICAL_CODER', 'him:audit:coding'),
        ('DOCTOR', 'him:read:coding'),
        ('DOCTOR', 'him:answer:query')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
