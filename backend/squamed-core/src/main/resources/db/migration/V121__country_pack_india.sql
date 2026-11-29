-- V121: country pack #2 - India (chunk-08 section 08.05, regulation-model slice)
-- Country -> Regulation -> Rule -> Workflow -> Evidence, with India as the second country: a country
-- profile, the GST slabs as data, and the intra/inter-state split. The claim adapters (PM-JAY /
-- CGHS) and the India drug master are content from the payer and the regulator, not code.
-- Rollback note: additive only - drop the two tables; delete the permission.

CREATE SCHEMA IF NOT EXISTS country;

CREATE TABLE IF NOT EXISTS country.country_profile (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code          VARCHAR(10) NOT NULL,
    name          VARCHAR(80) NOT NULL,
    currency      VARCHAR(10) NOT NULL,
    id_scheme     VARCHAR(40) NOT NULL,
    tax_model     VARCHAR(40) NOT NULL,
    phone_pattern VARCHAR(40),
    locale        VARCHAR(10) NOT NULL DEFAULT 'en',
    active        BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_country_profile_code ON country.country_profile (code);

CREATE TABLE IF NOT EXISTS country.gst_slab (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    country_code VARCHAR(10) NOT NULL,
    slab_code    VARCHAR(20) NOT NULL,
    rate_percent NUMERIC(5, 2) NOT NULL,
    description  VARCHAR(120),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_gst_slab ON country.gst_slab (country_code, slab_code);

INSERT INTO country.country_profile (code, name, currency, id_scheme, tax_model, phone_pattern, locale)
VALUES
    ('QA', 'Qatar', 'QAR', 'QID_11', 'VAT', '^[0-9]{8}$', 'en'),
    ('IN', 'India', 'INR', 'ABHA_14', 'GST', '^[6-9][0-9]{9}$', 'en')
ON CONFLICT DO NOTHING;

INSERT INTO country.gst_slab (country_code, slab_code, rate_percent, description)
VALUES
    ('IN', 'GST_0', 0, 'Nil-rated'),
    ('IN', 'GST_5', 5, 'Essential goods and services'),
    ('IN', 'GST_12', 12, 'Standard lower'),
    ('IN', 'GST_18', 18, 'Standard'),
    ('IN', 'GST_28', 28, 'Luxury and sin goods')
ON CONFLICT DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'country', 'read', 'profile', 'Read country profiles and tax slabs')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'country'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'BILLING_STAFF')
ON CONFLICT DO NOTHING;
