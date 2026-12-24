-- V309: India emergency depth - structured protocol templates and protocol application checklists.
-- Additive and idempotent. Rollback note: drop the seeded emergency.india_protocol_template rows,
-- remove the added protocol_application columns, and delete the emergency india_protocol grants.

CREATE TABLE IF NOT EXISTS emergency.india_protocol_template (
    code              VARCHAR(60) PRIMARY KEY,
    name              VARCHAR(200) NOT NULL,
    category          VARCHAR(80) NOT NULL,
    description       TEXT,
    steps             JSONB NOT NULL,
    first_line_drugs  JSONB NOT NULL,
    escalation        VARCHAR(400),
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order        INTEGER NOT NULL DEFAULT 0
);

-- Reuses the existing emergency.protocol_application table (V270) by extending it.
CREATE TABLE IF NOT EXISTS emergency.protocol_application (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id       UUID NOT NULL,
    protocol_id       UUID,
    protocol_code     VARCHAR(60),
    registration_id   UUID,
    patient_id        UUID,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    steps_completed   JSONB NOT NULL DEFAULT '[]'::jsonb,
    applied_by        UUID,
    applied_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at      TIMESTAMPTZ,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_by        UUID,
    version           BIGINT NOT NULL DEFAULT 0
);

ALTER TABLE emergency.protocol_application
    ADD COLUMN IF NOT EXISTS protocol_id UUID,
    ADD COLUMN IF NOT EXISTS protocol_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS steps_completed JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS completed_at TIMESTAMPTZ;

ALTER TABLE emergency.protocol_application
    ALTER COLUMN protocol_id DROP NOT NULL;

CREATE INDEX IF NOT EXISTS idx_emergency_protocol_app_hospital_status
    ON emergency.protocol_application (hospital_id, status, applied_at DESC);
CREATE INDEX IF NOT EXISTS idx_emergency_protocol_app_code
    ON emergency.protocol_application (hospital_id, protocol_code);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_emergency_protocol_application_status'
          AND conrelid = 'emergency.protocol_application'::regclass
    ) THEN
        ALTER TABLE emergency.protocol_application
            ADD CONSTRAINT chk_emergency_protocol_application_status
            CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'));
    END IF;
END $$;

INSERT INTO emergency.india_protocol_template
    (code, name, category, description, steps, first_line_drugs, escalation, is_active, sort_order)
VALUES
(
    'SNAKE_BITE', 'Snake Bite / Envenomation', 'toxinology',
    'Immobilise, monitor for neurotoxicity and coagulopathy, and give anti-snake venom early when indicated.',
    $json$[
      {"step":1,"title":"Immobilise and assess","detail":"ABCDE; immobilise the bitten limb, remove rings/constrictions, keep patient calm; do NOT incise or apply a tourniquet.","critical":true},
      {"step":2,"title":"Check envenomation signs","detail":"20-minute whole blood clotting test (20WBCT), ptosis/bulbar palsy, respiratory effort and vitals.","critical":true},
      {"step":3,"title":"IV access and baseline bloods","detail":"CBC, coagulation profile, renal function, electrolytes, CK and cross-match.","critical":false},
      {"step":4,"title":"ASV indications","detail":"Systemic envenomation, non-clotting 20WBCT, neurotoxicity or progressive local swelling.","critical":true},
      {"step":5,"title":"Give anti-snake venom","detail":"ASV 10 vials IV over 1 hour; keep adrenaline drawn up and observe for anaphylaxis.","critical":true},
      {"step":6,"title":"Monitor and repeat","detail":"Monitor for anaphylaxis; repeat 20WBCT at 6 hours; repeat ASV if coagulopathy persists.","critical":true},
      {"step":7,"title":"Neurotoxic support and disposition","detail":"Neostigmine + atropine for neurotoxic bites with respiratory support; tetanus prophylaxis; observe 24 hours.","critical":false}
    ]$json$::jsonb,
    $json$["Anti-snake venom (ASV) 10 vials IV","Adrenaline 0.5 mg IM for anaphylaxis","Neostigmine 0.5-2 mg IV with atropine 0.6 mg","Tetanus toxoid 0.5 mL IM","Paracetamol 1 g IV/PO"]$json$::jsonb,
    'ICU/ventilator support for respiratory failure; nephrology for AKI; blood products for severe coagulopathy.',
    TRUE, 10
),
(
    'RABIES', 'Animal Bite / Rabies Prophylaxis', 'infection',
    'Wound washing, rabies vaccine schedule, rabies immunoglobulin for category III exposures and tetanus cover.',
    $json$[
      {"step":1,"title":"Wound washing","detail":"Wash thoroughly with soap and running water for 15 minutes; apply povidone-iodine/ethanol.","critical":true},
      {"step":2,"title":"Wound care and tetanus","detail":"Do not suture immediately or apply tight dressing; debridement if needed; tetanus toxoid/immunoglobulin as indicated.","critical":false},
      {"step":3,"title":"Exposure category","detail":"Category I lick on intact skin: no PEP. Category II nibbling/abrasion: vaccine. Category III transdermal bite/scratch, mucosa or bat exposure: vaccine + RIG.","critical":true},
      {"step":4,"title":"Anti-rabies vaccine","detail":"ARV IM 0.5/1 mL on days 0, 3, 7, 14 and 28 (or intradermal per national schedule).","critical":true},
      {"step":5,"title":"Rabies immunoglobulin","detail":"Infiltrate around the wound (equine 40 IU/kg or human 20 IU/kg); remaining dose IM distant from vaccine site.","critical":true},
      {"step":6,"title":"Antibiotics and analgesia","detail":"Antibiotics for contaminated/bite wounds; analgesia; wound care advice.","critical":false},
      {"step":7,"title":"Counsel and follow-up","detail":"Explain the full schedule, follow-up dates and red flags; notify as per local rules.","critical":false}
    ]$json$::jsonb,
    $json$["Anti-rabies vaccine (ARV) 0.5/1 mL IM","Rabies immunoglobulin (RIG) 40 IU/kg equine","Tetanus toxoid 0.5 mL IM","Povidone-iodine 10%","Amoxicillin-clavulanate 625 mg PO"]$json$::jsonb,
    'Refer to ID/rabies clinic for category III exposure; plastic surgery for complex facial or hand wounds.',
    TRUE, 20
),
(
    'POISONING', 'Acute Poisoning', 'toxinology',
    'Initial stabilisation, decontamination decision, poison-specific antidote and observation.',
    $json$[
      {"step":1,"title":"ABCDE and monitoring","detail":"Secure airway, IV access, check capillary glucose and SpO2, attach ECG monitor.","critical":true},
      {"step":2,"title":"Identify the poison","detail":"Agent, amount, route and time of exposure; ask family to bring the container or vomit sample.","critical":false},
      {"step":3,"title":"Decontamination decision","detail":"Activated charcoal only if airway protected and within 1 hour; avoid in corrosive or hydrocarbon ingestion.","critical":true},
      {"step":4,"title":"Organophosphate poisoning","detail":"Atropine doubling doses until secretions dry; pralidoxime 1-2 g IV over 30 minutes.","critical":true},
      {"step":5,"title":"Paracetamol overdose","detail":"N-acetylcysteine per nomogram; check LFT and INR.","critical":true},
      {"step":6,"title":"Gastric lavage","detail":"Only for life-threatening recent ingestion with a protected airway.","critical":false},
      {"step":7,"title":"Serial monitoring and review","detail":"Vitals, ECG, electrolytes, renal/hepatic profile; psychiatry review for self-harm.","critical":false}
    ]$json$::jsonb,
    $json$["Atropine 2-5 mg IV bolus, double until secretions dry","Pralidoxime 1-2 g IV over 30 min","N-acetylcysteine per nomogram","Activated charcoal 50 g PO if indicated","Naloxone 0.4-2 mg IV for opioid overdose","Sodium bicarbonate 1-2 mEq/kg IV for TCA overdose"]$json$::jsonb,
    'ICU for GCS < 8, shock, arrhythmia or respiratory failure; dialysis for methanol/ethylene glycol/lithium; poison centre consult.',
    TRUE, 30
),
(
    'HEATSTROKE', 'Heat Stroke', 'environmental',
    'Rapid cooling, fluid resuscitation and organ support for classic or exertional heat stroke.',
    $json$[
      {"step":1,"title":"Move and assess","detail":"Move to a cool area; ABCDE; measure core temperature (rectal).","critical":true},
      {"step":2,"title":"Rapid cooling","detail":"Cold water immersion, sponging and ice packs to neck/axilla/groin; target < 39 C within 30 minutes.","critical":true},
      {"step":3,"title":"Fluid resuscitation","detail":"IV normal saline or Ringer lactate; monitor urine output and perfusion.","critical":true},
      {"step":4,"title":"Avoid harmful measures","detail":"Antipyretics are ineffective; prevent shivering during cooling.","critical":false},
      {"step":5,"title":"Baseline investigations","detail":"Electrolytes, CK, renal/hepatic function, coagulation profile and ECG.","critical":false},
      {"step":6,"title":"Treat complications","detail":"Seizures, hypotension, DIC and rhabdomyolysis per protocol.","critical":true},
      {"step":7,"title":"Reassess","detail":"Repeat temperature, neuro status and renal function; observe for delayed organ injury.","critical":false}
    ]$json$::jsonb,
    $json$["Normal saline 0.9% IV bolus","Ringer lactate IV","Lorazepam 2-4 mg IV for seizures","Paracetamol avoided (ineffective)"]$json$::jsonb,
    'ICU for altered consciousness, AKI, DIC or persistent hyperthermia; dialysis for rhabdomyolysis-induced AKI.',
    TRUE, 40
),
(
    'DROWNING', 'Drowning / Submersion', 'environmental',
    'Rescue, early rescue breaths, oxygenation and post-resuscitation monitoring for submersion injury.',
    $json$[
      {"step":1,"title":"Scene safety and rescue","detail":"Ensure rescuer safety; remove patient from water and call for help.","critical":true},
      {"step":2,"title":"Airway and breathing","detail":"Give 5 rescue breaths, then CPR 30:2 if unresponsive; high-flow oxygen.","critical":true},
      {"step":3,"title":"Cervical spine","detail":"Immobilise cervical spine if diving or trauma mechanism.","critical":true},
      {"step":4,"title":"Advanced airway","detail":"Suction and prepare intubation for GCS < 8 or inadequate ventilation.","critical":true},
      {"step":5,"title":"Prevent hypothermia","detail":"Remove wet clothing, warm the patient and use warmed IV fluids.","critical":false},
      {"step":6,"title":"Investigations","detail":"12-lead ECG, chest X-ray, ABG, electrolytes and glucose.","critical":false},
      {"step":7,"title":"Observe for deterioration","detail":"Observe 6-24 hours for secondary drowning/pulmonary oedema.","critical":false}
    ]$json$::jsonb,
    $json$["High-flow oxygen","Warmed normal saline 0.9% IV","Salbutamol nebulisation for bronchospasm","Adrenaline 1 mg IV during ACLS"]$json$::jsonb,
    'ICU for hypoxic brain injury or ARDS; ventilator support; rewarming protocol for hypothermia.',
    TRUE, 50
),
(
    'ELECTROCUTION', 'Electrocution / Electrical Injury', 'environmental',
    'Scene safety, cardiac monitoring, burn management and rhabdomyolysis surveillance.',
    $json$[
      {"step":1,"title":"Scene safety","detail":"Disconnect power source before touching the patient; call for help.","critical":true},
      {"step":2,"title":"ABCDE and resuscitation","detail":"CPR/defibrillation if in arrest; high-flow oxygen.","critical":true},
      {"step":3,"title":"Spine protection","detail":"Immobilise spine if fall from height or high-voltage injury.","critical":true},
      {"step":4,"title":"Cardiac monitoring","detail":"IV access, 12-lead ECG and continuous cardiac monitoring.","critical":true},
      {"step":5,"title":"Burns and muscle injury","detail":"Treat burns, search entry/exit wounds, check CK and urine myoglobin.","critical":false},
      {"step":6,"title":"Renal protection","detail":"IV fluids to maintain urine output in rhabdomyolysis.","critical":false},
      {"step":7,"title":"Wound and surgical care","detail":"Tetanus prophylaxis, analgesia and surgical review of deep burns.","critical":false}
    ]$json$::jsonb,
    $json$["Normal saline 0.9% IV","Adrenaline 1 mg IV during ACLS","Morphine 2-5 mg IV for analgesia","Tetanus toxoid 0.5 mL IM"]$json$::jsonb,
    'Trauma/burns surgery for deep burns; ICU for arrhythmia, high-voltage injury or rhabdomyolysis.',
    TRUE, 60
),
(
    'STROKE', 'Acute Stroke', 'neuro',
    'Time-critical assessment, CT confirmation and thrombolysis/thrombectomy pathway.',
    $json$[
      {"step":1,"title":"ABCDE and time zero","detail":"ABC, glucose, SpO2, IV access and document last known well time.","critical":true},
      {"step":2,"title":"Clinical stroke assessment","detail":"FAST/NIHSS, blood pressure and neurological vitals.","critical":true},
      {"step":3,"title":"Urgent imaging","detail":"Non-contrast CT head and CT angiography; complete NIHSS.","critical":true},
      {"step":4,"title":"Thrombolysis","detail":"Alteplase 0.9 mg/kg IV if within 4.5 hours and no contraindication.","critical":true},
      {"step":5,"title":"Antiplatelet and BP","detail":"Aspirin 150-300 mg after 24 hours/CT; keep BP < 185/110 before thrombolysis.","critical":false},
      {"step":6,"title":"Supportive care","detail":"Swallow screen, NPO until safe, DVT prophylaxis and glucose control.","critical":false},
      {"step":7,"title":"Disposition and prevention","detail":"Stroke unit/ICU, rehabilitation and secondary prevention.","critical":false}
    ]$json$::jsonb,
    $json$["Alteplase 0.9 mg/kg IV (10% bolus, rest over 60 min)","Tenecteplase 0.25 mg/kg IV","Aspirin 150-300 mg PO","Atorvastatin 80 mg PO","Labetalol 10-20 mg IV for BP control"]$json$::jsonb,
    'Stroke neurologist/neurointervention for thrombectomy within 6-24 hours; ICU for post-thrombolysis monitoring.',
    TRUE, 70
),
(
    'STEMI', 'STEMI / Acute Coronary Syndrome', 'cardiac',
    'Immediate ECG, dual antiplatelet therapy and reperfusion via primary PCI or fibrinolysis.',
    $json$[
      {"step":1,"title":"ABCDE and monitoring","detail":"Oxygen only if SpO2 < 90%; continuous ECG monitoring.","critical":true},
      {"step":2,"title":"ECG diagnosis","detail":"12-lead ECG within 10 minutes; confirm ST elevation.","critical":true},
      {"step":3,"title":"Loading therapy","detail":"Aspirin 300 mg chewed, clopidogrel/ticagrelor, high-dose statin.","critical":true},
      {"step":4,"title":"Reperfusion","detail":"Activate cath lab for primary PCI within 90 minutes, or fibrinolysis if PCI unavailable.","critical":true},
      {"step":5,"title":"Symptom and BP control","detail":"IV access, nitroglycerin if BP allows, morphine for pain.","critical":false},
      {"step":6,"title":"Complication surveillance","detail":"Monitor for arrhythmia, heart failure and cardiogenic shock.","critical":false},
      {"step":7,"title":"Secondary prevention","detail":"Dual antiplatelet, anticoagulation and secondary prevention plan.","critical":false}
    ]$json$::jsonb,
    $json$["Aspirin 300 mg PO chewed","Clopidogrel 600 mg PO or Ticagrelor 180 mg PO","Atorvastatin 80 mg PO","Nitroglycerin 0.4 mg SL/IV","Morphine 2-5 mg IV","Tenecteplase weight-based IV if PCI unavailable"]$json$::jsonb,
    'Cardiology/cath lab for primary PCI; ICU/CCU for cardiogenic shock or arrhythmia.',
    TRUE, 80
),
(
    'TRAUMA', 'Major Trauma / ATLS Primary Survey', 'trauma',
    'ATLS primary survey, resuscitation, trauma team activation and early definitive disposition.',
    $json$[
      {"step":1,"title":"Pre-alert and team activation","detail":"Activate trauma team for high-energy mechanism or physiologic compromise; cervical spine protection.","critical":true},
      {"step":2,"title":"Primary survey","detail":"A airway; B oxygen and needle decompression for tension pneumothorax; C two large-bore IVs and blood; D GCS/pupils; E exposure and log-roll.","critical":true},
      {"step":3,"title":"Adjuncts","detail":"Monitors, ECG, SpO2, urinary catheter, gastric tube, FAST, portable CXR/pelvis.","critical":true},
      {"step":4,"title":"Secondary survey","detail":"Head-to-toe with AMPLE history; splint fractures; keep warm.","critical":false},
      {"step":5,"title":"Activate resources","detail":"Blood bank, OT, ICU/bed and billing as needed.","critical":false},
      {"step":6,"title":"Wound and fracture care","detail":"Tetanus prophylaxis, analgesia, antibiotics for open fractures, imaging per protocol.","critical":false},
      {"step":7,"title":"Document disposition","detail":"Document injury severity score and disposition.","critical":false}
    ]$json$::jsonb,
    $json$["Tranexamic acid 1 g IV over 10 min","Normal saline 0.9% / Ringer lactate IV","Packed red blood cells O-negative for massive transfusion","Morphine 2-5 mg IV","Tetanus toxoid 0.5 mL IM"]$json$::jsonb,
    'Trauma surgery/orthopaedics/neurosurgery; ICU and massive transfusion protocol; OT for damage control.',
    TRUE, 90
),
(
    'OBSTETRIC_EMERGENCY', 'Obstetric Emergency', 'obstetric',
    'Maternal stabilisation, fetal assessment and immediate management of PPH, eclampsia and cord prolapse.',
    $json$[
      {"step":1,"title":"Maternal ABCDE","detail":"Call obstetric team, left lateral tilt, IV access and oxygen as needed.","critical":true},
      {"step":2,"title":"Assess mother and fetus","detail":"Fetal heart rate, uterine tone, bleeding, BP and urine protein.","critical":true},
      {"step":3,"title":"Postpartum haemorrhage","detail":"Uterine massage, oxytocin 10 IU IM/IV, tranexamic acid 1 g IV.","critical":true},
      {"step":4,"title":"Eclampsia","detail":"Magnesium sulphate 4 g IV + 10 g IM loading; labetalol/hydralazine for BP.","critical":true},
      {"step":5,"title":"Cord prolapse","detail":"Knee-chest position, elevate presenting part, emergency caesarean.","critical":true},
      {"step":6,"title":"Shoulder dystocia","detail":"McRoberts manoeuvre and suprapubic pressure; avoid fundal pressure.","critical":false},
      {"step":7,"title":"Neonatal and theatre readiness","detail":"Arrange neonatal team, blood products and theatre.","critical":false}
    ]$json$::jsonb,
    $json$["Oxytocin 10 IU IM/IV","Magnesium sulphate 4 g IV loading","Labetalol 20 mg IV","Tranexamic acid 1 g IV","Calcium gluconate 10% 10 mL IV for magnesium toxicity"]$json$::jsonb,
    'Obstetrician and anaesthesia for emergency caesarean; ICU/obstetric HDU; blood bank activation.',
    TRUE, 100
),
(
    'NEONATAL_EMERGENCY', 'Neonatal Resuscitation Emergency', 'neonatal',
    'Newborn stabilisation, positive pressure ventilation, chest compressions and NICU transfer.',
    $json$[
      {"step":1,"title":"Warm and assess","detail":"Warm, dry, stimulate, position airway; assess breathing and heart rate.","critical":true},
      {"step":2,"title":"Positive pressure ventilation","detail":"Start PPV if apnoea/gasping or heart rate < 100/min.","critical":true},
      {"step":3,"title":"Chest compressions","detail":"3:1 compressions if heart rate < 60 after 30 seconds of effective ventilation.","critical":true},
      {"step":4,"title":"Adrenaline and access","detail":"IV/IO access; adrenaline 0.01-0.03 mg/kg IV if heart rate < 60.","critical":true},
      {"step":5,"title":"Supportive care","detail":"Check glucose, SpO2 and temperature; consider CPAP/surfactant.","critical":false},
      {"step":6,"title":"Hypoglycaemia","detail":"10% dextrose 2 mL/kg IV bolus then infusion.","critical":false},
      {"step":7,"title":"Transfer","detail":"Transfer to NICU with neonatal team.","critical":false}
    ]$json$::jsonb,
    $json$["Adrenaline 1:10,000 0.01-0.03 mg/kg IV","10% Dextrose 2 mL/kg IV bolus","Normal saline 0.9% 10 mL/kg IV","Surfactant via ETT if indicated"]$json$::jsonb,
    'Neonatologist/NICU; tertiary referral for preterm or surgical neonate.',
    TRUE, 110
),
(
    'MASS_CASUALTY', 'Mass Casualty / MCI Command', 'disaster',
    'Triage zones, START colour tagging, command structure and resource activation during a mass-casualty incident.',
    $json$[
      {"step":1,"title":"Declare and command","detail":"Declare MCI and appoint incident command lead; establish triage, treatment, transport and morgue zones.","critical":true},
      {"step":2,"title":"START triage","detail":"Colour tags: RED immediate, YELLOW delayed, GREEN minor, BLACK deceased/expectant.","critical":true},
      {"step":3,"title":"Activate resources","detail":"Activate beds, OT, blood bank and billing worklists from the mass-casualty command panel.","critical":true},
      {"step":4,"title":"Casualty register","detail":"Unique incident tags and link each casualty to a trauma registry entry.","critical":false},
      {"step":5,"title":"Treat in priority order","detail":"Resuscitate RED first; fast-track GREEN; keep BLACK in designated area with dignity.","critical":true},
      {"step":6,"title":"Capacity and arrivals","detail":"Communicate bed/blood/OT capacity to command; track EMS arrivals.","critical":false},
      {"step":7,"title":"Stand down and debrief","detail":"Stand down when all casualties are dispositioned; hot debrief and document.","critical":false}
    ]$json$::jsonb,
    $json$["Normal saline 0.9% IV","Tranexamic acid 1 g IV","Morphine 2-5 mg IV","Tetanus toxoid 0.5 mL IM","Adrenaline 1 mg IV"]$json$::jsonb,
    'Hospital disaster command; state EMS/108; activate mass transfusion and surge beds.',
    TRUE, 120
),
(
    'UNKNOWN_PATIENT', 'Unknown / Unidentified Patient', 'medicolegal',
    'Stabilise first, assign a temporary identity and complete medico-legal documentation for unidentified patients.',
    $json$[
      {"step":1,"title":"Temporary identity","detail":"Assign a temporary unknown patient ID (UNK-ED-...) and register arrival.","critical":true},
      {"step":2,"title":"Stabilise first","detail":"ABCDE resuscitation; do not delay treatment for identification.","critical":true},
      {"step":3,"title":"Document identifying features","detail":"Physical description, belongings, photographs and fingerprints.","critical":false},
      {"step":4,"title":"Notify police / MLC","detail":"Notify police and complete the medico-legal register.","critical":true},
      {"step":5,"title":"Baseline investigations","detail":"Blood group, samples and clinically indicated investigations.","critical":false},
      {"step":6,"title":"Search for identity","detail":"Belongings, relatives, hospital records and biometrics.","critical":false},
      {"step":7,"title":"Update and merge","detail":"Update identity once confirmed and merge records per hospital policy.","critical":false}
    ]$json$::jsonb,
    $json$["Normal saline 0.9% IV","Adrenaline 1 mg IV during ACLS","Paracetamol 1 g IV/PO","Tetanus toxoid 0.5 mL IM"]$json$::jsonb,
    'Police/MLC officer and hospital administration; social worker for unidentified patient; ICU if critical.',
    TRUE, 130
)
ON CONFLICT (code) DO NOTHING;

-- Permissions + role grants for the India emergency protocol module.
INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'emergency', 'read', 'india_protocol', 'Read India emergency protocol templates and applications'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission
    WHERE domain = 'emergency' AND action = 'read' AND resource = 'india_protocol'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'emergency', 'write', 'india_protocol', 'Apply India emergency protocols and update checklists'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission
    WHERE domain = 'emergency' AND action = 'write' AND resource = 'india_protocol'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'emergency', 'manage', 'india_protocol', 'Manage India emergency protocol templates and applications'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission
    WHERE domain = 'emergency' AND action = 'manage' AND resource = 'india_protocol'
);

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'emergency:read:india_protocol'),
        ('SYSTEM_ADMIN', 'emergency:write:india_protocol'),
        ('SYSTEM_ADMIN', 'emergency:manage:india_protocol'),
        ('HOSPITAL_ADMIN', 'emergency:read:india_protocol'),
        ('HOSPITAL_ADMIN', 'emergency:write:india_protocol'),
        ('HOSPITAL_ADMIN', 'emergency:manage:india_protocol'),
        ('DEPARTMENT_ADMIN', 'emergency:read:india_protocol'),
        ('DEPARTMENT_ADMIN', 'emergency:write:india_protocol'),
        ('DEPARTMENT_ADMIN', 'emergency:manage:india_protocol'),
        ('DOCTOR', 'emergency:read:india_protocol'),
        ('DOCTOR', 'emergency:write:india_protocol'),
        ('NURSE', 'emergency:read:india_protocol'),
        ('NURSE', 'emergency:write:india_protocol'),
        ('AMBULANCE_EMT', 'emergency:read:india_protocol'),
        ('AMBULANCE_EMT', 'emergency:write:india_protocol'),
        ('QMS_OFFICER', 'emergency:read:india_protocol'),
        ('CMO', 'emergency:read:india_protocol')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
