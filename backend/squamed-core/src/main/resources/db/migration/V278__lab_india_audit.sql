-- V278: Indian hospital audit - laboratory (collection centres, home collection, barcode labels,
-- outsourced referrals, NABL/EQAS/AMC/traceability, synoptic reporting, local-language report
-- delivery and closed-loop critical-result communication).
-- Rollback note: additive only - drop the new tables/columns and the new permissions/grants.

-- ---------------------------------------------------------------------------
-- Specimen collection: centre / home collection / label printing
-- ---------------------------------------------------------------------------
ALTER TABLE laboratory.lab_order
    ADD COLUMN IF NOT EXISTS collection_mode VARCHAR(20) NOT NULL DEFAULT 'CENTER',
    ADD COLUMN IF NOT EXISTS collection_center_id UUID,
    ADD COLUMN IF NOT EXISTS collection_center_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS home_collection_address VARCHAR(400),
    ADD COLUMN IF NOT EXISTS home_collection_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS home_phlebotomist_id UUID,
    ADD COLUMN IF NOT EXISTS outsourced BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS outsourced_lab_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS label_printed_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS laboratory.collection_center (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    code           VARCHAR(40) NOT NULL,
    name           VARCHAR(150) NOT NULL,
    address        VARCHAR(300),
    city           VARCHAR(100),
    pincode        VARCHAR(12),
    phone          VARCHAR(30),
    contact_person VARCHAR(120),
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_lab_collection_center
    ON laboratory.collection_center (hospital_id, code);
CREATE INDEX IF NOT EXISTS idx_lab_collection_center_hospital
    ON laboratory.collection_center (hospital_id, is_active);

-- ---------------------------------------------------------------------------
-- Outsourced lab referrals
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laboratory.lab_referral (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    lab_order_id         UUID NOT NULL REFERENCES laboratory.lab_order(id) ON DELETE CASCADE,
    referral_no          VARCHAR(50) NOT NULL,
    external_lab_name    VARCHAR(200) NOT NULL,
    external_lab_code    VARCHAR(60),
    external_lab_nabl    VARCHAR(60),
    reason               VARCHAR(400),
    status               VARCHAR(20) NOT NULL DEFAULT 'CREATED'
        CHECK (status IN ('CREATED', 'SENT', 'RECEIVED', 'CANCELLED')),
    tracking_no          VARCHAR(100),
    sent_at              TIMESTAMPTZ,
    received_at          TIMESTAMPTZ,
    result_summary       TEXT,
    cost_inr             NUMERIC(14, 2),
    notes                VARCHAR(600),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_lab_referral_no
    ON laboratory.lab_referral (hospital_id, referral_no);
CREATE INDEX IF NOT EXISTS idx_lab_referral_hospital
    ON laboratory.lab_referral (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_lab_referral_order
    ON laboratory.lab_referral (lab_order_id);

-- ---------------------------------------------------------------------------
-- NABL / EQAS / AMC / traceability records
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laboratory.compliance_nabl (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    certificate_no VARCHAR(120) NOT NULL,
    scope          VARCHAR(400),
    issued_on      DATE,
    valid_until    DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'EXPIRED', 'SUSPENDED', 'PENDING')),
    document_ref   VARCHAR(300),
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_lab_nabl_cert
    ON laboratory.compliance_nabl (hospital_id, certificate_no);
CREATE INDEX IF NOT EXISTS idx_lab_nabl_hospital
    ON laboratory.compliance_nabl (hospital_id, status, valid_until);

CREATE TABLE IF NOT EXISTS laboratory.compliance_eqas (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    test_code      VARCHAR(50) NOT NULL,
    programme      VARCHAR(120) NOT NULL,
    cycle          VARCHAR(60) NOT NULL,
    instrument     VARCHAR(120),
    reported_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    target_value   NUMERIC(14, 4),
    observed_value NUMERIC(14, 4),
    score          DOUBLE PRECISION,
    result         VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (result IN ('ACCEPTABLE', 'UNACCEPTABLE', 'PENDING')),
    notes          VARCHAR(600),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_lab_eqas_hospital
    ON laboratory.compliance_eqas (hospital_id, test_code, reported_at DESC);

CREATE TABLE IF NOT EXISTS laboratory.compliance_amc (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    equipment_name   VARCHAR(150) NOT NULL,
    vendor           VARCHAR(150) NOT NULL,
    contract_no      VARCHAR(100) NOT NULL,
    start_date       DATE NOT NULL,
    end_date         DATE NOT NULL,
    cost_inr         NUMERIC(14, 2),
    service_schedule VARCHAR(120),
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
    last_service_at  TIMESTAMPTZ,
    next_service_at  TIMESTAMPTZ,
    notes            VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_lab_amc_contract
    ON laboratory.compliance_amc (hospital_id, contract_no);
CREATE INDEX IF NOT EXISTS idx_lab_amc_hospital
    ON laboratory.compliance_amc (hospital_id, status, end_date);

CREATE TABLE IF NOT EXISTS laboratory.traceability_record (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID NOT NULL,
    lab_order_id         UUID NOT NULL REFERENCES laboratory.lab_order(id) ON DELETE CASCADE,
    lab_test_request_id  UUID REFERENCES laboratory.lab_test_request(id) ON DELETE SET NULL,
    barcode              VARCHAR(80),
    specimen_type        VARCHAR(60),
    instrument           VARCHAR(120),
    reagent_lot          VARCHAR(80),
    calibrator_lot       VARCHAR(80),
    qc_run_id            UUID,
    performed_by         UUID,
    performed_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                VARCHAR(600),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_lab_traceability_order
    ON laboratory.traceability_record (lab_order_id, performed_at DESC);
CREATE INDEX IF NOT EXISTS idx_lab_traceability_hospital
    ON laboratory.traceability_record (hospital_id, performed_at DESC);

-- ---------------------------------------------------------------------------
-- Synoptic reporting (histopathology / microbiology cancer synoptic templates)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laboratory.synoptic_template (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    code         VARCHAR(60) NOT NULL,
    name         VARCHAR(200) NOT NULL,
    subject_type VARCHAR(10) NOT NULL CHECK (subject_type IN ('HISTO', 'MICRO')),
    cancer_site  VARCHAR(120),
    template_version INTEGER NOT NULL DEFAULT 1,
    schema_json  JSONB NOT NULL,
    is_active    BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_synoptic_template_global
    ON laboratory.synoptic_template (code, template_version) WHERE hospital_id IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_synoptic_template_hospital
    ON laboratory.synoptic_template (hospital_id, code, template_version) WHERE hospital_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_synoptic_template_lookup
    ON laboratory.synoptic_template (subject_type, is_active);

CREATE TABLE IF NOT EXISTS laboratory.synoptic_report (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    template_code     VARCHAR(60) NOT NULL,
    template_name     VARCHAR(200) NOT NULL,
    subject_type      VARCHAR(10) NOT NULL CHECK (subject_type IN ('HISTO', 'MICRO')),
    path_specimen_id  UUID REFERENCES laboratory.path_specimen(id) ON DELETE CASCADE,
    micro_culture_id  UUID REFERENCES laboratory.micro_culture(id) ON DELETE CASCADE,
    lab_order_id      UUID REFERENCES laboratory.lab_order(id) ON DELETE SET NULL,
    patient_id        UUID,
    data              JSONB NOT NULL DEFAULT '{}'::jsonb,
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'FINAL')),
    signed_by         UUID,
    signed_at         TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_synoptic_report_hospital
    ON laboratory.synoptic_report (hospital_id, subject_type, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_synoptic_report_specimen
    ON laboratory.synoptic_report (path_specimen_id);
CREATE INDEX IF NOT EXISTS idx_synoptic_report_culture
    ON laboratory.synoptic_report (micro_culture_id);

-- Seed cancer synoptic templates (global defaults, idempotent by code + version).
INSERT INTO laboratory.synoptic_template
    (hospital_id, code, name, subject_type, cancer_site, template_version, schema_json, is_active)
SELECT NULL, t.code, t.name, t.subject_type, t.cancer_site, 1, t.schema_json::jsonb, TRUE
FROM (
    VALUES
        ('BREAST-CARCINOMA', 'Breast Carcinoma Resection', 'HISTO', 'BREAST',
         '[{"key":"procedure","label":"Procedure","type":"select","required":true,"options":["Lumpectomy","Mastectomy","Modified radical mastectomy"]},{"key":"histologic_type","label":"Histologic type","type":"select","required":true,"options":["Invasive ductal carcinoma NOS","Invasive lobular carcinoma","DCIS","Other"]},{"key":"grade","label":"Nottingham grade","type":"select","required":true,"options":["1","2","3"]},{"key":"tumor_size_mm","label":"Tumour size (mm)","type":"number","required":true},{"key":"margins","label":"Margins","type":"select","required":true,"options":["Negative","Close","Positive"]},{"key":"lymph_nodes_positive","label":"Positive lymph nodes","type":"number","required":true},{"key":"lymph_nodes_total","label":"Total lymph nodes","type":"number","required":true},{"key":"er","label":"ER","type":"select","required":true,"options":["Positive","Negative","Not done"]},{"key":"pr","label":"PR","type":"select","required":true,"options":["Positive","Negative","Not done"]},{"key":"her2","label":"HER2","type":"select","required":true,"options":["Positive","Negative","Equivocal","Not done"]},{"key":"pathologic_stage","label":"Pathologic stage (pTNM)","type":"text","required":true}]'),
        ('COLORECTAL-CARCINOMA', 'Colorectal Carcinoma Resection', 'HISTO', 'COLORECTAL',
         '[{"key":"procedure","label":"Procedure","type":"select","required":true,"options":["Right hemicolectomy","Left hemicolectomy","Anterior resection","Abdominoperineal resection"]},{"key":"histologic_type","label":"Histologic type","type":"select","required":true,"options":["Adenocarcinoma NOS","Mucinous adenocarcinoma","Signet-ring cell carcinoma","Other"]},{"key":"grade","label":"Grade","type":"select","required":true,"options":["Well","Moderate","Poor"]},{"key":"tumor_size_mm","label":"Tumour size (mm)","type":"number","required":true},{"key":"depth_of_invasion","label":"Depth of invasion (pT)","type":"select","required":true,"options":["pT1","pT2","pT3","pT4a","pT4b"]},{"key":"margins","label":"Margins","type":"select","required":true,"options":["Negative","Close","Positive"]},{"key":"lymph_nodes_positive","label":"Positive lymph nodes","type":"number","required":true},{"key":"lymph_nodes_total","label":"Total lymph nodes","type":"number","required":true},{"key":"lymphovascular_invasion","label":"Lymphovascular invasion","type":"select","required":true,"options":["Present","Absent"]},{"key":"perineural_invasion","label":"Perineural invasion","type":"select","required":true,"options":["Present","Absent"]},{"key":"pathologic_stage","label":"Pathologic stage (pTNM)","type":"text","required":true}]'),
        ('LUNG-CARCINOMA', 'Lung Carcinoma Resection', 'HISTO', 'LUNG',
         '[{"key":"procedure","label":"Procedure","type":"select","required":true,"options":["Lobectomy","Pneumonectomy","Wedge resection","Segmentectomy"]},{"key":"histologic_type","label":"Histologic type","type":"select","required":true,"options":["Adenocarcinoma","Squamous cell carcinoma","Small cell carcinoma","Other"]},{"key":"grade","label":"Grade","type":"select","required":true,"options":["Well","Moderate","Poor"]},{"key":"tumor_size_mm","label":"Tumour size (mm)","type":"number","required":true},{"key":"pleural_invasion","label":"Pleural invasion","type":"select","required":true,"options":["Present","Absent"]},{"key":"margins","label":"Margins","type":"select","required":true,"options":["Negative","Close","Positive"]},{"key":"lymph_nodes_positive","label":"Positive lymph nodes","type":"number","required":true},{"key":"lymph_nodes_total","label":"Total lymph nodes","type":"number","required":true},{"key":"pathologic_stage","label":"Pathologic stage (pTNM)","type":"text","required":true}]'),
        ('PROSTATE-CARCINOMA', 'Prostate Carcinoma Biopsy/Resection', 'HISTO', 'PROSTATE',
         '[{"key":"specimen_type","label":"Specimen type","type":"select","required":true,"options":["Needle biopsy","TURP","Radical prostatectomy"]},{"key":"histologic_type","label":"Histologic type","type":"select","required":true,"options":["Acinar adenocarcinoma","Ductal adenocarcinoma","Other"]},{"key":"gleason_primary","label":"Gleason primary pattern","type":"select","required":true,"options":["3","4","5"]},{"key":"gleason_secondary","label":"Gleason secondary pattern","type":"select","required":true,"options":["3","4","5"]},{"key":"grade_group","label":"ISUP grade group","type":"select","required":true,"options":["1","2","3","4","5"]},{"key":"cores_positive","label":"Positive cores","type":"number","required":true},{"key":"cores_total","label":"Total cores","type":"number","required":true},{"key":"perineural_invasion","label":"Perineural invasion","type":"select","required":true,"options":["Present","Absent"]},{"key":"pathologic_stage","label":"Pathologic stage (pTNM)","type":"text","required":true}]'),
        ('THYROID-CARCINOMA', 'Thyroid Carcinoma Resection', 'HISTO', 'THYROID',
         '[{"key":"procedure","label":"Procedure","type":"select","required":true,"options":["Hemithyroidectomy","Total thyroidectomy","Completion thyroidectomy"]},{"key":"histologic_type","label":"Histologic type","type":"select","required":true,"options":["Papillary thyroid carcinoma","Follicular thyroid carcinoma","Medullary thyroid carcinoma","Anaplastic carcinoma"]},{"key":"tumor_size_mm","label":"Tumour size (mm)","type":"number","required":true},{"key":"capsular_invasion","label":"Capsular invasion","type":"select","required":true,"options":["Present","Absent"]},{"key":"extrathyroidal_extension","label":"Extrathyroidal extension","type":"select","required":true,"options":["Present","Absent"]},{"key":"margins","label":"Margins","type":"select","required":true,"options":["Negative","Close","Positive"]},{"key":"lymph_nodes_positive","label":"Positive lymph nodes","type":"number","required":true},{"key":"lymph_nodes_total","label":"Total lymph nodes","type":"number","required":true},{"key":"pathologic_stage","label":"Pathologic stage (pTNM)","type":"text","required":true}]'),
        ('MICRO-BLOODSTREAM', 'Microbiology Bloodstream Infection Synoptic', 'MICRO', 'BLOOD',
         '[{"key":"specimen_type","label":"Specimen type","type":"select","required":true,"options":["Blood culture","Central line culture","Other sterile site"]},{"key":"organism","label":"Organism identified","type":"text","required":true},{"key":"mdro_flag","label":"Multidrug resistant organism","type":"select","required":true,"options":["Yes","No"]},{"key":"resistance_mechanism","label":"Resistance mechanism","type":"select","required":true,"options":["None","ESBL","MRSA","VRE","CRE","Other"]},{"key":"blood_culture_time_to_positivity_hours","label":"Time to positivity (hours)","type":"number","required":false},{"key":"ast_summary","label":"AST summary","type":"textarea","required":true},{"key":"source_control","label":"Source control / ID consult","type":"textarea","required":false}]')
) AS t(code, name, subject_type, cancer_site, schema_json)
WHERE NOT EXISTS (
    SELECT 1 FROM laboratory.synoptic_template s
    WHERE s.hospital_id IS NULL AND s.code = t.code AND s.template_version = 1
);

-- ---------------------------------------------------------------------------
-- Lab report language + patient delivery
-- ---------------------------------------------------------------------------
ALTER TABLE laboratory.lab_report
    ADD COLUMN IF NOT EXISTS language VARCHAR(10) NOT NULL DEFAULT 'en',
    ADD COLUMN IF NOT EXISTS delivery_channel VARCHAR(30);

-- V66 limited delivered_via to COUNTER/APP; widen for patient-channel delivery.
DO $$
DECLARE c record;
BEGIN
    FOR c IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'laboratory.lab_report'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) ILIKE '%delivered_via%'
    LOOP
        EXECUTE format('ALTER TABLE laboratory.lab_report DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE laboratory.lab_report
    ADD CONSTRAINT lab_report_delivered_via_check
    CHECK (delivered_via IS NULL OR delivered_via IN ('COUNTER', 'APP', 'PORTAL', 'WHATSAPP', 'EMAIL', 'SMS'));

-- ---------------------------------------------------------------------------
-- Closed-loop critical result communication / documentation
-- ---------------------------------------------------------------------------
ALTER TABLE laboratory.critical_result
    ADD COLUMN IF NOT EXISTS treating_consultant_id UUID,
    ADD COLUMN IF NOT EXISTS consultant_notified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS patient_informed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closed_by UUID,
    ADD COLUMN IF NOT EXISTS documentation_note VARCHAR(1000);

CREATE TABLE IF NOT EXISTS laboratory.critical_result_communication (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id        UUID NOT NULL,
    critical_result_id UUID NOT NULL REFERENCES laboratory.critical_result(id) ON DELETE CASCADE,
    recipient_type     VARCHAR(20) NOT NULL CHECK (recipient_type IN ('CONSULTANT', 'PATIENT', 'HOD', 'CMO', 'OTHER')),
    recipient_id       UUID,
    recipient_name     VARCHAR(200),
    channel            VARCHAR(20) NOT NULL CHECK (channel IN ('PHONE', 'SMS', 'WHATSAPP', 'EMAIL', 'IN_APP', 'PORTAL')),
    status             VARCHAR(20) NOT NULL DEFAULT 'NOTIFIED' CHECK (status IN ('NOTIFIED', 'ACKNOWLEDGED', 'FAILED')),
    message            VARCHAR(1000),
    attempted_by       UUID,
    attempted_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at    TIMESTAMPTZ,
    acknowledged_by    UUID,
    notes              VARCHAR(600),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by         UUID,
    updated_by         UUID,
    version            BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_critical_result_comm_result
    ON laboratory.critical_result_communication (critical_result_id, attempted_at DESC);

-- ---------------------------------------------------------------------------
-- Permissions + role grants
-- ---------------------------------------------------------------------------
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'laboratory', 'manage', 'compliance', 'Maintain NABL, EQAS, AMC and traceability records'),
    (gen_random_uuid(), 'laboratory', 'manage', 'synoptic', 'Maintain synoptic report templates and sign synoptic reports'),
    (gen_random_uuid(), 'laboratory', 'manage', 'referral', 'Create and progress outsourced lab referrals'),
    (gen_random_uuid(), 'laboratory', 'manage', 'collection', 'Maintain collection centres and home collection bookings'),
    (gen_random_uuid(), 'laboratory', 'manage', 'analyzer', 'Configure and test lab analyzer HL7/ASTM connectors'),
    (gen_random_uuid(), 'laboratory', 'communicate', 'critical', 'Document critical result communication and close the loop'),
    (gen_random_uuid(), 'laboratory', 'deliver', 'report', 'Release and deliver lab reports to patients')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'laboratory:manage:compliance'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:compliance'),
        ('PATHOLOGIST', 'laboratory:manage:compliance'),
        ('LAB_TECHNICIAN', 'laboratory:manage:compliance'),
        ('SYSTEM_ADMIN', 'laboratory:manage:synoptic'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:synoptic'),
        ('PATHOLOGIST', 'laboratory:manage:synoptic'),
        ('SYSTEM_ADMIN', 'laboratory:manage:referral'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:referral'),
        ('PATHOLOGIST', 'laboratory:manage:referral'),
        ('LAB_TECHNICIAN', 'laboratory:manage:referral'),
        ('SYSTEM_ADMIN', 'laboratory:manage:collection'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:collection'),
        ('LAB_TECHNICIAN', 'laboratory:manage:collection'),
        ('SYSTEM_ADMIN', 'laboratory:manage:analyzer'),
        ('HOSPITAL_ADMIN', 'laboratory:manage:analyzer'),
        ('LAB_TECHNICIAN', 'laboratory:manage:analyzer'),
        ('SYSTEM_ADMIN', 'laboratory:communicate:critical'),
        ('HOSPITAL_ADMIN', 'laboratory:communicate:critical'),
        ('CMO', 'laboratory:communicate:critical'),
        ('PATHOLOGIST', 'laboratory:communicate:critical'),
        ('DOCTOR', 'laboratory:communicate:critical'),
        ('NURSE', 'laboratory:communicate:critical'),
        ('SYSTEM_ADMIN', 'laboratory:deliver:report'),
        ('HOSPITAL_ADMIN', 'laboratory:deliver:report'),
        ('PATHOLOGIST', 'laboratory:deliver:report'),
        ('LAB_TECHNICIAN', 'laboratory:deliver:report'),
        ('DOCTOR', 'laboratory:deliver:report'),
        ('NURSE', 'laboratory:deliver:report'),
        ('READ_ONLY_VIEWER', 'laboratory:read:lab')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
