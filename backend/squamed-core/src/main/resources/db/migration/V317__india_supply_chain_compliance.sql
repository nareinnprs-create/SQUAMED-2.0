-- V317: India supply chain compliance & vendor governance (IND-17 / REV-11 / REV-13).
-- Vendor licences, GeM tenders & bids, cold-chain excursions and consignment implants. Additive and idempotent.
-- Rollback note: drop schema supplycompliance cascade and the supply:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS supplycompliance;

CREATE TABLE IF NOT EXISTS supplycompliance.vendor_licence (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    vendor_id           UUID,
    vendor_name         VARCHAR(200) NOT NULL,
    licence_type        VARCHAR(20) NOT NULL,
    licence_number      VARCHAR(120) NOT NULL,
    issuing_authority   VARCHAR(200),
    valid_from          DATE,
    valid_until         DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'VALID',
    document_reference  VARCHAR(200),
    verified_by         UUID,
    verified_at         TIMESTAMPTZ,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_vendor_licence_type CHECK (licence_type IN ('DRUG_LICENCE', 'GSTIN', 'FSSAI', 'CDSCO', 'OTHER')),
    CONSTRAINT chk_vendor_licence_status CHECK (status IN ('VALID', 'EXPIRING', 'EXPIRED', 'SUSPENDED'))
);
CREATE INDEX IF NOT EXISTS idx_vendor_licence_lookup
    ON supplycompliance.vendor_licence (hospital_id, status, vendor_id);

CREATE TABLE IF NOT EXISTS supplycompliance.gem_tender (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    tender_number       VARCHAR(80) NOT NULL,
    title               VARCHAR(255) NOT NULL,
    department          VARCHAR(120),
    item_category       VARCHAR(120),
    estimated_value_inr NUMERIC(14,2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    published_at        TIMESTAMPTZ,
    closing_at          TIMESTAMPTZ,
    awarded_vendor_name VARCHAR(200),
    awarded_value_inr   NUMERIC(14,2),
    awarded_at          TIMESTAMPTZ,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_gem_tender_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'EVALUATION', 'AWARDED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_gem_tender_lookup
    ON supplycompliance.gem_tender (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplycompliance.tender_bid (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    tender_id           UUID NOT NULL REFERENCES supplycompliance.gem_tender(id) ON DELETE CASCADE,
    vendor_name         VARCHAR(200) NOT NULL,
    bid_amount_inr      NUMERIC(14,2) NOT NULL DEFAULT 0,
    gstin               VARCHAR(20),
    drug_licence_number VARCHAR(120),
    technical_score     NUMERIC(5,2),
    status              VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_tender_bid_status CHECK (status IN ('SUBMITTED', 'TECHNICALLY_QUALIFIED', 'REJECTED', 'AWARDED'))
);
CREATE INDEX IF NOT EXISTS idx_tender_bid_tender
    ON supplycompliance.tender_bid (hospital_id, tender_id, status);

CREATE TABLE IF NOT EXISTS supplycompliance.cold_chain_excursion (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    location_code       VARCHAR(80) NOT NULL,
    equipment_name      VARCHAR(200) NOT NULL,
    item_name           VARCHAR(200) NOT NULL,
    batch_number        VARCHAR(100),
    min_temp_c          NUMERIC(5,2),
    max_temp_c          NUMERIC(5,2),
    observed_temp_c     NUMERIC(5,2) NOT NULL,
    started_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ended_at            TIMESTAMPTZ,
    duration_minutes    INTEGER,
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    action_taken        VARCHAR(600),
    reported_by         UUID,
    closed_at           TIMESTAMPTZ,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cold_chain_status CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_cold_chain_lookup
    ON supplycompliance.cold_chain_excursion (hospital_id, status, started_at);

CREATE TABLE IF NOT EXISTS supplycompliance.consignment_implant (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    vendor_id           UUID,
    vendor_name         VARCHAR(200),
    item_code           VARCHAR(60) NOT NULL,
    item_name           VARCHAR(200) NOT NULL,
    batch_number        VARCHAR(100),
    serial_number       VARCHAR(120),
    patient_id          UUID,
    encounter_id        UUID,
    status              VARCHAR(20) NOT NULL DEFAULT 'CONSIGNMENT',
    received_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    issued_at           TIMESTAMPTZ,
    billed              BOOLEAN NOT NULL DEFAULT FALSE,
    charge_id           UUID,
    unit_price_inr      NUMERIC(12,2) NOT NULL DEFAULT 0,
    gst_rate            NUMERIC(5,2) NOT NULL DEFAULT 5,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_consignment_implant_status CHECK (status IN ('CONSIGNMENT', 'ISSUED', 'BILLED', 'RETURNED'))
);
CREATE INDEX IF NOT EXISTS idx_consignment_implant_lookup
    ON supplycompliance.consignment_implant (hospital_id, status, patient_id);

-- Permissions (domain:action:resource => supply:read:compliance, supply:write:compliance, supply:approve:tender).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('supply', 'read', 'compliance', 'Read vendor licences, GeM tenders, cold-chain excursions and consignment implants'),
    ('supply', 'write', 'compliance', 'Manage vendor licences, tenders, cold-chain excursions and consignment implants'),
    ('supply', 'approve', 'tender', 'Award GeM tenders to a qualified bid')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'supply:read:compliance'),
        ('SYSTEM_ADMIN', 'supply:write:compliance'),
        ('SYSTEM_ADMIN', 'supply:approve:tender'),
        ('HOSPITAL_ADMIN', 'supply:read:compliance'),
        ('HOSPITAL_ADMIN', 'supply:write:compliance'),
        ('HOSPITAL_ADMIN', 'supply:approve:tender'),
        ('PROCUREMENT_OFFICER', 'supply:read:compliance'),
        ('PROCUREMENT_OFFICER', 'supply:write:compliance'),
        ('PROCUREMENT_OFFICER', 'supply:approve:tender'),
        ('PHARMACIST', 'supply:read:compliance'),
        ('PHARMACIST', 'supply:write:compliance'),
        ('FINANCE_MANAGER', 'supply:read:compliance'),
        ('FINANCE_MANAGER', 'supply:write:compliance'),
        ('FINANCE_MANAGER', 'supply:approve:tender'),
        ('CSSD_TECHNICIAN', 'supply:read:compliance'),
        ('CSSD_TECHNICIAN', 'supply:write:compliance')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
