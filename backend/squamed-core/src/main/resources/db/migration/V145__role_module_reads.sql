-- The module reads each seat needs to open the screen it owns, plus a governance gate so the AI
-- governance console is not shown to clinicians who only need the scribe.
--
-- Deliberately not granted here: `audit:read:audit` and `hospital-config:read:hospital` are not
-- hospital-scoped yet (the audit log lists every tenant; the hospital directory lists every
-- hospital), so giving them to a hospital administrator would leak across tenants. Those two wait
-- for their screens to become tenant-scoped.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ai', 'governance', 'read', 'Read AI governance: models, costs, incidents, evals and the rail'
WHERE NOT EXISTS (
  SELECT 1 FROM identity.permission WHERE domain = 'ai' AND action = 'governance' AND resource = 'read'
);

WITH grants(role_name, perm) AS (
  VALUES
    -- Governance console: platform administration and the AI service account only.
    ('SYSTEM_ADMIN', 'ai:governance:read'),
    ('AI_AGENT', 'ai:governance:read'),

    -- Nursing works from the patient record and the diagnostics it acts on.
    ('NURSE', 'laboratory:read:lab'),
    ('NURSE', 'radiology:read:worklist'),
    ('NURSE', 'pharmacy:read:stock'),
    ('NURSE', 'kitchen:read:kitchen'),

    -- Doctors read the formulary and refer to therapy and telemedicine.
    ('DOCTOR', 'pharmacy:read:stock'),
    ('DOCTOR', 'allied:read:therapy'),
    ('DOCTOR', 'telemedicine:read:consult'),

    -- Surgery and anaesthesia work on the ward and in the ICU, and issue blood.
    ('SURGEON', 'ipd:read:admission'),
    ('SURGEON', 'icu:read:icu'),
    ('SURGEON', 'bloodbank:read:bloodbank'),
    ('ANAESTHESIOLOGIST', 'ipd:read:admission'),
    ('ANAESTHESIOLOGIST', 'bloodbank:read:bloodbank'),

    -- Hospital administration sees the departments it runs.
    ('HOSPITAL_ADMIN', 'billing:read:invoice'),
    ('HOSPITAL_ADMIN', 'laboratory:read:lab'),
    ('HOSPITAL_ADMIN', 'radiology:read:worklist'),
    ('HOSPITAL_ADMIN', 'pharmacy:read:stock'),
    ('HOSPITAL_ADMIN', 'insurance:read:claim'),
    ('HOSPITAL_ADMIN', 'qms:read:qms'),
    ('HOSPITAL_ADMIN', 'hr:read:hr'),
    ('HOSPITAL_ADMIN', 'finance:read:finance'),
    ('HOSPITAL_ADMIN', 'him:read:coding'),
    ('HOSPITAL_ADMIN', 'surgery:read:surgery'),
    ('HOSPITAL_ADMIN', 'kitchen:read:kitchen'),
    ('HOSPITAL_ADMIN', 'allied:read:therapy'),
    ('HOSPITAL_ADMIN', 'emergency:read:emergency'),
    ('HOSPITAL_ADMIN', 'orders:read:order'),
    ('HOSPITAL_ADMIN', 'encounter:read:encounter'),
    ('HOSPITAL_ADMIN', 'scheduling:read:appointment'),
    ('HOSPITAL_ADMIN', 'reception:read:visit'),
    ('HOSPITAL_ADMIN', 'master-data:read:catalog'),

    -- Front office and money.
    ('RECEPTIONIST', 'insurance:read:claim'),
    ('RECEPTIONIST', 'emergency:read:emergency'),
    ('BILLING_STAFF', 'insurance:read:claim'),
    ('BILLING_SUPERVISOR', 'insurance:read:claim'),
    ('CASHIER', 'insurance:read:claim'),
    ('CONTACT_CENTRE_AGENT', 'telemedicine:read:consult')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
