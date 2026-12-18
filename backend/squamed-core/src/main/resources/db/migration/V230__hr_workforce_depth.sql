-- V230: HR workforce depth.
-- Leave balances tracked per employee/type/year, roster & credential queries for the /hr workspace.
-- Rollback note: additive only - drop table hr.leave_balance and the grants below.

CREATE TABLE IF NOT EXISTS hr.leave_balance (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    employee_id   UUID NOT NULL,
    leave_type    VARCHAR(30) NOT NULL,
    year          INTEGER NOT NULL,
    entitled_days NUMERIC(6, 1) NOT NULL DEFAULT 0,
    used_days     NUMERIC(6, 1) NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, employee_id, leave_type, year)
);

CREATE INDEX IF NOT EXISTS idx_hr_leave_balance_lookup ON hr.leave_balance (hospital_id, year);
CREATE INDEX IF NOT EXISTS idx_hr_shift_employee_day ON hr.shift (hospital_id, employee_id, shift_date);

-- Hospital administrators and HR run the workforce module; read-only viewers read it without writing.
WITH grants(role_name, perm) AS (
  VALUES
    ('HOSPITAL_ADMIN', 'hr:read:hr'),
    ('HOSPITAL_ADMIN', 'hr:write:hr'),
    ('HOSPITAL_ADMIN', 'hr:approve:leave'),
    ('HR_ADMIN', 'hr:read:hr'),
    ('HR_ADMIN', 'hr:write:hr'),
    ('HR_ADMIN', 'hr:approve:leave'),
    ('DEPARTMENT_ADMIN', 'hr:read:hr'),
    ('DEPARTMENT_ADMIN', 'hr:approve:leave'),
    ('NURSE', 'hr:read:hr'),
    ('DOCTOR', 'hr:read:hr'),
    ('READ_ONLY_VIEWER', 'hr:read:hr')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
