-- V271: Indian emergency permissions/grants + Indian emergency protocol seeds (idempotent).
-- Rollback note: delete seeded emergency.protocol rows and the added role grants.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'emergency', 'read', 'emergency', 'Read emergency registrations, MLC, EMS, protocols and emergency worklists'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'emergency' AND action = 'read' AND resource = 'emergency'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'emergency', 'write', 'emergency', 'Manage emergency registrations, MLC, brought-dead, EMS dispatch, protocols and cashless workflows'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'emergency' AND action = 'write' AND resource = 'emergency'
);

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'emergency:read:emergency'),
        ('SYSTEM_ADMIN', 'emergency:write:emergency'),
        ('HOSPITAL_ADMIN', 'emergency:read:emergency'),
        ('HOSPITAL_ADMIN', 'emergency:write:emergency'),
        ('DEPARTMENT_ADMIN', 'emergency:read:emergency'),
        ('DEPARTMENT_ADMIN', 'emergency:write:emergency'),
        ('DOCTOR', 'emergency:read:emergency'),
        ('DOCTOR', 'emergency:write:emergency'),
        ('NURSE', 'emergency:read:emergency'),
        ('NURSE', 'emergency:write:emergency'),
        ('RECEPTIONIST', 'emergency:read:emergency'),
        ('RECEPTIONIST', 'emergency:write:emergency'),
        ('QMS_OFFICER', 'emergency:read:emergency'),
        ('QMS_OFFICER', 'emergency:write:emergency'),
        ('CMO', 'emergency:read:emergency'),
        ('CMO', 'emergency:write:emergency'),
        ('BILLING_STAFF', 'emergency:read:emergency'),
        ('CASHIER', 'emergency:read:emergency'),
        ('READ_ONLY_VIEWER', 'emergency:read:emergency')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Clinical order sets linked from the emergency protocols (global templates, additive).
INSERT INTO clinical.order_set_template (id, hospital_id, code, name, description, category, is_active)
VALUES
    ('11111111-1111-4111-8111-1111111111a1', NULL, 'OS-POISONING', 'Acute Poisoning Orders', 'Emergency poisoning initial workup and antidote orders', 'emergency', TRUE),
    ('11111111-1111-4111-8111-1111111111a2', NULL, 'OS-SNAKEBITE', 'Snake Bite Orders', 'Emergency snake bite workup, ASV and monitoring orders', 'emergency', TRUE),
    ('11111111-1111-4111-8111-1111111111a3', NULL, 'OS-RABIES', 'Rabies Prophylaxis Orders', 'Animal bite wound care and rabies PEP orders', 'emergency', TRUE),
    ('11111111-1111-4111-8111-1111111111a4', NULL, 'OS-DENGUE', 'Dengue Orders', 'Dengue workup, fluids and monitoring orders', 'emergency', TRUE),
    ('11111111-1111-4111-8111-1111111111a5', NULL, 'OS-MALARIA', 'Malaria Orders', 'Malaria smear/RDT and antimalarial orders', 'emergency', TRUE),
    ('11111111-1111-4111-8111-1111111111a6', NULL, 'OS-TRAUMA', 'Major Trauma Orders', 'ATLS trauma initial workup, blood and analgesia orders', 'emergency', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_set_item (id, template_id, order_type, order_code, order_name, default_priority, default_instructions, sort_order)
VALUES
    ('22222222-2222-4222-8222-2222222a0001', '11111111-1111-4111-8111-1111111111a1', 'lab', 'RBS', 'Capillary glucose', 'stat', NULL, 1),
    ('22222222-2222-4222-8222-2222222a0002', '11111111-1111-4111-8111-1111111111a1', 'lab', 'ECG-12', '12-lead ECG', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-2222222a0003', '11111111-1111-4111-8111-1111111111a1', 'lab', 'ELECTROLYTES', 'Serum electrolytes and renal function', 'stat', NULL, 3),
    ('22222222-2222-4222-8222-2222222a0004', '11111111-1111-4111-8111-1111111111a1', 'medication', 'ACTIVATED-CHARCOAL', 'Activated charcoal if indicated', 'stat', 'Only if airway protected and within 1 hour', 4),
    ('22222222-2222-4222-8222-2222222a0011', '11111111-1111-4111-8111-1111111111a2', 'lab', '20WBCT', '20-minute whole blood clotting test', 'stat', 'Repeat at 6 hours after ASV', 1),
    ('22222222-2222-4222-8222-2222222a0012', '11111111-1111-4111-8111-1111111111a2', 'lab', 'COAG', 'PT/INR, aPTT and fibrinogen', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-2222222a0013', '11111111-1111-4111-8111-1111111111a2', 'medication', 'ASV', 'Anti-snake venom 10 vials IV over 1 hour', 'stat', 'Keep adrenaline ready; observe for anaphylaxis', 3),
    ('22222222-2222-4222-8222-2222222a0014', '11111111-1111-4111-8111-1111111111a2', 'procedure', 'OBSERVE-24H', 'Observe for 24 hours', 'routine', NULL, 4),
    ('22222222-2222-4222-8222-2222222a0021', '11111111-1111-4111-8111-1111111111a3', 'procedure', 'WOUND-WASH', 'Wound wash with soap and running water 15 min', 'stat', NULL, 1),
    ('22222222-2222-4222-8222-2222222a0022', '11111111-1111-4111-8111-1111111111a3', 'medication', 'ARV', 'Anti-rabies vaccine day 0', 'stat', 'Schedule days 0, 3, 7, 14, 28', 2),
    ('22222222-2222-4222-8222-2222222a0023', '11111111-1111-4111-8111-1111111111a3', 'medication', 'RIG', 'Rabies immunoglobulin for category III exposure', 'stat', 'Infiltrate around wound', 3),
    ('22222222-2222-4222-8222-2222222a0024', '11111111-1111-4111-8111-1111111111a3', 'medication', 'TETANUS', 'Tetanus toxoid / immunoglobulin as indicated', 'routine', NULL, 4),
    ('22222222-2222-4222-8222-2222222a0031', '11111111-1111-4111-8111-1111111111a4', 'lab', 'CBC', 'Complete blood count with haematocrit', 'stat', 'Repeat 4-6 hourly in critical phase', 1),
    ('22222222-2222-4222-8222-2222222a0032', '11111111-1111-4111-8111-1111111111a4', 'lab', 'NS1', 'Dengue NS1 antigen / IgM', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-2222222a0033', '11111111-1111-4111-8111-1111111111a4', 'medication', 'NS-BOLUS', 'IV isotonic crystalloid per dengue protocol', 'stat', 'Titrate to urine output and HCT', 3),
    ('22222222-2222-4222-8222-2222222a0034', '11111111-1111-4111-8111-1111111111a4', 'medication', 'PARACETAMOL', 'Paracetamol 500-650 mg PO', 'routine', 'Avoid NSAIDs/aspirin', 4),
    ('22222222-2222-4222-8222-2222222a0041', '11111111-1111-4111-8111-1111111111a5', 'lab', 'MALARIA-RDT', 'Malaria rapid diagnostic test and smear', 'stat', NULL, 1),
    ('22222222-2222-4222-8222-2222222a0042', '11111111-1111-4111-8111-1111111111a5', 'medication', 'ARTESUNATE', 'IV artesunate for severe malaria', 'stat', '2.4 mg/kg at 0, 12, 24 h then daily', 2),
    ('22222222-2222-4222-8222-2222222a0043', '11111111-1111-4111-8111-1111111111a5', 'lab', 'G6PD', 'G6PD screen before primaquine', 'routine', NULL, 3),
    ('22222222-2222-4222-8222-2222222a0044', '11111111-1111-4111-8111-1111111111a5', 'lab', 'RENAL', 'Renal and hepatic function panel', 'stat', NULL, 4),
    ('22222222-2222-4222-8222-2222222a0051', '11111111-1111-4111-8111-1111111111a6', 'procedure', 'PRIMARY-SURVEY', 'ATLS primary survey', 'stat', 'A-B-C-D-E with cervical spine protection', 1),
    ('22222222-2222-4222-8222-2222222a0052', '11111111-1111-4111-8111-1111111111a6', 'imaging', 'FAST', 'FAST ultrasound', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-2222222a0053', '11111111-1111-4111-8111-1111111111a6', 'lab', 'GROUP-CROSSMATCH', 'Blood group and crossmatch', 'stat', NULL, 3),
    ('22222222-2222-4222-8222-2222222a0054', '11111111-1111-4111-8111-1111111111a6', 'medication', 'TXA', 'Tranexamic acid 1 g IV over 10 min', 'stat', 'Within 3 hours of injury', 4)
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.protocol (id, hospital_id, code, name, category, summary, steps, linked_order_set_code, stock_keywords, is_active)
VALUES
    ('00000000-0000-0000-0000-0000000e0001', NULL, 'EM-POISONING', 'Acute Poisoning', 'toxinology',
     'Initial stabilisation, decontamination decision, poison-specific antidote and observation.',
     E'1. ABCDE, secure airway and obtain IV access; check glucose and SpO2.\n2. Identify agent, amount, route and time; bring container/vomit sample.\n3. Activated charcoal only if airway protected and within 1 hour (not in corrosive/hydrocarbon ingestion).\n4. Organophosphate: atropine doubling doses until secretions dry; pralidoxime 1-2 g IV over 30 min.\n5. Paracetamol overdose: N-acetylcysteine per nomogram; check LFT and INR.\n6. Gastric lavage only for life-threatening recent ingestion with protected airway.\n7. Serial vitals, ECG, electrolytes, renal/hepatic profile; psychiatry review for self-harm.',
     'OS-POISONING', 'activated charcoal,atropine,pralidoxime,n-acetylcysteine,naloxone', TRUE),
    ('00000000-0000-0000-0000-0000000e0002', NULL, 'EM-SNAKEBITE', 'Snake Bite / Envenomation', 'toxinology',
     'Immobilise, monitor for neurotoxicity/coagulopathy and give anti-snake venom early when indicated.',
     E'1. Immobilise limb, remove rings/constrictions, keep patient calm; do NOT incise or use tourniquet.\n2. Assess airway, breathing, neurotoxicity (ptosis, bulbar palsy) and 20-minute whole blood clotting test (20WBCT).\n3. Establish IV access; draw blood for CBC, coag profile, renal function, electrolytes, CK.\n4. Indications for anti-snake venom: systemic envenomation, coagulopathy/20WBCT non-clotting, neurotoxicity, progressive local swelling.\n5. Anti-snake venom 10 vials IV over 1 hour (neurotoxic 10 vials; adjust per national protocol), keep adrenaline ready.\n6. Monitor for anaphylaxis; repeat 20WBCT at 6 hours; repeat ASV if coagulopathy persists.\n7. Neostigmine + atropine for neurotoxic bites with respiratory support; tetanus prophylaxis; observe 24 hours.',
     'OS-SNAKEBITE', 'anti snake venom,anti-snake venom,asv,adrenaline,neostigmine', TRUE),
    ('00000000-0000-0000-0000-0000000e0003', NULL, 'EM-RABIES', 'Animal Bite / Rabies Prophylaxis', 'infection',
     'Wound washing, rabies vaccine schedule, rabies immunoglobulin for category III exposures and tetanus cover.',
     E'1. Wash wound thoroughly with soap and running water for 15 minutes; apply povidone-iodine/ethanol.\n2. Do not suture immediately; avoid tight dressing; debridement if needed; tetanus toxoid/immunoglobulin as indicated.\n3. Category I: lick intact skin - no PEP. Category II: nibbling/abrasion - vaccine. Category III: transdermal bite/scratch, mucous membrane, bat exposure - vaccine + RIG.\n4. Rabies vaccine: IM 0.5/1 mL on days 0, 3, 7, 14, 28 (or intradermal per national schedule).\n5. Rabies immunoglobulin infiltrate around wound (equine 40 IU/kg or human 20 IU/kg), remaining IM distant from vaccine site.\n6. Antibiotics for contaminated/bite wounds; analgesia; advise wound care and follow-up dates.\n7. Notify and counsel on completion of full schedule.',
     'OS-RABIES', 'anti rabies,anti-rabies,rabies vaccine,rabies immunoglobulin,rig,tetanus', TRUE),
    ('00000000-0000-0000-0000-0000000e0004', NULL, 'EM-DENGUE', 'Dengue Fever / Warning Signs', 'infection',
     'Fluid management by phase, warning-sign recognition and platelet/haematocrit monitoring without routine platelet transfusion.',
     E'1. Confirm with NS1/IgM or CBC; classify as dengue without/with warning signs or severe dengue.\n2. Group A (no warning signs, tolerating oral): oral fluids, paracetamol, daily CBC; avoid NSAIDs/aspirin.\n3. Group B (warning signs): admit, IV isotonic crystalloid 5-7 mL/kg/h for 1-2 h then taper; monitor HCT and urine output.\n4. Warning signs: abdominal pain, persistent vomiting, mucosal bleed, lethargy, hepatomegaly >2 cm, rising HCT with falling platelets.\n5. Severe dengue: shock - 10-20 mL/kg bolus, early ICU, vasopressors if refractory; avoid unnecessary platelet/FFP unless significant bleeding.\n6. Monitor HCT every 4-6 h in critical phase; watch for fluid overload.\n7. Notify as per local rules; discharge advice for warning signs.',
     'OS-DENGUE', 'paracetamol,normal saline,ringer lactate,platelet', TRUE),
    ('00000000-0000-0000-0000-0000000e0005', NULL, 'EM-MALARIA', 'Malaria / Severe Malaria', 'infection',
     'Rapid diagnostic test, artemisinin-based combination therapy for uncomplicated and IV artesunate for severe malaria.',
     E'1. RDT and thick/thin smear; assess severity (cerebral, respiratory distress, shock, AKI, jaundice, bleeding, high parasitaemia).\n2. Severe malaria: IV artesunate 2.4 mg/kg at 0, 12, 24 h then daily; switch to oral ACT when tolerating.\n3. Uncomplicated P. falciparum: ACT (artemether-lumefantrine or artesunate-amodiaquine) with primaquine single dose after G6PD check.\n4. P. vivax: chloroquine 25 mg/kg over 3 days + primaquine 0.25 mg/kg daily for 14 days (check G6PD).\n5. Supportive care: glucose, fluids, antipyretics, treat seizures, renal replacement if indicated.\n6. Monitor parasitaemia, CBC, renal/hepatic function, glucose.\n7. Notify and follow-up.',
     'OS-MALARIA', 'artesunate,artemether,chloroquine,primaquine', TRUE),
    ('00000000-0000-0000-0000-0000000e0006', NULL, 'EM-TRAUMA', 'Major Trauma / ATLS Primary Survey', 'trauma',
     'ATLS primary survey, resuscitation, trauma team activation and early definitive disposition.',
     E'1. Pre-alert and trauma team activation for high-energy mechanism or physiologic compromise.\n2. A: airway with cervical spine protection; B: oxygen, auscultate, needle decompression for tension pneumothorax; C: two large-bore IVs, blood availability, permissive hypotension; D: GCS/pupils; E: exposure and log-roll.\n3. Adjuncts: monitors, ECG, pulse oximetry, urinary catheter, gastric tube, FAST, portable CXR/pelvis.\n4. Secondary survey: head-to-toe with AMPLE history; splint fractures; keep warm.\n5. Activation: blood bank, OT, ICU/bed and billing as needed.\n6. Tetanus prophylaxis, analgesia, antibiotics for open fractures; imaging per protocol.\n7. Document injury severity score and disposition.',
     'OS-TRAUMA', 'tranexamic acid,normal saline,blood', TRUE),
    ('00000000-0000-0000-0000-0000000e0007', NULL, 'EM-MASSCASUALTY', 'Mass Casualty / MCI Command', 'disaster',
     'Triage zones, START/colour tagging, command structure and resource activation during a mass-casualty incident.',
     E'1. Declare MCI and appoint incident command lead; establish triage, treatment, transport and morgue zones.\n2. Triage using START/colour tags: RED immediate, YELLOW delayed, GREEN minor, BLACK deceased/expectant.\n3. Activate beds, OT, blood bank and billing worklists from the mass-casualty command panel.\n4. Keep a casualty register with unique incident tags; link each casualty to a trauma registry entry.\n5. Resuscitate RED first; move GREEN to fast-track/minor area; keep BLACK in designated area with dignity.\n6. Communicate bed/blood/OT capacity to command; track arrivals from EMS dispatch.\n7. Stand down when all casualties are dispositioned; conduct hot debrief and document.',
     'OS-SEPSIS6', 'blood,anti snake venom,anti-rabies', TRUE)
ON CONFLICT (id) DO NOTHING;
