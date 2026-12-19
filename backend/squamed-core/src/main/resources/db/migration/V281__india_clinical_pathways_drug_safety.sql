-- V281: Indian hospital clinical audit - India pathways/order sets, drug safety depth,
-- death summary, age estimation, DAMA/LAMA consent, referral packet and outcome registry schema.
-- Additive and idempotent. Rollback note: drop the new tables/columns and delete the new permissions/grants.

-- ---------------------------------------------------------------------------
-- Permissions and role grants
-- ---------------------------------------------------------------------------
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('clinicalsafety', 'read', 'registry', 'Read clinical outcome registries and NABH indicators'),
    ('clinicalsafety', 'write', 'registry', 'Record clinical outcome registry events'),
    ('medsafety', 'read', 'formulary', 'Search the Indian brand/generic drug formulary')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clinicalsafety:read:registry'),
        ('SYSTEM_ADMIN', 'clinicalsafety:write:registry'),
        ('SYSTEM_ADMIN', 'medsafety:read:formulary'),
        ('HOSPITAL_ADMIN', 'clinicalsafety:read:registry'),
        ('HOSPITAL_ADMIN', 'clinicalsafety:write:registry'),
        ('HOSPITAL_ADMIN', 'medsafety:read:formulary'),
        ('DEPARTMENT_ADMIN', 'clinicalsafety:read:registry'),
        ('DEPARTMENT_ADMIN', 'clinicalsafety:write:registry'),
        ('DEPARTMENT_ADMIN', 'medsafety:read:formulary'),
        ('DOCTOR', 'clinicalsafety:read:registry'),
        ('DOCTOR', 'clinicalsafety:write:registry'),
        ('DOCTOR', 'medsafety:read:formulary'),
        ('SURGEON', 'clinicalsafety:read:registry'),
        ('SURGEON', 'clinicalsafety:write:registry'),
        ('SURGEON', 'medsafety:read:formulary'),
        ('ANAESTHESIOLOGIST', 'clinicalsafety:read:registry'),
        ('ANAESTHESIOLOGIST', 'clinicalsafety:write:registry'),
        ('ANAESTHESIOLOGIST', 'medsafety:read:formulary'),
        ('NURSE', 'clinicalsafety:read:registry'),
        ('NURSE', 'clinicalsafety:write:registry'),
        ('NURSE', 'medsafety:read:formulary'),
        ('PHARMACIST', 'clinicalsafety:read:registry'),
        ('PHARMACIST', 'clinicalsafety:write:registry'),
        ('PHARMACIST', 'medsafety:read:formulary'),
        ('QMS_OFFICER', 'clinicalsafety:read:registry'),
        ('QMS_OFFICER', 'clinicalsafety:write:registry'),
        ('QMS_OFFICER', 'medsafety:read:formulary'),
        ('CMO', 'clinicalsafety:read:registry'),
        ('CMO', 'clinicalsafety:write:registry'),
        ('CMO', 'medsafety:read:formulary'),
        ('READ_ONLY_VIEWER', 'clinicalsafety:read:registry'),
        ('READ_ONLY_VIEWER', 'medsafety:read:formulary')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Prescription print + drug safety columns
-- ---------------------------------------------------------------------------
ALTER TABLE clinical.prescription
    ADD COLUMN IF NOT EXISTS generic_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS brand_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS schedule_class VARCHAR(10),
    ADD COLUMN IF NOT EXISTS indication VARCHAR(400),
    ADD COLUMN IF NOT EXISTS duration_days INTEGER,
    ADD COLUMN IF NOT EXISTS high_alert BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS chemo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS second_checker_id UUID,
    ADD COLUMN IF NOT EXISTS second_checked_at TIMESTAMPTZ;

ALTER TABLE clinical.encounter
    ADD COLUMN IF NOT EXISTS follow_up_date DATE,
    ADD COLUMN IF NOT EXISTS follow_up_advice TEXT;

-- ---------------------------------------------------------------------------
-- India drug safety: alias table + wider override finding types
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS medication.drug_alias (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    drug_code   VARCHAR(50) NOT NULL,
    alias       VARCHAR(200) NOT NULL,
    alias_type  VARCHAR(20) NOT NULL DEFAULT 'BRAND',
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    note        VARCHAR(300),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_by  UUID,
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_drug_alias_code ON medication.drug_alias (drug_code);
CREATE INDEX IF NOT EXISTS idx_drug_alias_alias ON medication.drug_alias (LOWER(alias));

ALTER TABLE medication.safety_override DROP CONSTRAINT IF EXISTS safety_override_finding_type_check;
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_safety_override_finding_type') THEN
        ALTER TABLE medication.safety_override
            ADD CONSTRAINT ck_safety_override_finding_type
            CHECK (finding_type IN ('INTERACTION','ALLERGY','DUPLICATE','MAX_DOSE','RENAL','STEWARDSHIP','HIGH_ALERT','CHEMO'));
    END IF;
END $$;

-- ---------------------------------------------------------------------------
-- India clinical audit tables
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS clinical.age_estimation (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    patient_id          UUID NOT NULL,
    estimated_age_years INTEGER NOT NULL,
    estimated_dob       DATE,
    method              VARCHAR(60) NOT NULL,
    confidence          VARCHAR(20),
    notes               TEXT,
    recorded_by         UUID,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_age_estimation_patient ON clinical.age_estimation (patient_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS clinical.death_summary (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id              UUID NOT NULL,
    patient_id               UUID NOT NULL,
    encounter_id             UUID,
    admission_id             UUID,
    death_datetime           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    death_type               VARCHAR(40),
    immediate_cause          VARCHAR(400) NOT NULL,
    antecedent_cause         VARCHAR(400),
    underlying_cause         VARCHAR(400),
    duration_of_illness      VARCHAR(120),
    manner_of_death          VARCHAR(40),
    place_of_death           VARCHAR(80),
    mlc_number               VARCHAR(80),
    postmortem_required      BOOLEAN NOT NULL DEFAULT FALSE,
    informant_name           VARCHAR(160),
    informant_relation       VARCHAR(60),
    informant_phone          VARCHAR(30),
    body_handed_to           VARCHAR(160),
    declared_by_doctor_id    UUID,
    declared_by_doctor_name  VARCHAR(160),
    notes                    TEXT,
    status                   VARCHAR(20) NOT NULL DEFAULT 'draft',
    finalized_at             TIMESTAMPTZ,
    finalized_by             UUID,
    recorded_by              UUID,
    recorded_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by               UUID,
    updated_by               UUID,
    version                  BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_death_summary_patient ON clinical.death_summary (patient_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_death_summary_hospital ON clinical.death_summary (hospital_id, death_datetime DESC);

CREATE TABLE IF NOT EXISTS clinical.dama_consent (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id            UUID NOT NULL,
    patient_id             UUID NOT NULL,
    encounter_id           UUID,
    admission_id           UUID,
    consent_type           VARCHAR(20) NOT NULL DEFAULT 'DAMA',
    reason_category        VARCHAR(80),
    reason_detail          TEXT,
    risks_explained        TEXT NOT NULL,
    risks_acknowledged     BOOLEAN NOT NULL DEFAULT FALSE,
    understanding_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    capacity_assessed      BOOLEAN NOT NULL DEFAULT FALSE,
    consent_by             VARCHAR(30) NOT NULL,
    relative_name          VARCHAR(160),
    relative_relation      VARCHAR(60),
    relative_phone         VARCHAR(30),
    witness_name           VARCHAR(160),
    doctor_id              UUID,
    doctor_name            VARCHAR(160),
    notes                  TEXT,
    signed_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    recorded_by            UUID,
    recorded_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by             UUID,
    updated_by             UUID,
    version                BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_dama_consent_patient ON clinical.dama_consent (patient_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS clinical.referral_packet (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id                 UUID NOT NULL,
    referral_id                 UUID,
    encounter_id                UUID NOT NULL,
    patient_id                  UUID NOT NULL,
    target_facility             VARCHAR(200) NOT NULL,
    referral_level              VARCHAR(40),
    reason_for_referral         TEXT NOT NULL,
    diagnosis_summary           TEXT,
    vitals_snapshot_json        TEXT,
    investigations_summary      TEXT,
    treatment_given             TEXT,
    medications_json            TEXT,
    allergies                   VARCHAR(800),
    pregnancy_status            VARCHAR(80),
    consent_obtained            BOOLEAN NOT NULL DEFAULT FALSE,
    transport_mode              VARCHAR(80),
    escort_details              VARCHAR(300),
    receiving_facility_contact  VARCHAR(200),
    referring_doctor_id         UUID,
    referring_doctor_name       VARCHAR(160),
    referring_doctor_registration VARCHAR(60),
    packet_status               VARCHAR(20) NOT NULL DEFAULT 'draft',
    sent_at                     TIMESTAMPTZ,
    notes                       TEXT,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  UUID,
    updated_by                  UUID,
    version                     BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_referral_packet_encounter ON clinical.referral_packet (encounter_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_referral_packet_patient ON clinical.referral_packet (patient_id, created_at DESC);

CREATE TABLE IF NOT EXISTS clinical.outcome_registry_event (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id             UUID NOT NULL,
    patient_id              UUID NOT NULL,
    encounter_id            UUID,
    admission_id            UUID,
    event_type              VARCHAR(40) NOT NULL,
    event_date              DATE NOT NULL DEFAULT CURRENT_DATE,
    category                VARCHAR(80),
    severity                VARCHAR(40),
    outcome                 VARCHAR(80),
    readmission_within_days INTEGER,
    ssi_grade               VARCHAR(20),
    reaction_type           VARCHAR(80),
    related_id              UUID,
    details_json            TEXT,
    reported_by             UUID,
    reported_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes                   TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by              UUID,
    updated_by              UUID,
    version                 BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_outcome_event_hospital ON clinical.outcome_registry_event (hospital_id, event_type, event_date DESC);
CREATE INDEX IF NOT EXISTS idx_outcome_event_patient ON clinical.outcome_registry_event (patient_id, event_date DESC);

CREATE TABLE IF NOT EXISTS clinical.nabh_indicator (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code              VARCHAR(60) NOT NULL UNIQUE,
    name              VARCHAR(200) NOT NULL,
    description       VARCHAR(800),
    target_percent    DOUBLE PRECISION,
    numerator_label   VARCHAR(160),
    denominator_label VARCHAR(160),
    sort_order        INTEGER NOT NULL DEFAULT 0,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

-- ---------------------------------------------------------------------------
-- Drug safety seeds: interactions, dose rules, allergen class map, Indian aliases
-- ---------------------------------------------------------------------------
WITH rules(a, b, sev, conf, src, descr) AS (
    VALUES
        ('WARFARIN', 'ASPIRIN', 'BLOCK', 0.95, 'DATASET', 'Warfarin + aspirin: major bleeding risk; avoid unless mechanical valve with specialist advice'),
        ('WARFARIN', 'ASPIRIN', 'BLOCK', 0.92, 'RULE', 'Anticoagulant + antiplatelet bleeding rule'),
        ('WARFARIN', 'IBUPROFEN', 'BLOCK', 0.94, 'DATASET', 'Warfarin + NSAID: GI and major bleeding risk'),
        ('WARFARIN', 'IBUPROFEN', 'BLOCK', 0.91, 'RULE', 'Anticoagulant + NSAID bleeding rule'),
        ('WARFARIN', 'METRONIDAZOLE', 'BLOCK', 0.93, 'DATASET', 'Metronidazole inhibits warfarin metabolism: INR rise and bleeding risk'),
        ('WARFARIN', 'FLUCONAZOLE', 'BLOCK', 0.92, 'DATASET', 'Fluconazole inhibits warfarin metabolism: INR rise'),
        ('WARFARIN', 'CIPROFLOXACIN', 'WARN', 0.9, 'RULE', 'Fluoroquinolone may potentiate warfarin: monitor INR'),
        ('ASPIRIN', 'IBUPROFEN', 'WARN', 0.85, 'DATASET', 'Ibuprofen blunts antiplatelet effect and increases GI bleeding'),
        ('ASPIRIN', 'CLOPIDOGREL', 'WARN', 0.9, 'DATASET', 'Dual antiplatelet therapy: bleeding risk; confirm indication'),
        ('METHOTREXATE', 'IBUPROFEN', 'BLOCK', 0.95, 'DATASET', 'NSAID reduces methotrexate clearance: severe marrow and renal toxicity'),
        ('METHOTREXATE', 'COTRIMOXAZOLE', 'BLOCK', 0.93, 'DATASET', 'Trimethoprim + methotrexate: additive antifolate marrow toxicity'),
        ('SIMVASTATIN', 'CLARITHROMYCIN', 'BLOCK', 0.93, 'DATASET', 'Clarithromycin inhibits CYP3A4: statin myopathy/rhabdomyolysis risk'),
        ('SIMVASTATIN', 'AZITHROMYCIN', 'WARN', 0.8, 'RULE', 'Macrolide + simvastatin: monitor for myopathy'),
        ('ATORVASTATIN', 'CLARITHROMYCIN', 'WARN', 0.85, 'RULE', 'Clarithromycin raises atorvastatin exposure: myopathy risk'),
        ('SPIRONOLACTONE', 'RAMIPRIL', 'WARN', 0.9, 'DATASET', 'ACE inhibitor + potassium-sparing diuretic: hyperkalaemia risk'),
        ('RAMIPRIL', 'IBUPROFEN', 'WARN', 0.88, 'RULE', 'ACE inhibitor + NSAID: AKI and hyperkalaemia risk'),
        ('AMIKACIN', 'FUROSEMIDE', 'WARN', 0.9, 'DATASET', 'Aminoglycoside + loop diuretic: oto/nephrotoxicity'),
        ('GENTAMICIN', 'FUROSEMIDE', 'WARN', 0.9, 'DATASET', 'Aminoglycoside + loop diuretic: oto/nephrotoxicity'),
        ('CISPLATIN', 'AMIKACIN', 'BLOCK', 0.94, 'DATASET', 'Cisplatin + aminoglycoside: additive nephro and ototoxicity'),
        ('DIGOXIN', 'AMIODARONE', 'BLOCK', 0.93, 'DATASET', 'Amiodarone raises digoxin levels: toxicity risk; halve digoxin dose'),
        ('DIGOXIN', 'VERAPAMIL', 'WARN', 0.9, 'RULE', 'Verapamil raises digoxin levels: monitor'),
        ('AMIODARONE', 'AZITHROMYCIN', 'BLOCK', 0.9, 'DATASET', 'QT prolongation risk: amiodarone + macrolide'),
        ('AMIODARONE', 'LEVOFLOXACIN', 'BLOCK', 0.9, 'DATASET', 'QT prolongation risk: amiodarone + fluoroquinolone'),
        ('AMIODARONE', 'HALOPERIDOL', 'BLOCK', 0.9, 'DATASET', 'QT prolongation risk: amiodarone + haloperidol'),
        ('CIPROFLOXACIN', 'THEOPHYLLINE', 'WARN', 0.9, 'RULE', 'Ciprofloxacin raises theophylline levels: toxicity risk'),
        ('ISONIAZID', 'RIFAMPICIN', 'WARN', 0.9, 'DATASET', 'NTEP HR combination: monitor liver function and hepatitis symptoms'),
        ('PYRAZINAMIDE', 'RIFAMPICIN', 'WARN', 0.88, 'RULE', 'NTEP combination: hepatotoxicity monitoring required'),
        ('CLOPIDOGREL', 'OMEPRAZOLE', 'WARN', 0.85, 'DATASET', 'Omeprazole may reduce clopidogrel activation; prefer pantoprazole'),
        ('ONDANSETRON', 'HALOPERIDOL', 'WARN', 0.85, 'RULE', 'Additive QT prolongation risk'),
        ('LINEZOLID', 'FLUOXETINE', 'WARN', 0.85, 'RULE', 'Serotonin syndrome risk with linezolid + SSRI')
)
INSERT INTO medication.interaction_rule (drug_a_code, drug_b_code, severity, confidence, source, description, is_active)
SELECT r.a, r.b, r.sev, r.conf, r.src, r.descr, TRUE
FROM rules r
WHERE NOT EXISTS (
    SELECT 1 FROM medication.interaction_rule x
    WHERE x.drug_a_code = r.a AND x.drug_b_code = r.b AND x.source = r.src
);

WITH dose(code, per_kg, adult_max, renal, egfr, note) AS (
    VALUES
        ('PARACETAMOL', 60.0, 4000.0, FALSE, NULL::DOUBLE PRECISION, 'Max 4 g/day adult; 60 mg/kg/day paediatric divided doses'),
        ('ACETAMINOPHEN', 60.0, 4000.0, FALSE, NULL, 'Max 4 g/day adult'),
        ('IBUPROFEN', 30.0, 2400.0, TRUE, 30.0, 'Avoid in renal impairment and dengue'),
        ('AMOXICILLIN', 50.0, 3000.0, TRUE, 30.0, 'Renal adjustment below eGFR 30'),
        ('AMOXICILLIN CLAVULANATE', 50.0, 3000.0, TRUE, 30.0, 'Use amoxicillin component for dosing'),
        ('AZITHROMYCIN', 10.0, 500.0, FALSE, NULL, 'Max 500 mg/day; 5 day course'),
        ('CEFTRIAXONE', 100.0, 4000.0, FALSE, NULL, 'Max 4 g/day'),
        ('CEFIXIME', 8.0, 400.0, FALSE, NULL, 'Max 400 mg/day'),
        ('METFORMIN', NULL, 2000.0, TRUE, 45.0, 'Avoid if eGFR < 30; reduce if eGFR 30-45'),
        ('INSULIN', NULL, NULL, TRUE, 60.0, 'High alert: weight-based and renal dose individualisation'),
        ('WARFARIN', NULL, 10.0, FALSE, NULL, 'High alert: INR-guided dosing'),
        ('DIGOXIN', NULL, 0.5, TRUE, 60.0, 'High alert: renal clearance; narrow therapeutic index'),
        ('VANCOMYCIN', 60.0, 4000.0, TRUE, 60.0, 'Restricted antibiotic; therapeutic drug monitoring'),
        ('GENTAMICIN', 7.5, 480.0, TRUE, 60.0, 'Once daily weight-based; renal and ototoxicity monitoring'),
        ('AMIKACIN', 20.0, 1500.0, TRUE, 60.0, 'Once daily weight-based; renal and ototoxicity monitoring'),
        ('METHOTREXATE', 10.0, 30.0, TRUE, 60.0, 'High alert / chemo: weekly dosing; folate rescue; renal adjustment'),
        ('CISPLATIN', NULL, 100.0, TRUE, 60.0, 'Chemo double-check; renal and ototoxicity monitoring'),
        ('CARBOPLATIN', NULL, NULL, TRUE, 60.0, 'Chemo double-check; Calvert dosing'),
        ('LEVOFLOXACIN', 20.0, 750.0, TRUE, 50.0, 'Renal adjustment below eGFR 50'),
        ('CIPROFLOXACIN', 30.0, 1500.0, TRUE, 30.0, 'Renal adjustment below eGFR 30'),
        ('METRONIDAZOLE', 30.0, 2000.0, FALSE, NULL, 'Max 2 g/day'),
        ('DOXYCYCLINE', 4.4, 200.0, FALSE, NULL, 'Max 200 mg/day'),
        ('ISONIAZID', 10.0, 300.0, FALSE, NULL, 'NTEP weight-band dosing; pyridoxine cover'),
        ('RIFAMPICIN', 10.0, 600.0, FALSE, NULL, 'NTEP weight-band dosing'),
        ('PYRAZINAMIDE', 30.0, 2000.0, FALSE, NULL, 'NTEP weight-band dosing; monitor LFT'),
        ('ETHAMBUTOL', 15.0, 1200.0, TRUE, 30.0, 'NTEP weight-band dosing; visual acuity monitoring'),
        ('FERROUS SULFATE', 6.0, 200.0, FALSE, NULL, 'Elemental iron 3-6 mg/kg/day for anaemia'),
        ('FOLIC ACID', 1.0, 5.0, FALSE, NULL, 'Max 5 mg/day'),
        ('AMLODIPINE', NULL, 10.0, FALSE, NULL, 'Max 10 mg/day'),
        ('TELMISARTAN', NULL, 80.0, TRUE, 30.0, 'Max 80 mg/day; monitor potassium and creatinine'),
        ('ATORVASTATIN', NULL, 80.0, FALSE, NULL, 'Max 80 mg/day'),
        ('SIMVASTATIN', NULL, 80.0, TRUE, 30.0, 'Max 80 mg/day; myopathy risk'),
        ('SPIRONOLACTONE', NULL, 100.0, TRUE, 30.0, 'Hyperkalaemia risk in renal impairment'),
        ('FUROSEMIDE', NULL, 600.0, TRUE, 30.0, 'Monitor electrolytes and renal function'),
        ('PREDNISOLONE', 2.0, 60.0, FALSE, NULL, 'Max 60 mg/day'),
        ('ONDANSETRON', 0.15, 16.0, FALSE, NULL, 'Max 16 mg/day; QT risk')
)
INSERT INTO medication.dose_rule (drug_code, max_daily_mg_per_kg, adult_max_daily_mg, renal_flag, renal_egfr_threshold, note, is_active)
SELECT d.code, d.per_kg, d.adult_max, d.renal, d.egfr, d.note, TRUE
FROM dose d
WHERE NOT EXISTS (SELECT 1 FROM medication.dose_rule x WHERE x.drug_code = d.code);

WITH maps(allergen, ingredient) AS (
    VALUES
        ('penicillin', 'amoxicillin'), ('penicillin', 'ampicillin'), ('penicillin', 'cloxacillin'),
        ('penicillin', 'benzylpenicillin'), ('penicillin', 'piperacillin'), ('penicillin', 'amoxicillinclavulanate'),
        ('amoxicillin', 'amoxicillin'), ('amoxicillin', 'amoxicillinclavulanate'), ('amoxicillin', 'ampicillin'),
        ('cephalosporin', 'cephalexin'), ('cephalosporin', 'cefazolin'), ('cephalosporin', 'cefuroxime'),
        ('cephalosporin', 'ceftriaxone'), ('cephalosporin', 'cefixime'), ('cephalosporin', 'cefpodoxime'),
        ('cephalosporin', 'cefepime'), ('cephalosporin', 'cefotaxime'),
        ('sulfa', 'cotrimoxazole'), ('sulfa', 'sulfamethoxazole'), ('sulfa', 'trimethoprim'),
        ('sulfonamide', 'cotrimoxazole'), ('sulfonamide', 'sulfamethoxazole'),
        ('nsaid', 'ibuprofen'), ('nsaid', 'diclofenac'), ('nsaid', 'naproxen'), ('nsaid', 'aceclofenac'),
        ('nsaid', 'mefenamic'), ('nsaid', 'ketorolac'), ('nsaid', 'indomethacin'),
        ('aspirin', 'ibuprofen'), ('aspirin', 'diclofenac'), ('aspirin', 'naproxen'),
        ('aminoglycoside', 'gentamicin'), ('aminoglycoside', 'amikacin'), ('aminoglycoside', 'tobramycin'),
        ('aminoglycoside', 'streptomycin'),
        ('fluoroquinolone', 'ciprofloxacin'), ('fluoroquinolone', 'levofloxacin'), ('fluoroquinolone', 'ofloxacin'),
        ('fluoroquinolone', 'moxifloxacin'), ('fluoroquinolone', 'norfloxacin'),
        ('macrolide', 'azithromycin'), ('macrolide', 'clarithromycin'), ('macrolide', 'erythromycin'),
        ('sulfonylurea', 'glimepiride'), ('sulfonylurea', 'glibenclamide'), ('sulfonylurea', 'gliclazide')
)
INSERT INTO medication.allergen_class_map (allergen_token, ingredient_token)
SELECT m.allergen, m.ingredient
FROM maps m
WHERE NOT EXISTS (
    SELECT 1 FROM medication.allergen_class_map x
    WHERE x.allergen_token = m.allergen AND x.ingredient_token = m.ingredient
);

WITH aliases(drug_code, alias, alias_type) AS (
    VALUES
        ('PARACETAMOL', 'Dolo 650', 'BRAND'), ('PARACETAMOL', 'Dolo', 'BRAND'), ('PARACETAMOL', 'Crocin', 'BRAND'),
        ('PARACETAMOL', 'Calpol', 'BRAND'), ('PARACETAMOL', 'Pacimol', 'BRAND'), ('PARACETAMOL', 'Paracip', 'BRAND'),
        ('AMOXICILLIN', 'Mox', 'BRAND'), ('AMOXICILLIN', 'Novamox', 'BRAND'), ('AMOXICILLIN', 'Moxikind', 'BRAND'),
        ('AMOXICILLIN CLAVULANATE', 'Augmentin', 'BRAND'), ('AMOXICILLIN CLAVULANATE', 'Moxikind-CV', 'BRAND'),
        ('AMOXICILLIN CLAVULANATE', 'Clavam', 'BRAND'),
        ('AZITHROMYCIN', 'Azee', 'BRAND'), ('AZITHROMYCIN', 'Azithral', 'BRAND'), ('AZITHROMYCIN', 'Zithrox', 'BRAND'),
        ('CEFTRIAXONE', 'Monocef', 'BRAND'), ('CEFTRIAXONE', 'Taxim', 'BRAND'), ('CEFTRIAXONE', 'Intacef', 'BRAND'),
        ('CEFIXIME', 'Taxim-O', 'BRAND'), ('CEFIXIME', 'Zifi', 'BRAND'),
        ('METFORMIN', 'Glycomet', 'BRAND'), ('METFORMIN', 'Glyciphage', 'BRAND'), ('METFORMIN', 'Obimet', 'BRAND'),
        ('GLIMEPIRIDE', 'Amaryl', 'BRAND'), ('GLIMEPIRIDE', 'Glimestar', 'BRAND'),
        ('AMLODIPINE', 'Amlong', 'BRAND'), ('AMLODIPINE', 'Amlokind', 'BRAND'), ('AMLODIPINE', 'Stamlo', 'BRAND'),
        ('TELMISARTAN', 'Telma', 'BRAND'), ('TELMISARTAN', 'Telmikind', 'BRAND'),
        ('ATORVASTATIN', 'Atorva', 'BRAND'), ('ATORVASTATIN', 'Storvas', 'BRAND'), ('ATORVASTATIN', 'Lipitor', 'BRAND'),
        ('PANTOPRAZOLE', 'Pantocid', 'BRAND'), ('PANTOPRAZOLE', 'Pan-40', 'BRAND'), ('PANTOPRAZOLE', 'Pantop', 'BRAND'),
        ('RANITIDINE', 'Rantac', 'BRAND'), ('RANITIDINE', 'Zinetac', 'BRAND'),
        ('ONDANSETRON', 'Emeset', 'BRAND'), ('ONDANSETRON', 'Vomikind', 'BRAND'), ('ONDANSETRON', 'Ondem', 'BRAND'),
        ('DICLOFENAC', 'Voveran', 'BRAND'), ('DICLOFENAC', 'Dynapar', 'BRAND'),
        ('ACECLOFENAC', 'Zerodol', 'BRAND'), ('ACECLOFENAC', 'Hifenac', 'BRAND'),
        ('IBUPROFEN', 'Brufen', 'BRAND'), ('IBUPROFEN', 'Ibugesic', 'BRAND'),
        ('PARACETAMOL', 'Combiflam', 'BRAND'),
        ('WARFARIN', 'Warf', 'BRAND'), ('WARFARIN', 'Uniwarfin', 'BRAND'),
        ('INSULIN', 'Human Actrapid', 'BRAND'), ('INSULIN', 'Lantus', 'BRAND'), ('INSULIN', 'Mixtard', 'BRAND'),
        ('INSULIN', 'Basalog', 'BRAND'), ('INSULIN', 'Novorapid', 'BRAND'),
        ('LEVOTHYROXINE', 'Thyronorm', 'BRAND'), ('LEVOTHYROXINE', 'Eltroxin', 'BRAND'),
        ('CIPROFLOXACIN', 'Ciplox', 'BRAND'), ('CIPROFLOXACIN', 'Cifran', 'BRAND'),
        ('LEVOFLOXACIN', 'Levoflox', 'BRAND'), ('LEVOFLOXACIN', 'Tavanic', 'BRAND'),
        ('METRONIDAZOLE', 'Flagyl', 'BRAND'), ('METRONIDAZOLE', 'Metrogyl', 'BRAND'),
        ('DOXYCYCLINE', 'Doxy-1', 'BRAND'), ('DOXYCYCLINE', 'Doxt', 'BRAND'),
        ('FERROUS SULFATE', 'Fefol', 'BRAND'), ('FERROUS SULFATE', 'Autrin', 'BRAND'),
        ('FOLIC ACID', 'Folvite', 'BRAND'), ('CALCIUM', 'Shelcal', 'BRAND'), ('CALCIUM', 'Calcirol', 'BRAND'),
        ('VITAMIN D', 'Calcirol', 'BRAND'),
        ('SPIRONOLACTONE', 'Aldactone', 'BRAND'), ('FUROSEMIDE', 'Lasix', 'BRAND'),
        ('RAMIPRIL', 'Cardace', 'BRAND'), ('RAMIPRIL', 'Hopace', 'BRAND'),
        ('LOSARTAN', 'Losar', 'BRAND'), ('LOSARTAN', 'Repace', 'BRAND'),
        ('CLOPIDOGREL', 'Clopilet', 'BRAND'), ('CLOPIDOGREL', 'Deplatt', 'BRAND'),
        ('ASPIRIN', 'Ecosprin', 'BRAND'), ('ASPIRIN', 'Disprin', 'BRAND'),
        ('ATORVASTATIN', 'Rosuvas', 'BRAND'), ('ROSUVASTATIN', 'Rosuvas', 'BRAND'),
        ('SALBUTAMOL', 'Asthalin', 'BRAND'), ('BUDESONIDE', 'Budecort', 'BRAND'),
        ('MONTELUKAST', 'Montair', 'BRAND'), ('CETIRIZINE', 'Alerid', 'BRAND'), ('CETIRIZINE', 'Cetzine', 'BRAND'),
        ('AMOXICILLIN', 'Amoxil', 'BRAND'),
        ('CEFTRIAXONE', 'Ceftriaxone', 'GENERIC'),
        ('PARACETAMOL', 'Acetaminophen', 'GENERIC'),
        ('AMOXICILLIN CLAVULANATE', 'Co-amoxiclav', 'GENERIC'),
        ('TELMISARTAN', 'Telmisartan', 'GENERIC')
)
INSERT INTO medication.drug_alias (drug_code, alias, alias_type, is_active)
SELECT a.drug_code, a.alias, a.alias_type, TRUE
FROM aliases a
WHERE NOT EXISTS (SELECT 1 FROM medication.drug_alias x WHERE LOWER(x.alias) = LOWER(a.alias) AND x.drug_code = a.drug_code);

-- ---------------------------------------------------------------------------
-- India-specific order sets (global templates, hospital_id NULL)
-- ---------------------------------------------------------------------------
INSERT INTO clinical.order_set_template (id, hospital_id, code, name, description, category, is_active)
VALUES
    ('44444444-4444-4444-8444-444444444401', NULL, 'OS-IN-TB', 'India TB / NTEP Orders', 'NTEP pulmonary and extrapulmonary TB workup, notification and DOTS regimen', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444402', NULL, 'OS-IN-DENGUE', 'India Dengue Orders', 'Dengue confirmation, warning-sign monitoring and fluid plan', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444403', NULL, 'OS-IN-MALARIA', 'India Malaria Orders', 'Malaria RDT/smear, severity assessment and antimalarial treatment', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444404', NULL, 'OS-IN-SNAKEBITE', 'India Snake Bite Orders', 'Snake bite 20WBCT, ASV, neurotoxicity and coagulopathy monitoring', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444405', NULL, 'OS-IN-POISONING', 'India Poisoning Orders', 'Acute poisoning stabilisation, decontamination decision and antidotes', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444406', NULL, 'OS-IN-RABIES', 'India Rabies PEP Orders', 'Animal bite wound care, rabies vaccine schedule and immunoglobulin', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444407', NULL, 'OS-IN-RTA', 'India RTA Trauma Orders', 'Road traffic accident ATLS survey, FAST, crossmatch and analgesia', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444408', NULL, 'OS-IN-ANEMIA', 'India Anaemia Orders', 'Anaemia workup, iron/folate therapy and transfusion threshold', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444409', NULL, 'OS-IN-MALNUTRITION', 'India Malnutrition Orders', 'SAM/MAM anthropometry, F-75/F-100, micronutrients and follow-up', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444410', NULL, 'OS-IN-DMHTN', 'India Diabetes / Hypertension Orders', 'Diabetes and hypertension workup, treatment and foot/eye screening', 'india', TRUE),
    ('44444444-4444-4444-8444-444444444411', NULL, 'OS-IN-SEPSIS', 'India Sepsis Orders', 'Sepsis screen, cultures, lactate, antibiotics within 1 hour and fluids', 'india', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_set_item (id, template_id, order_type, order_code, order_name, default_priority, default_instructions, sort_order)
VALUES
    ('55555555-5555-4555-8555-000000000101', '44444444-4444-4444-8444-444444444401', 'lab', 'SPUTUM-AFB', 'Sputum smear AFB x2 and CBNAAT', 'stat', 'Early morning samples; NTEP lab', 1),
    ('55555555-5555-4555-8555-000000000102', '44444444-4444-4444-8444-444444444401', 'lab', 'HIV-TEST', 'HIV test with consent', 'routine', NULL, 2),
    ('55555555-5555-4555-8555-000000000103', '44444444-4444-4444-8444-444444444401', 'imaging', 'CXR', 'Chest X-ray PA', 'routine', NULL, 3),
    ('55555555-5555-4555-8555-000000000104', '44444444-4444-4444-8444-444444444401', 'lab', 'LFT-RFT-HBA1C', 'LFT, RFT, HbA1c and baseline weight', 'routine', 'Baseline before ATT', 4),
    ('55555555-5555-4555-8555-000000000105', '44444444-4444-4444-8444-444444444401', 'medication', 'NTEP-HRZE', 'NTEP daily regimen HRZE weight-band', 'routine', 'Notify NTEP; pyridoxine cover; review LFT at 2 and 4 weeks', 5),
    ('55555555-5555-4555-8555-000000000106', '44444444-4444-4444-8444-444444444401', 'procedure', 'NTEP-NOTIFY', 'Notify TB case to NTEP (Nikshay)', 'routine', 'Counsel on adherence, nutrition support and contact tracing', 6),

    ('55555555-5555-4555-8555-000000000111', '44444444-4444-4444-8444-444444444402', 'lab', 'CBC-HCT', 'CBC with haematocrit', 'stat', 'Repeat 4-6 hourly in critical phase', 1),
    ('55555555-5555-4555-8555-000000000112', '44444444-4444-4444-8444-444444444402', 'lab', 'DENGUE-NS1', 'Dengue NS1 antigen and IgM', 'stat', NULL, 2),
    ('55555555-5555-4555-8555-000000000113', '44444444-4444-4444-8444-444444444402', 'lab', 'PLATELET', 'Platelet count and LFT', 'routine', NULL, 3),
    ('55555555-5555-4555-8555-000000000114', '44444444-4444-4444-8444-444444444402', 'medication', 'PARACETAMOL', 'Paracetamol 500-650 mg PO', 'routine', 'Avoid NSAIDs and aspirin', 4),
    ('55555555-5555-4555-8555-000000000115', '44444444-4444-4444-8444-444444444402', 'medication', 'DENGUE-FLUID', 'IV isotonic crystalloid per dengue protocol', 'stat', 'Titrate to urine output and haematocrit', 5),
    ('55555555-5555-4555-8555-000000000116', '44444444-4444-4444-8444-444444444402', 'procedure', 'WARNING-MONITOR', 'Monitor dengue warning signs and urine output', 'routine', NULL, 6),

    ('55555555-5555-4555-8555-000000000121', '44444444-4444-4444-8444-444444444403', 'lab', 'MALARIA-RDT-SMEAR', 'Malaria RDT and thick/thin smear', 'stat', NULL, 1),
    ('55555555-5555-4555-8555-000000000122', '44444444-4444-4444-8444-444444444403', 'lab', 'G6PD', 'G6PD screen before primaquine', 'routine', NULL, 2),
    ('55555555-5555-4555-8555-000000000123', '44444444-4444-4444-8444-444444444403', 'lab', 'RFT-LFT-GLUCOSE', 'RFT, LFT and blood glucose', 'stat', NULL, 3),
    ('55555555-5555-4555-8555-000000000124', '44444444-4444-4444-8444-444444444403', 'medication', 'ARTESUNATE-ACT', 'IV artesunate if severe else oral ACT', 'stat', 'Severe: 2.4 mg/kg at 0, 12, 24 h then daily', 4),
    ('55555555-5555-4555-8555-000000000125', '44444444-4444-4444-8444-444444444403', 'procedure', 'FEVER-CHART', '4-hourly temperature chart and parasitaemia review', 'routine', NULL, 5),

    ('55555555-5555-4555-8555-000000000131', '44444444-4444-4444-8444-444444444404', 'lab', '20WBCT', '20-minute whole blood clotting test', 'stat', 'Repeat 6 hourly after ASV', 1),
    ('55555555-5555-4555-8555-000000000132', '44444444-4444-4444-8444-444444444404', 'lab', 'COAG-RFT-CK', 'PT/INR, aPTT, RFT and CK', 'stat', NULL, 2),
    ('55555555-5555-4555-8555-000000000133', '44444444-4444-4444-8444-444444444404', 'medication', 'ASV', 'Anti-snake venom 10 vials IV over 1 hour', 'stat', 'Keep adrenaline ready; watch for anaphylaxis', 3),
    ('55555555-5555-4555-8555-000000000134', '44444444-4444-4444-8444-444444444404', 'medication', 'TETANUS', 'Tetanus toxoid and analgesia', 'routine', 'Avoid NSAIDs if coagulopathy', 4),
    ('55555555-5555-4555-8555-000000000135', '44444444-4444-4444-8444-444444444404', 'procedure', 'NEURO-VENT-MONITOR', 'Monitor ptosis, bulbar palsy and respiratory effort', 'routine', 'Keep airway support ready', 5),

    ('55555555-5555-4555-8555-000000000141', '44444444-4444-4444-8444-444444444405', 'lab', 'RBS-ECG-ELECTROLYTES', 'Glucose, 12-lead ECG and electrolytes', 'stat', NULL, 1),
    ('55555555-5555-4555-8555-000000000142', '44444444-4444-4444-8444-444444444405', 'lab', 'ABG-RFT-LFT', 'ABG, RFT and LFT', 'stat', NULL, 2),
    ('55555555-5555-4555-8555-000000000143', '44444444-4444-4444-8444-444444444405', 'medication', 'CHARCOAL', 'Activated charcoal if airway protected and within 1 hour', 'stat', 'Not for corrosive or hydrocarbon ingestion', 3),
    ('55555555-5555-4555-8555-000000000144', '44444444-4444-4444-8444-444444444405', 'medication', 'ANTIDOTE', 'Specific antidote per poison protocol', 'stat', 'Atropine/pralidoxime, NAC, naloxone as indicated', 4),
    ('55555555-5555-4555-8555-000000000145', '44444444-4444-4444-8444-444444444405', 'procedure', 'POISON-CENTRE', 'Contact poison information centre and psychiatric review', 'routine', 'For deliberate self-harm', 5),

    ('55555555-5555-4555-8555-000000000151', '44444444-4444-4444-8444-444444444406', 'procedure', 'WOUND-WASH', 'Wound wash with soap and running water 15 minutes', 'stat', 'Do not suture tightly', 1),
    ('55555555-5555-4555-8555-000000000152', '44444444-4444-4444-8444-444444444406', 'medication', 'ARV', 'Anti-rabies vaccine days 0, 3, 7, 14, 28', 'stat', 'IM or intradermal per national schedule', 2),
    ('55555555-5555-4555-8555-000000000153', '44444444-4444-4444-8444-444444444406', 'medication', 'RIG', 'Rabies immunoglobulin for category III exposure', 'stat', 'Infiltrate around wound; remaining IM distant from vaccine', 3),
    ('55555555-5555-4555-8555-000000000154', '44444444-4444-4444-8444-444444444406', 'medication', 'TETANUS-ABX', 'Tetanus prophylaxis and antibiotics for contaminated bite', 'routine', NULL, 4),
    ('55555555-5555-4555-8555-000000000155', '44444444-4444-4444-8444-444444444406', 'procedure', 'PEP-COUNSEL', 'Counsel on completing vaccine schedule and wound care', 'routine', NULL, 5),

    ('55555555-5555-4555-8555-000000000161', '44444444-4444-4444-8444-444444444407', 'procedure', 'ATLS-PRIMARY', 'ATLS primary survey with cervical spine protection', 'stat', 'A-B-C-D-E and log-roll', 1),
    ('55555555-5555-4555-8555-000000000162', '44444444-4444-4444-8444-444444444407', 'imaging', 'FAST-CXR-PELVIS', 'FAST, portable chest X-ray and pelvis X-ray', 'stat', NULL, 2),
    ('55555555-5555-4555-8555-000000000163', '44444444-4444-4444-8444-444444444407', 'lab', 'GROUP-CROSSMATCH', 'Blood group and crossmatch', 'stat', NULL, 3),
    ('55555555-5555-4555-8555-000000000164', '44444444-4444-4444-8444-444444444407', 'medication', 'TXA', 'Tranexamic acid 1 g IV over 10 minutes', 'stat', 'Within 3 hours of injury', 4),
    ('55555555-5555-4555-8555-000000000165', '44444444-4444-4444-8444-444444444407', 'procedure', 'TRAUMA-REFER', 'Surgical / trauma team referral and OT readiness', 'stat', NULL, 5),

    ('55555555-5555-4555-8555-000000000171', '44444444-4444-4444-8444-444444444408', 'lab', 'CBC-SMEAR', 'CBC with peripheral smear', 'routine', NULL, 1),
    ('55555555-5555-4555-8555-000000000172', '44444444-4444-4444-8444-444444444408', 'lab', 'IRON-B12-FOLATE', 'Iron studies, vitamin B12 and folate', 'routine', NULL, 2),
    ('55555555-5555-4555-8555-000000000173', '44444444-4444-4444-8444-444444444408', 'lab', 'STOOL-OCCULT', 'Stool occult blood and RFT', 'routine', NULL, 3),
    ('55555555-5555-4555-8555-000000000174', '44444444-4444-4444-8444-444444444408', 'medication', 'IRON-FOLATE', 'Ferrous ascorbate + folic acid', 'routine', 'Continue 3 months after Hb normalises', 4),
    ('55555555-5555-4555-8555-000000000175', '44444444-4444-4444-8444-444444444408', 'procedure', 'TRANSFUSION-REVIEW', 'Transfusion if Hb below 7 g/dL or symptomatic', 'stat', 'Use restrictive threshold; consent', 5),

    ('55555555-5555-4555-8555-000000000181', '44444444-4444-4444-8444-444444444409', 'procedure', 'ANTHROPOMETRY', 'Weight, height/length and MUAC measurement', 'stat', 'Plot on WHO growth chart', 1),
    ('55555555-5555-4555-8555-000000000182', '44444444-4444-4444-8444-444444444409', 'lab', 'INFECTION-SCREEN', 'CBC, CRP, blood sugar and infection screen', 'routine', NULL, 2),
    ('55555555-5555-4555-8555-000000000183', '44444444-4444-4444-8444-444444444409', 'medication', 'F75-F100', 'F-75 / F-100 therapeutic feeds for SAM', 'stat', 'Follow national malnutrition protocol', 3),
    ('55555555-5555-4555-8555-000000000184', '44444444-4444-4444-8444-444444444409', 'medication', 'VIT-A-ZINC', 'Vitamin A, zinc and deworming', 'routine', NULL, 4),
    ('55555555-5555-4555-8555-000000000185', '44444444-4444-4444-8444-444444444409', 'procedure', 'NUTRITION-COUNSEL', 'Nutrition counselling and follow-up in 14 days', 'routine', NULL, 5),

    ('55555555-5555-4555-8555-000000000191', '44444444-4444-4444-8444-444444444410', 'lab', 'HBA1C-FBS-PPBS', 'HbA1c, fasting and post-prandial glucose', 'routine', NULL, 1),
    ('55555555-5555-4555-8555-000000000192', '44444444-4444-4444-8444-444444444410', 'lab', 'LIPID-RFT-URINE-ALB', 'Lipid profile, RFT/eGFR and urine albumin', 'routine', NULL, 2),
    ('55555555-5555-4555-8555-000000000193', '44444444-4444-4444-8444-444444444410', 'procedure', 'ECG-FOOT-EYE', 'ECG, foot examination and retinal screening', 'routine', NULL, 3),
    ('55555555-5555-4555-8555-000000000194', '44444444-4444-4444-8444-444444444410', 'medication', 'DM-HTNAD', 'Metformin/insulin and antihypertensive per protocol', 'routine', 'Titrate to targets; check renal function', 4),
    ('55555555-5555-4555-8555-000000000195', '44444444-4444-4444-8444-444444444410', 'procedure', 'LIFESTYLE-FOLLOWUP', 'Lifestyle counselling and review in 4 weeks', 'routine', NULL, 5),

    ('55555555-5555-4555-8555-000000000201', '44444444-4444-4444-8444-444444444411', 'lab', 'LACTATE', 'Serum lactate', 'stat', 'Repeat if above 2 mmol/L', 1),
    ('55555555-5555-4555-8555-000000000202', '44444444-4444-4444-8444-444444444411', 'lab', 'BLOOD-CULTURE', 'Blood cultures before antibiotics', 'stat', 'Two sets from separate sites', 2),
    ('55555555-5555-4555-8555-000000000203', '44444444-4444-4444-8444-444444444411', 'lab', 'CBC-CRP-PCT-RFT', 'CBC, CRP, procalcitonin and RFT', 'stat', NULL, 3),
    ('55555555-5555-4555-8555-000000000204', '44444444-4444-4444-8444-444444444411', 'medication', 'SEPSIS-ABX', 'IV broad-spectrum antibiotics within 1 hour', 'stat', 'Record indication and duration; de-escalate on culture', 4),
    ('55555555-5555-4555-8555-000000000205', '44444444-4444-4444-8444-444444444411', 'medication', 'SEPSIS-FLUID', 'IV crystalloid 30 mL/kg bolus', 'stat', 'Reassess response and fluid overload', 5),
    ('55555555-5555-4555-8555-000000000206', '44444444-4444-4444-8444-444444444411', 'procedure', 'SOURCE-CONTROL', 'Identify source and arrange source control', 'stat', 'Hourly urine output; vasopressor if MAP below 65', 6)
ON CONFLICT (id) DO NOTHING;

-- ---------------------------------------------------------------------------
-- India-specific clinical pathways (apply-to-encounter)
-- ---------------------------------------------------------------------------
INSERT INTO clinical.pathway_template (id, hospital_id, code, name, description, condition_name, steps_json, is_active)
VALUES
    ('66666666-6666-4666-8666-000000000101', NULL, 'PW-IN-TB', 'India TB / NTEP Pathway', 'NTEP diagnosis, notification, ATT and follow-up', 'Tuberculosis',
     '[{"orderType":"lab","orderCode":"SPUTUM-AFB","orderName":"Sputum smear AFB x2 and CBNAAT","priority":"stat","instructions":"Early morning samples"},{"orderType":"lab","orderCode":"HIV-TEST","orderName":"HIV test with consent","priority":"routine"},{"orderType":"imaging","orderCode":"CXR","orderName":"Chest X-ray PA","priority":"routine"},{"orderType":"lab","orderCode":"LFT-RFT-HBA1C","orderName":"LFT, RFT, HbA1c and baseline weight","priority":"routine"},{"orderType":"medication","orderCode":"NTEP-HRZE","orderName":"NTEP daily regimen HRZE weight-band","priority":"routine","instructions":"Notify NTEP; pyridoxine cover"},{"orderType":"procedure","orderCode":"NTEP-NOTIFY","orderName":"Notify TB case to NTEP (Nikshay)","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000102', NULL, 'PW-IN-DENGUE', 'India Dengue Pathway', 'Dengue confirmation, phase-based fluids and warning-sign monitoring', 'Dengue',
     '[{"orderType":"lab","orderCode":"CBC-HCT","orderName":"CBC with haematocrit","priority":"stat","instructions":"Repeat 4-6 hourly in critical phase"},{"orderType":"lab","orderCode":"DENGUE-NS1","orderName":"Dengue NS1 antigen and IgM","priority":"stat"},{"orderType":"medication","orderCode":"PARACETAMOL","orderName":"Paracetamol 500-650 mg PO","priority":"routine","instructions":"Avoid NSAIDs and aspirin"},{"orderType":"medication","orderCode":"DENGUE-FLUID","orderName":"IV isotonic crystalloid per dengue protocol","priority":"stat","instructions":"Titrate to urine output and HCT"},{"orderType":"procedure","orderCode":"WARNING-MONITOR","orderName":"Monitor dengue warning signs and urine output","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000103', NULL, 'PW-IN-MALARIA', 'India Malaria Pathway', 'Malaria diagnosis, severity assessment and antimalarial treatment', 'Malaria',
     '[{"orderType":"lab","orderCode":"MALARIA-RDT-SMEAR","orderName":"Malaria RDT and thick/thin smear","priority":"stat"},{"orderType":"lab","orderCode":"G6PD","orderName":"G6PD screen before primaquine","priority":"routine"},{"orderType":"lab","orderCode":"RFT-LFT-GLUCOSE","orderName":"RFT, LFT and blood glucose","priority":"stat"},{"orderType":"medication","orderCode":"ARTESUNATE-ACT","orderName":"IV artesunate if severe else oral ACT","priority":"stat","instructions":"Severe: 2.4 mg/kg at 0, 12, 24 h then daily"},{"orderType":"procedure","orderCode":"FEVER-CHART","orderName":"4-hourly temperature chart and parasitaemia review","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000104', NULL, 'PW-IN-SNAKEBITE', 'India Snake Bite Pathway', 'Snake bite assessment, ASV and neurotoxicity/coagulopathy monitoring', 'Snake bite envenomation',
     '[{"orderType":"lab","orderCode":"20WBCT","orderName":"20-minute whole blood clotting test","priority":"stat","instructions":"Repeat 6 hourly after ASV"},{"orderType":"lab","orderCode":"COAG-RFT-CK","orderName":"PT/INR, aPTT, RFT and CK","priority":"stat"},{"orderType":"medication","orderCode":"ASV","orderName":"Anti-snake venom 10 vials IV over 1 hour","priority":"stat","instructions":"Keep adrenaline ready"},{"orderType":"procedure","orderCode":"NEURO-VENT-MONITOR","orderName":"Monitor ptosis, bulbar palsy and respiratory effort","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000105', NULL, 'PW-IN-POISONING', 'India Poisoning Pathway', 'Acute poisoning stabilisation, decontamination decision and antidotes', 'Acute poisoning',
     '[{"orderType":"lab","orderCode":"RBS-ECG-ELECTROLYTES","orderName":"Glucose, 12-lead ECG and electrolytes","priority":"stat"},{"orderType":"lab","orderCode":"ABG-RFT-LFT","orderName":"ABG, RFT and LFT","priority":"stat"},{"orderType":"medication","orderCode":"CHARCOAL","orderName":"Activated charcoal if airway protected and within 1 hour","priority":"stat"},{"orderType":"medication","orderCode":"ANTIDOTE","orderName":"Specific antidote per poison protocol","priority":"stat"},{"orderType":"procedure","orderCode":"POISON-CENTRE","orderName":"Contact poison information centre and psychiatric review","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000106', NULL, 'PW-IN-RABIES', 'India Rabies PEP Pathway', 'Animal bite wound care and complete rabies post-exposure prophylaxis', 'Animal bite / rabies exposure',
     '[{"orderType":"procedure","orderCode":"WOUND-WASH","orderName":"Wound wash with soap and running water 15 minutes","priority":"stat"},{"orderType":"medication","orderCode":"ARV","orderName":"Anti-rabies vaccine days 0, 3, 7, 14, 28","priority":"stat"},{"orderType":"medication","orderCode":"RIG","orderName":"Rabies immunoglobulin for category III exposure","priority":"stat"},{"orderType":"medication","orderCode":"TETANUS-ABX","orderName":"Tetanus prophylaxis and antibiotics for contaminated bite","priority":"routine"},{"orderType":"procedure","orderCode":"PEP-COUNSEL","orderName":"Counsel on completing vaccine schedule and wound care","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000107', NULL, 'PW-IN-RTA', 'India RTA Trauma Pathway', 'Road traffic accident ATLS survey, resuscitation and referral', 'Road traffic accident trauma',
     '[{"orderType":"procedure","orderCode":"ATLS-PRIMARY","orderName":"ATLS primary survey with cervical spine protection","priority":"stat"},{"orderType":"imaging","orderCode":"FAST-CXR-PELVIS","orderName":"FAST, portable chest X-ray and pelvis X-ray","priority":"stat"},{"orderType":"lab","orderCode":"GROUP-CROSSMATCH","orderName":"Blood group and crossmatch","priority":"stat"},{"orderType":"medication","orderCode":"TXA","orderName":"Tranexamic acid 1 g IV over 10 minutes","priority":"stat","instructions":"Within 3 hours of injury"},{"orderType":"procedure","orderCode":"TRAUMA-REFER","orderName":"Surgical / trauma team referral and OT readiness","priority":"stat"}]', TRUE),
    ('66666666-6666-4666-8666-000000000108', NULL, 'PW-IN-ANEMIA', 'India Anaemia Pathway', 'Anaemia workup, iron/folate therapy and transfusion threshold', 'Anaemia',
     '[{"orderType":"lab","orderCode":"CBC-SMEAR","orderName":"CBC with peripheral smear","priority":"routine"},{"orderType":"lab","orderCode":"IRON-B12-FOLATE","orderName":"Iron studies, vitamin B12 and folate","priority":"routine"},{"orderType":"medication","orderCode":"IRON-FOLATE","orderName":"Ferrous ascorbate + folic acid","priority":"routine"},{"orderType":"procedure","orderCode":"TRANSFUSION-REVIEW","orderName":"Transfusion if Hb below 7 g/dL or symptomatic","priority":"stat"}]', TRUE),
    ('66666666-6666-4666-8666-000000000109', NULL, 'PW-IN-MALNUTRITION', 'India Malnutrition Pathway', 'SAM/MAM assessment, therapeutic feeds and micronutrients', 'Malnutrition',
     '[{"orderType":"procedure","orderCode":"ANTHROPOMETRY","orderName":"Weight, height/length and MUAC measurement","priority":"stat"},{"orderType":"lab","orderCode":"INFECTION-SCREEN","orderName":"CBC, CRP, blood sugar and infection screen","priority":"routine"},{"orderType":"medication","orderCode":"F75-F100","orderName":"F-75 / F-100 therapeutic feeds for SAM","priority":"stat"},{"orderType":"medication","orderCode":"VIT-A-ZINC","orderName":"Vitamin A, zinc and deworming","priority":"routine"},{"orderType":"procedure","orderCode":"NUTRITION-COUNSEL","orderName":"Nutrition counselling and follow-up in 14 days","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000110', NULL, 'PW-IN-DMHTN', 'India Diabetes / Hypertension Pathway', 'Diabetes and hypertension workup, treatment and complication screening', 'Diabetes mellitus / hypertension',
     '[{"orderType":"lab","orderCode":"HBA1C-FBS-PPBS","orderName":"HbA1c, fasting and post-prandial glucose","priority":"routine"},{"orderType":"lab","orderCode":"LIPID-RFT-URINE-ALB","orderName":"Lipid profile, RFT/eGFR and urine albumin","priority":"routine"},{"orderType":"procedure","orderCode":"ECG-FOOT-EYE","orderName":"ECG, foot examination and retinal screening","priority":"routine"},{"orderType":"medication","orderCode":"DM-HTNAD","orderName":"Metformin/insulin and antihypertensive per protocol","priority":"routine"},{"orderType":"procedure","orderCode":"LIFESTYLE-FOLLOWUP","orderName":"Lifestyle counselling and review in 4 weeks","priority":"routine"}]', TRUE),
    ('66666666-6666-4666-8666-000000000111', NULL, 'PW-IN-SEPSIS', 'India Sepsis Pathway', 'Sepsis screen, antibiotics within one hour and source control', 'Sepsis',
     '[{"orderType":"lab","orderCode":"LACTATE","orderName":"Serum lactate","priority":"stat"},{"orderType":"lab","orderCode":"BLOOD-CULTURE","orderName":"Blood cultures before antibiotics","priority":"stat"},{"orderType":"lab","orderCode":"CBC-CRP-PCT-RFT","orderName":"CBC, CRP, procalcitonin and RFT","priority":"stat"},{"orderType":"medication","orderCode":"SEPSIS-ABX","orderName":"IV broad-spectrum antibiotics within 1 hour","priority":"stat","instructions":"Record indication and duration"},{"orderType":"medication","orderCode":"SEPSIS-FLUID","orderName":"IV crystalloid 30 mL/kg bolus","priority":"stat"},{"orderType":"procedure","orderCode":"SOURCE-CONTROL","orderName":"Identify source and arrange source control","priority":"stat"}]', TRUE)
ON CONFLICT (id) DO NOTHING;
