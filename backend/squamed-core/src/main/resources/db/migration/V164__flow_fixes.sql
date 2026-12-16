-- V164: flow fixes found in the whole-app audit.
-- 1) An encounter order that is a lab test or an imaging study now links to the order the lab /
--    radiology worklist reads (linked_order_id).
-- 2) Grants so the seats that can open a screen can read what it loads:
--    kitchen staff read the diet manifest; the ED board is readable by the seats the wallboard and
--    emergency screens already expose; CSSD and contact centre read admissions; reception and
--    read-only see the theatre board the wallboard shows.

ALTER TABLE clinical.order_entry
    ADD COLUMN IF NOT EXISTS linked_order_id UUID;

WITH grants(role_name, perm) AS (
    VALUES
        ('KITCHEN_STAFF', 'ipd:read:admission'),
        ('CSSD_TECHNICIAN', 'ipd:read:admission'),
        ('CONTACT_CENTRE_AGENT', 'ipd:read:admission'),
        ('HOSPITAL_ADMIN', 'ops:read:ops'),
        ('RECEPTIONIST', 'ops:read:ops'),
        ('SURGEON', 'ops:read:ops'),
        ('ANAESTHESIOLOGIST', 'ops:read:ops'),
        ('READ_ONLY_VIEWER', 'ops:read:ops'),
        ('RECEPTIONIST', 'surgery:read:surgery'),
        ('READ_ONLY_VIEWER', 'surgery:read:surgery')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
