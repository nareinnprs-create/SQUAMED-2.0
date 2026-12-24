-- V313: India Cath Lab & Interventional Cardiology workflow (CLN-16/GAP-01/IND-10).
-- Additive and idempotent. Rollback note: drop schema cathlab cascade and delete the cathlab permission grants.

CREATE SCHEMA IF NOT EXISTS cathlab;

CREATE TABLE IF NOT EXISTS cathlab.cath_case (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    patient_id      UUID NOT NULL,
    encounter_id    UUID,
    case_number     VARCHAR(40) NOT NULL,
    procedure_code  VARCHAR(60),
    procedure_name  VARCHAR(255) NOT NULL,
    priority        VARCHAR(20) NOT NULL DEFAULT 'ROUTINE',
    status          VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    scheduled_at    TIMESTAMPTZ,
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    operator_name   VARCHAR(200),
    assistant_name  VARCHAR(200),
    access_site     VARCHAR(20),
    diagnosis       TEXT,
    findings        TEXT,
    complication    TEXT,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cath_case_priority CHECK (priority IN ('ROUTINE', 'URGENT', 'EMERGENCY', 'STEMI')),
    CONSTRAINT chk_cath_case_status CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_cath_case_access_site CHECK (access_site IS NULL OR access_site IN ('RADIAL', 'FEMORAL', 'OTHER'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cath_case_hospital_number
    ON cathlab.cath_case (hospital_id, case_number);
CREATE INDEX IF NOT EXISTS idx_cath_case_hospital_status
    ON cathlab.cath_case (hospital_id, status, scheduled_at DESC);
CREATE INDEX IF NOT EXISTS idx_cath_case_patient
    ON cathlab.cath_case (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS cathlab.contrast_consent (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    cath_case_id        UUID,
    patient_id          UUID NOT NULL,
    consent_status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    consented_by        VARCHAR(200),
    witness_name        VARCHAR(200),
    egfr                NUMERIC(6, 2),
    allergy_history     TEXT,
    contrast_type       VARCHAR(120),
    contrast_volume_ml  INTEGER,
    signed_at           TIMESTAMPTZ,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_contrast_consent_status CHECK (consent_status IN ('PENDING', 'SIGNED', 'REFUSED'))
);

CREATE INDEX IF NOT EXISTS idx_contrast_consent_hospital
    ON cathlab.contrast_consent (hospital_id, consent_status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_contrast_consent_patient
    ON cathlab.contrast_consent (hospital_id, patient_id);
CREATE INDEX IF NOT EXISTS idx_contrast_consent_case
    ON cathlab.contrast_consent (hospital_id, cath_case_id);

CREATE TABLE IF NOT EXISTS cathlab.cath_consumable_use (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    cath_case_id    UUID NOT NULL,
    item_code       VARCHAR(60),
    item_name       VARCHAR(255) NOT NULL,
    batch_number    VARCHAR(80),
    serial_number   VARCHAR(80),
    quantity        INTEGER NOT NULL DEFAULT 1,
    unit_price_inr  NUMERIC(12, 2) NOT NULL DEFAULT 0,
    gst_rate        NUMERIC(5, 2) NOT NULL DEFAULT 0,
    billed          BOOLEAN NOT NULL DEFAULT FALSE,
    charge_id       UUID,
    used_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_cath_consumable_hospital_case
    ON cathlab.cath_consumable_use (hospital_id, cath_case_id, used_at DESC);
CREATE INDEX IF NOT EXISTS idx_cath_consumable_unbilled
    ON cathlab.cath_consumable_use (hospital_id, billed);

CREATE TABLE IF NOT EXISTS cathlab.cath_protocol (
    code              VARCHAR(60) PRIMARY KEY,
    name              VARCHAR(200) NOT NULL,
    category          VARCHAR(80) NOT NULL,
    steps             JSONB NOT NULL DEFAULT '[]'::jsonb,
    first_line_drugs  JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order        INTEGER NOT NULL DEFAULT 0
);

INSERT INTO cathlab.cath_protocol
    (code, name, category, steps, first_line_drugs, is_active, sort_order)
VALUES
(
    'STEMI', 'STEMI Primary PCI Pathway', 'coronary',
    $json$[
      {"step":1,"title":"Door-to-ECG and activation","detail":"12-lead ECG within 10 minutes; activate cath lab and cardiology on-call for ST elevation or new LBBB.","critical":true},
      {"step":2,"title":"Dual antiplatelet loading","detail":"Aspirin 325 mg chewed plus ticagrelor 180 mg (or clopidogrel 600 mg if ticagrelor contraindicated).","critical":true},
      {"step":3,"title":"Anticoagulation","detail":"Unfractionated heparin 70-100 U/kg IV (or bivalirudin per protocol) unless contraindicated.","critical":true},
      {"step":4,"title":"Shift to cath lab","detail":"Target door-to-balloon under 90 minutes; continuous cardiac monitoring and defibrillator ready.","critical":true},
      {"step":5,"title":"Radial-first access","detail":"Right radial access preferred; femoral backup. Document access site and sheath size.","critical":false},
      {"step":6,"title":"Culprit vessel PCI","detail":"Guidewire, thrombus aspiration if indicated, drug-eluting stent deployment and TIMI flow assessment.","critical":true},
      {"step":7,"title":"Post-PCI care and discharge plan","detail":"Radial hemostasis, ECG, troponin, echo, DAPT and statin prescription; CCU admission.","critical":false}
    ]$json$::jsonb,
    $json$["Aspirin 325 mg PO loading","Ticagrelor 180 mg PO loading","Clopidogrel 600 mg PO if ticagrelor contraindicated","Unfractionated heparin 70-100 U/kg IV","Atorvastatin 80 mg PO","Nitroglycerin 0.4 mg SL for ongoing chest pain (if SBP > 90)"]$json$::jsonb,
    TRUE, 10
),
(
    'ACS', 'Acute Coronary Syndrome (NSTEMI / UA)', 'coronary',
    $json$[
      {"step":1,"title":"Risk stratification","detail":"GRACE/TIMI score, serial troponin, ECG and echo; identify very high-risk features (haemodynamic instability, refractory pain, arrhythmia).","critical":true},
      {"step":2,"title":"Antiplatelet therapy","detail":"Aspirin 325 mg loading then 75 mg daily; P2Y12 inhibitor per bleeding risk and planned invasive timing.","critical":true},
      {"step":3,"title":"Anticoagulation","detail":"Enoxaparin 1 mg/kg SC BD or UFH per renal function and bleeding risk.","critical":false},
      {"step":4,"title":"Anti-ischaemic therapy","detail":"Beta-blocker, high-intensity statin, nitrates for symptom relief; avoid nitrates with RV infarct or PDE-5 inhibitor use.","critical":false},
      {"step":5,"title":"Invasive strategy decision","detail":"Very high risk: immediate angiography; high risk: within 24 hours; intermediate: within 72 hours.","critical":true},
      {"step":6,"title":"Consent and renal protection","detail":"Document contrast consent, eGFR and allergy history; hydrate high AKI-risk patients.","critical":true},
      {"step":7,"title":"Discharge secondary prevention","detail":"DAPT duration, statin, beta-blocker, ACE inhibitor/ARB, smoking cessation and cardiac rehabilitation.","critical":false}
    ]$json$::jsonb,
    $json$["Aspirin 325 mg PO loading","Ticagrelor 180 mg PO loading","Clopidogrel 300-600 mg PO alternative","Enoxaparin 1 mg/kg SC BD","Atorvastatin 80 mg PO","Metoprolol 25-50 mg PO BD","Nitroglycerin SL/IV for ischaemic pain"]$json$::jsonb,
    TRUE, 20
),
(
    'HEART_FAILURE', 'Acute Heart Failure & Cardiogenic Shock', 'heart_failure',
    $json$[
      {"step":1,"title":"ABCDE and congestion assessment","detail":"Vitals, SpO2, JVP, lung bases, perfusion and urine output; ECG and chest X-ray.","critical":true},
      {"step":2,"title":"Oxygen and ventilation","detail":"Oxygen only if hypoxic; NIV for respiratory distress; intubate for exhaustion or cardiogenic shock with failure to oxygenate.","critical":true},
      {"step":3,"title":"IV diuretic","detail":"Furosemide 20-40 mg IV bolus (or 2.5x home dose); reassess urine output and symptoms.","critical":true},
      {"step":4,"title":"Vasodilator or inotrope","detail":"Nitroglycerin IV for hypertensive pulmonary oedema; noradrenaline for hypotension; dobutamine for low output.","critical":true},
      {"step":5,"title":"Precipitant workup","detail":"ECG, troponin, BNP, renal function, electrolytes, sepsis screen and echo; consider ischaemia as trigger.","critical":false},
      {"step":6,"title":"Cath lab consideration","detail":"Urgent angiography for ischaemic trigger or cardiogenic shock; mechanical circulatory support assessment.","critical":true},
      {"step":7,"title":"Fluid balance and monitoring","detail":"Strict intake/output, daily weight, renal function and potassium monitoring; transition to oral therapy.","critical":false}
    ]$json$::jsonb,
    $json$["Furosemide 20-40 mg IV bolus","Nitroglycerin IV infusion for hypertensive pulmonary oedema","Noradrenaline infusion for hypotension","Dobutamine infusion for low cardiac output","Oxygen to keep SpO2 92-96%"]$json$::jsonb,
    TRUE, 30
),
(
    'ARRHYTHMIA', 'Tachyarrhythmia & Bradyarrhythmia', 'arrhythmia',
    $json$[
      {"step":1,"title":"Stability assessment","detail":"Pulse, BP, conscious level, chest pain and heart failure signs; attach defibrillator and obtain 12-lead ECG.","critical":true},
      {"step":2,"title":"Unstable tachyarrhythmia","detail":"Synchronised cardioversion for unstable narrow or wide complex tachycardia; follow ACLS algorithm.","critical":true},
      {"step":3,"title":"Stable SVT","detail":"Vagal manoeuvres then adenosine 6 mg IV rapid push; repeat 12 mg if needed.","critical":true},
      {"step":4,"title":"Atrial fibrillation","detail":"Rate control with beta-blocker or diltiazem; anticoagulation per CHA2DS2-VASc; rhythm control if symptomatic or recent onset.","critical":false},
      {"step":5,"title":"Wide complex tachycardia","detail":"Treat as VT: amiodarone 300 mg IV over 10-20 minutes after cardioversion if unstable; procainamide alternative.","critical":true},
      {"step":6,"title":"Bradyarrhythmia","detail":"Atropine 0.5 mg IV, transcutaneous pacing for high-grade AV block; prepare transvenous pacing.","critical":true},
      {"step":7,"title":"Electrolytes and reversible causes","detail":"Check potassium, magnesium, thyroid, digoxin and ischaemia; correct abnormalities.","critical":false}
    ]$json$::jsonb,
    $json$["Adenosine 6 mg IV rapid push (then 12 mg)","Amiodarone 300 mg IV over 10-20 min","Atropine 0.5 mg IV","Diltiazem 15-20 mg IV for AF rate control","Metoprolol 5 mg IV for AF rate control","Magnesium sulfate 2 g IV for torsades"]$json$::jsonb,
    TRUE, 40
),
(
    'PACEMAKER', 'Temporary & Permanent Pacemaker Implantation', 'pacing',
    $json$[
      {"step":1,"title":"Indication and consent","detail":"Confirm symptomatic bradycardia, high-grade AV block or sinus node dysfunction; document consent and anticoagulation plan.","critical":true},
      {"step":2,"title":"Pre-procedure checks","detail":"Fasting status, coagulation profile, renal function, antibiotics prophylaxis and pacing system selection.","critical":true},
      {"step":3,"title":"Venous access","detail":"Cephalic cutdown or axillary/subclavian puncture under fluoroscopy; confirm venous placement.","critical":true},
      {"step":4,"title":"Lead placement and thresholds","detail":"Right atrial/right ventricular lead positioning; check sensing, capture threshold and impedance.","critical":true},
      {"step":5,"title":"Pulse generator pocket","detail":"Prepectoral pocket, secure leads, connect generator and confirm programming.","critical":true},
      {"step":6,"title":"Closure and wound care","detail":"Layered closure, sterile dressing, antibiotic prophylaxis and chest X-ray to exclude pneumothorax.","critical":false},
      {"step":7,"title":"Post-procedure monitoring","detail":"ECG, device check, wound review, activity restrictions and follow-up programming appointment.","critical":false}
    ]$json$::jsonb,
    $json$["Cefazolin 2 g IV 30 min before incision","Clindamycin 600 mg IV if cephalosporin allergy","Paracetamol 1 g IV/PO for analgesia","Local anaesthetic: lidocaine 1-2%"]$json$::jsonb,
    TRUE, 50
),
(
    'STRUCTURAL_HEART', 'Structural Heart Intervention (TAVR / ASD / VSD / PDA)', 'structural',
    $json$[
      {"step":1,"title":"Multidisciplinary team review","detail":"Cardiology, cardiac surgery, imaging and anaesthesia review of indications, anatomy and risk scores.","critical":true},
      {"step":2,"title":"Pre-procedure imaging","detail":"Echo, CT angiography and sizing of device; assess access vessels and annular dimensions.","critical":true},
      {"step":3,"title":"Consent and blood products","detail":"Detailed consent including stroke, bleeding, vascular injury and conversion to surgery; cross-match and ICU bed.","critical":true},
      {"step":4,"title":"Anaesthesia and access","detail":"General anaesthesia or conscious sedation; femoral arterial and venous access with ultrasound guidance.","critical":true},
      {"step":5,"title":"Device deployment","detail":"Fluoroscopy and TEE guidance for positioning, deployment and assessment of seal/paravalvular leak.","critical":true},
      {"step":6,"title":"Completion assessment","detail":"Check gradients, valve function, conduction rhythm and vascular access hemostasis.","critical":true},
      {"step":7,"title":"Post-procedure care","detail":"ICU monitoring, ECG for conduction block, echo, dual antiplatelet or anticoagulation plan and follow-up.","critical":false}
    ]$json$::jsonb,
    $json$["Cefazolin 2 g IV prophylaxis","Heparin IV per ACT target","Atropine 0.5 mg IV standby for conduction block","Noradrenaline infusion standby","Aspirin 75 mg PO daily post-procedure"]$json$::jsonb,
    TRUE, 60
),
(
    'PERIPHERAL_VASCULAR', 'Peripheral Vascular Intervention', 'peripheral',
    $json$[
      {"step":1,"title":"Clinical and vascular assessment","detail":"ABI, duplex ultrasound, symptoms and tissue loss; assess renal function and contrast risk.","critical":false},
      {"step":2,"title":"Antiplatelet and anticoagulation","detail":"Aspirin and statin; unfractionated heparin during intervention per ACT.","critical":true},
      {"step":3,"title":"Access and angiography","detail":"Contralateral femoral or radial/brachial access; diagnostic angiogram and lesion characterisation.","critical":true},
      {"step":4,"title":"Lesion crossing and preparation","detail":"Guidewire crossing, balloon angioplasty, atherectomy or thrombectomy as appropriate.","critical":true},
      {"step":5,"title":"Stenting or drug-coated balloon","detail":"Select stent or DCB based on lesion length, calcification and vessel territory; confirm runoff.","critical":true},
      {"step":6,"title":"Access hemostasis","detail":"Manual compression or closure device; monitor for haematoma, pseudoaneurysm and distal pulses.","critical":false},
      {"step":7,"title":"Post-procedure plan","detail":"DAPT/anticoagulation, statin, wound care, walking programme and surveillance duplex.","critical":false}
    ]$json$::jsonb,
    $json$["Aspirin 75-325 mg PO","Clopidogrel 75 mg PO daily post-stenting","Atorvastatin 40-80 mg PO","Unfractionated heparin IV per ACT","Cilostazol 100 mg PO BD for claudication (if indicated)"]$json$::jsonb,
    TRUE, 70
)
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'cathlab', 'read', 'case', 'View cath lab cases, contrast consents, consumables and protocols'),
    (gen_random_uuid(), 'cathlab', 'write', 'case', 'Manage cath lab cases, status, reports, consents and consumable billing'),
    (gen_random_uuid(), 'cathlab', 'manage', 'protocol', 'Manage cath lab clinical protocols')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'cathlab:read:case'),
        ('SYSTEM_ADMIN', 'cathlab:write:case'),
        ('SYSTEM_ADMIN', 'cathlab:manage:protocol'),
        ('HOSPITAL_ADMIN', 'cathlab:read:case'),
        ('HOSPITAL_ADMIN', 'cathlab:write:case'),
        ('HOSPITAL_ADMIN', 'cathlab:manage:protocol'),
        ('DOCTOR', 'cathlab:read:case'),
        ('DOCTOR', 'cathlab:write:case'),
        ('NURSE', 'cathlab:read:case'),
        ('NURSE', 'cathlab:write:case'),
        ('CATH_LAB', 'cathlab:read:case'),
        ('CATH_LAB', 'cathlab:write:case'),
        ('CATH_LAB', 'cathlab:manage:protocol')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
