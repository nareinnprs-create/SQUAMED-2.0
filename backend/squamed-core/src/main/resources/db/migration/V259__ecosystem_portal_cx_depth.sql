-- V259: interop terminology/HIE, patient portal family/reminders/feedback/loyalty,
-- omnichannel contact centre (IVR, omnichannel inbox, call log, campaigns).
-- Additive only; every statement is idempotent. Rollback note: drop the new tables/columns.

-- ---------------------------------------------------------------------------
-- Interop: terminology services, HIE exchange records
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS interop.terminology_concept (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    system      VARCHAR(30) NOT NULL,
    code        VARCHAR(60) NOT NULL,
    display     VARCHAR(300) NOT NULL,
    description VARCHAR(1000),
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_terminology_system_code
    ON interop.terminology_concept (system, code);
CREATE INDEX IF NOT EXISTS idx_terminology_display
    ON interop.terminology_concept (lower(display));

INSERT INTO interop.terminology_concept (system, code, display, description)
VALUES
    ('SNOMED-CT', '38341003', 'Hypertensive disorder', 'High blood pressure disorder'),
    ('SNOMED-CT', '73211009', 'Diabetes mellitus', 'Diabetes mellitus (disorder)'),
    ('SNOMED-CT', '195967001', 'Asthma', 'Asthma (disorder)'),
    ('SNOMED-CT', '13645005', 'Chronic obstructive lung disease', 'COPD'),
    ('SNOMED-CT', '22298006', 'Myocardial infarction', 'Heart attack'),
    ('SNOMED-CT', '230690007', 'Cerebrovascular accident', 'Stroke'),
    ('SNOMED-CT', '235595009', 'Gastroesophageal reflux disease', 'GERD'),
    ('SNOMED-CT', '10509002', 'Acute bronchitis', 'Acute bronchitis (disorder)'),
    ('SNOMED-CT', '40055000', 'Chronic sinusitis', 'Chronic sinusitis (disorder)'),
    ('SNOMED-CT', '36971009', 'Sinusitis', 'Sinusitis (disorder)'),
    ('LOINC', '2339-0', 'Glucose [Mass/volume] in Blood', 'Blood glucose'),
    ('LOINC', '2093-3', 'Cholesterol [Mass/volume] in Serum or Plasma', 'Total cholesterol'),
    ('LOINC', '718-7', 'Hemoglobin [Mass/volume] in Blood', 'Haemoglobin'),
    ('LOINC', '4548-4', 'Hemoglobin A1c/Hemoglobin.total in Blood', 'HbA1c'),
    ('LOINC', '2160-0', 'Creatinine [Mass/volume] in Serum or Plasma', 'Serum creatinine'),
    ('LOINC', '2823-3', 'Potassium [Moles/volume] in Serum or Plasma', 'Serum potassium'),
    ('LOINC', '2951-2', 'Sodium [Moles/volume] in Serum or Plasma', 'Serum sodium'),
    ('LOINC', '6690-2', 'Leukocytes [#/volume] in Blood by Automated count', 'WBC count'),
    ('LOINC', '777-3', 'Platelets [#/volume] in Blood by Automated count', 'Platelet count'),
    ('LOINC', '1742-6', 'Alanine aminotransferase [Enzymatic activity/volume] in Serum or Plasma', 'ALT'),
    ('ICD-10', 'I10', 'Essential (primary) hypertension', 'ICD-10-CM I10'),
    ('ICD-10', 'E11.9', 'Type 2 diabetes mellitus without complications', 'ICD-10-CM E11.9'),
    ('ICD-10', 'J45.909', 'Unspecified asthma, uncomplicated', 'ICD-10-CM J45.909'),
    ('ICD-10', 'J44.9', 'Chronic obstructive pulmonary disease, unspecified', 'ICD-10-CM J44.9'),
    ('ICD-10', 'I21.9', 'Acute myocardial infarction, unspecified', 'ICD-10-CM I21.9'),
    ('ICD-10', 'I50.9', 'Heart failure, unspecified', 'ICD-10-CM I50.9'),
    ('ICD-10', 'N18.9', 'Chronic kidney disease, unspecified', 'ICD-10-CM N18.9'),
    ('ICD-10', 'K21.9', 'Gastro-esophageal reflux disease without esophagitis', 'ICD-10-CM K21.9'),
    ('ICD-10', 'M54.5', 'Low back pain', 'ICD-10-CM M54.5'),
    ('ICD-10', 'A09', 'Infectious gastroenteritis and colitis, unspecified', 'ICD-10-CM A09'),
    ('CPT', '99213', 'Office or other outpatient visit, established patient, low complexity', 'CPT 99213'),
    ('CPT', '99214', 'Office or other outpatient visit, established patient, moderate complexity', 'CPT 99214'),
    ('CPT', '99215', 'Office or other outpatient visit, established patient, high complexity', 'CPT 99215'),
    ('CPT', '80053', 'Comprehensive metabolic panel', 'CPT 80053'),
    ('CPT', '85025', 'Complete blood count with automated differential', 'CPT 85025'),
    ('CPT', '71046', 'Radiologic examination, chest, 2 views', 'CPT 71046'),
    ('CPT', '93000', 'Electrocardiogram, routine ECG with 12 leads', 'CPT 93000'),
    ('CPT', '36415', 'Collection of venous blood by venipuncture', 'CPT 36415'),
    ('CPT', '99395', 'Periodic preventive medicine review, established patient', 'CPT 99395'),
    ('CPT', '90471', 'Immunization administration', 'CPT 90471')
ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS interop.hie_exchange (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    direction       VARCHAR(20) NOT NULL DEFAULT 'OUTBOUND',
    exchange_type   VARCHAR(40) NOT NULL,
    peer            VARCHAR(200) NOT NULL,
    resource_type   VARCHAR(50),
    resource_id     UUID,
    status          VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    external_ref    VARCHAR(200),
    attempts        INTEGER NOT NULL DEFAULT 0,
    last_error      VARCHAR(1000),
    payload_summary VARCHAR(1000),
    sent_at         TIMESTAMPTZ,
    acknowledged_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_hie_exchange_hospital ON interop.hie_exchange (hospital_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_hie_exchange_patient ON interop.hie_exchange (patient_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- Portal: caregiver access, teleconsult requests, reminders, service requests, loyalty
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS portal.caregiver_access (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    patient_id       UUID NOT NULL,
    caregiver_user_id UUID,
    name             VARCHAR(200) NOT NULL,
    relation         VARCHAR(60) NOT NULL,
    phone            VARCHAR(30),
    email            VARCHAR(200),
    access_level     VARCHAR(20) NOT NULL DEFAULT 'VIEW',
    status           VARCHAR(20) NOT NULL DEFAULT 'INVITED',
    invite_code      VARCHAR(16) NOT NULL UNIQUE,
    invited_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at      TIMESTAMPTZ,
    revoked_at       TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_caregiver_access_patient ON portal.caregiver_access (patient_id, status);
CREATE INDEX IF NOT EXISTS idx_caregiver_access_user ON portal.caregiver_access (caregiver_user_id, status);

CREATE TABLE IF NOT EXISTS portal.teleconsult_request (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    preferred_at TIMESTAMPTZ,
    mode         VARCHAR(20) NOT NULL DEFAULT 'VIDEO',
    reason       VARCHAR(600) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    consult_id   UUID,
    notes        VARCHAR(1000),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_teleconsult_request_hospital ON portal.teleconsult_request (hospital_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_teleconsult_request_patient ON portal.teleconsult_request (patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS portal.reminder (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id  UUID NOT NULL,
    title       VARCHAR(200) NOT NULL,
    remind_at   TIMESTAMPTZ NOT NULL,
    channel     VARCHAR(20) NOT NULL DEFAULT 'in_app',
    category    VARCHAR(40) NOT NULL DEFAULT 'medication',
    status      VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    source      VARCHAR(40) NOT NULL DEFAULT 'patient',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_portal_reminder_patient ON portal.reminder (patient_id, remind_at);

CREATE TABLE IF NOT EXISTS portal.service_request (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id  UUID NOT NULL,
    patient_id   UUID NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    reference_id UUID,
    details      VARCHAR(1000),
    status       VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_portal_service_request_patient ON portal.service_request (patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS portal.loyalty_account (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id  UUID NOT NULL,
    points      INTEGER NOT NULL DEFAULT 0,
    tier        VARCHAR(20) NOT NULL DEFAULT 'BRONZE',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_loyalty_account_patient ON portal.loyalty_account (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS portal.loyalty_ledger (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID NOT NULL,
    patient_id     UUID NOT NULL,
    points         INTEGER NOT NULL,
    reason         VARCHAR(200) NOT NULL,
    reference_type VARCHAR(40),
    reference_id   UUID,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_loyalty_ledger_patient ON portal.loyalty_ledger (patient_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- Contact centre: IVR flows, omnichannel inbox, call metadata, campaigns
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cx.ivr_flow (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    name                VARCHAR(160) NOT NULL,
    description         VARCHAR(400),
    greeting            VARCHAR(600) NOT NULL,
    menu                JSONB NOT NULL DEFAULT '[]'::jsonb,
    after_hours_message VARCHAR(600),
    enabled             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ivr_flow_hospital ON cx.ivr_flow (hospital_id, enabled);

CREATE TABLE IF NOT EXISTS cx.omnichannel_message (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    patient_id    UUID,
    channel       VARCHAR(20) NOT NULL,
    direction     VARCHAR(20) NOT NULL,
    thread_key    VARCHAR(120) NOT NULL,
    from_address  VARCHAR(200),
    to_address    VARCHAR(200),
    subject       VARCHAR(300),
    body          TEXT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    provider      VARCHAR(40),
    provider_ref  VARCHAR(255),
    error_message VARCHAR(1000),
    agent_id      UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_omnichannel_hospital ON cx.omnichannel_message (hospital_id, channel, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_omnichannel_thread ON cx.omnichannel_message (thread_key, created_at ASC);

ALTER TABLE cx.contact_interaction
    ADD COLUMN IF NOT EXISTS caller_number VARCHAR(40),
    ADD COLUMN IF NOT EXISTS queue_name VARCHAR(80),
    ADD COLUMN IF NOT EXISTS wait_seconds INTEGER,
    ADD COLUMN IF NOT EXISTS talk_seconds INTEGER,
    ADD COLUMN IF NOT EXISTS disposition VARCHAR(60),
    ADD COLUMN IF NOT EXISTS follow_up_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS recording_ref VARCHAR(200);

CREATE TABLE IF NOT EXISTS cx.campaign (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id   UUID NOT NULL,
    name          VARCHAR(160) NOT NULL,
    goal          VARCHAR(40) NOT NULL DEFAULT 'NO_SHOW_REDUCTION',
    channel       VARCHAR(20) NOT NULL DEFAULT 'sms',
    template_code VARCHAR(60) NOT NULL DEFAULT 'appointment_reminder',
    days_ahead    INTEGER NOT NULL DEFAULT 3,
    status        VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    sent_count    INTEGER NOT NULL DEFAULT 0,
    failed_count  INTEGER NOT NULL DEFAULT 0,
    last_run_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by    UUID,
    updated_by    UUID,
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_campaign_hospital ON cx.campaign (hospital_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- Notification templates for reminders and feedback
-- ---------------------------------------------------------------------------
INSERT INTO notifications.template (hospital_id, code, name, subject, body)
VALUES
    (NULL, 'appointment_reminder', 'Appointment reminder', 'Reminder: appointment on {{appointmentTime}}',
     'Dear {{patientName}}, this is a reminder for your appointment at {{hospitalName}} on {{appointmentTime}}. Please reply to reschedule if needed. Reference: {{appointmentId}}.'),
    (NULL, 'feedback_request', 'Patient feedback request', 'How was your visit?',
     'Dear {{patientName}}, thank you for visiting {{hospitalName}}. Please share your feedback so we can improve your care.'),
    (NULL, 'prescription_ready', 'Prescription ready', 'Your prescription is ready',
     'Dear {{patientName}}, your prescription from {{hospitalName}} is ready. Please collect it or use the patient portal for details.')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Permissions and demo role grants
-- ---------------------------------------------------------------------------
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'integration', 'read',  'terminology', 'Look up SNOMED/LOINC/ICD/CPT terminology concepts'),
    (gen_random_uuid(), 'integration', 'read',  'hie',         'Read HIE exchange records'),
    (gen_random_uuid(), 'integration', 'manage', 'hie',        'Create, dispatch and acknowledge HIE exchange records'),
    (gen_random_uuid(), 'integration', 'read',  'reliability', 'View event outbox, webhook retries and DLQ'),
    (gen_random_uuid(), 'integration', 'manage', 'reliability', 'Replay event outbox and DLQ items')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'integration' AND p.action = 'read' AND p.resource IN ('terminology', 'hie', 'reliability')
WHERE r.name IN (
    'SYSTEM_ADMIN', 'HOSPITAL_ADMIN', 'CEO', 'CMO', 'COO', 'QMS_OFFICER',
    'DOCTOR', 'NURSE', 'PHARMACIST', 'PATHOLOGIST', 'LAB_TECHNICIAN',
    'RADIOLOGIST', 'MEDICAL_CODER', 'CONTACT_CENTRE_AGENT',
    'PATIENT_EXPERIENCE_OFFICER', 'RECEPTIONIST', 'BILLING_STAFF'
)
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'integration' AND p.action = 'manage' AND p.resource IN ('hie', 'reliability')
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

-- Ensure hospital admins can operate the existing integrations console too.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'integration' AND p.action IN ('read', 'manage') AND p.resource = 'integration'
WHERE r.name IN ('HOSPITAL_ADMIN', 'SYSTEM_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'integration' AND p.action = 'export' AND p.resource = 'fhir'
WHERE r.name = 'HOSPITAL_ADMIN'
ON CONFLICT DO NOTHING;
