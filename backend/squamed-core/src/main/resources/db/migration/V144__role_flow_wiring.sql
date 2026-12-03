-- Wires the hospital's real division of labour into the permission model.
--
-- Found by auditing every role against the endpoints it must use:
--   * a nurse could not triage (triage-lite required queue:manage, which only reception held)
--   * a nurse could not read a patient at all (no patient:read), so no clinical screen could show one
--   * a surgeon, anaesthetist or therapist could not start their own encounter
--   * a doctor could not use the AI scribe (ai:manage:agent was service-account only)
--   * a doctor could not admit, while a nurse could; admission is a front-desk/administration act and
--     a doctor asks for it. Reception and hospital admin complete it.

-- New permission codes.
INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'queue', 'triage', 'queue', 'Triage a walk-in: scale, tag, vitals and disposition'
WHERE NOT EXISTS (
  SELECT 1 FROM identity.permission WHERE domain = 'queue' AND action = 'triage' AND resource = 'queue'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ipd', 'request', 'admission', 'Request admission of an OPD or ED patient for reception to complete'
WHERE NOT EXISTS (
  SELECT 1 FROM identity.permission WHERE domain = 'ipd' AND action = 'request' AND resource = 'admission'
);

-- Grants.
WITH grants(role_name, perm) AS (
  VALUES
    -- The queue board is the front line: reception, nursing and doctors read it; reception and
    -- nursing triage on it.
    ('NURSE', 'queue:read:queue'),
    ('DOCTOR', 'queue:read:queue'),
    ('RECEPTIONIST', 'queue:read:queue'),
    ('NURSE', 'queue:triage:queue'),
    ('RECEPTIONIST', 'queue:triage:queue'),

    -- Nursing works from the patient record.
    ('NURSE', 'patient:read:patient'),

    -- A clinician starts the encounter they work in.
    ('SURGEON', 'encounter:write:encounter'),
    ('ANAESTHESIOLOGIST', 'encounter:write:encounter'),
    ('THERAPIST', 'encounter:write:encounter'),

    -- The scribe belongs to the clinician who speaks into it.
    ('DOCTOR', 'ai:manage:agent'),
    ('NURSE', 'ai:manage:agent'),
    ('THERAPIST', 'ai:manage:agent'),
    ('DOCTOR', 'ai:read:agent'),
    ('NURSE', 'ai:read:agent'),
    ('THERAPIST', 'ai:read:agent'),

    -- Doctors and nurses ask for an admission; they do not admit.
    ('DOCTOR', 'ipd:request:admission'),
    ('SURGEON', 'ipd:request:admission'),
    ('NURSE', 'ipd:request:admission'),
    ('ANAESTHESIOLOGIST', 'ipd:request:admission'),

    -- Reception and hospital administration complete the admission.
    ('RECEPTIONIST', 'ipd:write:admission'),
    ('HOSPITAL_ADMIN', 'ipd:write:admission'),
    ('RECEPTIONIST', 'ipd:read:admission'),
    ('HOSPITAL_ADMIN', 'ipd:read:admission')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Admission is not a clinical act in this model: remove it from the roles that held it by accident.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND p.domain = 'ipd' AND p.action = 'write' AND p.resource = 'admission'
  AND r.name IN ('NURSE', 'SURGEON');

-- The admission request itself (a doctor's ask, completed by reception).
CREATE TABLE IF NOT EXISTS ipd.admission_request (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    encounter_id    UUID,
    reason          TEXT,
    priority        VARCHAR(20) NOT NULL DEFAULT 'routine',
    status          VARCHAR(20) NOT NULL DEFAULT 'requested',
    requested_by    UUID NOT NULL,
    decided_by      UUID,
    decided_at      TIMESTAMPTZ,
    admission_id    UUID,
    note            TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ipd_admission_request_patient ON ipd.admission_request (patient_id);
CREATE INDEX IF NOT EXISTS idx_ipd_admission_request_status ON ipd.admission_request (hospital_id, status);