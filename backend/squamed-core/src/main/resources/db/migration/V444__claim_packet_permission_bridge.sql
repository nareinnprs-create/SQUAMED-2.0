-- V444: allow both ward discharge roles and insurance/TPA desk roles to submit assembled claim packets.
-- Additive and idempotent. Rollback note: delete the role_permission rows inserted here.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT rp.role_id, target.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission source ON source.id = rp.permission_id AND source.domain = 'ipd' AND source.action = 'write' AND source.resource = 'discharge'
JOIN identity.permission target ON target.domain = 'insurance' AND target.action = 'manage' AND target.resource = 'claim'
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT rp.role_id, target.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission source ON source.id = rp.permission_id AND source.domain = 'insurance' AND source.action = 'manage' AND source.resource = 'claim'
JOIN identity.permission target ON target.domain = 'ipd' AND target.action = 'write' AND target.resource = 'discharge'
ON CONFLICT DO NOTHING;
