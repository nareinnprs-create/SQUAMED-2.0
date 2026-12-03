-- The DOCTOR role could not open the Orders module: it holds patient, encounter, laboratory and radiology
-- reads but not `orders:read:order`, so the very list a doctor works from was hidden from them.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'orders' AND p.action = 'read' AND p.resource = 'order'
WHERE r.name = 'DOCTOR'
ON CONFLICT DO NOTHING;

-- Deliberately not granted here: `ipd:write:admission` (the AI approval scope guard expects a doctor
-- to be refused a discharge draft, sweep aiCommandBarGroundingCoverage) and `queue:read:queue`
-- (the queue board is SYSTEM_ADMIN-gated, tenant sweep U10).
