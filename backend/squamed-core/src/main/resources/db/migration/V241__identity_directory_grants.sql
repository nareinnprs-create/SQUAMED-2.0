-- V241: Staff picker directory grants.
-- The identity directory endpoint (GET /identity/directory) powers approver, assignee and second-checker
-- pickers. Only names, emails and role names are returned; grant read to the seats that use those pickers.

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'identity:read:user'),
        ('HOSPITAL_ADMIN', 'identity:read:user'),
        ('DEPARTMENT_ADMIN', 'identity:read:user'),
        ('HR_ADMIN', 'identity:read:user'),
        ('DOCTOR', 'identity:read:user'),
        ('SURGEON', 'identity:read:user'),
        ('ANAESTHESIOLOGIST', 'identity:read:user'),
        ('NURSE', 'identity:read:user'),
        ('RECEPTIONIST', 'identity:read:user'),
        ('QMS_OFFICER', 'identity:read:user'),
        ('PHARMACIST', 'identity:read:user'),
        ('THERAPIST', 'identity:read:user'),
        ('BILLING_STAFF', 'identity:read:user'),
        ('BILLING_SUPERVISOR', 'identity:read:user'),
        ('CASHIER', 'identity:read:user'),
        ('MEDICAL_CODER', 'identity:read:user'),
        ('CONTACT_CENTRE_AGENT', 'identity:read:user'),
        ('PATIENT_EXPERIENCE_OFFICER', 'identity:read:user'),
        ('KITCHEN_STAFF', 'identity:read:user'),
        ('CSSD_TECHNICIAN', 'identity:read:user'),
        ('READ_ONLY_VIEWER', 'identity:read:user')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Ward name picker (GET /beds/wards) for rosters, admissions and discharge links.
WITH ward_grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'hospital-config:read:ward'),
        ('HOSPITAL_ADMIN', 'hospital-config:read:ward'),
        ('DEPARTMENT_ADMIN', 'hospital-config:read:ward'),
        ('HR_ADMIN', 'hospital-config:read:ward'),
        ('DOCTOR', 'hospital-config:read:ward'),
        ('SURGEON', 'hospital-config:read:ward'),
        ('ANAESTHESIOLOGIST', 'hospital-config:read:ward'),
        ('NURSE', 'hospital-config:read:ward'),
        ('RECEPTIONIST', 'hospital-config:read:ward'),
        ('KITCHEN_STAFF', 'hospital-config:read:ward'),
        ('CSSD_TECHNICIAN', 'hospital-config:read:ward'),
        ('READ_ONLY_VIEWER', 'hospital-config:read:ward')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM ward_grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
