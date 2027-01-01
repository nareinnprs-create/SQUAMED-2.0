-- V451: fix V446 demo seats seeded with lowercase 'active' (UserStatus enum expects 'ACTIVE').
-- Additive/idempotent; also corrects V446 source for fresh databases.
UPDATE identity.user
SET status = 'ACTIVE'
WHERE status = 'active'
  AND email IN (
    'frontdesk@demo.squamed.local',
    'emergency@demo.squamed.local',
    'emergency.nurse@demo.squamed.local',
    'icu@demo.squamed.local',
    'icu.nurse@demo.squamed.local',
    'ward.nurse@demo.squamed.local',
    'ot.nurse@demo.squamed.local',
    'paediatrician@demo.squamed.local',
    'obstetrician@demo.squamed.local',
    'neonatologist@demo.squamed.local',
    'oncologist@demo.squamed.local',
    'nephrologist@demo.squamed.local',
    'dietitian@demo.squamed.local',
    'dialysis.tech@demo.squamed.local',
    'quality.head@demo.squamed.local'
  );
