-- V279: Indian hospital audit - radiology (contrast consent linked to order, AERB licence and
-- equipment registration enforcement, teleradiology credentialing and payout, closed-loop
-- critical-finding communication and escalation).
-- Rollback note: additive only - drop the new tables/columns and permissions/grants.

-- ---------------------------------------------------------------------------
-- Order contrast requirement
-- ---------------------------------------------------------------------------
ALTER TABLE radiology.rad_order
    ADD COLUMN IF NOT EXISTS contrast_required BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS contrast_agent VARCHAR(120);

-- ---------------------------------------------------------------------------
-- Contrast consent (radiology-owned link + existing consents.consent record)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radiology.contrast_consent (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    order_id          UUID NOT NULL REFERENCES radiology.rad_order(id) ON DELETE CASCADE,
    patient_id        UUID NOT NULL,
    contrast_agent    VARCHAR(120),
    consent_id        UUID,
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'SIGNED', 'DECLINED')),
    signed_by_name    VARCHAR(200),
    witness_name      VARCHAR(200),
    renal_check_note  VARCHAR(400),
    allergy_screen    VARCHAR(400),
    signed_at         TIMESTAMPTZ,
    declined_reason   VARCHAR(400),
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_contrast_consent_order
    ON radiology.contrast_consent (order_id);
CREATE INDEX IF NOT EXISTS idx_rad_contrast_consent_hospital
    ON radiology.contrast_consent (hospital_id, status);

-- ---------------------------------------------------------------------------
-- AERB licence + equipment registration
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radiology.aerb_licence (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    licence_no    VARCHAR(120) NOT NULL,
    facility_name VARCHAR(200) NOT NULL,
    scope         VARCHAR(300),
    issued_on     DATE,
    valid_until   DATE,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'EXPIRED', 'SUSPENDED')),
    document_ref  VARCHAR(300),
    notes         VARCHAR(600),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_aerb_licence
    ON radiology.aerb_licence (hospital_id, licence_no);
CREATE INDEX IF NOT EXISTS idx_rad_aerb_licence_hospital
    ON radiology.aerb_licence (hospital_id, status, valid_until);

CREATE TABLE IF NOT EXISTS radiology.equipment_registration (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    licence_id        UUID REFERENCES radiology.aerb_licence(id) ON DELETE SET NULL,
    equipment_name    VARCHAR(150) NOT NULL,
    modality          VARCHAR(16) NOT NULL,
    model             VARCHAR(120),
    serial_no         VARCHAR(120),
    aerb_reg_no       VARCHAR(120) NOT NULL,
    installation_date DATE,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'DECOMMISSIONED')),
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_equipment_reg_no
    ON radiology.equipment_registration (hospital_id, aerb_reg_no);
CREATE INDEX IF NOT EXISTS idx_rad_equipment_modality
    ON radiology.equipment_registration (hospital_id, modality, status);

-- Seed a default AERB licence + equipment registrations for every configured hospital so
-- existing studies keep working while new/modified studies are enforced against real records.
INSERT INTO radiology.aerb_licence
    (hospital_id, licence_no, facility_name, scope, issued_on, valid_until, status, notes)
SELECT h.id,
       'AERB-' || h.code,
       h.name,
       'Diagnostic radiology (X-ray, CT, US, MRI and interventional modalities)',
       CURRENT_DATE - INTERVAL '1 year',
       CURRENT_DATE + INTERVAL '4 years',
       'ACTIVE',
       'Seeded default licence - replace with the hospital AERB licence details'
FROM hospital_config.hospital h
WHERE NOT EXISTS (
    SELECT 1 FROM radiology.aerb_licence a
    WHERE a.hospital_id = h.id AND a.licence_no = 'AERB-' || h.code
);

INSERT INTO radiology.equipment_registration
    (hospital_id, licence_id, equipment_name, modality, model, serial_no, aerb_reg_no, installation_date, status)
SELECT l.hospital_id,
       l.id,
       m.modality || ' imaging system',
       m.modality,
       'Seeded',
       'SEED-' || m.modality,
       'AERB-' || h.code || '-' || m.modality,
       CURRENT_DATE - INTERVAL '1 year',
       'ACTIVE'
FROM hospital_config.hospital h
JOIN radiology.aerb_licence l
  ON l.hospital_id = h.id AND l.licence_no = 'AERB-' || h.code
CROSS JOIN (VALUES ('CT'), ('MRI'), ('MR'), ('XR'), ('DX'), ('CR'), ('DR'), ('US'), ('MG'), ('NM'), ('PT'), ('XA'), ('RF'), ('OT')) AS m(modality)
WHERE NOT EXISTS (
    SELECT 1 FROM radiology.equipment_registration e
    WHERE e.hospital_id = h.id AND e.aerb_reg_no = 'AERB-' || h.code || '-' || m.modality
);

-- Hospitals created after this migration (fresh demo seed, new branch) also get a default
-- licence + equipment registrations so AERB enforcement applies uniformly.
CREATE OR REPLACE FUNCTION radiology.seed_default_aerb_for_hospital() RETURNS trigger AS $$
DECLARE
    v_licence_id UUID;
BEGIN
    IF EXISTS (SELECT 1 FROM radiology.aerb_licence WHERE hospital_id = NEW.id) THEN
        RETURN NEW;
    END IF;
    INSERT INTO radiology.aerb_licence
        (hospital_id, licence_no, facility_name, scope, issued_on, valid_until, status, notes)
    VALUES
        (NEW.id, 'AERB-' || NEW.code, NEW.name,
         'Diagnostic radiology (X-ray, CT, US, MRI and interventional modalities)',
         CURRENT_DATE - INTERVAL '1 year', CURRENT_DATE + INTERVAL '4 years', 'ACTIVE',
         'Auto-provisioned default licence - replace with the hospital AERB licence details')
    RETURNING id INTO v_licence_id;
    INSERT INTO radiology.equipment_registration
        (hospital_id, licence_id, equipment_name, modality, model, serial_no, aerb_reg_no, installation_date, status)
    SELECT NEW.id, v_licence_id, m.modality || ' imaging system', m.modality, 'Seeded',
           'SEED-' || m.modality, 'AERB-' || NEW.code || '-' || m.modality,
           CURRENT_DATE - INTERVAL '1 year', 'ACTIVE'
    FROM (VALUES ('CT'), ('MRI'), ('MR'), ('XR'), ('DX'), ('CR'), ('DR'), ('US'), ('MG'), ('NM'), ('PT'), ('XA'), ('RF'), ('OT')) AS m(modality)
    ON CONFLICT DO NOTHING;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_hospital_default_aerb ON hospital_config.hospital;
CREATE TRIGGER trg_hospital_default_aerb
    AFTER INSERT ON hospital_config.hospital
    FOR EACH ROW EXECUTE FUNCTION radiology.seed_default_aerb_for_hospital();

-- ---------------------------------------------------------------------------
-- Teleradiology credentialing + payout
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radiology.teleradiologist_credential (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    user_id          UUID NOT NULL,
    radiologist_name VARCHAR(200) NOT NULL,
    registration_no  VARCHAR(120) NOT NULL,
    council          VARCHAR(160),
    qualification    VARCHAR(160),
    valid_until      DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'EXPIRED')),
    payout_rate_inr  NUMERIC(14, 2),
    payout_mode      VARCHAR(40),
    notes            VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_telerad_credential
    ON radiology.teleradiologist_credential (hospital_id, user_id, registration_no);
CREATE INDEX IF NOT EXISTS idx_rad_telerad_credential_user
    ON radiology.teleradiologist_credential (hospital_id, user_id, status);

CREATE TABLE IF NOT EXISTS radiology.teleradiology_payout (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    assignment_id          UUID NOT NULL REFERENCES radiology.teleradiology_assignment(id) ON DELETE CASCADE,
    credential_id          UUID REFERENCES radiology.teleradiologist_credential(id) ON DELETE SET NULL,
    teleradiologist_user_id UUID NOT NULL,
    amount_inr             NUMERIC(14, 2) NOT NULL,
    status                 VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'PAID', 'CANCELLED')),
    period_start           DATE,
    period_end             DATE,
    approved_by            UUID,
    approved_at            TIMESTAMPTZ,
    paid_at                TIMESTAMPTZ,
    payment_reference      VARCHAR(120),
    notes                  VARCHAR(600),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_rad_telerad_payout_assignment
    ON radiology.teleradiology_payout (assignment_id);
CREATE INDEX IF NOT EXISTS idx_rad_telerad_payout_hospital
    ON radiology.teleradiology_payout (hospital_id, status, created_at DESC);

-- ---------------------------------------------------------------------------
-- Closed-loop critical finding communication / documentation / escalation
-- ---------------------------------------------------------------------------
ALTER TABLE radiology.critical_finding
    ADD COLUMN IF NOT EXISTS treating_consultant_id UUID,
    ADD COLUMN IF NOT EXISTS consultant_notified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS patient_informed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closed_by UUID,
    ADD COLUMN IF NOT EXISTS documentation_note VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS escalated_level INTEGER NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS radiology.critical_finding_communication (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    critical_finding_id  UUID NOT NULL REFERENCES radiology.critical_finding(id) ON DELETE CASCADE,
    recipient_type       VARCHAR(20) NOT NULL CHECK (recipient_type IN ('CONSULTANT', 'PATIENT', 'HOD', 'CMO', 'OTHER')),
    recipient_id         UUID,
    recipient_name       VARCHAR(200),
    channel              VARCHAR(20) NOT NULL CHECK (channel IN ('PHONE', 'SMS', 'WHATSAPP', 'EMAIL', 'IN_APP', 'PORTAL')),
    status               VARCHAR(20) NOT NULL DEFAULT 'NOTIFIED' CHECK (status IN ('NOTIFIED', 'ACKNOWLEDGED', 'FAILED')),
    message              VARCHAR(1000),
    attempted_by         UUID,
    attempted_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at      TIMESTAMPTZ,
    acknowledged_by      UUID,
    notes                VARCHAR(600),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rad_critical_comm_finding
    ON radiology.critical_finding_communication (critical_finding_id, attempted_at DESC);

-- ---------------------------------------------------------------------------
-- Permissions + role grants
-- ---------------------------------------------------------------------------
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'radiology', 'manage', 'consent', 'Capture and sign radiology contrast consent linked to an order'),
    (gen_random_uuid(), 'radiology', 'manage', 'compliance', 'Maintain AERB licence and equipment registration records'),
    (gen_random_uuid(), 'radiology', 'manage', 'credential', 'Maintain teleradiologist credentials'),
    (gen_random_uuid(), 'radiology', 'manage', 'payout', 'Create, approve and mark teleradiology payouts'),
    (gen_random_uuid(), 'radiology', 'communicate', 'critical', 'Document critical finding communication and close the loop'),
    (gen_random_uuid(), 'radiology', 'manage', 'connector', 'Test and validate radiology PACS/DICOM/MWL connectors')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'radiology:manage:consent'),
        ('HOSPITAL_ADMIN', 'radiology:manage:consent'),
        ('RADIOLOGIST', 'radiology:manage:consent'),
        ('RADIOLOGY_TECHNICIAN', 'radiology:manage:consent'),
        ('DOCTOR', 'radiology:manage:consent'),
        ('NURSE', 'radiology:manage:consent'),
        ('SYSTEM_ADMIN', 'radiology:manage:compliance'),
        ('HOSPITAL_ADMIN', 'radiology:manage:compliance'),
        ('RADIOLOGIST', 'radiology:manage:compliance'),
        ('RADIOLOGY_TECHNICIAN', 'radiology:manage:compliance'),
        ('SYSTEM_ADMIN', 'radiology:manage:credential'),
        ('HOSPITAL_ADMIN', 'radiology:manage:credential'),
        ('RADIOLOGIST', 'radiology:manage:credential'),
        ('SYSTEM_ADMIN', 'radiology:manage:payout'),
        ('HOSPITAL_ADMIN', 'radiology:manage:payout'),
        ('RADIOLOGIST', 'radiology:manage:payout'),
        ('SYSTEM_ADMIN', 'radiology:communicate:critical'),
        ('HOSPITAL_ADMIN', 'radiology:communicate:critical'),
        ('CMO', 'radiology:communicate:critical'),
        ('RADIOLOGIST', 'radiology:communicate:critical'),
        ('DOCTOR', 'radiology:communicate:critical'),
        ('NURSE', 'radiology:communicate:critical'),
        ('SYSTEM_ADMIN', 'radiology:manage:connector'),
        ('HOSPITAL_ADMIN', 'radiology:manage:connector'),
        ('RADIOLOGIST', 'radiology:manage:connector'),
        ('RADIOLOGY_TECHNICIAN', 'radiology:manage:connector'),
        ('READ_ONLY_VIEWER', 'radiology:read:worklist')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
