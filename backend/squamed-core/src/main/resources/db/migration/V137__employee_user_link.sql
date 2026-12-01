-- 06.02: the platform had no user<->employee link, so an RMP was verified as a *record*: any licensed
-- employee could be attached to a tele-consult by anyone. With a link, the consult can be bound to the
-- person who actually holds the licence.
ALTER TABLE master_data.employee
  ADD COLUMN IF NOT EXISTS user_id UUID;

-- One user is one employee, per hospital. Partial index so unlinked employees do not collide.
CREATE UNIQUE INDEX IF NOT EXISTS uq_employee_user
  ON master_data.employee (hospital_id, user_id)
  WHERE user_id IS NOT NULL;
