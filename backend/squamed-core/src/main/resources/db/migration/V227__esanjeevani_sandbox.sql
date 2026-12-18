-- V227: eSanjeevani sandbox mode + dedicated referral permissions.
-- Sandbox sends are simulated when no endpoint is configured; a configured endpoint (echo receiver
-- or live gateway) is still called. Rollback note: additive only - drop column mode and permissions.

ALTER TABLE telemedicine.esanjeevani_referral
    ADD COLUMN IF NOT EXISTS mode VARCHAR(20) NOT NULL DEFAULT 'SANDBOX';

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'esanjeevani', 'read',  'referral', 'Read eSanjeevani referrals'),
    (gen_random_uuid(), 'esanjeevani', 'write', 'referral', 'Create, send and update eSanjeevani referrals')
ON CONFLICT DO NOTHING;

-- Preserve existing access from the telemedicine and scheduling appointment permission sets.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT DISTINCT rp.role_id, ep.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission pp ON pp.id = rp.permission_id
JOIN identity.permission ep ON ep.domain = 'esanjeevani' AND ep.action = 'read' AND ep.resource = 'referral'
WHERE (pp.domain = 'telemedicine' AND pp.action IN ('read', 'manage') AND pp.resource = 'consult')
   OR (pp.domain = 'scheduling' AND pp.action = 'write' AND pp.resource = 'appointment')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT DISTINCT rp.role_id, ep.id, NULL::jsonb
FROM identity.role_permission rp
JOIN identity.permission pp ON pp.id = rp.permission_id
JOIN identity.permission ep ON ep.domain = 'esanjeevani' AND ep.action = 'write' AND ep.resource = 'referral'
WHERE (pp.domain = 'telemedicine' AND pp.action = 'manage' AND pp.resource = 'consult')
   OR (pp.domain = 'scheduling' AND pp.action = 'write' AND pp.resource = 'appointment')
ON CONFLICT DO NOTHING;
