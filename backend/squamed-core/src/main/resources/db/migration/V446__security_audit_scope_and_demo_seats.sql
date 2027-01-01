-- V446: India 2027 demo seats for the roles seeded by V443. Additive and idempotent.
-- Password for every demo seat is Demo@12345 (bcrypt via pgcrypto, same as V299).
-- Rollback note: remove the 15 demo user rows (cascade removes profile/user_role) by email.

WITH seats(email, first_name, last_name, role_name) AS (
    VALUES
        ('frontdesk@demo.squamed.local', 'Meera', 'Joshi', 'FRONT_DESK'),
        ('emergency@demo.squamed.local', 'Rohan', 'Deshmukh', 'EMERGENCY_PHYSICIAN'),
        ('emergency.nurse@demo.squamed.local', 'Sneha', 'Patil', 'EMERGENCY_NURSE'),
        ('icu@demo.squamed.local', 'Aditya', 'Kulkarni', 'ICU_PHYSICIAN'),
        ('icu.nurse@demo.squamed.local', 'Pooja', 'Shinde', 'ICU_NURSE'),
        ('ward.nurse@demo.squamed.local', 'Anjali', 'More', 'WARD_NURSE'),
        ('ot.nurse@demo.squamed.local', 'Kavya', 'Nair', 'OT_NURSE'),
        ('paediatrician@demo.squamed.local', 'Nikhil', 'Rao', 'PAEDIATRICIAN'),
        ('obstetrician@demo.squamed.local', 'Shruti', 'Iyer', 'OBSTETRICIAN'),
        ('neonatologist@demo.squamed.local', 'Amol', 'Deshpande', 'NEONATOLOGIST'),
        ('oncologist@demo.squamed.local', 'Ritu', 'Sharma', 'ONCOLOGIST'),
        ('nephrologist@demo.squamed.local', 'Sameer', 'Khan', 'NEPHROLOGIST'),
        ('dietitian@demo.squamed.local', 'Neha', 'Kamble', 'DIETITIAN'),
        ('dialysis.tech@demo.squamed.local', 'Vikas', 'Pawar', 'DIALYSIS_TECHNICIAN'),
        ('quality.head@demo.squamed.local', 'Madhavi', 'Kulkarni', 'QUALITY_HEAD')
)
INSERT INTO identity.user (id, email, phone, password_hash, status, mfa_enabled, failed_login_attempts, auth_provider)
SELECT gen_random_uuid(), s.email, NULL, crypt('Demo@12345', gen_salt('bf', 10)), 'ACTIVE', FALSE, 0, 'LOCAL'
FROM seats s
ON CONFLICT (email) DO NOTHING;

WITH seats(email, first_name, last_name) AS (
    VALUES
        ('frontdesk@demo.squamed.local', 'Meera', 'Joshi'),
        ('emergency@demo.squamed.local', 'Rohan', 'Deshmukh'),
        ('emergency.nurse@demo.squamed.local', 'Sneha', 'Patil'),
        ('icu@demo.squamed.local', 'Aditya', 'Kulkarni'),
        ('icu.nurse@demo.squamed.local', 'Pooja', 'Shinde'),
        ('ward.nurse@demo.squamed.local', 'Anjali', 'More'),
        ('ot.nurse@demo.squamed.local', 'Kavya', 'Nair'),
        ('paediatrician@demo.squamed.local', 'Nikhil', 'Rao'),
        ('obstetrician@demo.squamed.local', 'Shruti', 'Iyer'),
        ('neonatologist@demo.squamed.local', 'Amol', 'Deshpande'),
        ('oncologist@demo.squamed.local', 'Ritu', 'Sharma'),
        ('nephrologist@demo.squamed.local', 'Sameer', 'Khan'),
        ('dietitian@demo.squamed.local', 'Neha', 'Kamble'),
        ('dialysis.tech@demo.squamed.local', 'Vikas', 'Pawar'),
        ('quality.head@demo.squamed.local', 'Madhavi', 'Kulkarni')
)
INSERT INTO identity.user_profile (id, user_id, first_name, last_name, display_name, language_preference, timezone, theme_preference)
SELECT gen_random_uuid(), u.id, s.first_name, s.last_name, s.first_name || ' ' || s.last_name, 'en', 'Asia/Kolkata', 'clinical'
FROM seats s
JOIN identity.user u ON u.email = s.email
WHERE NOT EXISTS (SELECT 1 FROM identity.user_profile p WHERE p.user_id = u.id);

WITH seats(email, role_name) AS (
    VALUES
        ('frontdesk@demo.squamed.local', 'FRONT_DESK'),
        ('emergency@demo.squamed.local', 'EMERGENCY_PHYSICIAN'),
        ('emergency.nurse@demo.squamed.local', 'EMERGENCY_NURSE'),
        ('icu@demo.squamed.local', 'ICU_PHYSICIAN'),
        ('icu.nurse@demo.squamed.local', 'ICU_NURSE'),
        ('ward.nurse@demo.squamed.local', 'WARD_NURSE'),
        ('ot.nurse@demo.squamed.local', 'OT_NURSE'),
        ('paediatrician@demo.squamed.local', 'PAEDIATRICIAN'),
        ('obstetrician@demo.squamed.local', 'OBSTETRICIAN'),
        ('neonatologist@demo.squamed.local', 'NEONATOLOGIST'),
        ('oncologist@demo.squamed.local', 'ONCOLOGIST'),
        ('nephrologist@demo.squamed.local', 'NEPHROLOGIST'),
        ('dietitian@demo.squamed.local', 'DIETITIAN'),
        ('dialysis.tech@demo.squamed.local', 'DIALYSIS_TECHNICIAN'),
        ('quality.head@demo.squamed.local', 'QUALITY_HEAD')
)
INSERT INTO identity.user_role (id, user_id, role_id, hospital_id, department_id, scope)
SELECT gen_random_uuid(), u.id, r.id, 'd0000000-0000-4000-8000-000000000001'::uuid, NULL, '{}'::jsonb
FROM seats s
JOIN identity.user u ON u.email = s.email
JOIN identity.role r ON r.name = s.role_name
WHERE NOT EXISTS (
    SELECT 1 FROM identity.user_role ur
    WHERE ur.user_id = u.id
      AND ur.role_id = r.id
      AND ur.hospital_id = 'd0000000-0000-4000-8000-000000000001'::uuid
);

