-- V203: radiology depth (report templates, PACS link, scheduling, critical-finding ack trail).
-- Rollback note: additive only - drop radiology.critical_finding_ack, radiology.report_template,
-- the added radiology.study/rad_order columns to revert.

ALTER TABLE radiology.study
    ADD COLUMN IF NOT EXISTS pacs_url VARCHAR(500);

ALTER TABLE radiology.rad_order
    ADD COLUMN IF NOT EXISTS scheduled_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS radiology.report_template (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id          UUID,
    code                 VARCHAR(40) NOT NULL,
    name                 VARCHAR(120) NOT NULL,
    modality             VARCHAR(16),
    body_part            VARCHAR(80),
    findings_template    TEXT NOT NULL DEFAULT '',
    impression_template  TEXT NOT NULL DEFAULT '',
    default_icd_codes    VARCHAR(200),
    default_snomed_codes VARCHAR(200),
    is_active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_by           UUID,
    version              BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rad_report_template_hospital ON radiology.report_template (hospital_id, is_active);

CREATE TABLE IF NOT EXISTS radiology.critical_finding_ack (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    critical_finding_id UUID NOT NULL REFERENCES radiology.critical_finding(id) ON DELETE CASCADE,
    actor_id            UUID,
    note                VARCHAR(400),
    occurred_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rad_critical_ack_finding ON radiology.critical_finding_ack (critical_finding_id, occurred_at);

INSERT INTO radiology.report_template
    (hospital_id, code, name, modality, body_part, findings_template, impression_template, default_icd_codes, default_snomed_codes, is_active)
SELECT NULL, t.code, t.name, t.modality, t.body_part, t.findings, t.impression, t.icd, t.snomed, TRUE
FROM (
    VALUES
        ('CT-CHEST', 'CT Chest', 'CT', 'CHEST',
         'Lungs are clear. No pulmonary embolism, pleural effusion or pneumothorax. Mediastinal structures are unremarkable.',
         'No acute cardiopulmonary abnormality.', 'R05', NULL),
        ('XR-CHEST', 'Chest X-ray', 'XR', 'CHEST',
         'Lung fields are clear. Cardiothoracic ratio is within normal limits. No pleural effusion or pneumothorax.',
         'Normal chest radiograph.', NULL, NULL),
        ('CT-HEAD', 'CT Head', 'CT', 'HEAD',
         'No acute intracranial haemorrhage, mass effect or midline shift. Grey-white matter differentiation is preserved.',
         'No acute intracranial abnormality.', NULL, NULL),
        ('US-ABDOMEN', 'Ultrasound Abdomen', 'US', 'ABDOMEN',
         'Liver, gallbladder, pancreas, spleen, kidneys and bladder appear normal in size and echotexture. No free fluid.',
         'Normal abdominal ultrasound.', NULL, NULL),
        ('MRI-BRAIN', 'MRI Brain', 'MRI', 'BRAIN',
         'No acute infarction, haemorrhage or mass lesion. Ventricles and sulci are normal for age.',
         'Normal MRI brain.', NULL, NULL)
) AS t(code, name, modality, body_part, findings, impression, icd, snomed)
WHERE NOT EXISTS (
    SELECT 1 FROM radiology.report_template r WHERE r.hospital_id IS NULL AND r.code = t.code
);
