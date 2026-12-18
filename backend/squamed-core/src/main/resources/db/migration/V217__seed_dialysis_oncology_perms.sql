-- V217: Seed Dialysis and Oncology/Day-care permissions and role grants
-- Module: dialysis, oncology

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dialysis', 'read',  'dialysis', 'View dialysis patient assessments, sessions, vitals, prescriptions, medications and complications'),
    (gen_random_uuid(), 'dialysis', 'write', 'dialysis', 'Register/assess dialysis patients, schedule sessions, chart vitals, prescribe and complete sessions'),
    (gen_random_uuid(), 'oncology', 'read',  'oncology', 'View cancer diagnoses, chemotherapy orders, pre-chemo checklists, day-care admissions, infusions and follow-ups'),
    (gen_random_uuid(), 'oncology', 'write', 'oncology', 'Diagnose/stage cancers, order chemotherapy cycles, clear checklists, admit day-care patients, chart infusions and follow-ups')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
CROSS JOIN identity.permission p
WHERE r.name = 'SYSTEM_ADMIN'
  AND p.domain IN ('dialysis', 'oncology')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM (VALUES
    ('HOSPITAL_ADMIN', 'dialysis:read:dialysis'),
    ('HOSPITAL_ADMIN', 'dialysis:write:dialysis'),
    ('HOSPITAL_ADMIN', 'oncology:read:oncology'),
    ('HOSPITAL_ADMIN', 'oncology:write:oncology'),
    ('DOCTOR', 'dialysis:read:dialysis'),
    ('DOCTOR', 'dialysis:write:dialysis'),
    ('DOCTOR', 'oncology:read:oncology'),
    ('DOCTOR', 'oncology:write:oncology'),
    ('NURSE', 'dialysis:read:dialysis'),
    ('NURSE', 'dialysis:write:dialysis'),
    ('NURSE', 'oncology:read:oncology'),
    ('NURSE', 'oncology:write:oncology'),
    ('CMO', 'dialysis:read:dialysis'),
    ('CMO', 'oncology:read:oncology'),
    ('PHARMACIST', 'oncology:read:oncology'),
    ('PHARMACIST', 'oncology:write:oncology'),
    ('READ_ONLY_VIEWER', 'dialysis:read:dialysis'),
    ('READ_ONLY_VIEWER', 'oncology:read:oncology')
) AS g(role_name, perm)
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
