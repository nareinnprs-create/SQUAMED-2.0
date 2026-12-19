-- V255: G8 e-consent lifecycle, H1 DPDP operations, H2 NABH readiness, H3 statutory registers, E8 QMS depth.
-- Additive and idempotent. Rollback note: drop the tables/columns added below and delete the new permissions.

-- ---------------------------------------------------------------------------
-- G8: e-consent lifecycle (templates, witness, versioning, multilingual, e-signature, revoke/expire)
-- ---------------------------------------------------------------------------
ALTER TABLE consents.consent
    ADD COLUMN IF NOT EXISTS encounter_id UUID,
    ADD COLUMN IF NOT EXISTS consent_type VARCHAR(30),
    ADD COLUMN IF NOT EXISTS template_id UUID,
    ADD COLUMN IF NOT EXISTS template_version INTEGER,
    ADD COLUMN IF NOT EXISTS language VARCHAR(10) NOT NULL DEFAULT 'en',
    ADD COLUMN IF NOT EXISTS witness_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS witness_relation VARCHAR(120),
    ADD COLUMN IF NOT EXISTS witness_signed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS revoked_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS revocation_reason VARCHAR(400),
    ADD COLUMN IF NOT EXISTS signature_method VARCHAR(30),
    ADD COLUMN IF NOT EXISTS signature_hash VARCHAR(128);

CREATE INDEX IF NOT EXISTS idx_consent_encounter ON consents.consent (encounter_id);
CREATE INDEX IF NOT EXISTS idx_consent_type ON consents.consent (consent_type);

CREATE TABLE IF NOT EXISTS consents.consent_template (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID,
    code                VARCHAR(60) NOT NULL,
    name                VARCHAR(200) NOT NULL,
    consent_type        VARCHAR(30) NOT NULL,
    template_version    INTEGER NOT NULL DEFAULT 1,
    language            VARCHAR(10) NOT NULL DEFAULT 'en',
    title               VARCHAR(255) NOT NULL,
    body                TEXT NOT NULL,
    requires_witness    BOOLEAN NOT NULL DEFAULT FALSE,
    requires_signature  BOOLEAN NOT NULL DEFAULT TRUE,
    active              BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_consent_template_scope
    ON consents.consent_template (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), code, template_version, language);

CREATE TABLE IF NOT EXISTS consents.consent_history (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    consent_id      UUID NOT NULL,
    version_no      INTEGER NOT NULL,
    event_type      VARCHAR(30) NOT NULL,
    status          VARCHAR(20),
    language        VARCHAR(10),
    scope           TEXT,
    signature_hash  VARCHAR(128),
    witness_name    VARCHAR(255),
    note            VARCHAR(400),
    actor_id        UUID,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_consent_history_consent ON consents.consent_history (consent_id, version_no);

INSERT INTO consents.consent_template
    (hospital_id, code, name, consent_type, template_version, language, title, body, requires_witness, requires_signature)
SELECT NULL, v.code, v.name, v.consent_type, 1, v.language, v.title, v.body, v.requires_witness, TRUE
FROM (VALUES
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'en', 'Consent for surgical / invasive procedure',
     'I authorise the clinical team at this hospital to perform the procedure explained to me, including necessary anaesthesia and post-operative care. Risks, benefits and alternatives have been explained in a language I understand.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'hi', 'शल्य चिकित्सा / प्रक्रिया सहमति',
     'मैं इस अस्पताल की चिकित्सा टीम को समझाई गई प्रक्रिया, आवश्यक एनेस्थीसिया और उपचार-पश्चात देखभाल करने की अनुमति देता/देती हूँ। जोखिम, लाभ और विकल्प मेरी समझी हुई भाषा में बताए गए हैं।', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'en', 'Consent for anaesthesia',
     'I consent to the administration of anaesthesia (general / regional / sedation) as assessed by the anaesthesiologist. I understand the associated risks and the monitoring plan.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'hi', 'एनेस्थीसिया सहमति',
     'मैं एनेस्थेसियोलॉजिस्ट द्वारा निर्धारित एनेस्थीसिया (जनरल / रीजनल / सेडेशन) के प्रशासन की सहमति देता/देती हूँ और संबंधित जोखिम तथा निगरानी योजना को समझता/समझती हूँ।', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'en', 'Consent for blood / blood component transfusion',
     'I consent to receive blood or blood components if clinically indicated. The transfusion risks, alternatives and the hospital transfusion protocol have been explained to me.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'hi', 'रक्त आधान सहमति',
     'नैदानिक आवश्यकता होने पर रक्त या रक्त घटक लेने की मैं सहमति देता/देती हूँ। आधान के जोखिम, विकल्प और अस्पताल की रक्त आधान नीति मुझे समझाई गई है।', TRUE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'en', 'Consent for telemedicine consultation',
     'I agree to a remote consultation by audio/video. I understand the limits of remote assessment, data sharing with the consulting clinician, and my right to seek in-person care.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'hi', 'टेलीमेडिसिन परामर्श सहमति',
     'मैं ऑडियो/वीडियो द्वारा दूरस्थ परामर्श के लिए सहमत हूँ। दूरस्थ मूल्यांकन की सीमाएँ, परामर्श चिकित्सक के साथ डेटा साझा करना और प्रत्यक्ष उपचार का मेरा अधिकार मैं समझता/समझती हूँ।', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'en', 'Consent for AI-assisted clinical support',
     'I understand that AI tools may assist the clinical team with triage, imaging review or risk alerts. AI output is advisory only; a qualified clinician remains responsible for my care and I may decline AI-assisted review.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'hi', 'एआई सहायित नैदानिक सहायता सहमति',
     'मैं समझता/समझती हूँ कि एआई उपकरण चिकित्सा टीम को ट्रायाज, इमेजिंग समीक्षा या जोखिम चेतावनी में सहायता कर सकते हैं। एआई परिणाम केवल सलाहकारी है; योग्य चिकित्सक ही मेरी देखभाल के लिए जिम्मेदार है और मैं एआई-सहायित समीक्षा अस्वीकार कर सकता/सकती हूँ।', FALSE)
) AS v(code, name, consent_type, language, title, body, requires_witness)
WHERE NOT EXISTS (
    SELECT 1 FROM consents.consent_template t
    WHERE t.hospital_id IS NULL AND t.code = v.code AND t.template_version = 1 AND t.language = v.language
);

-- ---------------------------------------------------------------------------
-- H1: DPDP Act 2023 operational workflow
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dpdp.notice (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    code            VARCHAR(60) NOT NULL,
    notice_version  INTEGER NOT NULL DEFAULT 1,
    title           VARCHAR(255) NOT NULL,
    purpose         VARCHAR(200) NOT NULL,
    language        VARCHAR(10) NOT NULL DEFAULT 'en',
    content         TEXT NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    effective_from  TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dpdp_notice_scope ON dpdp.notice (hospital_id, code, notice_version, language);

CREATE TABLE IF NOT EXISTS dpdp.notice_acknowledgement (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    notice_id        UUID NOT NULL,
    patient_id       UUID NOT NULL,
    channel          VARCHAR(30) NOT NULL DEFAULT 'in_person',
    acknowledged_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dpdp_notice_ack_patient ON dpdp.notice_acknowledgement (hospital_id, patient_id, acknowledged_at DESC);

ALTER TABLE dpdp.request
    ADD COLUMN IF NOT EXISTS due_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS resolution_note VARCHAR(600),
    ADD COLUMN IF NOT EXISTS details JSONB;

CREATE TABLE IF NOT EXISTS dpdp.breach_notification (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    reference_no            VARCHAR(60) NOT NULL,
    title                   VARCHAR(255) NOT NULL,
    description             TEXT,
    occurred_at             TIMESTAMPTZ,
    discovered_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    affected_count          INTEGER NOT NULL DEFAULT 0,
    severity                VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status                  VARCHAR(30) NOT NULL DEFAULT 'IDENTIFIED',
    notified_authority_at   TIMESTAMPTZ,
    notified_principals_at  TIMESTAMPTZ,
    remediation             VARCHAR(1000),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0,
    UNIQUE (hospital_id, reference_no)
);

CREATE TABLE IF NOT EXISTS dpdp.retention_rule (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    record_type       VARCHAR(120) NOT NULL,
    retention_months  INTEGER NOT NULL,
    legal_basis       VARCHAR(300),
    disposition       VARCHAR(200) NOT NULL DEFAULT 'ANONYMIZE',
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    notes             VARCHAR(600),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dpdp_retention_hospital ON dpdp.retention_rule (hospital_id, record_type);

CREATE TABLE IF NOT EXISTS dpdp.dpia (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    title               VARCHAR(255) NOT NULL,
    processing_purpose  VARCHAR(300) NOT NULL,
    data_categories     VARCHAR(400),
    risk_level          VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    mitigations         TEXT,
    owner               VARCHAR(160),
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    review_due_on       DATE,
    approved_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dpdp_dpia_hospital ON dpdp.dpia (hospital_id, status);

-- ---------------------------------------------------------------------------
-- H3: additional statutory registers
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS statutory.pcpndt_register (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    form_type           VARCHAR(30) NOT NULL DEFAULT 'FORM_F',
    registration_number VARCHAR(60) NOT NULL,
    patient_id          UUID,
    patient_name        VARCHAR(200),
    referring_doctor    VARCHAR(200),
    procedure_name      VARCHAR(200) NOT NULL,
    gestational_weeks   INTEGER,
    performed_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    declared_by         VARCHAR(200),
    notes               TEXT,
    created_by          UUID,
    updated_by          UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pcpndt_hospital ON statutory.pcpndt_register (hospital_id, performed_at DESC);

CREATE TABLE IF NOT EXISTS statutory.radiation_register (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    equipment_name      VARCHAR(200) NOT NULL,
    registration_number VARCHAR(80),
    modality            VARCHAR(60) NOT NULL DEFAULT 'XRAY',
    operator_name       VARCHAR(200),
    patient_id          UUID,
    exposure_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    dose_value          NUMERIC(12,3),
    dose_unit           VARCHAR(20) DEFAULT 'mGy',
    notes               TEXT,
    created_by          UUID,
    updated_by          UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_radiation_hospital ON statutory.radiation_register (hospital_id, exposure_date DESC);

CREATE TABLE IF NOT EXISTS statutory.clinical_establishment_register (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    register_type   VARCHAR(40) NOT NULL,
    title           VARCHAR(255) NOT NULL,
    reference_no    VARCHAR(120),
    authority       VARCHAR(200),
    entry_date      DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until     DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes           TEXT,
    created_by      UUID,
    updated_by      UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_clinical_est_hospital ON statutory.clinical_establishment_register (hospital_id, register_type);

CREATE TABLE IF NOT EXISTS statutory.ndps_register (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    drug_name         VARCHAR(200) NOT NULL,
    batch_number      VARCHAR(80),
    transaction_type  VARCHAR(20) NOT NULL DEFAULT 'RECEIPT',
    quantity_in       NUMERIC(12,3) NOT NULL DEFAULT 0,
    quantity_out      NUMERIC(12,3) NOT NULL DEFAULT 0,
    balance           NUMERIC(12,3) NOT NULL DEFAULT 0,
    patient_id        UUID,
    prescriber        VARCHAR(200),
    witness_name      VARCHAR(200),
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes             TEXT,
    created_by        UUID,
    updated_by        UUID,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ndps_hospital ON statutory.ndps_register (hospital_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS statutory.fire_safety_register (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    check_type      VARCHAR(40) NOT NULL DEFAULT 'INSPECTION',
    performed_on    DATE NOT NULL DEFAULT CURRENT_DATE,
    next_due_on     DATE,
    performed_by    VARCHAR(200),
    status          VARCHAR(20) NOT NULL DEFAULT 'COMPLIANT',
    observations    TEXT,
    notes           TEXT,
    created_by      UUID,
    updated_by      UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_fire_safety_hospital ON statutory.fire_safety_register (hospital_id, performed_on DESC);

CREATE TABLE IF NOT EXISTS statutory.organ_donation_register (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    donor_patient_id  UUID,
    donor_name        VARCHAR(200),
    recipient_ref     VARCHAR(200),
    organ             VARCHAR(80) NOT NULL,
    consent_ref       VARCHAR(120),
    authorized_by     VARCHAR(200),
    status            VARCHAR(30) NOT NULL DEFAULT 'PLEDGE',
    occurred_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes             TEXT,
    created_by        UUID,
    updated_by        UUID,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version           BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_organ_donation_hospital ON statutory.organ_donation_register (hospital_id, occurred_at DESC);

-- ---------------------------------------------------------------------------
-- H2 + E8: NABH readiness, SOP version control, trainings, clinical audits, CAPA actions, regulatory packs
-- ---------------------------------------------------------------------------
ALTER TABLE qms.capa
    ADD COLUMN IF NOT EXISTS verification_due_on DATE,
    ADD COLUMN IF NOT EXISTS effectiveness_check VARCHAR(600),
    ADD COLUMN IF NOT EXISTS verified_by UUID,
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS effectiveness_result VARCHAR(30);

CREATE TABLE IF NOT EXISTS qms.capa_action (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    capa_id       UUID NOT NULL,
    description   VARCHAR(600) NOT NULL,
    owner         VARCHAR(160),
    due_on        DATE,
    status        VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    completed_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_qms_capa_action_capa ON qms.capa_action (capa_id);

CREATE TABLE IF NOT EXISTS qms.nabh_indicator (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(60) NOT NULL,
    name        VARCHAR(255) NOT NULL,
    category    VARCHAR(80) NOT NULL,
    unit        VARCHAR(30) NOT NULL DEFAULT '%',
    target      NUMERIC(12,2) NOT NULL DEFAULT 0,
    frequency   VARCHAR(30) NOT NULL DEFAULT 'MONTHLY',
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0,
    UNIQUE (code)
);

INSERT INTO qms.nabh_indicator (code, name, category, unit, target, frequency)
SELECT v.code, v.name, v.category, v.unit, v.target, v.frequency
FROM (VALUES
    ('NABH-IPC-01', 'Hand hygiene compliance', 'Infection Control', '%', 90.0, 'MONTHLY'),
    ('NABH-IPC-02', 'CAUTI rate per 1000 catheter days', 'Infection Control', 'rate', 0.0, 'MONTHLY'),
    ('NABH-PS-01', 'Patient falls per 1000 patient days', 'Patient Safety', 'rate', 0.0, 'MONTHLY'),
    ('NABH-PS-02', 'Medication errors reported', 'Patient Safety', 'count', 0.0, 'MONTHLY'),
    ('NABH-CS-01', 'Consent completeness before procedure', 'Care Standards', '%', 100.0, 'MONTHLY'),
    ('NABH-CS-02', 'Critical result acknowledgement within SLA', 'Care Standards', '%', 95.0, 'MONTHLY'),
    ('NABH-QM-01', 'CAPA closure within due date', 'Quality Management', '%', 90.0, 'QUARTERLY'),
    ('NABH-QM-02', 'Staff trained on patient safety', 'Quality Management', '%', 95.0, 'QUARTERLY')
) AS v(code, name, category, unit, target, frequency)
WHERE NOT EXISTS (SELECT 1 FROM qms.nabh_indicator n WHERE n.code = v.code);

CREATE TABLE IF NOT EXISTS qms.audit_template (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID,
    code         VARCHAR(60) NOT NULL,
    name         VARCHAR(255) NOT NULL,
    standard     VARCHAR(60) NOT NULL DEFAULT 'NABH',
    template_version INTEGER NOT NULL DEFAULT 1,
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_audit_template_scope
    ON qms.audit_template (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), code, template_version);

CREATE TABLE IF NOT EXISTS qms.audit_template_item (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    template_id  UUID NOT NULL,
    section      VARCHAR(120),
    item         VARCHAR(400) NOT NULL,
    weight       INTEGER NOT NULL DEFAULT 1,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_audit_template_item ON qms.audit_template_item (template_id);

INSERT INTO qms.audit_template (hospital_id, code, name, standard, template_version)
SELECT NULL, 'NABH-MOCK-STD', 'NABH mock audit checklist (core)', 'NABH', 1
WHERE NOT EXISTS (SELECT 1 FROM qms.audit_template t WHERE t.hospital_id IS NULL AND t.code = 'NABH-MOCK-STD' AND t.template_version = 1);

INSERT INTO qms.audit_template_item (template_id, section, item, weight)
SELECT t.id, v.section, v.item, 1
FROM qms.audit_template t
CROSS JOIN (VALUES
    ('Patient Rights', 'Consent obtained and documented before procedure'),
    ('Patient Rights', 'Patient and family informed of care plan and rights'),
    ('Care Standards', 'Clinical protocols and SOPs accessible at point of care'),
    ('Care Standards', 'Critical results communicated and acknowledged within SLA'),
    ('Medication Safety', 'High-alert medications double-checked and labelled'),
    ('Infection Control', 'Hand hygiene compliance observed and recorded'),
    ('Infection Control', 'Bio-medical waste segregated and manifests retained'),
    ('Quality Management', 'Incidents reported, investigated and CAPA closed'),
    ('Facility Safety', 'Fire safety inspection and drill records up to date'),
    ('Documentation', 'SOPs reviewed, version-controlled and training recorded')
) AS v(section, item)
WHERE t.hospital_id IS NULL AND t.code = 'NABH-MOCK-STD' AND t.template_version = 1
  AND NOT EXISTS (
      SELECT 1 FROM qms.audit_template_item i WHERE i.template_id = t.id AND i.item = v.item
  );

CREATE TABLE IF NOT EXISTS qms.mock_audit (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    template_id   UUID,
    title         VARCHAR(255) NOT NULL,
    standard      VARCHAR(60) NOT NULL DEFAULT 'NABH',
    scheduled_on  DATE NOT NULL DEFAULT CURRENT_DATE,
    status        VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    score         INTEGER,
    max_score     INTEGER,
    findings      TEXT,
    completed_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_mock_audit_hospital ON qms.mock_audit (hospital_id, scheduled_on DESC);

CREATE TABLE IF NOT EXISTS qms.mock_audit_item (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    mock_audit_id  UUID NOT NULL,
    item           VARCHAR(400) NOT NULL,
    section        VARCHAR(120),
    compliant      BOOLEAN,
    score          INTEGER NOT NULL DEFAULT 0,
    finding        VARCHAR(800),
    action         VARCHAR(800),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_mock_audit_item ON qms.mock_audit_item (mock_audit_id);

CREATE TABLE IF NOT EXISTS qms.sop_document (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    code           VARCHAR(60) NOT NULL,
    title          VARCHAR(255) NOT NULL,
    category       VARCHAR(80),
    doc_version    INTEGER NOT NULL DEFAULT 1,
    status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    effective_on   DATE,
    review_due_on  DATE,
    owner          VARCHAR(160),
    body           TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_sop_hospital_code_version ON qms.sop_document (hospital_id, code, doc_version);
CREATE INDEX IF NOT EXISTS idx_sop_hospital ON qms.sop_document (hospital_id, status);

CREATE TABLE IF NOT EXISTS qms.training_record (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    staff_user_id UUID,
    staff_name    VARCHAR(200) NOT NULL,
    topic         VARCHAR(255) NOT NULL,
    training_type VARCHAR(60) NOT NULL DEFAULT 'INDUCTION',
    completed_on  DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until   DATE,
    score         NUMERIC(5,2),
    trainer       VARCHAR(200),
    status        VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_training_hospital ON qms.training_record (hospital_id, completed_on DESC);

CREATE TABLE IF NOT EXISTS qms.clinical_audit (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    title            VARCHAR(255) NOT NULL,
    audit_type       VARCHAR(30) NOT NULL DEFAULT 'CLINICAL',
    department       VARCHAR(160),
    period           VARCHAR(30),
    cases_reviewed   INTEGER NOT NULL DEFAULT 0,
    cases_compliant  INTEGER NOT NULL DEFAULT 0,
    findings         TEXT,
    recommendations  TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reviewed_on      DATE NOT NULL DEFAULT CURRENT_DATE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_clinical_audit_hospital ON qms.clinical_audit (hospital_id, reviewed_on DESC);

CREATE TABLE IF NOT EXISTS qms.regulatory_pack (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    pack_type       VARCHAR(60) NOT NULL,
    title           VARCHAR(255) NOT NULL,
    period_from     DATE,
    period_to       DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    content         JSONB NOT NULL,
    generated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    submitted_at    TIMESTAMPTZ,
    reference_no    VARCHAR(120),
    notes           VARCHAR(600),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_regulatory_pack_hospital ON qms.regulatory_pack (hospital_id, pack_type, generated_at DESC);

-- ---------------------------------------------------------------------------
-- Permissions + role grants
-- ---------------------------------------------------------------------------
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'consent', 'manage', 'template', 'Manage consent templates and versions'),
    (gen_random_uuid(), 'dpdp', 'read', 'dpdp', 'Read DPDP notices, rights requests, breaches, retention rules and DPIAs'),
    (gen_random_uuid(), 'dpdp', 'manage', 'dpdp', 'Manage DPDP notices, rights requests, breaches, retention rules and DPIAs')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role (name, display_name, description, is_system)
VALUES
    ('DPO', 'Data Protection Officer', 'DPDP Act 2023 notices, data-principal rights, breaches, retention and DPIA register', TRUE),
    ('NABH_COORDINATOR', 'NABH Coordinator', 'NABH readiness, mock audits, SOP control, training and clinical audit summaries', TRUE)
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'consent:manage:template'),
        ('HOSPITAL_ADMIN', 'consent:manage:template'),
        ('DOCTOR', 'consent:manage:template'),
        ('NURSE', 'consent:manage:template'),
        ('GROUP_ADMIN', 'consent:manage:template'),
        ('HOSPITAL_ADMIN', 'consent:manage:consent'),
        ('RECEPTIONIST', 'consent:manage:consent'),
        ('SYSTEM_ADMIN', 'dpdp:read:dpdp'),
        ('SYSTEM_ADMIN', 'dpdp:manage:dpdp'),
        ('HOSPITAL_ADMIN', 'dpdp:read:dpdp'),
        ('HOSPITAL_ADMIN', 'dpdp:manage:dpdp'),
        ('QMS_OFFICER', 'dpdp:read:dpdp'),
        ('QMS_OFFICER', 'dpdp:manage:dpdp'),
        ('CMO', 'dpdp:read:dpdp'),
        ('DPO', 'dpdp:read:dpdp'),
        ('DPO', 'dpdp:manage:dpdp'),
        ('DPO', 'qms:read:qms'),
        ('DPO', 'qms:write:qms'),
        ('NABH_COORDINATOR', 'qms:read:qms'),
        ('NABH_COORDINATOR', 'qms:write:qms'),
        ('NABH_COORDINATOR', 'dpdp:read:dpdp'),
        ('QMS_OFFICER', 'consent:manage:consent'),
        ('HOSPITAL_ADMIN', 'qms:read:qms'),
        ('HOSPITAL_ADMIN', 'qms:write:qms')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
