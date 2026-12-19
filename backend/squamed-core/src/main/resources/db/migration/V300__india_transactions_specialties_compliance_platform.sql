-- V300: Indian multispecialty hospital transactional demo data - specialties, compliance, HR, finance, platform.
-- Idempotent: deterministic ids / natural keys with ON CONFLICT DO NOTHING. Compatible with V001-V299 and seed scripts.
-- Flyway shares one connection across migrations; clear temp tables left by earlier migrations.
DROP TABLE IF EXISTS pg_temp._aiipd;
DROP TABLE IF EXISTS pg_temp._anc;
DROP TABLE IF EXISTS pg_temp._chemo;
DROP TABLE IF EXISTS pg_temp._consent;
DROP TABLE IF EXISTS pg_temp._d;
DROP TABLE IF EXISTS pg_temp._dial;
DROP TABLE IF EXISTS pg_temp._dialses;
DROP TABLE IF EXISTS pg_temp._doc;
DROP TABLE IF EXISTS pg_temp._donor;
DROP TABLE IF EXISTS pg_temp._evalds;
DROP TABLE IF EXISTS pg_temp._exit;
DROP TABLE IF EXISTS pg_temp._extref;
DROP TABLE IF EXISTS pg_temp._h;
DROP TABLE IF EXISTS pg_temp._ipd;
DROP TABLE IF EXISTS pg_temp._labour;
DROP TABLE IF EXISTS pg_temp._lic;
DROP TABLE IF EXISTS pg_temp._micro;
DROP TABLE IF EXISTS pg_temp._nicu;
DROP TABLE IF EXISTS pg_temp._nreq;
DROP TABLE IF EXISTS pg_temp._onco;
DROP TABLE IF EXISTS pg_temp._paed;
DROP TABLE IF EXISTS pg_temp._pat;
DROP TABLE IF EXISTS pg_temp._prun;
DROP TABLE IF EXISTS pg_temp._pspec;
DROP TABLE IF EXISTS pg_temp._puser;
DROP TABLE IF EXISTS pg_temp._radord2;
DROP TABLE IF EXISTS pg_temp._staff;
DROP TABLE IF EXISTS pg_temp._tele;
DROP TABLE IF EXISTS pg_temp._telerad;
DROP TABLE IF EXISTS pg_temp._telerad_assign;
DROP TABLE IF EXISTS pg_temp._therapy;
DROP TABLE IF EXISTS pg_temp._transf;
DROP TABLE IF EXISTS pg_temp._unit;


CREATE OR REPLACE FUNCTION pg_temp.sq_id(txt text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$
  SELECT (substr(h,1,8)||'-'||substr(h,9,4)||'-4'||substr(h,14,3)||'-8'||substr(h,18,3)||'-'||substr(h,21,12))::uuid
  FROM (SELECT md5(txt) AS h) s
$$;

CREATE TEMP TABLE _h AS
SELECT CASE code WHEN 'DEMO-KOCHI' THEN 'KOCHI' WHEN 'DEMO-DELHI' THEN 'DELHI' ELSE code END AS hcode,
       id AS hid, city, region AS state, postal_code AS pin,
       CASE code WHEN 'DEMO' THEN 'PUN' WHEN 'DEMO-KOCHI' THEN 'KOC' ELSE 'DEL' END AS pfx,
       CASE code WHEN 'DEMO' THEN '27AAECS1234A1Z5' WHEN 'DEMO-KOCHI' THEN '32AAECS1234A1Z8' ELSE '07AAECS1234A1Z2' END AS gstin
FROM hospital_config.hospital WHERE code IN ('DEMO','DEMO-KOCHI','DEMO-DELHI');

CREATE TEMP TABLE _d AS
SELECT h.hcode, d.code AS dcode, d.id AS did, d.name AS dname
FROM hospital_config.department d JOIN _h h ON h.hid = d.hospital_id;

CREATE TEMP TABLE _doc AS
SELECT h.hcode, h.hid, e.id AS emp_id, e.user_id, e.first_name||' '||e.last_name AS dname,
       (SELECT d.dcode FROM _d d WHERE d.hcode=h.hcode AND d.dname=e.department LIMIT 1) AS dcode,
       (SELECT d.did FROM _d d WHERE d.hcode=h.hcode AND d.dname=e.department LIMIT 1) AS did,
       e.license_number AS reg_no, e.qualification AS qual, e.email
FROM master_data.employee e JOIN _h h ON h.hid=e.hospital_id
WHERE e.code LIKE 'TRX-%' AND e.designation LIKE 'Consultant%' AND e.code LIKE '%DOC-%';

CREATE TEMP TABLE _staff AS
SELECT h.hcode, h.hid, e.id AS emp_id, e.user_id, e.first_name||' '||e.last_name AS sname, e.code, e.designation
FROM master_data.employee e JOIN _h h ON h.hid=e.hospital_id
WHERE e.code LIKE 'TRX-%';

CREATE TEMP TABLE _pat AS
SELECT cast(right(pr.mrn,4) as int) AS seq,
       CASE WHEN pr.mrn LIKE 'INP-PUN-%' THEN 'DEMO' WHEN pr.mrn LIKE 'INP-KOC-%' THEN 'KOCHI' ELSE 'DELHI' END AS hcode,
       pr.hospital_id AS hid,
       CASE WHEN pr.mrn LIKE 'INP-PUN-%' THEN 'PUN' WHEN pr.mrn LIKE 'INP-KOC-%' THEN 'KOC' ELSE 'DEL' END AS pfx,
       pr.id AS pid, pr.mrn, trim(pr.first_name||COALESCE(' '||pr.middle_name,'')||' '||pr.last_name) AS name,
       pr.first_name, pr.last_name, pr.gender, pr.date_of_birth AS dob, pr.age_years AS age, pr.phone,
       pr.city, pr.postal_code AS pin, pr.blood_group AS blood, pr.language_preference AS lang,
       pr.religion, pr.occupation, pr.father_name, pr.spouse_name, pr.emergency_contact_name, pr.emergency_contact_phone,
       pr.address_line1 AS address, pr.insurance_company AS insurer, pr.insurance_policy_no AS policy_no,
       pr.insurance_member_id AS member_id, pr.insurance_plan AS plan,
       (SELECT id_value FROM patient.patient_identifier pi WHERE pi.patient_id=pr.id AND pi.id_type='ABHA' LIMIT 1) AS abha,
       (SELECT id_value FROM patient.patient_identifier pi WHERE pi.patient_id=pr.id AND pi.id_type='AADHAAR' LIMIT 1) AS aadhaar,
       pol.id AS policy_id, pay.id AS payer_id, pay.code AS payer_code, pay.name AS payer_name
FROM patient.patient_record pr
LEFT JOIN LATERAL (SELECT * FROM insurance.policy p WHERE p.patient_id=pr.id LIMIT 1) pol ON true
LEFT JOIN insurance.payer pay ON pay.id=pol.payer_id
WHERE pr.mrn LIKE 'INP-PUN-%' OR pr.mrn LIKE 'INP-KOC-%' OR pr.mrn LIKE 'INP-DEL-%';

CREATE TEMP TABLE _ipd AS
SELECT a.id AS adm_id, a.hospital_id AS hid, a.patient_id AS pid, p.seq, p.hcode, p.pfx, p.name AS pname, p.gender AS pgender,
       p.age AS page, p.phone AS pphone, p.blood AS pblood, a.status, a.admitted_at, a.discharged_at, a.discharge_type,
       a.admission_type, a.payer_type, a.payer_name, a.policy_id, a.preauth_id, a.estimated_cost, a.bed_id, a.ward_id, a.room_id,
       a.attending_doctor_id AS doc_id, a.admission_diagnosis AS dx_name,
       (SELECT d.dcode FROM _doc d WHERE d.user_id=a.attending_doctor_id LIMIT 1) AS dcode,
       (SELECT d.dname FROM _doc d WHERE d.user_id=a.attending_doctor_id LIMIT 1) AS dname,
       w.code AS ward_code, w.name AS ward_name, r.code AS room_code, r.type AS room_type, r.tariff_per_day AS room_tariff,
       b.label AS bed_label,
       pg_temp.sq_id('ipd-visit-'||p.seq) AS visit_id, pg_temp.sq_id('ipd-enc-'||p.seq) AS enc_id
FROM ipd.admission a
JOIN patient.patient_record pr ON pr.id=a.patient_id
JOIN _pat p ON p.pid=a.patient_id
LEFT JOIN hospital_config.bed b ON b.id=a.bed_id
LEFT JOIN hospital_config.ward w ON w.id=a.ward_id
LEFT JOIN hospital_config.room r ON r.id=a.room_id
WHERE pr.mrn LIKE 'INP-PUN-%' OR pr.mrn LIKE 'INP-KOC-%' OR pr.mrn LIKE 'INP-DEL-%';

-- ---------- Maternity & NICU ----------
CREATE TEMP TABLE _anc AS
SELECT p.*, pg_temp.sq_id('anc-'||p.seq) AS anc_id,
       1 + (p.seq % 3) AS gravida, (p.seq % 3) AS para, CASE WHEN p.seq%9=0 THEN 1 ELSE 0 END AS abortions, (p.seq % 3) AS living,
       (CURRENT_DATE - (28 + (p.seq % 12)) * 7) AS lmp, (CURRENT_DATE + (40 - 28 - (p.seq % 12)) * 7) AS edd,
       CASE WHEN p.age > 35 OR p.seq % 5 = 0 THEN true ELSE false END AS high_risk
FROM _pat p
WHERE p.gender='female' AND p.age BETWEEN 19 AND 44;

INSERT INTO maternity.anc_registration (id, hospital_id, patient_id, gravida, para, abortions, living_children, lmp_date, edd_date, height_cm, booking_weight_kg, blood_group, risk_factors, high_risk, status, notes)
SELECT a.anc_id, a.hid, a.pid, a.gravida, a.para, a.abortions, a.living, a.lmp, a.edd, 152 + (a.seq % 12), 54 + (a.seq % 18), a.blood,
       CASE WHEN a.high_risk THEN 'Advanced maternal age; borderline GDM' ELSE 'No high-risk factors' END, a.high_risk, 'active', 'Antenatal registration at booking visit'
FROM _anc a
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.anc_visit (id, hospital_id, registration_id, patient_id, visit_date, gestational_age_weeks, weight_kg, bp_systolic, bp_diastolic, urine_albumin, urine_sugar, hemoglobin, fundal_height_cm, fetal_heart_rate, risk_factors, notes, recorded_by)
SELECT pg_temp.sq_id('ancvisit-'||a.seq||'-'||n.n), a.hid, a.anc_id, a.pid, CURRENT_DATE - ((12 - n.n*3) * 7), 28 + n.n*2 - 2,
       54 + (a.seq % 18) + n.n, 112 + (a.seq%12), 72 + (a.seq%8), 'nil', 'nil', 10.6 + n.n*0.2, 26 + n.n*3, 136 + (a.seq+n.n)%12,
       CASE WHEN a.high_risk THEN 'Advanced maternal age' ELSE NULL END, 'Routine ANC visit; fetal movements good', a.hid
FROM _anc a CROSS JOIN generate_series(1,3) AS n(n)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _labour AS
SELECT a.*, pg_temp.sq_id('labour-'||a.seq) AS labour_id, row_number() OVER (ORDER BY a.seq) AS lrn
FROM _anc a WHERE a.seq % 3 = 0;

INSERT INTO maternity.labour_admission (id, hospital_id, registration_id, patient_id, admission_id, admitted_at, gestation_weeks, cervical_dilation_cm, effacement_percent, station, membrane_status, contractions_per_10min, fetal_heart_rate, bp_systolic, bp_diastolic, risk_factors, status, notes)
SELECT l.labour_id, l.hid, l.anc_id, l.pid, (SELECT i.adm_id FROM _ipd i WHERE i.pid=l.pid LIMIT 1),
       CURRENT_DATE - ((l.seq % 5) + 1) + interval '6 hours', 38 + (l.seq % 3), 4 + (l.seq % 4), 60 + (l.seq%3)*10, '0', 'ruptured', 3 + (l.seq%3), 138 + (l.seq%6), 118, 76,
       CASE WHEN l.high_risk THEN 'GDM; previous LSCS' ELSE 'None' END, CASE WHEN l.seq % 11 = 0 THEN 'active' ELSE 'delivered' END, 'Admitted in active labour'
FROM _labour l
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.partogram_entry (id, hospital_id, labour_admission_id, patient_id, recorded_at, cervical_dilation_cm, descent_station, effacement_percent, contractions_per_10min, contraction_duration_sec, fetal_heart_rate, bp_systolic, bp_diastolic, pulse, temperature, urine_output_ml, amniotic_fluid, oxytocin_units, recorded_by)
SELECT pg_temp.sq_id('partogram-'||l.seq||'-'||n.n), l.hid, l.labour_id, l.pid,
       CURRENT_DATE - ((l.seq % 5) + 1) + interval '6 hours' + ((n.n-1)*2 || ' hours')::interval,
       4 + n.n + (l.seq%2), CASE WHEN n.n<2 THEN '-1' ELSE '0' END, 60 + n.n*10, 3 + n.n, 35 + n.n*5, 136 + (l.seq+n.n)%12,
       116 + n.n*2, 74 + n.n, 82 + n.n*3, 37.0, 120, 'clear', CASE WHEN n.n>=2 THEN 2.5 ELSE 0 END, l.hid
FROM _labour l CROSS JOIN generate_series(1,3) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.labour_stage (id, hospital_id, labour_admission_id, patient_id, stage, started_at, ended_at, duration_min, notes, recorded_by)
SELECT pg_temp.sq_id('lst-'||l.seq||'-'||s.n), l.hid, l.labour_id, l.pid, s.stage,
       CURRENT_DATE - ((l.seq % 5) + 1) + interval '6 hours' + ((s.n-1)*3 || ' hours')::interval,
       CURRENT_DATE - ((l.seq % 5) + 1) + interval '6 hours' + ((s.n)*3 || ' hours')::interval, 180,
       'Stage '||s.n||' progress documented on partogram', l.hid
FROM _labour l CROSS JOIN (VALUES (1,'first_stage'),(2,'second_stage'),(3,'third_stage')) AS s(n,stage)
WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.ctg_tracing (id, hospital_id, labour_admission_id, patient_id, recorded_at, baseline_fhr, variability, accelerations, decelerations, contractions_per_10min, category, notes, recorded_by)
SELECT pg_temp.sq_id('ctg-'||l.seq||'-'||n.n), l.hid, l.labour_id, l.pid, CURRENT_DATE - ((l.seq%5)+1) + interval '8 hours' + ((n.n-1)*30 || ' minutes')::interval,
       138 + (l.seq%5), 'moderate', 2, 'none', 3 + n.n, 'Category I', 'Reactive CTG tracing', l.hid
FROM _labour l CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.delivery_record (id, hospital_id, labour_admission_id, registration_id, patient_id, delivered_at, delivery_mode, presentation, outcome, blood_loss_ml, episiotomy, perineal_tear, complications, apgar_1, apgar_5, conducted_by, notes)
SELECT pg_temp.sq_id('delivery-'||l.seq), l.hid, l.labour_id, l.anc_id, l.pid,
       CURRENT_DATE - ((l.seq % 5) + 1) + interval '14 hours',
       CASE WHEN l.seq % 5 = 0 OR l.high_risk THEN 'lscs' ELSE 'vaginal' END, 'vertex', 'live_birth', 250 + (l.seq%4)*100,
       CASE WHEN l.seq % 5 <> 0 THEN true ELSE false END, CASE WHEN l.seq % 5 <> 0 THEN 'first_degree' ELSE NULL END,
       CASE WHEN l.seq % 5 = 0 THEN 'Previous LSCS - elective repeat caesarean' ELSE NULL END, 8, 9,
       (SELECT user_id FROM _doc d WHERE d.hcode=l.hcode AND d.dcode='OBG' LIMIT 1), 'Delivery conducted in labour room; mother and baby stable'
FROM _labour l WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.newborn_record (id, hospital_id, delivery_record_id, mother_patient_id, sex, weight_kg, length_cm, head_circumference_cm, apgar_1, apgar_5, apgar_10, resuscitation, feeding_type, status, nicu_admitted, notes)
SELECT pg_temp.sq_id('newborn-'||l.seq), l.hid, pg_temp.sq_id('delivery-'||l.seq), l.pid,
       CASE WHEN l.seq%2=0 THEN 'male' ELSE 'female' END,
       CASE WHEN l.seq%4=0 THEN 2.1 + (l.seq%3)*0.1 ELSE 2.8 + (l.seq%4)*0.1 END, 48 + (l.seq%4), 33 + (l.seq%3),
       8, 9, 9, CASE WHEN l.seq%4=0 THEN 'Neonatal resuscitation - brief PPV' ELSE 'Routine newborn care' END,
       'breastfeeding', 'alive', l.seq%4=0, 'Live born baby; anthropometry recorded'
FROM _labour l WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _nicu AS
SELECT l.*, pg_temp.sq_id('nicu-'||l.seq) AS nicu_id
FROM _labour l WHERE l.seq % 11 <> 0 AND l.seq % 4 = 0;

INSERT INTO maternity.nicu_admission (id, hospital_id, newborn_record_id, mother_patient_id, baby_name, admitted_at, indication, birth_weight_kg, current_weight_kg, status, bed_label, notes)
SELECT n.nicu_id, n.hid, pg_temp.sq_id('newborn-'||n.seq), n.pid, 'Baby of '||n.name, CURRENT_DATE - ((n.seq%5)+1) + interval '15 hours',
       'Low birth weight / preterm observation', 2.1, 2.15, 'admitted', 'R-NICU-B0'||(1 + n.seq%4), 'NICU admission for feeding support and observation'
FROM _nicu n
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.nicu_vitals (id, hospital_id, nicu_admission_id, recorded_at, temperature, heart_rate, respiratory_rate, spo2, bp_systolic, bp_diastolic, weight_kg, recorded_by)
SELECT pg_temp.sq_id('nicuvital-'||n.seq||'-'||k.n), n.hid, n.nicu_id, CURRENT_DATE - ((n.seq%5)+1) + interval '16 hours' + ((k.n*3) || ' hours')::interval,
       36.7, 138 + k.n*2, 44 + k.n, 96, 62, 38, 2.1 + k.n*0.02, n.hid
FROM _nicu n CROSS JOIN (VALUES (1),(2),(3)) AS k(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.nicu_feed (id, hospital_id, nicu_admission_id, fed_at, feed_type, route, volume_ml, tolerance, recorded_by)
SELECT pg_temp.sq_id('nicufeed-'||n.seq||'-'||k.n), n.hid, n.nicu_id, CURRENT_DATE - ((n.seq%5)+1) + interval '17 hours' + ((k.n*3) || ' hours')::interval,
       'expressed breast milk', 'NG tube', 10 + k.n*5, 'good', n.hid
FROM _nicu n CROSS JOIN (VALUES (1),(2),(3)) AS k(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.nicu_flowsheet (id, hospital_id, nicu_admission_id, recorded_at, shift, intake_ml, output_ml, urine_ml, stool_ml, phototherapy, oxygen_support, weight_kg, notes, recorded_by)
SELECT pg_temp.sq_id('nicuflow-'||n.seq||'-'||k.n), n.hid, n.nicu_id, CURRENT_DATE - ((n.seq%5)+1) + interval '18 hours' + ((k.n*6) || ' hours')::interval,
       CASE WHEN k.n=1 THEN 'morning' ELSE 'evening' END, 45 + k.n*5, 32 + k.n*4, 28 + k.n*3, 4, 'none', 'room air', 2.1, 'Stable on room air', n.hid
FROM _nicu n CROSS JOIN (VALUES (1),(2)) AS k(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.nicu_ventilation (id, hospital_id, nicu_admission_id, recorded_at, mode, fio2_percent, peep, rate, status, recorded_by)
SELECT pg_temp.sq_id('nicuvent-'||n.seq), n.hid, n.nicu_id, CURRENT_DATE - ((n.seq%5)+1) + interval '16 hours', 'CPAP', 30, 5, 30, 'active', n.hid
FROM _nicu n WHERE n.seq % 8 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.postnatal_care (id, hospital_id, registration_id, delivery_record_id, patient_id, care_date, bp_systolic, bp_diastolic, pulse, temperature, uterus_involution, lochia, perineum, breastfeeding, pain_score, complications, notes, recorded_by)
SELECT pg_temp.sq_id('pnc-'||l.seq||'-'||k.n), l.hid, l.anc_id, pg_temp.sq_id('delivery-'||l.seq), l.pid, CURRENT_DATE - ((l.seq%5)+1) + k.n,
       116, 74, 82, 36.8, 'well contracted', 'normal', 'healing', 'established', 2, NULL, 'Postnatal check; mother and baby stable', l.hid
FROM _labour l CROSS JOIN (VALUES (1),(2)) AS k(n)
WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO maternity.maternity_discharge (id, hospital_id, registration_id, delivery_record_id, patient_id, admission_id, discharged_at, discharge_type, mother_condition, baby_condition, follow_up_date, follow_up_plan, medications, notes)
SELECT pg_temp.sq_id('matdisch-'||l.seq), l.hid, l.anc_id, pg_temp.sq_id('delivery-'||l.seq), l.pid,
       (SELECT i.adm_id FROM _ipd i WHERE i.pid=l.pid LIMIT 1), CURRENT_DATE - ((l.seq%5)+1) + interval '2 days 10 hours', 'routine',
       'Afebrile, wound healthy, uterus involuted', 'Active, feeding well, weight stable', CURRENT_DATE + 10,
       'Postnatal review at 6 weeks; immunisation as per schedule', 'Tab Iron Folic Acid; Tab Calcium; Tab Paracetamol SOS', 'Mother and baby discharged in stable condition'
FROM _labour l WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

-- ---------- Paediatrics ----------
CREATE TEMP TABLE _paed AS
SELECT p.*, pg_temp.sq_id('paedopd-'||p.seq) AS pvisit_id
FROM _pat p WHERE p.age < 13;

INSERT INTO paediatrics.opd_visit (id, hospital_id, patient_id, encounter_id, visit_date, age_months, weight_kg, height_cm, head_circumference_cm, bmi, weight_for_age_percentile, height_for_age_percentile, bmi_percentile, growth_status, immunisation_summary, chief_complaint, diagnosis, treatment_plan, notes, recorded_by)
SELECT pa.pvisit_id, pa.hid, pa.pid, (SELECT e.id FROM clinical.encounter e WHERE e.patient_id=pa.pid ORDER BY e.started_at LIMIT 1),
       CURRENT_DATE - (pa.seq % 20), pa.age*12, 8 + (pa.seq%15)*0.8, 70 + pa.age*5, 44 + pa.age, 15.5, 45 + (pa.seq%20), 48 + (pa.seq%15), 50,
       CASE WHEN pa.seq%7=0 THEN 'underweight' ELSE 'normal' END, 'Immunisation up to age as per IAP schedule',
       CASE pa.seq%4 WHEN 0 THEN 'Fever with cough' WHEN 1 THEN 'Loose motions' WHEN 2 THEN 'Recurrent wheeze' ELSE 'Routine growth review' END,
       CASE pa.seq%4 WHEN 0 THEN 'Acute upper respiratory infection' WHEN 1 THEN 'Acute gastroenteritis' WHEN 2 THEN 'Bronchial asthma' ELSE 'Healthy child' END,
       'Symptomatic treatment; ORS and zinc; inhaler technique demonstrated', 'Growth plotted on WHO chart', (SELECT user_id FROM _doc d WHERE d.hcode=pa.hcode AND d.dcode='PAED' LIMIT 1)
FROM _paed pa
ON CONFLICT (id) DO NOTHING;

INSERT INTO paediatrics.immunisation_record (id, hospital_id, patient_id, vaccine_code, vaccine_name, schedule_type, dose_number, due_date, administered_date, batch_number, site, route, administered_by, status, notes)
SELECT pg_temp.sq_id('imm-'||pa.seq||'-'||v.n), pa.hid, pa.pid, v.code, v.name, 'IAP', v.dose,
       (CURRENT_DATE - (pa.age*365)) + ((v.dose-1)*45), CASE WHEN pa.age*12 > v.dose*1.5 THEN (CURRENT_DATE - (pa.age*365)) + ((v.dose-1)*45) ELSE NULL END,
       'VAC-'||pa.pfx||'-'||lpad(v.n::text,2,'0'), 'left thigh', 'IM', (SELECT user_id FROM _doc d WHERE d.hcode=pa.hcode AND d.dcode='PAED' LIMIT 1),
       CASE WHEN pa.age*12 > v.dose*1.5 THEN 'given' ELSE 'due' END, 'Routine childhood immunisation'
FROM _paed pa
CROSS JOIN (VALUES (1,'BCG','BCG',1),(2,'OPV','Oral Polio Vaccine',2),(3,'HEPB','Hepatitis B',2),(4,'PENTA','Pentavalent DPT-HepB-Hib',3),(5,'MR','Measles Rubella',1),(6,'VITA','Vitamin A',1)) AS v(n,code,name,dose)
WHERE v.dose <= GREATEST(1, LEAST(3, pa.age))
ON CONFLICT (id) DO NOTHING;

INSERT INTO paediatrics.admission (id, hospital_id, patient_id, admission_id, ward_id, bed_id, admitted_at, reason, diagnosis, status, discharged_at, notes)
SELECT pg_temp.sq_id('paedadm-'||i.seq), i.hid, i.pid, i.adm_id, i.ward_id, i.bed_id, i.admitted_at, i.dx_name, i.dx_name, i.status, i.discharged_at, 'Paediatric inpatient admission'
FROM _ipd i WHERE i.page < 13
ON CONFLICT (id) DO NOTHING;

INSERT INTO paediatrics.newborn_followup (id, hospital_id, patient_id, mother_patient_id, newborn_record_id, followup_date, age_days, weight_kg, feeding, jaundice, temperature, complications, immunisation_notes, next_followup_date, notes, recorded_by)
SELECT pg_temp.sq_id('nbfu-'||l.seq), l.hid, l.pid, l.pid, pg_temp.sq_id('newborn-'||l.seq), CURRENT_DATE - 10, 14, 2.9, 'exclusive breastfeeding',
       'none', 36.8, 'none', 'BCG and OPV-0 given', CURRENT_DATE + 18, 'Newborn follow-up at 2 weeks', l.hid
FROM _labour l WHERE l.seq % 11 <> 0 AND l.seq % 4 <> 0
ON CONFLICT (id) DO NOTHING;

-- ---------- Dialysis ----------
CREATE TEMP TABLE _dial AS
SELECT p.*, pg_temp.sq_id('dialprof-'||p.seq) AS profile_id, row_number() OVER (ORDER BY p.seq) AS drn
FROM _pat p
WHERE (p.seq % 11 = 0 OR EXISTS (SELECT 1 FROM _ipd i WHERE i.pid=p.pid AND i.dx_name LIKE '%Chronic kidney%'))
  AND p.age >= 18
LIMIT 16;

INSERT INTO dialysis.patient_profile (id, hospital_id, patient_id, access_type, dry_weight_kg, hepatitis_status, blood_group, dialysis_start_date, frequency, target_duration_min, nephrologist_name, status, notes)
SELECT d.profile_id, d.hid, d.pid, CASE d.seq%3 WHEN 0 THEN 'AVF' WHEN 1 THEN 'AVG' ELSE 'CVC' END, 52 + (d.seq%15), 'HBsAg negative / HCV negative', d.blood,
       CURRENT_DATE - (180 + d.seq*3), 'M/W/F', 240, COALESCE((SELECT dname FROM _doc dd WHERE dd.hcode=d.hcode AND dd.dcode='NEPH' LIMIT 1), 'Dr Imran Shaikh'), 'active', 'Maintenance haemodialysis profile'
FROM _dial d
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.vascular_access (id, hospital_id, patient_id, access_type, site, insertion_date, status, last_cannulation_date, complications, notes, recorded_by)
SELECT pg_temp.sq_id('vasc-'||d.seq), d.hid, d.pid, CASE d.seq%3 WHEN 0 THEN 'AVF' WHEN 1 THEN 'AVG' ELSE 'CVC' END,
       CASE d.seq%2 WHEN 0 THEN 'left forearm radiocephalic' ELSE 'right internal jugular' END, CURRENT_DATE - 150, 'active', CURRENT_DATE - 2, 'None', 'Vascular access assessment', d.hid
FROM _dial d
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _dialses AS
SELECT d.*, k.n AS sess_n, pg_temp.sq_id('dialses-'||d.seq||'-'||k.n) AS session_id
FROM _dial d CROSS JOIN (VALUES (1),(2),(3)) AS k(n);

INSERT INTO dialysis.session (id, hospital_id, patient_id, profile_id, scheduled_start_at, shift, machine_no, dialyzer_name, uf_goal_ml, status, started_at, completed_at, pre_weight_kg, post_weight_kg, notes)
SELECT ds.session_id, ds.hid, ds.pid, ds.profile_id,
       CURRENT_DATE - (ds.sess_n*2) + interval '7 hours' + ((ds.seq%3)*4 || ' hours')::interval, CASE WHEN ds.seq%2=0 THEN 'morning' ELSE 'afternoon' END,
       'HD-'||ds.pfx||'-0'||(1 + ds.seq%4), 'Fresenius FX80', 2500, CASE WHEN ds.sess_n=1 AND ds.seq%5=0 THEN 'scheduled' ELSE 'completed' END,
       CASE WHEN ds.sess_n=1 AND ds.seq%5=0 THEN NULL ELSE CURRENT_DATE - (ds.sess_n*2) + interval '7 hours' END,
       CASE WHEN ds.sess_n=1 AND ds.seq%5=0 THEN NULL ELSE CURRENT_DATE - (ds.sess_n*2) + interval '11 hours' END,
       55 + (ds.seq%15), 52.5 + (ds.seq%15), 'Haemodialysis session tolerated well'
FROM _dialses ds
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.session_prescription (id, hospital_id, session_id, patient_id, blood_flow_ml_min, dialysate_flow_ml_min, dialysate_temp_c, dialysate_concentration, duration_min, uf_goal_ml, uf_rate_ml_hr, anticoagulation, heparin_dose_units, dialyzer_name, notes, prescribed_by, prescribed_at)
SELECT pg_temp.sq_id('dialrx-'||ds.seq||'-'||ds.sess_n), ds.hid, ds.session_id, ds.pid, 300, 500, 36.5, '1.5 mEq/L potassium', 240, 2500, 625, 'unfractionated heparin', 2000, 'Fresenius FX80', 'Standard 4-hour haemodialysis prescription',
       (SELECT user_id FROM _doc dd WHERE dd.hcode=ds.hcode AND dd.dcode='NEPH' LIMIT 1), CURRENT_DATE - (ds.sess_n*2) + interval '7 hours'
FROM _dialses ds
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.session_vitals (id, hospital_id, session_id, patient_id, phase, systolic, diastolic, pulse, temperature_c, spo2, weight_kg, notes, recorded_by, recorded_at)
SELECT pg_temp.sq_id('dialvital-'||ds.seq||'-'||ds.sess_n||'-'||p.n), ds.hid, ds.session_id, ds.pid, CASE WHEN p.n=1 THEN 'pre' ELSE 'post' END,
       148 - p.n*6, 86 - p.n*4, 78 + p.n*2, 36.6, 98, 55 + (ds.seq%15) - (p.n-1)*2.5, 'Stable during dialysis', ds.hid, CURRENT_DATE - (ds.sess_n*2) + interval '7 hours' + ((p.n-1)*4 || ' hours')::interval
FROM _dialses ds CROSS JOIN (VALUES (1),(2)) AS p(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.machine_flowsheet (id, hospital_id, session_id, patient_id, recorded_at, blood_flow_ml_min, dialysate_flow_ml_min, arterial_pressure, venous_pressure, tmp_mmhg, uf_removed_ml, conductivity, dialysate_temp_c, alarms, notes, recorded_by)
SELECT pg_temp.sq_id('dialflow-'||ds.seq||'-'||ds.sess_n||'-'||p.n), ds.hid, ds.session_id, ds.pid,
       CURRENT_DATE - (ds.sess_n*2) + interval '8 hours' + ((p.n-1)*2 || ' hours')::interval, 300, 500, -120 - p.n*5, 110 + p.n*8, 80 + p.n*15, 700*p.n,
       13.8, 36.5, 'none', 'Hourly dialysis flowsheet', ds.hid
FROM _dialses ds CROSS JOIN (VALUES (1),(2)) AS p(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.session_medication (id, hospital_id, session_id, patient_id, drug_name, dose, route, given_at, administered_by, notes)
SELECT pg_temp.sq_id('dialmed-'||ds.seq||'-'||ds.sess_n||'-'||m.n), ds.hid, ds.session_id, ds.pid, m.drug, m.dose, m.route,
       CURRENT_DATE - (ds.sess_n*2) + interval '7 hours' + ((m.n*30) || ' minutes')::interval, ds.hid, 'Given during dialysis session'
FROM _dialses ds CROSS JOIN (VALUES (1,'Inj Heparin','2000 IU','IV'),(2,'Inj Erythropoietin','4000 IU','SC'),(3,'Inj Iron Sucrose','100 mg','IV')) AS m(n,drug,dose,route)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.session_consumable (id, hospital_id, session_id, patient_id, name, quantity, unit_price_inr, recorded_by, recorded_at)
SELECT pg_temp.sq_id('dialcons-'||ds.seq||'-'||ds.sess_n||'-'||c.n), ds.hid, ds.session_id, ds.pid, c.nm, c.qty, c.price, ds.hid,
       CURRENT_DATE - (ds.sess_n*2) + interval '7 hours'
FROM _dialses ds CROSS JOIN (VALUES (1,'Dialyzer Fresenius FX80',1,1250),(2,'Blood tubing set',1,380),(3,'AV fistula needle set',2,90)) AS c(n,nm,qty,price)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.session_complication (id, hospital_id, session_id, patient_id, complication_type, severity, description, action_taken, occurred_at, recorded_by)
SELECT pg_temp.sq_id('dialcomp-'||ds.seq||'-'||ds.sess_n), ds.hid, ds.session_id, ds.pid, 'intradialytic_hypotension', 'mild',
       'BP fell to 92/56 mmHg at 2 hours', 'Reduced ultrafiltration rate and gave 100 mL saline bolus', CURRENT_DATE - (ds.sess_n*2) + interval '9 hours', ds.hid
FROM _dialses ds WHERE ds.sess_n=2 AND ds.seq % 4 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.anemia_tracking (id, hospital_id, patient_id, recorded_date, hemoglobin, hematocrit, ferritin, tsat, esa_dose, iron_dose, transfusion_required, notes, recorded_by)
SELECT pg_temp.sq_id('anemia-'||d.seq||'-'||k.n), d.hid, d.pid, CURRENT_DATE - (k.n*30), 8.6 + k.n*0.3, 26 + k.n, 220 - k.n*20, 22 + k.n*2,
       'Erythropoietin 4000 IU weekly', 'Iron sucrose 100 mg monthly', false, 'CKD anaemia monitoring', d.hid
FROM _dial d CROSS JOIN (VALUES (1),(2)) AS k(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.dialyzer_reuse (id, hospital_id, session_id, patient_id, dialyzer_serial, reuse_number, reuse_date, disinfectant, residual_test_result, passed, performed_by, notes)
SELECT pg_temp.sq_id('reuse-'||ds.seq||'-'||ds.sess_n), ds.hid, ds.session_id, ds.pid, 'FX80-'||lpad(ds.seq::text,4,'0'), 1 + ds.sess_n,
       CURRENT_DATE - (ds.sess_n*2), 'peracetic acid 0.5%', 'negative', true, ds.hid, 'Dialyzer reprocessing record'
FROM _dialses ds WHERE ds.sess_n <= 2 AND ds.seq % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO dialysis.water_quality_log (id, hospital_id, log_date, sample_point, test_type, result_value, unit, limit_value, passed, action_taken, recorded_by, notes)
SELECT pg_temp.sq_id('water-'||h.hcode||'-'||k.n), h.hid, CURRENT_DATE - k.n, CASE k.n WHEN 1 THEN 'RO outlet' WHEN 2 THEN 'Dialysis loop' ELSE 'Machine 1 inlet' END,
       CASE k.n WHEN 1 THEN 'endotoxin' WHEN 2 THEN 'chloramine' ELSE 'conductivity' END,
       CASE k.n WHEN 1 THEN 0.12 WHEN 2 THEN 0.05 ELSE 13.6 END, CASE k.n WHEN 1 THEN 'EU/mL' WHEN 2 THEN 'mg/L' ELSE 'uS/cm' END,
       CASE k.n WHEN 1 THEN 0.25 WHEN 2 THEN 0.1 ELSE 14.0 END, true, NULL, h.hid, 'Dialysis water quality test within limits'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS k(n)
ON CONFLICT (id) DO NOTHING;

-- ---------- Oncology ----------
INSERT INTO oncology.protocol_template (id, hospital_id, code, name, cancer_type, drugs, cycle_days, notes, active)
SELECT pg_temp.sq_id('oncoproto-'||h.hcode||'-'||p.code), h.hid, p.code, p.name, p.ctype, p.drugs, p.cycle, p.notes, true
FROM _h h
CROSS JOIN (VALUES
 ('FEC-100','FEC-100 Regimen','Breast cancer','Epirubicin 100 mg/m2 D1; Cyclophosphamide 500 mg/m2 D1; 5-FU 500 mg/m2 D1',21,'Adjuvant/neoadjuvant breast cancer'),
 ('TCH','TCH Regimen','Breast cancer','Docetaxel 75 mg/m2; Carboplatin AUC 6; Trastuzumab 6 mg/kg',21,'HER2 positive breast cancer')
) AS p(code,name,ctype,drugs,cycle,notes)
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _onco AS
SELECT p.*, pg_temp.sq_id('oncodx-'||p.seq) AS dx_id, row_number() OVER (ORDER BY p.seq) AS orn
FROM _pat p
WHERE p.seq % 13 = 0 OR EXISTS (SELECT 1 FROM _ipd i WHERE i.pid=p.pid AND (i.dx_name LIKE '%Malignant%' OR i.dx_name LIKE '%neoplasm%'))
LIMIT 12;

INSERT INTO oncology.diagnosis (id, hospital_id, patient_id, cancer_type, primary_site, histology, icd_code, staging_system, tnm_t, tnm_n, tnm_m, overall_stage, grade, diagnosis_date, oncologist_name, status, notes)
SELECT o.dx_id, o.hid, o.pid, CASE WHEN o.seq%3=0 THEN 'Carcinoma lung' WHEN o.seq%3=1 THEN 'Carcinoma breast' ELSE 'Carcinoma colon' END,
       CASE WHEN o.seq%3=0 THEN 'Right lung upper lobe' WHEN o.seq%3=1 THEN 'Left breast upper outer quadrant' ELSE 'Sigmoid colon' END,
       CASE WHEN o.seq%3=0 THEN 'Adenocarcinoma' WHEN o.seq%3=1 THEN 'Invasive ductal carcinoma' ELSE 'Adenocarcinoma' END,
       CASE WHEN o.seq%3=0 THEN 'C34' WHEN o.seq%3=1 THEN 'C50' ELSE 'C18' END, 'AJCC 8th', 'T2', 'N1', 'M0', 'Stage IIB', 'Grade 2',
       CURRENT_DATE - (60 + o.seq), COALESCE((SELECT dname FROM _doc dd WHERE dd.hcode=o.hcode AND dd.dcode='ONCO' LIMIT 1), 'Dr Meera Nair'), 'active', 'Histopathology confirmed malignancy'
FROM _onco o
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.staging_assessment (id, hospital_id, patient_id, diagnosis_id, assessed_on, staging_system, tnm_t, tnm_n, tnm_m, overall_stage, grade, notes, recorded_by)
SELECT pg_temp.sq_id('oncostage-'||o.seq), o.hid, o.pid, o.dx_id, CURRENT_DATE - (55 + o.seq), 'AJCC 8th', 'T2', 'N1', 'M0', 'Stage IIB', 'Grade 2', 'Staging CT and PET-CT reviewed in tumour board', o.hid
FROM _onco o
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _chemo AS
SELECT o.*, pg_temp.sq_id('chemo-'||o.seq) AS order_id, pg_temp.sq_id('daycare-'||o.seq) AS daycare_id
FROM _onco o;

INSERT INTO oncology.chemo_order (id, hospital_id, patient_id, diagnosis_id, regimen_name, regimen_code, cycle_number, total_cycles, height_cm, weight_kg, bsa_m2, planned_date, status, ordered_by_name, notes)
SELECT c.order_id, c.hid, c.pid, c.dx_id, CASE WHEN c.seq%2=0 THEN 'FEC-100 Regimen' ELSE 'TCH Regimen' END,
       CASE WHEN c.seq%2=0 THEN 'FEC-100' ELSE 'TCH' END, 1 + (c.seq%3), 6, 158 + (c.seq%12), 58 + (c.seq%20),
       round((sqrt((158 + (c.seq%12)) * (58 + (c.seq%20)) / 3600.0))::numeric,2), CURRENT_DATE - (c.seq % 20),
       CASE WHEN c.seq%4=0 THEN 'PLANNED' ELSE 'COMPLETED' END, COALESCE((SELECT dname FROM _doc dd WHERE dd.hcode=c.hcode AND dd.dcode='ONCO' LIMIT 1), 'Dr Meera Nair'), 'Chemotherapy order with BSA-based dosing'
FROM _chemo c
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.chemo_order_drug (id, hospital_id, order_id, drug_name, dose_per_m2, dose_mg, dose_unit, route, infusion_duration_min, day_number, notes)
SELECT pg_temp.sq_id('chemodrug-'||c.seq||'-'||d.n), c.hid, c.order_id, d.drug, d.dpm2,
       round(d.dpm2 * (sqrt((158 + (c.seq%12)) * (58 + (c.seq%20)) / 3600.0))::numeric, 1), 'mg', 'IV', d.mins, 1, 'BSA-based chemotherapy dose'
FROM _chemo c
CROSS JOIN (VALUES (1,'Paclitaxel',175,180),(2,'Cisplatin',75,120)) AS d(n,drug,dpm2,mins)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.pre_chemo_checklist (id, hospital_id, order_id, item_code, item_name, category, required, checked, result_value, notes, checked_by, checked_at)
SELECT pg_temp.sq_id('prechemo-'||c.seq||'-'||k.n), c.hid, c.order_id, k.code, k.nm, k.cat, true, true, k.val, 'Verified before chemotherapy administration', c.hid, CURRENT_DATE - (c.seq%20) + interval '8 hours'
FROM _chemo c
CROSS JOIN (VALUES (1,'CBC','Complete blood count','lab','Hb 11.2, ANC 2400'),(2,'LFT','Liver function test','lab','Within normal limits'),(3,'KFT','Renal function test','lab','Creatinine 0.9'),(4,'CONSENT','Informed chemotherapy consent','document','Signed')) AS k(n,code,nm,cat,val)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.chemo_safety_check (id, hospital_id, patient_id, order_id, height_weight_verified, bsa_verified, drug_dose_verified, protocol_verified, allergy_check, consent_verified, extravasation_kit_ready, checked_by, checked_at, notes)
SELECT pg_temp.sq_id('chemosafe-'||c.seq), c.hid, c.pid, c.order_id, true, true, true, true, true, true, true, c.hid, CURRENT_DATE - (c.seq%20) + interval '9 hours', 'Two-pharmacist chemotherapy safety check completed'
FROM _chemo c
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.daycare_admission (id, hospital_id, patient_id, chemo_order_id, admission_number, unit_name, resource_type, resource_label, attending_doctor, status, admitted_at, discharged_at, notes)
SELECT c.daycare_id, c.hid, c.pid, c.order_id, 'DC-'||c.pfx||'-'||lpad(c.seq::text,4,'0'), 'Oncology Day Care', 'chair', 'ONCO-'||(1 + c.seq%4),
       COALESCE((SELECT dname FROM _doc dd WHERE dd.hcode=c.hcode AND dd.dcode='ONCO' LIMIT 1), 'Dr Meera Nair'),
       CASE WHEN c.seq%4=0 THEN 'planned' ELSE 'discharged' END, CURRENT_DATE - (c.seq%20) + interval '9 hours',
       CASE WHEN c.seq%4=0 THEN NULL ELSE CURRENT_DATE - (c.seq%20) + interval '16 hours' END, 'Day-care chemotherapy admission'
FROM _chemo c
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.infusion_record (id, hospital_id, patient_id, chemo_order_id, daycare_admission_id, drug_name, dose, dose_mg, rate_ml_per_hr, route, start_time, end_time, status, adverse_reaction, reaction_severity, reaction_action, administered_by, notes)
SELECT pg_temp.sq_id('oncopinf-'||c.seq||'-'||d.n), c.hid, c.pid, c.order_id, c.daycare_id, d.drug, d.dose, d.mg, 120, 'IV',
       CURRENT_DATE - (c.seq%20) + interval '10 hours' + ((d.n-1)*2 || ' hours')::interval,
       CURRENT_DATE - (c.seq%20) + interval '12 hours' + ((d.n-1)*2 || ' hours')::interval,
       CASE WHEN c.seq%4=0 THEN 'scheduled' ELSE 'completed' END, CASE WHEN c.seq%5=0 AND d.n=1 THEN 'Mild nausea' ELSE NULL END,
       CASE WHEN c.seq%5=0 AND d.n=1 THEN 'Grade 1' ELSE NULL END, CASE WHEN c.seq%5=0 AND d.n=1 THEN 'Ondansetron given' ELSE NULL END, c.hid, 'Chemotherapy infusion record'
FROM _chemo c CROSS JOIN (VALUES (1,'Paclitaxel','175 mg/m2',260),(2,'Cisplatin','75 mg/m2',130)) AS d(n,drug,dose,mg)
WHERE c.seq % 4 <> 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.supportive_medication (id, hospital_id, patient_id, chemo_order_id, drug_name, dose, route, frequency, status, given_at, given_by, notes)
SELECT pg_temp.sq_id('oncosupp-'||c.seq||'-'||d.n), c.hid, c.pid, c.order_id, d.drug, d.dose, 'IV', 'pre-chemo', 'given', CURRENT_DATE - (c.seq%20) + interval '9 hours 30 minutes', c.hid, 'Supportive premedication'
FROM _chemo c CROSS JOIN (VALUES (1,'Inj Ondansetron','8 mg'),(2,'Inj Dexamethasone','8 mg'),(3,'Inj Ranitidine','50 mg')) AS d(n,drug,dose)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.follow_up (id, hospital_id, patient_id, diagnosis_id, chemo_order_id, follow_up_date, purpose, clinician_name, status, outcome, notes)
SELECT pg_temp.sq_id('oncofu-'||c.seq), c.hid, c.pid, c.dx_id, c.order_id, CURRENT_DATE + 14 + (c.seq%10), 'Post-chemotherapy review and next cycle fitness',
       COALESCE((SELECT dname FROM _doc dd WHERE dd.hcode=c.hcode AND dd.dcode='ONCO' LIMIT 1), 'Dr Meera Nair'), 'scheduled', NULL, 'Follow-up after chemotherapy cycle'
FROM _chemo c
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.tumour_board_case (id, hospital_id, patient_id, diagnosis_id, board_date, presentation, staging_summary, recommendation, decision, attendees, status, presented_by, notes)
SELECT pg_temp.sq_id('oncotb-'||o.seq), o.hid, o.pid, o.dx_id, CURRENT_DATE - (45 + o.seq), 'Newly diagnosed malignancy with staging imaging',
       'AJCC Stage IIB, ECOG 1', 'Neoadjuvant chemotherapy followed by surgery', 'Proceed with neoadjuvant chemotherapy', 'Medical Oncologist, Surgical Oncologist, Radiologist, Pathologist',
       'completed', o.hid, 'Tumour board discussion documented'
FROM _onco o
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.clinical_trial_flag (id, hospital_id, patient_id, diagnosis_id, trial_code, trial_name, phase, status, eligibility_notes, flagged_by, flagged_at)
SELECT pg_temp.sq_id('oncotrial-'||o.seq), o.hid, o.pid, o.dx_id, 'CTRI/2026/03/045'||lpad(o.seq::text,2,'0'), 'Phase III adjuvant therapy trial', 'Phase III', 'screened', 'Eligible per protocol criteria', o.hid, CURRENT_DATE - 30
FROM _onco o WHERE o.seq % 4 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO oncology.extravasation_record (id, hospital_id, patient_id, chemo_order_id, drug_name, site, occurred_at, grade, symptoms, antidote_given, actions_taken, outcome, reported_by, notes)
SELECT pg_temp.sq_id('extrav-'||c.seq), c.hid, c.pid, c.order_id, 'Paclitaxel', 'left forearm IV cannula site', CURRENT_DATE - 12 + interval '11 hours', 'Grade 1',
       'Mild local erythema and burning', 'Cold compress applied', 'Infusion stopped, limb elevated, cold compress, surgeon review', 'Resolved', c.hid, 'Extravasation event documented'
FROM _chemo c WHERE c.seq % 9 = 0
ON CONFLICT (id) DO NOTHING;

-- ---------- Blood bank ----------
INSERT INTO bloodbank.donor_camp (id, hospital_id, camp_code, name, location, camp_date, start_time, end_time, organizer, contact_person, contact_phone, target_units, collected_units, status, notes)
SELECT pg_temp.sq_id('camp-'||h.hcode), h.hid, 'CAMP-'||h.pfx||'-2026-01',
       CASE h.hcode WHEN 'DEMO' THEN 'Voluntary blood donation camp - Baner' WHEN 'KOCHI' THEN 'Voluntary blood donation camp - Kadavanthra' ELSE 'Voluntary blood donation camp - Defence Colony' END,
       h.city||' community hall', CURRENT_DATE - 20, '09:00', '17:00', 'Indian Red Cross Society', 'Camp Coordinator', '+91 98220 55100', 50, 32, 'completed', 'Voluntary blood donation camp'
FROM _h h
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _donor AS
SELECT h.hcode, h.hid, h.pfx, n.n, pg_temp.sq_id('donor-'||h.hcode||'-'||n.n) AS donor_id,
       'Donor '||CASE n.n WHEN 1 THEN 'Ramesh Pawar' WHEN 2 THEN 'Sunil More' WHEN 3 THEN 'Anita Kale' WHEN 4 THEN 'Priya Nair' WHEN 5 THEN 'Mohammed Ali' WHEN 6 THEN 'Joseph Thomas' WHEN 7 THEN 'Kavita Rao' WHEN 8 THEN 'Harish Kumar' WHEN 9 THEN 'Neha Patil' ELSE 'Suresh Iyer' END AS dname,
       CASE n.n%4 WHEN 0 THEN 'O+' WHEN 1 THEN 'A+' WHEN 2 THEN 'B+' ELSE 'AB+' END AS bg,
       CASE WHEN n.n IN (3,4,7,9) THEN 'female' ELSE 'male' END AS dgender
FROM _h h CROSS JOIN generate_series(1,10) AS n(n);

INSERT INTO bloodbank.blood_donor (id, hospital_id, donor_number, full_name, blood_group, gender, date_of_birth, phone, last_donation_at, status, notes, deferral_reason, deferred_until, donor_camp_id)
SELECT d.donor_id, d.hid, 'DNR-'||d.pfx||'-'||lpad(d.n::text,4,'0'), d.dname, d.bg, d.dgender,
       CURRENT_DATE - (25 + d.n*2) * 365 + (d.n*30), '+91 9'||lpad((100000000 + abs(hashtext(d.hcode||d.n))%899999999)::text,9,'0'),
       CASE WHEN d.n % 7 = 0 THEN NULL ELSE CURRENT_DATE - 90 END, CASE WHEN d.n % 7 = 0 THEN 'deferred' ELSE 'eligible' END,
       'Voluntary donor', CASE WHEN d.n % 7 = 0 THEN 'Low haemoglobin at screening' ELSE NULL END,
       CASE WHEN d.n % 7 = 0 THEN CURRENT_DATE + 30 ELSE NULL END, pg_temp.sq_id('camp-'||d.hcode)
FROM _donor d
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.donor_screening (id, hospital_id, donor_id, screening_date, hemoglobin, weight_kg, bp_systolic, bp_diastolic, pulse, temperature_c, questionnaire_clear, eligible, deferral_reason, screened_by, notes)
SELECT pg_temp.sq_id('dscreen-'||d.hcode||'-'||d.n), d.hid, d.donor_id, CURRENT_DATE - 20, CASE WHEN d.n%7=0 THEN 11.8 ELSE 13.6 END,
       55 + d.n*2, 118, 76, 74, 36.7, d.n%7<>0, d.n%7<>0, CASE WHEN d.n%7=0 THEN 'Low haemoglobin' ELSE NULL END, d.hid, 'Donor screening completed'
FROM _donor d
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _unit AS
SELECT d.hcode, d.hid, d.pfx, d.n AS donor_n, u.n, pg_temp.sq_id('unit-'||d.hcode||'-'||u.n) AS unit_id,
       'BU-'||d.pfx||'-'||lpad(u.n::text,4,'0') AS unit_no,
       CASE u.n%4 WHEN 0 THEN 'O+' WHEN 1 THEN 'A+' WHEN 2 THEN 'B+' ELSE 'AB+' END AS bg,
       CASE u.n%4 WHEN 0 THEN 'PRBC' WHEN 1 THEN 'FFP' WHEN 2 THEN 'Platelets' ELSE 'Whole Blood' END AS comp,
       d.donor_id
FROM _h h CROSS JOIN generate_series(1,12) AS u(n)
JOIN LATERAL (SELECT * FROM _donor d WHERE d.hcode=h.hcode AND d.n = 1 + ((u.n-1) % 9) LIMIT 1) d ON true
WHERE u.n % 7 <> 0 OR true;

INSERT INTO bloodbank.blood_unit (id, hospital_id, unit_number, blood_group, component, collection_date, expiry_date, volume_ml, status, donor_id, storage_location, received_at, screening_status, tti_result, nat_result)
SELECT u.unit_id, u.hid, u.unit_no, u.bg, u.comp, CURRENT_DATE - 10, CURRENT_DATE + CASE u.comp WHEN 'Platelets' THEN 4 WHEN 'PRBC' THEN 35 WHEN 'FFP' THEN 300 ELSE 30 END,
       CASE u.comp WHEN 'PRBC' THEN 350 WHEN 'FFP' THEN 250 WHEN 'Platelets' THEN 150 ELSE 450 END,
       CASE WHEN u.n=11 THEN 'issued' WHEN u.n=12 THEN 'reserved' WHEN u.n=10 THEN 'expired' ELSE 'available' END,
       u.donor_id, 'Blood Bank Refrigerator', CURRENT_DATE - 10 + interval '2 hours', 'completed', 'non-reactive', 'non-reactive'
FROM _unit u
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.blood_grouping (id, hospital_id, unit_id, abo_result, rh_result, confirmed, confirmed_by, confirmed_at, grouped_by, grouped_at)
SELECT pg_temp.sq_id('grouping-'||u.hcode||'-'||u.n), u.hid, u.unit_id, left(u.bg,1), CASE WHEN u.bg LIKE '%+' THEN 'positive' ELSE 'negative' END,
       true, u.hid, CURRENT_DATE - 10 + interval '3 hours', u.hid, CURRENT_DATE - 10 + interval '2 hours'
FROM _unit u
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.nat_screening (id, hospital_id, unit_id, assay, result, tested_at, tested_by, notes)
SELECT pg_temp.sq_id('nat-'||u.hcode||'-'||u.n), u.hid, u.unit_id, 'HIV/HBV/HCV NAT', 'non-reactive', CURRENT_DATE - 10 + interval '4 hours', u.hid, 'NAT screening non-reactive'
FROM _unit u
ON CONFLICT DO NOTHING;

INSERT INTO bloodbank.component_separation (id, hospital_id, parent_unit_id, separated_at, method, prbc_unit_id, ffp_unit_id, platelet_unit_id, cryo_unit_id, notes, performed_by)
SELECT pg_temp.sq_id('compsep-'||u.hcode||'-'||u.n), u.hid, u.unit_id, CURRENT_DATE - 10 + interval '5 hours', 'apheresis/centrifugation',
       u.unit_id, NULL, NULL, NULL, 'Component separation record', u.hid
FROM _unit u WHERE u.comp='Whole Blood' AND u.n % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.antibody_screen (id, hospital_id, patient_id, screen_date, result, antibody_identified, autocontrol, notes, performed_by)
SELECT pg_temp.sq_id('abscreen-'||p.seq), p.hid, p.pid, CURRENT_DATE - 15, 'negative', NULL, 'negative', 'Pre-transfusion antibody screen', p.hid
FROM _pat p WHERE p.seq % 4 = 0
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _transf AS
SELECT u.*, i.adm_id, i.pid, i.pname, row_number() OVER (ORDER BY u.hcode, u.n) AS trn
FROM _unit u JOIN LATERAL (SELECT * FROM _ipd i WHERE i.hid=u.hid ORDER BY i.seq OFFSET (u.n-1) LIMIT 1) i ON true
WHERE u.n IN (11,12,9,8);

INSERT INTO bloodbank.crossmatch (id, hospital_id, patient_id, unit_id, technique, compatibility, result_note, requested_by, performed_by, performed_at)
SELECT pg_temp.sq_id('crossmatch-'||t.hcode||'-'||t.n), t.hid, t.pid, t.unit_id, 'column agglutination', 'compatible', 'Crossmatch compatible at AHG phase', t.pid, t.hid, CURRENT_DATE - 1
FROM _transf t
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.blood_reservation (id, hospital_id, patient_id, unit_id, reserved_for, status, reserved_at, reserved_by, released_at, released_by)
SELECT pg_temp.sq_id('bloodres-'||t.hcode||'-'||t.n), t.hid, t.pid, t.unit_id, t.adm_id,
       CASE WHEN t.n=12 THEN 'reserved' ELSE 'issued' END, CURRENT_DATE - 1, t.hid, CASE WHEN t.n=12 THEN NULL ELSE CURRENT_DATE - 1 + interval '1 hour' END, CASE WHEN t.n=12 THEN NULL ELSE t.hid END
FROM _transf t WHERE t.n=12
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.blood_issue (id, hospital_id, patient_id, unit_id, issued_for, status, requested_by, issued_by, issued_at, patient_barcode_verified, second_identifier_verified)
SELECT pg_temp.sq_id('bloodissue-'||t.hcode||'-'||t.n), t.hid, t.pid, t.unit_id, t.adm_id, 'issued', t.pid, t.hid, CURRENT_DATE - 1 + interval '2 hours', true, true
FROM _transf t WHERE t.n=11
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.transfusion_record (id, hospital_id, patient_id, unit_id, transfusion_started_at, transfusion_ended_at, volume_ml, start_rate_ml_per_hour, observations, status, performed_by)
SELECT pg_temp.sq_id('transfusion-'||t.hcode||'-'||t.n), t.hid, t.pid, t.unit_id, CURRENT_DATE - 1 + interval '3 hours', CURRENT_DATE - 1 + interval '6 hours', 320, 60,
       'No febrile reaction; vitals stable during transfusion', 'completed', t.hid
FROM _transf t WHERE t.n=11
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.transfusion_reaction (id, hospital_id, patient_id, transfusion_record_id, reaction_type, severity, onset_at, symptoms, actions, reported_by, resolution, resolved_by, resolved_at)
SELECT pg_temp.sq_id('transreact-'||t.hcode||'-'||t.n), t.hid, t.pid, pg_temp.sq_id('transfusion-'||t.hcode||'-'||t.n), 'Febrile non-haemolytic', 'mild',
       CURRENT_DATE - 1 + interval '4 hours', 'Fever 38.2 C with chills', 'Transfusion stopped; paracetamol given; blood bank informed', t.hid, 'Resolved with symptomatic treatment', t.hid, CURRENT_DATE - 1 + interval '6 hours'
FROM _transf t WHERE t.n=11 AND t.n=11 AND (SELECT count(*) FROM _transf x WHERE x.n=11) > 0 AND t.trn = 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.hemovigilance_report (id, hospital_id, reaction_id, transfusion_record_id, patient_id, report_date, reporter_name, imputability, severity_grade, outcome, investigation_summary, blood_bank_comment, reported_to_authority, authority_ref, status, closed_at, recorded_by)
SELECT pg_temp.sq_id('hemovig-'||t.hcode), t.hid, pg_temp.sq_id('transreact-'||t.hcode||'-'||t.n), pg_temp.sq_id('transfusion-'||t.hcode||'-'||t.n), t.pid,
       CURRENT_DATE - 1, 'Dr Treating Consultant', 'Possible', 'Grade 1', 'Recovered', 'No clerical error; unit culture sterile', 'Reported as febrile non-haemolytic reaction', false, NULL, 'closed', CURRENT_DATE - 1 + interval '8 hours', t.hid
FROM _transf t WHERE t.n=11 AND t.trn = 1
ON CONFLICT (id) DO NOTHING;

-- ---------- Allied therapy & telemedicine ----------
CREATE TEMP TABLE _therapy AS
SELECT p.*, pg_temp.sq_id('therref-'||p.seq) AS ref_id
FROM _pat p WHERE p.seq % 9 = 0;

INSERT INTO allied.therapy_referral (id, hospital_id, patient_id, discipline, reason, status, therapist_id, scheduled_at, sessions_planned, outcome, completed_at)
SELECT t.ref_id, t.hid, t.pid, CASE t.seq%3 WHEN 0 THEN 'physiotherapy' WHEN 1 THEN 'occupational_therapy' ELSE 'speech_therapy' END,
       'Post-operative mobilisation and pain relief', 'completed', t.hid, CURRENT_DATE - 5, 6, 'Improved mobility', CURRENT_DATE - 1
FROM _therapy t
ON CONFLICT (id) DO NOTHING;

INSERT INTO allied.therapy_session (id, hospital_id, referral_id, session_at, duration_minutes, notes, outcome, status, signed_by, signed_at)
SELECT pg_temp.sq_id('therses-'||t.seq||'-'||n.n), t.hid, t.ref_id, CURRENT_DATE - (6-n.n) + interval '10 hours', 30,
       'Active range of motion and strengthening exercises', 'Good tolerance', 'completed', t.hid, CURRENT_DATE - (6-n.n) + interval '10 hours 30 minutes'
FROM _therapy t CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _tele AS
SELECT p.*, pg_temp.sq_id('tele-'||p.seq) AS tele_id
FROM _pat p WHERE p.seq % 17 = 0;

INSERT INTO telemedicine.consult (id, hospital_id, patient_id, doctor_user_id, rmp_employee_id, consult_type, mode, status, scheduled_at, started_at, ended_at, meeting_ref, escape_reason, notes)
SELECT t.tele_id, t.hid, t.pid, (SELECT user_id FROM _doc d WHERE d.hcode=t.hcode ORDER BY emp_id LIMIT 1),
       (SELECT emp_id FROM _doc d WHERE d.hcode=t.hcode ORDER BY emp_id LIMIT 1), 'follow_up', 'video', 'completed',
       CURRENT_DATE - 3 + interval '11 hours', CURRENT_DATE - 3 + interval '11 hours 5 minutes', CURRENT_DATE - 3 + interval '11 hours 25 minutes',
       'TELE-'||t.pfx||'-'||lpad(t.seq::text,4,'0'), NULL, 'Teleconsultation completed with e-prescription'
FROM _tele t
ON CONFLICT (id) DO NOTHING;

INSERT INTO telemedicine.esanjeevani_referral (id, hospital_id, patient_id, consult_id, specialty, reason, status, external_ref, referred_by, endpoint_url, last_attempt_at, last_attempt_status, last_attempt_detail, mode)
SELECT pg_temp.sq_id('esanj-'||t.seq), t.hid, t.pid, t.tele_id, 'Cardiology', 'Second opinion teleconsultation', 'submitted', 'ESJ-'||t.pfx||'-'||lpad(t.seq::text,4,'0'),
       t.hid, 'https://esanjeevani.in/api/referral', CURRENT_DATE - 2, 200, 'Referral accepted', 'SANDBOX'
FROM _tele t WHERE t.seq % 2 = 0
ON CONFLICT (id) DO NOTHING;

-- ---------- Consents (regional languages), statutory registers, QMS, DPDP, ABDM, patient docs, governance, group ----------
INSERT INTO consents.consent_template (id, hospital_id, code, name, consent_type, template_version, language, title, body, requires_witness, requires_signature, active, statutory_form_code)
SELECT pg_temp.sq_id('ctmpl-'||h.hcode||'-'||l.code), h.hid, 'REG-GENERAL', 'General Treatment Consent ('||l.name||')', 'general', 1, l.code,
       'सामान्य उपचार संमती / General Treatment Consent', 'I hereby consent to examination, investigation and treatment by the hospital care team in '||l.name||'. Risks, benefits and alternatives have been explained to me in my preferred language.',
       true, true, true, 'REG-CONSENT'
FROM _h h CROSS JOIN (VALUES ('mr','Marathi'),('hi','Hindi'),('ml','Malayalam')) AS l(code,name)
WHERE (h.hcode='DEMO' AND l.code IN ('mr','hi')) OR (h.hcode='KOCHI' AND l.code IN ('ml','en')) OR (h.hcode='DELHI' AND l.code IN ('hi','en'))
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _consent AS
SELECT p.*, pg_temp.sq_id('consent-'||p.seq) AS consent_id,
       CASE p.hcode WHEN 'DEMO' THEN CASE WHEN p.seq%2=0 THEN 'mr' ELSE 'hi' END WHEN 'KOCHI' THEN 'ml' ELSE 'hi' END AS consent_lang,
       (SELECT ct.id FROM consents.consent_template ct WHERE (ct.hospital_id=p.hid OR ct.hospital_id IS NULL) AND ct.code='REG-GENERAL' ORDER BY ct.hospital_id NULLS LAST LIMIT 1) AS tmpl_id
FROM _pat p WHERE p.seq % 4 = 0;

INSERT INTO consents.consent (id, hospital_id, patient_id, purpose, status, scope, signature_data, signed_by_name, signed_at, expires_at, consent_type, template_id, template_version, language, witness_name, witness_relation, witness_signed_at, signature_method, statutory_form_code, procedure_name, print_count)
SELECT c.consent_id, c.hid, c.pid, 'treatment', 'active', 'Examination, investigation, treatment and sharing with care team',
       'signed_demo_'||c.seq, c.name, now() - ((c.seq % 30) || ' days')::interval, now() + interval '1 year',
       'general', c.tmpl_id, 1, c.consent_lang, 'Staff Nurse', 'Hospital staff', now() - ((c.seq % 30) || ' days')::interval,
       'electronic', 'REG-CONSENT', 'General treatment consent', 1
FROM _consent c
ON CONFLICT (id) DO NOTHING;

INSERT INTO consents.consent_history (id, hospital_id, consent_id, version_no, event_type, status, language, scope, signature_hash, witness_name, note, actor_id, occurred_at)
SELECT pg_temp.sq_id('consenthist-'||c.seq||'-'||e.n), c.hid, c.consent_id, 1, e.evt, 'active', c.consent_lang,
       'Examination, investigation, treatment', md5('signed_demo_'||c.seq), 'Staff Nurse', e.note,
       (SELECT user_id FROM _staff st WHERE st.hcode=c.hcode LIMIT 1), now() - ((c.seq % 30) || ' days')::interval + ((e.n-1) || ' minutes')::interval
FROM _consent c CROSS JOIN (VALUES (1,'created','Consent created from regional template'),(2,'signed','Consent signed by patient/attendant')) AS e(n,evt,note)
ON CONFLICT (id) DO NOTHING;

INSERT INTO consents.consent_channel_optin (id, hospital_id, consent_id, channel, opted_in)
SELECT pg_temp.sq_id('optin-'||c.seq||'-'||ch.n), c.hid, c.consent_id, ch.ch, ch.n=1
FROM _consent c CROSS JOIN (VALUES (1,'whatsapp'),(2,'sms'),(3,'email')) AS ch(n,ch)
WHERE c.seq % 3 = 0
ON CONFLICT DO NOTHING;

INSERT INTO clinical.dama_consent (id, hospital_id, patient_id, encounter_id, admission_id, consent_type, reason_category, reason_detail, risks_explained, risks_acknowledged, understanding_confirmed, capacity_assessed, consent_by, relative_name, relative_relation, relative_phone, witness_name, doctor_id, doctor_name, notes, signed_at, recorded_by, recorded_at)
SELECT pg_temp.sq_id('dama-'||i.seq), i.hid, i.pid, i.enc_id, i.adm_id, 'DAMA', 'financial', 'Patient/attendant requested discharge due to personal and financial reasons',
       'Risks of leaving against medical advice including deterioration, readmission and complications explained', true, true, true, 'patient',
       i.pname, 'Self', i.pphone, 'Staff Nurse', i.doc_id, i.dname, 'DAMA consent signed after counselling', i.discharged_at, i.doc_id, i.discharged_at
FROM _ipd i WHERE i.discharge_type='dama'
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.discharge_exception (id, hospital_id, admission_id, patient_id, discharge_type, risk_consent_signed, risk_consent_by, risk_consent_relationship, risk_consent_witness, risk_consent_at, risk_consent_notes, death_summary, cause_of_death, death_datetime, brought_dead, mlc_number, body_handover_to, body_handover_relationship, body_handover_id_proof, body_handover_at, body_handover_by, notes)
SELECT pg_temp.sq_id('dischexc-'||i.seq), i.hid, i.adm_id, i.pid, i.discharge_type,
       i.discharge_type IN ('dama','expired'), i.pname, 'Self / relative', 'Staff Nurse', i.discharged_at,
       'Risks of discharge against medical advice explained; capacity assessed', CASE WHEN i.discharge_type='expired' THEN 'Cardiorespiratory arrest due to '||i.dx_name ELSE NULL END,
       CASE WHEN i.discharge_type='expired' THEN i.dx_name ELSE NULL END, CASE WHEN i.discharge_type='expired' THEN i.discharged_at ELSE NULL END, false,
       CASE WHEN i.discharge_type='expired' AND i.seq%47=0 THEN 'MLC-'||i.pfx||'-'||lpad(i.seq::text,4,'0') ELSE NULL END,
       CASE WHEN i.discharge_type='expired' THEN 'Attendant' ELSE NULL END, CASE WHEN i.discharge_type='expired' THEN 'Relative' ELSE NULL END,
       CASE WHEN i.discharge_type='expired' THEN 'AADHAAR XXXX-XXXX-'||lpad((1000+i.seq)::text,4,'0') ELSE NULL END,
       CASE WHEN i.discharge_type='expired' THEN i.discharged_at + interval '2 hours' ELSE NULL END, CASE WHEN i.discharge_type='expired' THEN i.doc_id ELSE NULL END, 'Discharge exception record'
FROM _ipd i WHERE i.discharge_type IN ('dama','expired','transfer')
ON CONFLICT (admission_id) DO NOTHING;

-- Statutory licences, registers, BMW, PCPNDT, MLC, birth/death, IDSP, transplant, NDPS
CREATE TEMP TABLE _lic AS
SELECT h.hcode, h.hid, h.pfx, l.ltype, l.lno, l.auth, l.valid, l.days, l.status, pg_temp.sq_id('lic-'||h.hcode||'-'||l.ltype) AS lic_id
FROM _h h
CROSS JOIN (VALUES
 ('clinical_establishment','CE-'||'', 'State Clinical Establishment Authority', DATE '2029-03-31', 480, 'active', ''),
 ('fire_safety','FIRE-NOC-2025-','State Fire Services', DATE '2027-06-30', 200, 'active', ''),
 ('biomedical_waste','BMW-AUTH-2024-','State Pollution Control Board', DATE '2027-12-31', 380, 'active', ''),
 ('pcpndt','PCPNDT-'||'', 'Appropriate Authority PCPNDT', CURRENT_DATE + 25, 25, 'active', ''),
 ('blood_bank','BB-LIC-2024-','Drugs Controller / FDA', DATE '2028-09-30', 300, 'active', ''),
 ('pharmacy','PHAR-LIC-2024-','State Drugs Control Department', DATE '2029-03-31', 470, 'active', ''),
 ('radiation_aerb','AERB-2024-','Atomic Energy Regulatory Board', CURRENT_DATE + 55, 55, 'active', ''),
 ('transplant','TRANS-LIC-2024-','State Organ Transplant Authority', DATE '2028-03-31', 300, 'active', '')
) AS l(ltype, lno, auth, valid, days, status, dummy);

INSERT INTO statutory.licence (id, hospital_id, licence_type, licence_number, authority, holder_name, issued_on, valid_until, status, reminder_days_before, document_ref, notes)
SELECT l.lic_id, l.hid, l.ltype,
       CASE l.ltype WHEN 'clinical_establishment' THEN 'CE-'||l.pfx||'-2019-1187' WHEN 'fire_safety' THEN 'FIRE-NOC-'||l.pfx||'-2025-045' WHEN 'biomedical_waste' THEN 'BMW-'||l.pfx||'-2024-221' WHEN 'pcpndt' THEN 'PCPNDT-'||l.pfx||'-2023-078' WHEN 'blood_bank' THEN 'BB-'||l.pfx||'-2024-311' WHEN 'pharmacy' THEN 'PHAR-'||l.pfx||'-2024-512' WHEN 'radiation_aerb' THEN 'AERB-'||l.pfx||'-2024-891' ELSE 'TRANS-'||l.pfx||'-2024-101' END,
       l.auth, 'Squamed Healthcare Private Limited', l.valid - interval '3 years', l.valid, l.status, 60, 'licences/'||l.pfx||'/'||l.ltype||'.pdf',
       CASE WHEN l.days <= 60 THEN 'Renewal application initiated' ELSE 'Valid licence on record' END
FROM _lic l
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.licence_alert (id, hospital_id, licence_id, alert_type, due_on, days_remaining, message, acknowledged)
SELECT pg_temp.sq_id('licalert-'||l.hcode||'-'||l.ltype), l.hid, l.lic_id, 'EXPIRY', l.valid, l.days,
       l.ltype||' licence expires in '||l.days||' days - initiate renewal', false
FROM _lic l WHERE l.days <= 60
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.clinical_establishment_register (id, hospital_id, register_type, title, reference_no, authority, entry_date, valid_until, status, notes)
SELECT pg_temp.sq_id('clinreg-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'establishment' ELSE 'staff_register' END,
       CASE WHEN n.n=1 THEN 'Clinical Establishment Registration' ELSE 'Medical Staff Register' END,
       'CER-'||h.pfx||'-2019-'||lpad(n.n::text,3,'0'), 'State Clinical Establishment Authority', DATE '2019-04-01', DATE '2029-03-31', 'active', 'Statutory register maintained'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.bmw_bin (id, hospital_id, bin_code, color, category, department, location, capacity_kg, status, last_collected_at, notes)
SELECT pg_temp.sq_id('bmwbin-'||h.hcode||'-'||b.code), h.hid, 'BIN-'||h.pfx||'-'||b.code, b.color, b.cat, b.dept, b.loc, b.cap, 'active', now() - interval '1 day', 'Biomedical waste segregation bin'
FROM _h h
CROSS JOIN (VALUES
 ('YEL-01','Yellow','human anatomical waste','Wards','Ward utility room',15),
 ('RED-01','Red','contaminated recyclable waste','OT','OT dirty utility',10),
 ('WHT-01','White','sharps waste','ICU','ICU utility',5),
 ('BLU-01','Blue','glassware and metallic body implants','Laboratory','Lab collection area',10)
) AS b(code,color,cat,dept,loc,cap)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.bmw_collection (id, hospital_id, bin_id, bin_code, department, color, category, weight_kg, collected_at, collected_by, barcode, status, notes)
SELECT pg_temp.sq_id('bmwcol-'||h.hcode||'-'||b.code||'-'||n.n), h.hid, pg_temp.sq_id('bmwbin-'||h.hcode||'-'||b.code),
       'BIN-'||h.pfx||'-'||b.code, b.dept, b.color, b.cat, 1.2 + n.n*0.4, now() - ((n.n) || ' days')::interval, 'Housekeeping Staff',
       'BMW-'||h.pfx||'-'||b.code||'-'||n.n, 'collected', 'Daily biomedical waste collection'
FROM _h h
CROSS JOIN (VALUES ('YEL-01','Yellow','human anatomical waste','Wards'),('RED-01','Red','contaminated recyclable waste','OT')) AS b(code,color,cat,dept)
CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.bmw_manifest (id, hospital_id, manifest_number, cbwtf_name, cbwtf_authorization_no, period_from, period_to, total_weight_kg, status, generated_at, handed_over_at, received_by, notes)
SELECT pg_temp.sq_id('bmwman-'||h.hcode), h.hid, 'MAN-'||h.pfx||'-2026-01',
       CASE h.hcode WHEN 'DEMO' THEN 'Sahyadri CBWTF, Pune' WHEN 'KOCHI' THEN 'Kerala CBWTF, Kochi' ELSE 'Delhi CBWTF, Okhla' END,
       'CBWTF-AUTH-'||h.pfx||'-2018', CURRENT_DATE - 30, CURRENT_DATE - 1, 86.5, 'completed', now() - interval '1 day', now() - interval '1 day', 'CBWTF Representative', 'Monthly biomedical waste manifest'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.bmw_transport (id, hospital_id, manifest_id, vehicle_number, driver_name, transporter_name, destination_cbwtf, started_at, reached_at, weight_kg, status, notes)
SELECT pg_temp.sq_id('bmwtrans-'||h.hcode), h.hid, pg_temp.sq_id('bmwman-'||h.hcode),
       CASE h.hcode WHEN 'DEMO' THEN 'MH-12-CC-4512' WHEN 'KOCHI' THEN 'KL-07-CC-7781' ELSE 'DL-01-CC-2290' END,
       'Transport Driver', 'Sahyadri CBWTF Transport', 'CBWTF Facility', now() - interval '1 day', now() - interval '1 day' + interval '3 hours', 86.5, 'completed', 'BMW transport record'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.bmw_log (id, hospital_id, category, weight_kg, manifest_number, handed_to, collected_at, recorded_by, bin_color, department, barcode, cbm_operator, transport_vehicle, manifest_status, manifest_id)
SELECT pg_temp.sq_id('bmwlog-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'anatomical waste' ELSE 'contaminated waste' END,
       18.5 + n.n*4, 'MAN-'||h.pfx||'-2026-01', 'CBWTF Representative', now() - ((n.n) || ' days')::interval,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1),
       CASE WHEN n.n=1 THEN 'Yellow' ELSE 'Red' END, CASE WHEN n.n=1 THEN 'Wards' ELSE 'OT' END,
       'BMW-'||h.pfx||'-LOG-'||n.n, 'CBWTF Operator', 'CBWTF Vehicle', 'handed_over', pg_temp.sq_id('bmwman-'||h.hcode)
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.pcpndt_register (id, hospital_id, form_type, registration_number, patient_id, patient_name, referring_doctor, procedure_name, gestational_weeks, performed_at, declared_by, notes, patient_age, spouse_name, address, indication, referred_doctor_registration, clinic_registration, prior_scan, audit_status)
SELECT pg_temp.sq_id('pcpndt-'||a.seq), a.hid, 'Form F', 'PCPNDT-'||a.pfx||'-'||lpad(a.seq::text,4,'0'), a.pid, a.name,
       'Dr Sneha Iyer', 'Obstetric ultrasound', 18 + (a.seq%10), CURRENT_DATE - (a.seq%40), 'Dr Sneha Iyer',
       'PCPNDT compliant obstetric scan; no sex determination', a.age, COALESCE(a.spouse_name,'Spouse'), a.address, 'Routine antenatal anomaly scan', 'RMP-1004', 'PCPNDT-'||a.pfx||'-2023-078', true, 'audited'
FROM _anc a WHERE a.seq % 2 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.mlc_case (id, hospital_id, patient_id, case_number, police_station, fir_number, brought_by, injury_type, informed_police_at, status, notes, registered_by, police_intimation_status, police_intimation_ref, brought_at, department)
SELECT pg_temp.sq_id('statmlc-'||em.id), em.hospital_id, em.patient_id, COALESCE(em.mlc_number,'MLC-'||lpad((abs(hashtext(em.id::text))%9999)::text,4,'0')),
       em.police_station, em.fir_number, 'Police / Relative', em.incident_type, em.informed_at, em.status, em.notes, em.recorded_by,
       'intimated', em.fir_number, COALESCE(em.informed_at, now()) - interval '15 minutes', 'Emergency'
FROM emergency.mlc_record em
WHERE em.mlc_number IS NOT NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.death_register (id, hospital_id, patient_id, registration_number, death_at, immediate_cause, antecedent_cause, manner, informant, registered_by, age_at_death, sex, place_of_death, municipal_status)
SELECT pg_temp.sq_id('deathreg-'||i.seq||'-'||coalesce(i.adm_id::text,'bd')), i.hid, i.pid, 'DR-'||i.pfx||'-'||lpad(i.seq::text,4,'0'),
       COALESCE(i.discharged_at, i.admitted_at), i.dx_name, 'Multi-organ dysfunction', 'Natural', 'Attendant', i.doc_id, i.page||' years', i.pgender, 'Inpatient', 'pending'
FROM _ipd i WHERE i.discharge_type='expired'
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.death_register (id, hospital_id, patient_id, registration_number, death_at, immediate_cause, antecedent_cause, manner, informant, registered_by, age_at_death, sex, place_of_death, municipal_status)
SELECT pg_temp.sq_id('deathreg-bd-'||p.seq), p.hid, p.pid, 'DR-'||p.pfx||'-BD-'||lpad(p.seq::text,4,'0'), p.dob, 'Cardiorespiratory arrest', 'Myocardial infarction',
       'Natural', 'Attendant', p.pid, p.age||' years', p.gender, 'Emergency Department', 'pending'
FROM _pat p WHERE p.seq = 174
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.birth_register (id, hospital_id, mother_patient_id, registration_number, baby_sex, birth_at, weight_grams, delivery_type, informant, registered_by, baby_name, mother_name, father_name, place_of_birth, municipal_status)
SELECT pg_temp.sq_id('birthreg-'||l.seq), l.hid, l.pid, 'BR-'||l.pfx||'-'||lpad(l.seq::text,4,'0'),
       CASE WHEN l.seq%2=0 THEN 'male' ELSE 'female' END, CURRENT_DATE - ((l.seq%5)+1) + interval '14 hours',
       CASE WHEN l.seq%4=0 THEN 2150 ELSE 2900 END, CASE WHEN l.seq%5=0 THEN 'LSCS' ELSE 'Normal Vaginal Delivery' END,
       'Father / Attendant', l.hid, 'Baby of '||l.name, l.name, COALESCE(l.spouse_name,'Father'), 'Squamed Hospital Labour Room', 'pending'
FROM _labour l WHERE l.seq % 11 <> 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.idsp_notification (id, hospital_id, patient_id, disease_code, notified_at, status, notes, registered_by, patient_name, age, sex, address, reporting_week, facility_code, portal_reference, reported_to_portal_at)
SELECT pg_temp.sq_id('idsp-'||p.seq), p.hid, p.pid,
       CASE p.seq%4 WHEN 0 THEN 'A90' WHEN 1 THEN 'A01' WHEN 2 THEN 'J18' ELSE 'A09' END,
       now() - ((p.seq%20) || ' days')::interval, CASE WHEN p.seq%3=0 THEN 'submitted' ELSE 'notified' END,
       'Notifiable disease reported to IDSP', p.hid, p.name, p.age||' years', p.gender, p.address||', '||p.city, to_char(CURRENT_DATE, 'IYYY-"W"IW'),
       'FAC-'||p.pfx||'-001', 'IDSP-'||p.pfx||'-'||lpad(p.seq::text,4,'0'), now() - ((p.seq%20) || ' days')::interval
FROM _pat p WHERE p.seq % 19 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.fire_safety_register (id, hospital_id, check_type, performed_on, next_due_on, performed_by, status, observations, notes, noc_number, noc_valid_until, agency)
SELECT pg_temp.sq_id('fire-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'fire_extinguisher_refill' ELSE 'fire_drill' END,
       CURRENT_DATE - (n.n*20), CURRENT_DATE + (n.n*40), 'Fire Safety Officer', 'satisfactory',
       CASE WHEN n.n=1 THEN 'All extinguishers refilled and tagged' ELSE 'Mock evacuation drill completed in 6 minutes' END,
       'Fire safety register entry', 'FIRE-NOC-'||h.pfx||'-2025-045', DATE '2027-06-30', 'State Fire Services'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.radiation_register (id, hospital_id, equipment_name, registration_number, modality, operator_name, patient_id, exposure_date, dose_value, dose_unit, notes, license_no, equipment_serial, room_no, installation_date, last_qa_date, next_qa_due, qa_status, shielded_room, form_type)
SELECT pg_temp.sq_id('radreg-'||h.hcode||'-'||r.n), h.hid, CASE WHEN r.n=1 THEN '128-slice CT Scanner' ELSE 'Digital X-ray 300mA' END,
       'AERB-'||h.pfx||'-2024-'||(891 + r.n), CASE WHEN r.n=1 THEN 'CT' ELSE 'X-RAY' END, 'Radiographer Amit Singh',
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET r.n LIMIT 1), CURRENT_DATE - r.n,
       CASE WHEN r.n=1 THEN 4.2 ELSE 0.04 END, 'mSv', 'Radiation exposure recorded from DICOM RDSR', 'AERB-'||h.pfx||'-2024-891',
       'SN-'||h.pfx||'-RAD-'||r.n, 'Radiology Room '||r.n, DATE '2022-04-01', CURRENT_DATE - 60, CURRENT_DATE + 120, 'passed', true, 'Form R'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS r(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.transplant_licence (id, hospital_id, licence_number, licence_type, authority, valid_from, valid_until, status, notes)
SELECT pg_temp.sq_id('translic-'||h.hcode), h.hid, 'TRANS-LIC-'||h.pfx||'-2024-101', 'Tissue and organ transplant centre', 'State Organ Transplant Authority',
       DATE '2024-04-01', DATE '2028-03-31', 'active', 'Approved transplant centre licence'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.transplant_coordinator (id, hospital_id, full_name, role, registration_no, contact_phone, email, training_completed_on, appointment_order_no, valid_until, status, notes)
SELECT pg_temp.sq_id('transcoord-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'Dr Rohan Kulkarni' ELSE 'Sister Lakshmi Pillai' END,
       CASE WHEN n.n=1 THEN 'Transplant Physician' ELSE 'Transplant Coordinator' END, 'TC-'||h.pfx||'-'||n.n, '+91 98220 4410'||n.n,
       'transplant'||n.n||'@squamed.in', DATE '2025-06-01', 'SO-'||h.pfx||'-2025-0'||n.n, DATE '2028-05-31', 'active', 'Appointed transplant coordinator'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.organ_donation_register (id, hospital_id, donor_patient_id, donor_name, recipient_ref, organ, consent_ref, authorized_by, status, occurred_at, notes, donor_age, donor_sex, donor_address, next_of_kin, next_of_kin_relation, brain_stem_death_certified_at, certified_by, transplant_licence_id, coordinator_id, authorization_no, workflow_status)
SELECT pg_temp.sq_id('organdon-'||h.hcode), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1),
       'Deceased donor (brain stem death)', 'REC-'||h.pfx||'-2026-01', 'Kidney', 'CONS-'||h.pfx||'-OD-01', 'Next of kin', 'completed', now() - interval '40 days',
       'Cadaver organ donation as per THOTA guidelines', 42, 'male', h.city, 'Spouse', 'Wife', now() - interval '41 days', 'Dr Rohan Kulkarni',
       pg_temp.sq_id('translic-'||h.hcode), pg_temp.sq_id('transcoord-'||h.hcode||'-1'), 'AUTH-'||h.pfx||'-OD-2026-01', 'completed'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.ndps_register (id, hospital_id, drug_name, batch_number, transaction_type, quantity_in, quantity_out, balance, patient_id, prescriber, witness_name, recorded_at, notes, prescription_no, patient_name, witness_designation, disposal_method)
SELECT pg_temp.sq_id('statndps-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'Morphine Sulphate 10 mg/mL' ELSE 'Fentanyl Citrate 100 mcg/2 mL' END,
       'TX-'||h.pfx||'-'||CASE WHEN n.n=1 THEN 'MORPH-10' ELSE 'FENT-100' END||'-B01', CASE WHEN n.n=1 THEN 'receipt' ELSE 'issue' END,
       CASE WHEN n.n=1 THEN 20 ELSE 0 END, CASE WHEN n.n=1 THEN 0 ELSE 2 END, CASE WHEN n.n=1 THEN 20 ELSE 18 END,
       CASE WHEN n.n=2 THEN (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1) ELSE NULL END, 'Dr Sanjay Gupta', 'Staff Nurse Fatima Khan',
       now() - ((3-n.n) || ' days')::interval, 'Statutory NDPS register entry', 'NDPS-'||h.pfx||'-'||lpad(n.n::text,2,'0'),
       CASE WHEN n.n=2 THEN 'Inpatient' ELSE NULL END, 'Staff Nurse', NULL
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO statutory.portal_submission (id, hospital_id, register_type, record_id, portal_name, endpoint_url, mode, status, acknowledgement_no, request_payload, response_detail, submitted_at, submitted_by)
SELECT pg_temp.sq_id('statportal-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'bmw' ELSE 'pcpndt' END,
       pg_temp.sq_id(CASE WHEN n.n=1 THEN 'bmwman-' ELSE 'pcpndt-' END||h.hcode||CASE WHEN n.n=1 THEN '' ELSE '-0' END),
       CASE WHEN n.n=1 THEN 'SPCB BMW Portal' ELSE 'PCPNDT State Portal' END, 'https://portal.state.gov.in/api/submit', 'SANDBOX',
       'ACKNOWLEDGED', 'ACK-'||h.pfx||'-'||lpad(n.n::text,4,'0'), '{"period":"monthly"}', '{"status":"accepted"}', now() - interval '2 days',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

-- QMS: incidents, CAPA, audits, NABH indicators/evidence, IPC, committees, training
INSERT INTO qms.risk (id, hospital_id, title, likelihood, impact, score, owner, status)
SELECT pg_temp.sq_id('risk-'||h.hcode||'-'||r.n), h.hid, r.title, r.l, r.i, r.l*r.i, r.owner, 'open'
FROM _h h
CROSS JOIN (VALUES (1,'Medication error during high-alert drug administration',3,4,'Chief Pharmacist'),(2,'Fall risk in elderly inpatients',4,3,'Nursing Superintendent'),(3,'Fire evacuation of ICU patients',2,5,'Facilities Officer')) AS r(n,title,l,i,owner)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.sop_document (id, hospital_id, code, title, category, doc_version, status, effective_on, review_due_on, owner, body)
SELECT pg_temp.sq_id('sop-'||h.hcode||'-'||s.code), h.hid, s.code, s.title, s.cat, 1, 'approved', CURRENT_DATE - 120, CURRENT_DATE + 245, s.owner, s.body
FROM _h h
CROSS JOIN (VALUES
 ('SOP-INF-01','Infection prevention and control manual','Infection Control','Infection Control Nurse','Hand hygiene, isolation, sterilisation and BMW segregation procedures.'),
 ('SOP-EMG-01','Emergency code blue response','Emergency','Emergency Lead','Code blue activation, ACLS team roles and defibrillator checks.'),
 ('SOP-MED-01','High alert medication policy','Medication Safety','Chief Pharmacist','Independent double check, storage and documentation of high-alert medicines.')
) AS s(code,title,cat,owner,body)
ON CONFLICT DO NOTHING;

INSERT INTO qms.committee_meeting (id, hospital_id, title, committee, scheduled_on, status, agenda, minutes, action_items, closed_at)
SELECT pg_temp.sq_id('committee-'||h.hcode||'-'||n.n), h.hid,
       CASE WHEN n.n=1 THEN 'Quality and Patient Safety Committee - Monthly' ELSE 'Infection Control Committee - Monthly' END,
       CASE WHEN n.n=1 THEN 'QPS' ELSE 'IPC' END, CURRENT_DATE - (n.n*10), 'completed',
       'Review of indicators, incidents, CAPA and NABH readiness', 'Minutes recorded; actions assigned to owners', 'Close pending CAPA items before next meeting', CURRENT_DATE - (n.n*10) + interval '1 hour'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.audit (id, hospital_id, title, scheduled_on, status, findings, completed_at)
SELECT pg_temp.sq_id('audit-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'NABH mock round - Ward and OT' ELSE 'Medication safety audit' END,
       CURRENT_DATE - (n.n*7), 'completed', 'Compliance observed in majority areas; minor gaps closed with CAPA', CURRENT_DATE - (n.n*7) + interval '2 hours'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.audit_checklist_item (id, hospital_id, audit_id, item, compliant, finding, action)
SELECT pg_temp.sq_id('audititem-'||h.hcode||'-'||n.n||'-'||i.n), h.hid, pg_temp.sq_id('audit-'||h.hcode||'-'||n.n),
       CASE i.n WHEN 1 THEN 'Patient identification band present' WHEN 2 THEN 'Hand hygiene compliance observed' ELSE 'Emergency trolley checklist complete' END,
       i.n<>3, CASE WHEN i.n=3 THEN 'Trolley checklist not signed for one shift' ELSE 'Compliant' END,
       CASE WHEN i.n=3 THEN 'Shift in-charge re-briefed on daily checklist' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2),(3)) AS i(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.clinical_audit (id, hospital_id, title, audit_type, department, period, cases_reviewed, cases_compliant, findings, recommendations, status, reviewed_on)
SELECT pg_temp.sq_id('clinaudit-'||h.hcode), h.hid, 'Antibiotic prescription appropriateness audit', 'prescription', 'General Medicine', to_char(CURRENT_DATE - 30, 'YYYY-MM'),
       25, 21, '84% prescriptions compliant with antibiotic policy', 'Continue stewardship review; feedback to prescribers', 'completed', CURRENT_DATE - 5
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.incident (id, hospital_id, code, title, description, incident_type, severity, occurred_at, location, patient_id, reported_by, status, root_cause, corrective_action, preventive_action, closed_at)
SELECT pg_temp.sq_id('incident-'||h.hcode||'-'||n.n), h.hid, 'INC-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'),
       CASE WHEN n.n=1 THEN 'Patient fall near bathroom' ELSE 'Medication delay during shift handover' END,
       'Incident reported through QMS portal and reviewed by committee', CASE WHEN n.n=1 THEN 'patient_safety' ELSE 'clinical_process' END,
       CASE WHEN n.n=1 THEN 'moderate' ELSE 'minor' END, now() - ((n.n*8) || ' days')::interval, CASE WHEN n.n=1 THEN 'Ward' ELSE 'ICU' END,
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1), (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1),
       CASE WHEN n.n=1 THEN 'closed' ELSE 'open' END, CASE WHEN n.n=1 THEN 'Wet floor without caution sign' ELSE 'Handover communication gap' END,
       CASE WHEN n.n=1 THEN 'Housekeeping checklist revised and caution signage placed' ELSE NULL END,
       'Fall risk assessment at admission and hourly rounds reinforced', CASE WHEN n.n=1 THEN now() - interval '2 days' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO qms.capa (id, hospital_id, code, title, root_cause, action, due_on, status, closed_at, corrective_action, preventive_action, severity, incident_id, verification_due_on, effectiveness_check, effectiveness_result)
SELECT pg_temp.sq_id('capa-'||h.hcode||'-'||n.n), h.hid, 'CAPA-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'),
       CASE WHEN n.n=1 THEN 'Reduce patient fall incidents' ELSE 'Improve medication handover accuracy' END,
       CASE WHEN n.n=1 THEN 'Inconsistent housekeeping rounds' ELSE 'Verbal handover without structured checklist' END,
       'Implement structured checklist and staff re-training', CURRENT_DATE + 15, CASE WHEN n.n=1 THEN 'closed' ELSE 'open' END,
       CASE WHEN n.n=1 THEN now() - interval '1 day' ELSE NULL END,
       CASE WHEN n.n=1 THEN 'Wet floor signage and hourly rounds' ELSE 'Use SBAR handover tool' END,
       'Quarterly audit of compliance and incident recurrence', CASE WHEN n.n=1 THEN 'moderate' ELSE 'minor' END,
       pg_temp.sq_id('incident-'||h.hcode||'-'||n.n), CURRENT_DATE + 30, 'Compliance audit after implementation', CASE WHEN n.n=1 THEN 'effective' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO qms.capa_action (id, hospital_id, capa_id, description, owner, due_on, status, completed_at)
SELECT pg_temp.sq_id('capaact-'||h.hcode||'-'||n.n||'-'||a.n), h.hid, pg_temp.sq_id('capa-'||h.hcode||'-'||n.n),
       CASE a.n WHEN 1 THEN 'Train staff on revised checklist' ELSE 'Display signage and audit compliance' END, 'Nursing Superintendent',
       CURRENT_DATE + 7, CASE WHEN a.n=1 THEN 'completed' ELSE 'in_progress' END, CASE WHEN a.n=1 THEN now() - interval '1 day' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2)) AS a(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.hand_hygiene (id, hospital_id, ward_id, period, opportunities, compliant)
SELECT pg_temp.sq_id('handhyg-'||h.hcode||'-'||w.code||'-'||to_char(CURRENT_DATE, 'YYYY-MM')), h.hid, w.id, to_char(CURRENT_DATE, 'YYYY-MM'),
       40 + (abs(hashtext(w.code))%30), 32 + (abs(hashtext(w.code))%30)
FROM _h h JOIN hospital_config.ward w ON w.hospital_id=h.hid AND w.code IN ('W-GEN','W-ICU','W-SURG')
ON CONFLICT DO NOTHING;

INSERT INTO qms.indicator (id, hospital_id, code, name, target, actual, period, status)
SELECT pg_temp.sq_id('indicator-'||h.hcode||'-'||ind.code||'-'||to_char(CURRENT_DATE, 'YYYY-MM')), h.hid, ind.code, ind.name, ind.target, ind.actual, to_char(CURRENT_DATE, 'YYYY-MM'),
       CASE WHEN ind.actual >= ind.target THEN 'met' ELSE 'below_target' END
FROM _h h
CROSS JOIN (VALUES ('HAND_HYGIENE','Hand hygiene compliance %',85,88),('MED_RECON','Medication reconciliation within 24h %',90,92),('ED_TAT','Emergency triage turnaround minutes',15,12)) AS ind(code,name,target,actual)
ON CONFLICT DO NOTHING;

INSERT INTO qms.infection_case (id, hospital_id, patient_id, infection_type, organism, identified_on, status, resolved_at)
SELECT pg_temp.sq_id('qmsinf-'||i.seq), i.hid, i.pid, 'CAUTI', 'Klebsiella pneumoniae', (i.admitted_at + interval '3 days')::date,
       CASE WHEN i.status='discharged' THEN 'resolved' ELSE 'active' END, CASE WHEN i.status='discharged' THEN i.discharged_at ELSE NULL END
FROM _ipd i WHERE i.seq % 23 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.litigation_hold (id, hospital_id, case_ref, subject_type, subject_id, reason, active)
SELECT pg_temp.sq_id('legalhold-'||h.hcode), h.hid, 'LH-'||h.pfx||'-2026-01', 'patient',
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1), 'Medico-legal case under police investigation', true
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.mock_audit (id, hospital_id, title, standard, scheduled_on, status, score, max_score, findings, completed_at, inspector, closure_status, closure_notes)
SELECT pg_temp.sq_id('mockaudit-'||h.hcode), h.hid, 'NABH 5th edition mock assessment', 'NABH', CURRENT_DATE - 15, 'completed', 782, 900,
       'Overall compliance strong; 3 minor observations closed', CURRENT_DATE - 14, 'External NABH assessor', 'closed', 'All observations closed with evidence'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.mock_audit_item (id, hospital_id, mock_audit_id, item, section, compliant, score, finding, action, closure_status)
SELECT pg_temp.sq_id('mockitem-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('mockaudit-'||h.hcode),
       CASE n.n WHEN 1 THEN 'Patient rights and education' WHEN 2 THEN 'Infection control practices' ELSE 'Medication management' END,
       CASE n.n WHEN 1 THEN 'PRE' WHEN 2 THEN 'IPC' ELSE 'MOM' END, n.n<>2, 8 + n.n,
       CASE WHEN n.n=2 THEN 'Hand hygiene audit records incomplete for one ward' ELSE 'Compliant' END,
       CASE WHEN n.n=2 THEN 'Complete monthly hand hygiene audits' ELSE NULL END, 'closed'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.nabh_evidence (id, hospital_id, indicator_code, source_type, title, detail, period, file_ref, status, captured_at)
SELECT pg_temp.sq_id('nabhev-'||h.hcode||'-'||n.n), h.hid,
       CASE n.n WHEN 1 THEN 'HAND_HYGIENE' WHEN 2 THEN 'MED_RECON' ELSE 'ED_TAT' END, 'system_report',
       CASE n.n WHEN 1 THEN 'Monthly hand hygiene compliance report' WHEN 2 THEN 'Medication reconciliation audit' ELSE 'Emergency triage turnaround report' END,
       'Evidence auto-captured from hospital system for NABH assessment', to_char(CURRENT_DATE, 'YYYY-MM'), 'evidence/'||h.pfx||'/nabh-'||n.n||'.pdf', 'submitted', now() - interval '2 days'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.nabh_indicator_value (id, hospital_id, indicator_code, indicator_name, period, target, actual, status, basis, source_data, computed_at)
SELECT pg_temp.sq_id('nabhval-'||h.hcode||'-'||ni.code||'-'||to_char(CURRENT_DATE, 'YYYY-MM')), h.hid, ni.code, ni.name, to_char(CURRENT_DATE, 'YYYY-MM'),
       ni.target, CASE WHEN ni.code='MORTALITY_RATE' THEN 0.8 WHEN ni.code='READMISSION_30D' THEN 3.4 WHEN ni.code='SSI_RATE' THEN 1.1 WHEN ni.code='MORBIDITY_RATE' THEN 1.4 ELSE 0.2 END,
       'within_target', 'Computed from clinical outcome registry', '{"period":"current_month"}', now() - interval '1 day'
FROM _h h JOIN qms.nabh_indicator ni ON ni.active
WHERE ni.code IN ('MORTALITY_RATE','READMISSION_30D','SSI_RATE','MORBIDITY_RATE','TRANSFUSION_REACTION_RATE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.outbreak (id, hospital_id, code, pathogen, status, declared_at, closed_at)
SELECT pg_temp.sq_id('outbreak-'||h.hcode), h.hid, 'OB-'||h.pfx||'-2026-01', 'Influenza A H1N1', 'closed', now() - interval '60 days', now() - interval '50 days'
FROM _h h WHERE h.hcode='DEMO'
ON CONFLICT DO NOTHING;

INSERT INTO qms.regulatory_pack (id, hospital_id, pack_type, title, period_from, period_to, status, content, generated_at, submitted_at, reference_no, notes)
SELECT pg_temp.sq_id('regpack-'||h.hcode), h.hid, 'NABH_MONTHLY', 'NABH monthly quality indicators pack', CURRENT_DATE - 30, CURRENT_DATE - 1, 'submitted',
       '{"indicators":["MORTALITY_RATE","READMISSION_30D","SSI_RATE"]}'::jsonb, now() - interval '2 days', now() - interval '1 day', 'NABH-'||h.pfx||'-2026-01', 'Monthly regulatory pack'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO qms.training_record (id, hospital_id, staff_user_id, staff_name, topic, training_type, completed_on, valid_until, score, trainer, status)
SELECT pg_temp.sq_id('qmstrain-'||s.hcode||'-'||t.n), s.hid, s.user_id, s.sname, t.topic, t.ttype, CURRENT_DATE - (t.n*10), CURRENT_DATE + 300, 80 + t.n*3, 'Quality Team', 'completed'
FROM _staff s
CROSS JOIN (VALUES (1,'Hand hygiene and infection prevention','classroom'),(2,'Code blue and BLS refresher','simulation'),(3,'Fire safety and evacuation','drill')) AS t(n,topic,ttype)
ON CONFLICT (id) DO NOTHING;

-- DPDP
INSERT INTO dpdp.notice (id, hospital_id, code, notice_version, title, purpose, language, content, status, effective_from)
SELECT pg_temp.sq_id('dpdpnotice-'||h.hcode||'-en'), h.hid, 'PRIVACY-NOTICE', 1, 'Privacy Notice and Consent for Processing of Health Data', 'Treatment, care continuity, billing, statutory reporting and patient safety', 'en',
       'Squamed processes your personal and health data for treatment, billing, statutory compliance and care coordination. You have rights to access, correction, erasure and grievance redressal under the Digital Personal Data Protection Act, 2023.',
       'active', now() - interval '60 days'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO dpdp.notice (id, hospital_id, code, notice_version, title, purpose, language, content, status, effective_from)
SELECT pg_temp.sq_id('dpdpnotice-'||h.hcode||'-'||l.code), h.hid, 'PRIVACY-NOTICE', 1, CASE l.code WHEN 'hi' THEN 'गोपनीयता सूचना और स्वास्थ्य डेटा प्रसंस्करण हेतु सहमति' WHEN 'ml' THEN 'സ്വകാര്യതാ അറിയിപ്പ്' WHEN 'mr' THEN 'गोपनीयता सूचना आणि आरोग्य डेटा प्रक्रिया संमती' ELSE 'Privacy Notice' END,
       'Treatment, care continuity, billing, statutory reporting', l.code,
       'Regional language privacy notice for processing of health data under DPDP Act 2023. You may withdraw consent and exercise your rights through the patient portal or DPO.',
       'active', now() - interval '60 days'
FROM _h h CROSS JOIN (VALUES ('hi'),('ml'),('mr')) AS l(code)
WHERE (h.hcode='DEMO' AND l.code IN ('hi','mr')) OR (h.hcode='KOCHI' AND l.code IN ('hi','ml')) OR (h.hcode='DELHI' AND l.code IN ('hi','mr'))
ON CONFLICT DO NOTHING;

INSERT INTO dpdp.notice_acknowledgement (id, hospital_id, notice_id, patient_id, channel, acknowledged_at)
SELECT pg_temp.sq_id('dpdpnack-'||p.seq), p.hid, pg_temp.sq_id('dpdpnotice-'||p.hcode||'-en'), p.pid,
       CASE p.seq%3 WHEN 0 THEN 'portal' WHEN 1 THEN 'sms' ELSE 'paper' END, now() - ((p.seq%20) || ' days')::interval
FROM _pat p WHERE p.seq % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.request (id, hospital_id, patient_id, request_type, status, note, fulfilled_at, due_at, resolution_note, details, response_payload, channel)
SELECT pg_temp.sq_id('dpdpreq-'||p.seq), p.hid, p.pid,
       CASE p.seq%4 WHEN 0 THEN 'access' WHEN 1 THEN 'correction' WHEN 2 THEN 'nominee' ELSE 'erasure' END,
       CASE WHEN p.seq%5=0 THEN 'pending' ELSE 'fulfilled' END, 'Data principal request received via patient portal',
       CASE WHEN p.seq%5=0 THEN NULL ELSE now() - interval '2 days' END, now() + interval '20 days',
       CASE WHEN p.seq%5=0 THEN NULL ELSE 'Request processed and response shared with patient' END,
       jsonb_build_object('channel','portal','requestId','DPR-'||p.pfx||'-'||p.seq), NULL,
       CASE p.seq%2 WHEN 0 THEN 'portal' ELSE 'email' END
FROM _pat p WHERE p.seq % 11 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.dpia (id, hospital_id, title, processing_purpose, data_categories, risk_level, mitigations, owner, status, review_due_on, approved_at)
SELECT pg_temp.sq_id('dpia-'||h.hcode||'-'||n.n), h.hid,
       CASE WHEN n.n=1 THEN 'DPIA - Electronic Health Record processing' ELSE 'DPIA - ABDM health information exchange' END,
       CASE WHEN n.n=1 THEN 'Treatment and care continuity' ELSE 'Consent-based health data sharing' END,
       'Identity, contact, health, financial, ABHA identifiers', CASE WHEN n.n=1 THEN 'medium' ELSE 'high' END,
       'Role-based access, audit logging, encryption, retention limits, consent management', 'Data Protection Officer', 'approved', CURRENT_DATE + 180, now() - interval '30 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.breach_notification (id, hospital_id, reference_no, title, description, occurred_at, discovered_at, affected_count, severity, status, notified_authority_at, notified_principals_at, remediation, dpo_name, dpo_email, dpo_contact, escalated_to_dpo_at, escalation_level, due_to_authority_at, due_to_principals_at, notified_authority_ref, notified_principals_count, root_cause, closed_at)
SELECT pg_temp.sq_id('breach-'||h.hcode), h.hid, 'BR-'||h.pfx||'-2026-01', 'Misdirected patient report email', 'A laboratory report PDF was sent to an incorrect email address due to manual entry error',
       now() - interval '18 days', now() - interval '18 days', 1, 'medium', 'closed', now() - interval '17 days', now() - interval '17 days',
       'Recipient confirmed deletion; email verification control added', 'Dr DPO', 'dpo@squamed.in', '+91 20 6720 4599', now() - interval '18 days', 'L2',
       now() - interval '15 days', now() - interval '15 days', 'DPB-'||h.pfx||'-ACK-01', 1, 'Manual recipient selection error', now() - interval '10 days'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO dpdp.breach_event (id, hospital_id, breach_id, event_type, detail, actor_id, occurred_at)
SELECT pg_temp.sq_id('breachevt-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('breach-'||h.hcode),
       CASE WHEN n.n=1 THEN 'discovered' ELSE 'contained' END, CASE WHEN n.n=1 THEN 'Breach discovered during email bounce review' ELSE 'Recipient confirmed deletion of report' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - ((19-n.n) || ' days')::interval
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.retention_rule (id, hospital_id, record_type, retention_months, legal_basis, disposition, active, notes)
SELECT pg_temp.sq_id('retrule-'||h.hcode||'-'||r.rt), h.hid, r.rt, r.months, r.basis, r.disp, true, r.notes
FROM _h h
CROSS JOIN (VALUES
 ('clinical_record', 120, 'Medical Council / NABH record retention', 'archive', 'Retain inpatient and outpatient medical records for 10 years'),
 ('billing_record', 96, 'Income Tax / GST record retention', 'archive', 'Retain financial records for 8 years'),
 ('audit_log', 60, 'DPDP / statutory audit', 'archive', 'Retain audit trail for 5 years')
) AS r(rt,months,basis,disp,notes)
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.retention_run (id, hospital_id, rule_id, record_type, disposition, cutoff_date, candidates, processed, status, detail, triggered_by, run_at)
SELECT pg_temp.sq_id('retrun-'||h.hcode), h.hid, pg_temp.sq_id('retrule-'||h.hcode||'-audit_log'), 'audit_log', 'archive', now() - interval '5 years',
       1200, 1200, 'completed', 'Monthly retention review run completed', 'scheduler', now() - interval '3 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.consent_manager_sync (id, hospital_id, consent_id, patient_id, external_ref, action, status, mode, http_status, detail, synced_at)
SELECT pg_temp.sq_id('cmsync-'||c.seq), c.hid, c.consent_id, c.pid, 'CM-'||c.pfx||'-'||lpad(c.seq::text,4,'0'), 'push', 'SUCCESS', 'SANDBOX', 200, 'Consent synced to consent manager', now() - interval '2 days'
FROM _consent c
ON CONFLICT (id) DO NOTHING;

INSERT INTO dpdp.care_transition (id, hospital_id, patient_id, from_flow, to_flow, reason)
SELECT pg_temp.sq_id('caretrans-'||p.seq), p.hid, p.pid, 'opd', 'ipd', 'Admitted from outpatient department'
FROM _pat p WHERE p.seq % 23 = 0
ON CONFLICT (id) DO NOTHING;

-- ABDM
INSERT INTO abdm.facility_onboarding (id, hospital_id, facility_name, hfr_facility_id, hip_id, status, mode, registration_no, submitted_at, verified_at, response_detail, notes)
SELECT pg_temp.sq_id('abdmfac-'||h.hcode), h.hid, CASE h.hcode WHEN 'DEMO' THEN 'Squamed Pune Multispecialty Hospital' WHEN 'KOCHI' THEN 'Squamed Kochi Multispecialty Centre' ELSE 'Squamed Delhi Clinic' END,
       'HFR-'||h.pfx||'-'||lpad((abs(hashtext(h.hcode))%90000+10000)::text,5,'0'), 'HIP-'||h.pfx||'-001', 'verified', 'SANDBOX',
       'IN0410'||lpad((abs(hashtext(h.hcode))%9000+1000)::text,4,'0'), now() - interval '45 days', now() - interval '40 days', 'Facility verified on ABDM sandbox', 'HFR facility onboarding'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO abdm.abha_link (id, hospital_id, patient_id, abha_number, abha_address, display_name, status, mode, verified_at)
SELECT pg_temp.sq_id('abhalink-'||p.seq), p.hid, p.pid, p.abha, lower(replace(p.name,' ','.'))||'@abdm', p.name, 'linked', 'SANDBOX', now() - interval '15 days'
FROM _pat p WHERE p.seq % 3 = 0
ON CONFLICT DO NOTHING;

INSERT INTO abdm.care_context_link (id, hospital_id, patient_id, abha_link_id, care_context_id, display, link_type, encounter_id, status, mode, linked_at, last_synced_at, detail)
SELECT pg_temp.sq_id('cclink-'||p.seq||'-'||k.n), p.hid, p.pid, pg_temp.sq_id('abhalink-'||p.seq),
       'CC-'||p.pfx||'-'||lpad(p.seq::text,4,'0')||'-'||k.n,
       CASE WHEN k.n=1 THEN 'OPD Consultation' ELSE 'Inpatient Admission' END,
       CASE WHEN k.n=1 THEN 'OPD' ELSE 'IPD' END,
       CASE WHEN k.n=1 THEN (SELECT e.id FROM clinical.encounter e WHERE e.patient_id=p.pid AND e.encounter_type='opd' ORDER BY e.started_at LIMIT 1)
            ELSE (SELECT e.id FROM clinical.encounter e WHERE e.patient_id=p.pid AND e.encounter_type='ipd' LIMIT 1) END,
       'linked', 'SANDBOX', now() - interval '10 days', now() - interval '1 day', 'Care context linked to ABHA'
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS k(n)
WHERE p.seq % 3 = 0 AND (k.n=1 OR EXISTS (SELECT 1 FROM ipd.admission a WHERE a.patient_id=p.pid))
ON CONFLICT DO NOTHING;

INSERT INTO abdm.consent_artefact (id, hospital_id, patient_id, request_id, requester, purpose, hi_types, date_from, date_to, status, decided_at, expires_at, decision_note, requester_url, consent_artefact_id)
SELECT pg_temp.sq_id('abdmconsent-'||h.hcode||'-'||n.n), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid AND p.seq%3=0 ORDER BY seq OFFSET n.n LIMIT 1),
       'REQ-'||h.pfx||'-'||lpad(n.n::text,4,'0'), 'Dr Referral Consultant', 'Care management', 'OPConsultation,DiagnosticReport,DischargeSummary',
       now() - interval '20 days', now() - interval '1 day', CASE WHEN n.n=1 THEN 'GRANTED' ELSE 'EXPIRED' END,
       now() - interval '19 days', now() + interval '100 days', 'Consent granted for continuum of care', 'https://requester.example.in',
       'ART-'||h.pfx||'-'||lpad(n.n::text,4,'0')
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE EXISTS (SELECT 1 FROM _pat p WHERE p.hid=h.hid AND p.seq%3=0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO abdm.consent_exchange (id, hospital_id, artefact_id, direction, action, target_url, mode, status, http_status, request_payload, response_detail, occurred_at)
SELECT pg_temp.sq_id('abdmexch-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('abdmconsent-'||h.hcode||'-'||n.n), 'OUTBOUND', 'GRANT',
       'https://sandbox.abdm.gov.in/api/consent', 'SANDBOX', 'SUCCESS', 202, '{"purpose":"Care management"}', '{"status":"accepted"}', now() - interval '19 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE EXISTS (SELECT 1 FROM abdm.consent_artefact ca WHERE ca.id=pg_temp.sq_id('abdmconsent-'||h.hcode||'-'||n.n))
ON CONFLICT (id) DO NOTHING;

INSERT INTO abdm.push_log (id, hospital_id, consent_id, target_url, http_status, ok, detail)
SELECT pg_temp.sq_id('abdmpush-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('abdmconsent-'||h.hcode||'-'||n.n),
       'https://sandbox.abdm.gov.in/api/consent/push', 202, true, 'Consent push acknowledged by ABDM sandbox'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE EXISTS (SELECT 1 FROM abdm.consent_artefact ca WHERE ca.id=pg_temp.sq_id('abdmconsent-'||h.hcode||'-'||n.n))
ON CONFLICT (id) DO NOTHING;

-- Patient documents, grievances, medical record requests, visitor passes
INSERT INTO patientdocs.dpdp_request (id, hospital_id, patient_id, request_type, details, status, response, due_at, responded_at, responded_by)
SELECT pg_temp.sq_id('pdocdpdp-'||p.seq), p.hid, p.pid, CASE p.seq%3 WHEN 0 THEN 'access' WHEN 1 THEN 'correction' ELSE 'erasure' END,
       'Request raised through patient portal for health data', CASE WHEN p.seq%4=0 THEN 'pending' ELSE 'fulfilled' END,
       CASE WHEN p.seq%4=0 THEN NULL ELSE 'Response provided to patient' END, now() + interval '15 days',
       CASE WHEN p.seq%4=0 THEN NULL ELSE now() - interval '1 day' END, CASE WHEN p.seq%4=0 THEN NULL ELSE p.hid END
FROM _pat p WHERE p.seq % 13 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO patientdocs.grievance (id, hospital_id, patient_id, grievance_number, category, subject, description, severity, status, sla_hours, sla_due_at, assigned_to, acknowledged_at, acknowledged_by, resolved_at, resolved_by, resolution)
SELECT pg_temp.sq_id('griev-'||p.seq), p.hid, p.pid, 'GRV-'||p.pfx||'-'||lpad(p.seq::text,4,'0'),
       CASE p.seq%4 WHEN 0 THEN 'billing' WHEN 1 THEN 'waiting_time' WHEN 2 THEN 'staff_behaviour' ELSE 'pharmacy' END,
       CASE p.seq%4 WHEN 0 THEN 'Billing query on invoice' WHEN 1 THEN 'Long waiting time in OPD' WHEN 2 THEN 'Staff behaviour feedback' ELSE 'Delay in pharmacy dispensing' END,
       'Patient/attendant raised grievance through feedback desk', CASE WHEN p.seq%5=0 THEN 'high' ELSE 'medium' END,
       CASE WHEN p.seq%3=0 THEN 'open' ELSE 'resolved' END, 24, now() + interval '12 hours',
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE '%Front Office%' LIMIT 1), now() - interval '1 day',
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE '%Front Office%' LIMIT 1),
       CASE WHEN p.seq%3=0 THEN NULL ELSE now() - interval '12 hours' END,
       CASE WHEN p.seq%3=0 THEN NULL ELSE (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE '%Front Office%' LIMIT 1) END,
       CASE WHEN p.seq%3=0 THEN NULL ELSE 'Grievance acknowledged, addressed and patient informed' END
FROM _pat p WHERE p.seq % 17 = 0
ON CONFLICT DO NOTHING;

INSERT INTO patientdocs.grievance_event (id, hospital_id, grievance_id, event_type, notes, actor_id)
SELECT pg_temp.sq_id('grievtev-'||p.seq||'-'||e.n), p.hid, pg_temp.sq_id('griev-'||p.seq), e.evt, e.note,
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE '%Front Office%' LIMIT 1)
FROM _pat p CROSS JOIN (VALUES (1,'created','Grievance logged'),(2,'acknowledged','Acknowledged within SLA')) AS e(n,evt,note)
WHERE p.seq % 17 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO patientdocs.medical_record_request (id, hospital_id, patient_id, request_number, records_requested, purpose, delivery_mode, page_count, fee_inr, payment_status, payment_reference, payment_received_at, status, due_at, fulfilled_at, fulfilled_by, notes)
SELECT pg_temp.sq_id('mrreq-'||p.seq), p.hid, p.pid, 'MRR-'||p.pfx||'-'||lpad(p.seq::text,4,'0'),
       'Discharge summary, laboratory reports and OPD case papers', 'Insurance claim / personal records',
       CASE p.seq%3 WHEN 0 THEN 'digital' WHEN 1 THEN 'physical' ELSE 'courier' END, 12 + (p.seq%10), 200 + (p.seq%4)*50,
       CASE WHEN p.seq%4=0 THEN 'pending' ELSE 'paid' END, CASE WHEN p.seq%4=0 THEN NULL ELSE 'TXN-'||p.pfx||'-'||p.seq END,
       CASE WHEN p.seq%4=0 THEN NULL ELSE now() - interval '2 days' END, CASE WHEN p.seq%4=0 THEN 'pending' ELSE 'fulfilled' END,
       now() + interval '5 days', CASE WHEN p.seq%4=0 THEN NULL ELSE now() - interval '1 day' END,
       CASE WHEN p.seq%4=0 THEN NULL ELSE (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE '%Front Office%' LIMIT 1) END,
       'Medical record copy request'
FROM _pat p WHERE p.seq % 21 = 0
ON CONFLICT DO NOTHING;

INSERT INTO patient.visitor_pass (id, hospital_id, patient_id, visit_id, pass_number, visitor_name, relation, phone, id_reference, purpose, host_name, qr_token, status, valid_from, valid_until, issued_by)
SELECT pg_temp.sq_id('vpass-'||i.seq), i.hid, i.pid, i.visit_id, 'VP-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), i.pname, 'attendant', i.pphone,
       'AADHAAR XXXX-XXXX-'||lpad((1000+i.seq)::text,4,'0'), 'Inpatient attendant', 'Admitting desk', 'QR-'||md5('vpass-'||i.seq), 'active',
       i.admitted_at, i.admitted_at + interval '3 days', i.doc_id
FROM _ipd i WHERE i.status='admitted'
ON CONFLICT DO NOTHING;

INSERT INTO patientdocs.visitor_pass_movement (id, hospital_id, pass_id, pass_number, patient_id, qr_token, gate, direction, result, reason, scanned_by, scanned_at)
SELECT pg_temp.sq_id('vpassmove-'||i.seq||'-'||m.n), i.hid, pg_temp.sq_id('vpass-'||i.seq), 'VP-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), i.pid,
       'QR-'||md5('vpass-'||i.seq), 'Main Gate', CASE WHEN m.n=1 THEN 'in' ELSE 'out' END, 'allowed', NULL, i.doc_id, i.admitted_at + ((m.n*3) || ' hours')::interval
FROM _ipd i CROSS JOIN (VALUES (1),(2)) AS m(n)
WHERE i.status='admitted'
ON CONFLICT (id) DO NOTHING;

-- Governance & group
INSERT INTO governance.retention_policy (id, entity_type, retention_days, legal_basis, clinical)
VALUES
 (pg_temp.sq_id('govret-clinical'), 'clinical_record', 3650, 'Medical records retention', true),
 (pg_temp.sq_id('govret-audit'), 'audit_log', 1825, 'Statutory audit trail', false)
ON CONFLICT DO NOTHING;

INSERT INTO governance.legal_hold (id, subject_type, subject_id, reason, active, created_by)
SELECT pg_temp.sq_id('govhold-'||p.seq), 'patient', p.pid, 'Medico-legal litigation hold', true,
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1)
FROM _pat p WHERE p.seq % 41 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO governance.erasure_request (id, subject_type, subject_id, status, reason, resolution, requested_by, completed_at)
SELECT pg_temp.sq_id('goverase-'||p.seq), 'patient', p.pid, 'REJECTED', 'Patient requested erasure of records; retention obligation applies',
       'Rejected due to statutory medical record retention requirement',
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1), now() - interval '5 days'
FROM _pat p WHERE p.seq % 37 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO grp.hospital_group (id, code, name, status)
VALUES (pg_temp.sq_id('group-SQUAMED-IN'), 'SQUAMED-IN', 'Squamed Healthcare India Group', 'active')
ON CONFLICT (code) DO NOTHING;

UPDATE hospital_config.hospital SET group_id = (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN')
WHERE code IN ('DEMO','DEMO-KOCHI','DEMO-DELHI') AND group_id IS NULL;

INSERT INTO grp.shared_service (id, group_id, hospital_id, name, service_type, lead_hospital_id, sla_hours, description, status)
SELECT pg_temp.sq_id('shared-'||h.hcode||'-'||s.code), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), h.hid, s.name, s.stype,
       (SELECT hid FROM _h WHERE hcode='DEMO'), s.sla, s.descr, 'active'
FROM _h h
CROSS JOIN (VALUES
 ('TELERAD','Group teleradiology reporting','teleradiology',12,'After-hours teleradiology reporting by group radiologists'),
 ('BLOOD','Group blood bank reserve sharing','blood_bank',4,'Inter-hospital blood component sharing on request'),
 ('TRANSPLANT','Group transplant coordination','transplant',24,'Shared transplant coordinator and organ allocation support')
) AS s(code,name,stype,sla,descr)
ON CONFLICT (id) DO NOTHING;

INSERT INTO grp.inter_hospital_transfer (id, group_id, patient_id, from_hospital_id, to_hospital_id, transfer_type, reason, clinical_summary, status, requested_by, accepted_by, accepted_at, completed_at, notes)
SELECT pg_temp.sq_id('gtransfer-'||p.seq), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), p.pid,
       (SELECT hid FROM _h WHERE hcode='KOCHI'), (SELECT hid FROM _h WHERE hcode='DEMO'), 'inter_hospital', 'Need tertiary cardiac intervention at Pune',
       'Patient stabilised and referred for higher centre cardiac care', 'completed', (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1),
       (SELECT user_id FROM _staff st WHERE st.hcode='DEMO' LIMIT 1), now() - interval '8 days', now() - interval '7 days', 'Inter-hospital transfer completed'
FROM _pat p WHERE p.hcode='KOCHI' AND p.seq % 29 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO grp.referral (id, group_id, patient_id, from_hospital_id, to_hospital_id, reason, notes, status, decided_by, decided_at)
SELECT pg_temp.sq_id('greferral-'||p.seq), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), p.pid,
       (SELECT hid FROM _h WHERE hcode='DELHI'), (SELECT hid FROM _h WHERE hcode='DEMO'), 'Oncology multidisciplinary review at main hospital',
       'Group referral for tumour board', 'accepted', (SELECT user_id FROM _staff st WHERE st.hcode='DEMO' LIMIT 1), now() - interval '4 days'
FROM _pat p WHERE p.hcode='DELHI' AND p.seq % 31 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO grp.clinician_credential (id, group_id, hospital_id, staff_user_id, staff_name, credential_type, registration_no, issuing_body, issued_on, expires_on, privileges, status, notes, verified_by, verified_at)
SELECT pg_temp.sq_id('grpcred-'||d.hcode||'-'||d.emp_id), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), d.hid, d.user_id, d.dname,
       'medical_registration', d.reg_no, CASE d.hcode WHEN 'DEMO' THEN 'Maharashtra Medical Council' WHEN 'KOCHI' THEN 'Kerala Medical Council' ELSE 'Delhi Medical Council' END,
       DATE '2015-04-01', DATE '2028-03-31', 'Consultant privileges - '||d.dcode, 'verified', 'Group-wide credential verified', d.user_id, now() - interval '30 days'
FROM _doc d
ON CONFLICT (id) DO NOTHING;

INSERT INTO grp.cross_hospital_share (id, group_id, patient_id, from_hospital_id, to_hospital_id, consent_id, status, revoked_at)
SELECT pg_temp.sq_id('grpshare-'||p.seq), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), p.pid,
       (SELECT hid FROM _h WHERE hcode='KOCHI'), (SELECT hid FROM _h WHERE hcode='DEMO'),
       (SELECT id FROM consents.consent c WHERE c.patient_id=p.pid LIMIT 1), 'active', NULL
FROM _pat p WHERE p.hcode='KOCHI' AND p.seq % 4 = 0 AND p.seq % 3 = 0
AND EXISTS (SELECT 1 FROM consents.consent c WHERE c.patient_id=p.pid)
ON CONFLICT DO NOTHING;

INSERT INTO grp.group_config_document (id, group_id, type, doc_version, content, status)
SELECT pg_temp.sq_id('grpcfg-'||n.n), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'), CASE WHEN n.n=1 THEN 'clinical_governance' ELSE 'finance_policy' END, 1,
       CASE WHEN n.n=1 THEN '{"clinical_governance":"uniform"}'::jsonb ELSE '{"currency":"INR","fy":"Apr-Mar"}'::jsonb END, 'active'
FROM (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

-- ---------- HR: organogram, consultants, credentialing, attendance, payroll, statutory, wellness, exit ----------
INSERT INTO hr.organogram_seat (id, hospital_id, code, title, department, cadre, role_name, reports_to_seat_id, level_no, employment_type, headcount, nabh_required, critical_role, description, active)
SELECT pg_temp.sq_id('seat-'||h.hcode||'-'||s.code), h.hid, s.code, s.title, s.dept, s.cadre, s.role, NULL, s.lvl, 'full_time', 1, s.nabh, s.crit, s.descr, true
FROM _h h
CROSS JOIN (VALUES
 ('SEAT-CMO','Chief Medical Officer','Medical Administration','leadership','CMO',1,true,true,'Overall clinical governance'),
 ('SEAT-CONSULTANT','Consultant Doctor','Clinical Services','clinical','DOCTOR',2,true,true,'Consultant clinical care'),
 ('SEAT-NURSING','Nursing Superintendent','Nursing','nursing','NURSE',2,true,true,'Nursing leadership'),
 ('SEAT-PHARMACY','Chief Pharmacist','Pharmacy','support','PHARMACIST',2,true,false,'Pharmacy operations'),
 ('SEAT-LAB','Senior Lab Technologist','Pathology','support','LAB_TECHNICIAN',3,true,false,'Laboratory operations'),
 ('SEAT-FINANCE','Finance Manager','Finance','support','FINANCE_MANAGER',2,false,false,'Finance and accounts'),
 ('SEAT-HR','HR Manager','Human Resources','support','HR_ADMIN',2,false,false,'Workforce management'),
 ('SEAT-FRONT','Front Office Executive','Reception','support','BILLING_STAFF',3,false,false,'Registration and billing')
) AS s(code,title,dept,cadre,role,lvl,nabh,crit,descr)
ON CONFLICT DO NOTHING;

UPDATE hr.organogram_seat c SET reports_to_seat_id = p.id
FROM hr.organogram_seat p, _h h
WHERE p.hospital_id=c.hospital_id AND p.code='SEAT-CMO' AND c.hospital_id=h.hid AND c.code <> 'SEAT-CMO' AND c.reports_to_seat_id IS NULL;

INSERT INTO hr.organogram_assignment (id, hospital_id, seat_id, employee_id, user_id, effective_from, primary_assignment, status, notes)
SELECT pg_temp.sq_id('seatassign-'||s.hcode||'-'||s.emp_id), s.hid,
       (SELECT seat.id FROM hr.organogram_seat seat WHERE seat.hospital_id=s.hid AND seat.code = CASE
          WHEN s.designation LIKE 'Consultant%' THEN 'SEAT-CONSULTANT'
          WHEN s.designation LIKE '%Nurse%' THEN 'SEAT-NURSING'
          WHEN s.designation LIKE '%Pharmacist%' THEN 'SEAT-PHARMACY'
          WHEN s.designation LIKE '%Lab%' THEN 'SEAT-LAB'
          WHEN s.designation LIKE '%Finance%' THEN 'SEAT-FINANCE'
          WHEN s.designation LIKE '%HR%' THEN 'SEAT-HR'
          WHEN s.designation LIKE '%Radiographer%' THEN 'SEAT-CONSULTANT'
          ELSE 'SEAT-FRONT' END LIMIT 1),
       s.emp_id, s.user_id, DATE '2024-04-01', true, 'active', 'Primary seat assignment'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.consultant (id, hospital_id, employee_id, user_id, doctor_name, registration_number, qualification, specialty, department, department_id, consultant_type, opd_days, sessions_per_week, session_fee, consultation_share_pct, tds_pct, tds_section, billing_service_code, contract_ref, contract_start, contract_end, onboarding_status, pan, bank_account_number, bank_ifsc, bank_name, phone, email, status, notes)
SELECT pg_temp.sq_id('consultant-'||d.hcode||'-'||d.emp_id), d.hid, d.emp_id, d.user_id, d.dname, d.reg_no, d.qual, d.dcode,
       (SELECT d2.dname FROM _d d2 WHERE d2.hcode=d.hcode AND d2.dcode=d.dcode LIMIT 1), d.did,
       CASE WHEN abs(hashtext(d.emp_id::text)) % 5 = 0 THEN 'visiting' ELSE 'full_time' END,
       'Mon, Wed, Fri', 6, CASE WHEN d.dcode IN ('CARD','NEURO','ONCO') THEN 1500 ELSE 800 END, 60, 10, '194J', 'CONS-OPD',
       'CONS-'||d.hcode||'-'||substr(md5(d.emp_id::text),1,6), DATE '2024-04-01', DATE '2029-03-31', 'completed',
       'ABCDE'||lpad((abs(hashtext(d.emp_id::text))%9000+1000)::text,4,'0')||'F', '50100'||lpad((abs(hashtext(d.emp_id::text))%900000+100000)::text,6,'0'),
       'SBIN0001234', 'State Bank of India', '+91 98220 3'||lpad((abs(hashtext(d.email))%9000+1000)::text,4,'0'), d.email, 'active', 'Consultant engagement record'
FROM _doc d
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.consultant_onboarding_item (id, hospital_id, consultant_id, item_code, item_name, mandatory, status, due_on, completed_on, document_ref, notes)
SELECT pg_temp.sq_id('consonboard-'||d.hcode||'-'||d.emp_id||'-'||i.code), d.hid, pg_temp.sq_id('consultant-'||d.hcode||'-'||d.emp_id),
       i.code, i.name, i.mand, CASE WHEN i.code='INDEMNITY' AND abs(hashtext(d.emp_id::text))%5=0 THEN 'pending' ELSE 'completed' END,
       CURRENT_DATE + 15, CASE WHEN i.code='INDEMNITY' AND abs(hashtext(d.emp_id::text))%5=0 THEN NULL ELSE CURRENT_DATE - 30 END,
       'docs/'||d.hcode||'/'||lower(i.code)||'.pdf', 'Consultant onboarding document'
FROM _doc d
CROSS JOIN (VALUES ('MED_REG','State medical council registration',true),('PAN','PAN card',true),('BANK','Bank account details',true),('INDEMNITY','Professional indemnity insurance',true)) AS i(code,name,mand)
ON CONFLICT DO NOTHING;

INSERT INTO hr.consultant_session (id, hospital_id, consultant_id, department_id, session_date, weekday, start_time, end_time, session_type, room, token_cap, fee_amount, status, notes)
SELECT pg_temp.sq_id('conssess-'||d.hcode||'-'||d.emp_id||'-'||n.n), d.hid, pg_temp.sq_id('consultant-'||d.hcode||'-'||d.emp_id), d.did,
       CURRENT_DATE - (n.n*3), 1 + ((n.n*3 + abs(hashtext(d.emp_id::text))) % 6),
       CASE WHEN n.n=1 THEN TIME '09:00' ELSE TIME '17:00' END, CASE WHEN n.n=1 THEN TIME '13:00' ELSE TIME '20:00' END,
       CASE WHEN n.n=1 THEN 'morning' ELSE 'evening' END, 'OPD-2'||n.n, 25, CASE WHEN d.dcode IN ('CARD','NEURO','ONCO') THEN 1500 ELSE 800 END,
       'completed', 'OPD consultation session'
FROM _doc d CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.consultant_payout (id, hospital_id, consultant_id, period_start, period_end, sessions_count, session_fee_total, consultation_gross, consultation_share_amount, tds_section, tds_rate, tds_amount, other_deductions, net_payout, status, invoice_ref, notes, approved_by, approved_at, paid_at)
SELECT pg_temp.sq_id('conspayout-'||d.hcode||'-'||d.emp_id), d.hid, pg_temp.sq_id('consultant-'||d.hcode||'-'||d.emp_id),
       date_trunc('month', CURRENT_DATE - interval '1 month')::date, (date_trunc('month', CURRENT_DATE) - interval '1 day')::date,
       24, 28800, 144000, 86400, '194J', 10, 8640, 0, 77760, CASE WHEN abs(hashtext(d.emp_id::text))%3=0 THEN 'PENDING' ELSE 'PAID' END,
       'PINV-'||d.hcode||'-'||substr(md5(d.emp_id::text),1,6), 'Monthly consultant professional fee payout',
       d.user_id, date_trunc('month', CURRENT_DATE)::timestamptz + interval '5 days', CASE WHEN abs(hashtext(d.emp_id::text))%3=0 THEN NULL ELSE date_trunc('month', CURRENT_DATE)::timestamptz + interval '10 days' END
FROM _doc d
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.credential (id, hospital_id, employee_id, credential_type, identifier, expires_on, status)
SELECT pg_temp.sq_id('cred-'||s.hcode||'-'||s.emp_id), s.hid, s.emp_id,
       CASE WHEN s.designation LIKE 'Consultant%' THEN 'medical_registration' WHEN s.designation LIKE '%Nurse%' THEN 'nursing_council' WHEN s.designation LIKE '%Pharmacist%' THEN 'pharmacy_council' ELSE 'employment_verification' END,
       CASE WHEN s.designation LIKE 'Consultant%' THEN (SELECT reg_no FROM _doc d WHERE d.user_id=s.user_id LIMIT 1) ELSE 'REG-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,6) END,
       DATE '2028-03-31', 'active'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.privilege (id, hospital_id, employee_id, privilege_code, privilege_name, scope, department, granted_on, expires_on, status, approved_by, approved_at, evidence_ref, notes)
SELECT pg_temp.sq_id('priv-'||d.hcode||'-'||d.emp_id), d.hid, d.emp_id, 'PRIV-'||d.dcode, 'Consultant clinical privileges - '||d.dcode,
       'Inpatient and outpatient care', d.dcode, CURRENT_DATE - 120, CURRENT_DATE + 245, 'active', d.user_id, now() - interval '120 days', 'credential/'||d.hcode||'/'||d.emp_id, 'Clinical privileges granted by credentialing committee'
FROM _doc d
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.attendance (id, hospital_id, employee_id, work_date, check_in_at, check_out_at, status)
SELECT pg_temp.sq_id('att-'||s.hcode||'-'||s.emp_id||'-'||n.n), s.hid, s.emp_id, CURRENT_DATE - n.n,
       (CURRENT_DATE - n.n)::timestamptz + interval '8 hours' + ((abs(hashtext(s.emp_id::text))%20) || ' minutes')::interval,
       (CURRENT_DATE - n.n)::timestamptz + interval '17 hours' + ((abs(hashtext(s.emp_id::text))%30) || ' minutes')::interval,
       CASE WHEN n.n = 3 AND abs(hashtext(s.emp_id::text))%9=0 THEN 'leave' ELSE 'present' END
FROM _staff s CROSS JOIN generate_series(1,5) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO hr.leave_balance (id, hospital_id, employee_id, leave_type, year, entitled_days, used_days)
SELECT pg_temp.sq_id('leavebal-'||s.hcode||'-'||s.emp_id||'-'||lt.lt||'-'||extract(year from current_date)::int), s.hid, s.emp_id, lt.lt, extract(year from current_date)::int,
       lt.ent, (abs(hashtext(s.emp_id::text||lt.lt)) % 6)::numeric
FROM _staff s
CROSS JOIN (VALUES ('EL',18),('CL',10),('SL',10)) AS lt(lt,ent)
ON CONFLICT DO NOTHING;

INSERT INTO hr.leave_request (id, hospital_id, employee_id, leave_type, from_date, to_date, reason, status, decided_by, decided_at)
SELECT pg_temp.sq_id('leavereq-'||s.hcode||'-'||s.emp_id||'-'||n.n), s.hid, s.emp_id, CASE WHEN n.n=1 THEN 'EL' ELSE 'CL' END,
       CURRENT_DATE + n.n*3, CURRENT_DATE + n.n*3 + 1, CASE WHEN n.n=1 THEN 'Family function' ELSE 'Personal work' END,
       CASE WHEN abs(hashtext(s.emp_id::text||n.n))%3=0 THEN 'PENDING' ELSE 'APPROVED' END,
       CASE WHEN abs(hashtext(s.emp_id::text||n.n))%3=0 THEN NULL ELSE s.user_id END,
       CASE WHEN abs(hashtext(s.emp_id::text||n.n))%3=0 THEN NULL ELSE now() - interval '1 day' END
FROM _staff s CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE abs(hashtext(s.emp_id::text)) % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.statutory_setting (id, hospital_id, state, pf_rate, pf_wage_ceiling, esi_rate_employee, esi_rate_employer, esi_wage_limit, pt_amount, pt_threshold, effective_from, active)
SELECT pg_temp.sq_id('statset-'||h.hcode), h.hid, h.state, 12, 15000, 0.75, 3.25, 21000, CASE WHEN h.state='Maharashtra' THEN 200 ELSE 0 END, 7500, DATE '2025-04-01', true
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.employee_statutory_profile (id, hospital_id, employee_id, state, pf_uan, pf_member, pf_exempt, esi_ip_number, esi_eligible, pan, aadhaar_last4, bank_account_number, bank_ifsc, bank_name, account_holder_name, tds_194j_applicable, tds_rate, biometric_id, date_of_joining, exit_date)
SELECT pg_temp.sq_id('statprof-'||s.hcode||'-'||s.emp_id), s.hid, s.emp_id, (SELECT state FROM _h WHERE hcode=s.hcode),
       '100'||lpad((abs(hashtext(s.emp_id::text))%900000000+100000000)::text,9,'0'), true, false,
       CASE WHEN abs(hashtext(s.emp_id::text))%2=0 THEN 'IP'||lpad((abs(hashtext(s.emp_id::text))%900000000+100000000)::text,9,'0') ELSE NULL END,
       abs(hashtext(s.emp_id::text))%2=0, 'ABCDE'||lpad((abs(hashtext(s.emp_id::text))%9000+1000)::text,4,'0')||'F',
       lpad((abs(hashtext(s.emp_id::text))%9000+1000)::text,4,'0'),
       '50100'||lpad((abs(hashtext(s.emp_id::text))%900000+100000)::text,6,'0'), 'SBIN0001234', 'State Bank of India', s.sname,
       s.designation LIKE 'Consultant%', 10, 'BIO-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,6), DATE '2024-04-01', NULL
FROM _staff s
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _prun AS
SELECT h.hcode, h.hid, pg_temp.sq_id('prun-'||h.hcode||'-'||to_char(CURRENT_DATE, 'YYYY-MM')) AS run_id,
       date_trunc('month', CURRENT_DATE)::date AS pstart, (date_trunc('month', CURRENT_DATE) + interval '1 month - 1 day')::date AS pend
FROM _h h;

INSERT INTO hr.payroll_run (id, hospital_id, period_start, period_end, status, total_gross, total_deductions, total_net, approved_by, approved_at, paid_at, notes)
SELECT r.run_id, r.hid, r.pstart, r.pend, 'PAID', 0, 0, 0,
       (SELECT user_id FROM _staff st WHERE st.hid=r.hid AND st.designation LIKE '%Finance%' LIMIT 1), now() - interval '2 days', now() - interval '1 day', 'Monthly payroll run'
FROM _prun r
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.payroll_line (id, hospital_id, payroll_run_id, employee_id, basic, allowances, gross, pf_employee, pf_employer, esi_employee, esi_employer, professional_tax, tds, other_deductions, total_deductions, net_pay, days_present, days_absent, status)
SELECT pg_temp.sq_id('payline-'||s.hcode||'-'||s.emp_id), s.hid, pg_temp.sq_id('prun-'||s.hcode||'-'||to_char(CURRENT_DATE, 'YYYY-MM')), s.emp_id,
       CASE WHEN s.designation LIKE 'Consultant%' THEN 95000 WHEN s.designation LIKE '%Nurse%' THEN 32000 WHEN s.designation LIKE '%Pharmacist%' THEN 38000 WHEN s.designation LIKE '%Finance%' THEN 72000 ELSE 28000 END,
       CASE WHEN s.designation LIKE 'Consultant%' THEN 25000 ELSE 8000 END,
       CASE WHEN s.designation LIKE 'Consultant%' THEN 120000 WHEN s.designation LIKE '%Nurse%' THEN 40000 WHEN s.designation LIKE '%Pharmacist%' THEN 46000 WHEN s.designation LIKE '%Finance%' THEN 80000 ELSE 36000 END,
       round(LEAST(CASE WHEN s.designation LIKE 'Consultant%' THEN 95000 ELSE 32000 END, 15000) * 0.12, 0),
       round(LEAST(CASE WHEN s.designation LIKE 'Consultant%' THEN 95000 ELSE 32000 END, 15000) * 0.12, 0),
       0, 0, 200, round(CASE WHEN s.designation LIKE 'Consultant%' THEN 120000 ELSE 40000 END * 0.05, 0), 0,
       200 + round(CASE WHEN s.designation LIKE 'Consultant%' THEN 120000 ELSE 40000 END * 0.05, 0) + round(LEAST(CASE WHEN s.designation LIKE 'Consultant%' THEN 95000 ELSE 32000 END, 15000) * 0.12, 0),
       (CASE WHEN s.designation LIKE 'Consultant%' THEN 120000 ELSE 40000 END) - (200 + round(CASE WHEN s.designation LIKE 'Consultant%' THEN 120000 ELSE 40000 END * 0.05, 0) + round(LEAST(CASE WHEN s.designation LIKE 'Consultant%' THEN 95000 ELSE 32000 END, 15000) * 0.12, 0)),
       26, 0, 'PAID'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

UPDATE hr.payroll_run r SET total_gross = t.g, total_deductions = t.d, total_net = t.n
FROM (SELECT payroll_run_id, sum(gross) g, sum(total_deductions) d, sum(net_pay) n FROM hr.payroll_line GROUP BY payroll_run_id) t
WHERE r.id = t.payroll_run_id;

INSERT INTO hr.statutory_filing (id, hospital_id, payroll_run_id, filing_type, period_from, period_to, format, file_name, content, employee_count, total_amount, status, reference_no, generated_by, generated_at, notes)
SELECT pg_temp.sq_id('statfile-'||r.hcode||'-'||f.ft), r.hid, r.run_id, f.ft, r.pstart, r.pend, f.fmt, lower(f.ft)||'_'||r.hcode||'_'||to_char(CURRENT_DATE,'YYYYMM')||'.txt',
       'Electronic filing text file generated from payroll', (SELECT count(*) FROM _staff s WHERE s.hid=r.hid),
       CASE WHEN f.ft='PF_ECR' THEN 185000 ELSE 42000 END, 'FILED', f.ft||'-'||r.hcode||'-'||to_char(CURRENT_DATE,'YYYYMM'),
       (SELECT user_id FROM _staff st WHERE st.hid=r.hid AND st.designation LIKE '%Finance%' LIMIT 1), now() - interval '2 days', 'Monthly statutory filing'
FROM _prun r CROSS JOIN (VALUES ('PF_ECR','ECR'),('ESI','ESI')) AS f(ft,fmt)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.biometric_device (id, hospital_id, device_code, name, vendor, model, serial_number, ip_address, port, protocol, api_key, location, sync_interval_minutes, direction_mode, active, last_sync_at, last_punch_at, last_sync_status, notes)
SELECT pg_temp.sq_id('biodev-'||h.hcode||'-'||n.n), h.hid, 'BIO-'||h.pfx||'-0'||n.n, CASE WHEN n.n=1 THEN 'Main Gate Face Reader' ELSE 'Staff Entry Fingerprint Reader' END,
       'eSSL', 'AI-Face-Mars', 'SN-'||h.pfx||'-BIO-'||n.n, '10.10.1.'||(10+n.n), 4370, 'TCP_IP', 'demo-api-key-'||h.pfx||'-'||n.n,
       CASE WHEN n.n=1 THEN 'Main Entrance' ELSE 'Staff Entrance' END, 5, 'both', true, now() - interval '5 minutes', now() - interval '1 hour', 'OK', 'Biometric attendance device'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO hr.biometric_enrollment (id, hospital_id, employee_id, biometric_id, device_id, finger_label, active, enrolled_on, notes)
SELECT pg_temp.sq_id('bioenrol-'||s.hcode||'-'||s.emp_id), s.hid, s.emp_id, 'BIO-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,8),
       (SELECT id FROM hr.biometric_device bd WHERE bd.hospital_id=s.hid ORDER BY bd.device_code LIMIT 1), 'right_thumb', true, DATE '2024-04-05', 'Biometric enrolment'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.biometric_punch (id, hospital_id, device_id, employee_id, biometric_id, punched_at, direction, source, raw_payload, processed, notes)
SELECT pg_temp.sq_id('biopunch-'||s.hcode||'-'||s.emp_id||'-'||n.n), s.hid, 'BIO-'||s.hcode||'-01', s.emp_id, 'BIO-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,8),
       (CURRENT_DATE - (n.n/2))::timestamptz + CASE WHEN n.n%2=1 THEN interval '8 hours' ELSE interval '17 hours' END,
       CASE WHEN n.n%2=1 THEN 'in' ELSE 'out' END, 'device', '{"device":"BIO-01"}', true, 'Biometric punch synced to attendance'
FROM _staff s CROSS JOIN generate_series(1,4) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.staff_health_check (id, hospital_id, employee_id, check_type, checked_on, valid_until, fitness_status, findings, doctor_name, facility, certificate_ref, notes)
SELECT pg_temp.sq_id('healthchk-'||s.hcode||'-'||s.emp_id), s.hid, s.emp_id, 'annual_pre_employment', CURRENT_DATE - 180, CURRENT_DATE + 185, 'fit',
       'No significant abnormality detected', 'Dr Arjun Menon', 'Employee Health Clinic', 'HC-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,6), 'Annual staff health check'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.staff_immunization (id, hospital_id, employee_id, vaccine_name, dose_number, administered_on, next_due_on, batch_number, administered_by, facility, certificate_ref, status, notes)
SELECT pg_temp.sq_id('staffimm-'||s.hcode||'-'||s.emp_id||'-'||n.n), s.hid, s.emp_id, 'Hepatitis B', n.n,
       CURRENT_DATE - 200 + n.n*30, CASE WHEN n.n=3 THEN CURRENT_DATE + 1800 ELSE CURRENT_DATE - 170 + n.n*30 END,
       'HBV-'||s.hcode||'-'||n.n, 'Employee Health Nurse', 'Employee Health Clinic', 'IMM-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,6)||'-'||n.n,
       CASE WHEN n.n=3 THEN 'completed' ELSE 'completed' END, 'Hepatitis B immunisation'
FROM _staff s CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.training_program (id, hospital_id, title, category, mandatory, description, duration_hours, provider, valid_for_months, active)
SELECT pg_temp.sq_id('trainprog-'||h.hcode||'-'||t.code), h.hid, t.title, t.cat, true, t.descr, t.hrs, 'Internal Faculty', 12, true
FROM _h h
CROSS JOIN (VALUES
 ('BLS','Basic Life Support (BLS)','Clinical','Hands-on BLS certification for clinical staff',4),
 ('IPC','Infection Prevention and Control','Compliance','Hand hygiene, PPE and isolation precautions',2),
 ('FIRE','Fire Safety and Evacuation','Safety','Fire extinguisher use and evacuation drill',1)
) AS t(code,title,cat,descr,hrs)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.training_assignment (id, hospital_id, program_id, employee_id, assigned_on, due_on, status, completed_on, score, certificate_ref, notes)
SELECT pg_temp.sq_id('trainassign-'||s.hcode||'-'||s.emp_id||'-'||t.n), s.hid,
       (SELECT id FROM hr.training_program tp WHERE tp.hospital_id=s.hid ORDER BY tp.title OFFSET (t.n-1) LIMIT 1),
       s.emp_id, CURRENT_DATE - 30, CURRENT_DATE + 30, CASE WHEN t.n=3 AND abs(hashtext(s.emp_id::text))%4=0 THEN 'PENDING' ELSE 'COMPLETED' END,
       CASE WHEN t.n=3 AND abs(hashtext(s.emp_id::text))%4=0 THEN NULL ELSE CURRENT_DATE - 10 END, 84 + t.n*2,
       'CERT-'||s.hcode||'-'||substr(md5(s.emp_id::text),1,6)||'-'||t.n, 'Mandatory training assignment'
FROM _staff s CROSS JOIN (VALUES (1),(2),(3)) AS t(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.appraisal (id, hospital_id, employee_id, reviewer_id, period_label, period_start, period_end, goals_score, competency_score, behaviour_score, overall_score, strengths, improvements, comments, status, submitted_at, reviewed_at, acknowledged_at)
SELECT pg_temp.sq_id('appraisal-'||s.hcode||'-'||s.emp_id), s.hid, s.emp_id, s.user_id, to_char(CURRENT_DATE, 'YYYY')||'-H1',
       DATE '2026-04-01', DATE '2026-09-30', 4.2, 4.0, 4.3, 4.17, 'Reliable clinical documentation and patient communication', 'Time management during peak OPD hours',
       'Meets expectations; strong team player', 'completed', now() - interval '20 days', now() - interval '18 days', now() - interval '15 days'
FROM _staff s
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.indemnity_insurance (id, hospital_id, employee_id, policy_number, insurer, policy_type, sum_insured, premium_amount, coverage_start, coverage_end, status, certificate_ref, notes)
SELECT pg_temp.sq_id('indemnity-'||h.hcode||'-'||d.emp_id), h.hid, d.emp_id, 'IND-'||h.pfx||'-2026-'||lpad(row_number() OVER (PARTITION BY h.hcode ORDER BY d.emp_id)::text,3,'0'),
       'New India Assurance', 'Professional indemnity', 10000000, 7500, DATE '2026-04-01', DATE '2027-03-31', 'active', 'IND-CERT-'||h.pfx||'-'||substr(md5(d.emp_id::text),1,6), 'Professional indemnity cover for consultants'
FROM _h h JOIN _doc d ON d.hid=h.hid
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _exit AS
SELECT s.*, pg_temp.sq_id('exitclr-'||s.hcode||'-'||s.emp_id) AS exit_id, row_number() OVER (PARTITION BY s.hcode ORDER BY s.emp_id) AS ern
FROM _staff s WHERE abs(hashtext(s.emp_id::text)) % 11 = 0;

INSERT INTO hr.exit_clearance (id, hospital_id, employee_id, resignation_date, last_working_date, reason, status, full_and_final_amount, notes, completed_by, completed_at)
SELECT e.exit_id, e.hid, e.emp_id, CURRENT_DATE - 20, CURRENT_DATE - 1, 'Better career opportunity', CASE WHEN e.ern=1 THEN 'COMPLETED' ELSE 'IN_PROGRESS' END,
       45000 + e.ern*5000, 'Full and final settlement after clearance', CASE WHEN e.ern=1 THEN e.user_id ELSE NULL END, CASE WHEN e.ern=1 THEN now() - interval '1 day' ELSE NULL END
FROM _exit e
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.exit_clearance_item (id, hospital_id, exit_clearance_id, department, item_name, mandatory, cleared, cleared_by, cleared_at, remarks)
SELECT pg_temp.sq_id('exititem-'||e.hcode||'-'||e.emp_id||'-'||i.n), e.hid, e.exit_id, i.dept, i.item, true, e.ern=1, CASE WHEN e.ern=1 THEN e.user_id ELSE NULL END,
       CASE WHEN e.ern=1 THEN now() - interval '2 days' ELSE NULL END, 'No dues pending'
FROM _exit e
CROSS JOIN (VALUES (1,'Nursing','Return ward keys and ID card'),(2,'Pharmacy','Clear pharmacy dues'),(3,'IT','Revoke system access and return laptop'),(4,'HR','Exit interview and full and final settlement')) AS i(n,dept,item)
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.roster (id, hospital_id, ward_id, week_start, status, published_by, published_at)
SELECT pg_temp.sq_id('roster-'||h.hcode||'-'||w.code||'-'||date_trunc('week', CURRENT_DATE)::date), h.hid, w.id, date_trunc('week', CURRENT_DATE)::date, 'published',
       (SELECT user_id FROM _staff st WHERE st.hid=h.hid AND st.designation LIKE '%Nurse%' LIMIT 1), now() - interval '3 days'
FROM _h h JOIN hospital_config.ward w ON w.hospital_id=h.hid AND w.code IN ('W-GEN','W-ICU')
ON CONFLICT DO NOTHING;

INSERT INTO hr.shift (id, hospital_id, roster_id, ward_id, employee_id, shift_date, shift_code, role)
SELECT pg_temp.sq_id('shift-'||r.hcode||'-'||w.code||'-'||s.emp_id||'-'||d.n), r.hid, pg_temp.sq_id('roster-'||r.hcode||'-'||w.code||'-'||date_trunc('week', CURRENT_DATE)::date), w.id, s.emp_id,
       date_trunc('week', CURRENT_DATE)::date + (d.n-1), CASE WHEN d.n%2=0 THEN 'EVENING' ELSE 'MORNING' END, 'nurse'
FROM _h r JOIN hospital_config.ward w ON w.hospital_id=r.hid AND w.code='W-GEN'
JOIN LATERAL (SELECT * FROM _staff st WHERE st.hid=r.hid AND st.designation LIKE '%Nurse%' ORDER BY st.emp_id LIMIT 2) s ON true
CROSS JOIN (VALUES (1),(2)) AS d(n)
ON CONFLICT DO NOTHING;

-- ---------- Finance: GL, AP, assets, budgets, TDS/GST, bank statements, statutory submissions, billing depth ----------
INSERT INTO finance.gl_account (id, hospital_id, code, name, type, is_active)
SELECT pg_temp.sq_id('gl-'||h.hcode||'-'||a.code), h.hid, a.code, a.name, a.type, true
FROM _h h
CROSS JOIN (VALUES
 ('1000','Cash in Hand','asset'),('1010','Bank - Current Account','asset'),('1100','Accounts Receivable - Insurers','asset'),
 ('1200','Accounts Receivable - Patients','asset'),('1300','Inventory - Pharmacy','asset'),('1400','Inventory - Surgical Consumables','asset'),
 ('1500','Fixed Assets','asset'),('1600','Accumulated Depreciation','asset'),('2000','Accounts Payable - Vendors','liability'),
 ('2100','TDS Payable','liability'),('2200','GST Payable','liability'),('3000','Share Capital and Reserves','equity'),
 ('4000','Revenue - Inpatient Services','revenue'),('4100','Revenue - Outpatient Services','revenue'),('4200','Revenue - Pharmacy','revenue'),
 ('4300','Revenue - Diagnostics','revenue'),('5000','Employee Benefit Expenses','expense'),('5100','Drugs and Consumables','expense'),
 ('5200','Utilities and Facilities','expense'),('5300','Depreciation Expense','expense')
) AS a(code,name,type)
ON CONFLICT DO NOTHING;

INSERT INTO finance.cost_centre (id, hospital_id, code, name, is_active)
SELECT pg_temp.sq_id('cc-'||h.hcode||'-'||c.code), h.hid, c.code, c.name, true
FROM _h h
CROSS JOIN (VALUES
 ('CLINICAL','Clinical Services'),('ICU','Critical Care'),('OT','Operation Theatre'),('PHARMACY','Pharmacy'),
 ('LAB','Laboratory'),('RAD','Radiology'),('ADMIN','Administration'),('FINANCE','Finance')
) AS c(code,name)
ON CONFLICT DO NOTHING;

INSERT INTO finance.bank_account (id, hospital_id, code, name, opening_balance)
SELECT pg_temp.sq_id('bank-'||h.hcode||'-'||b.code), h.hid, b.code, b.name, b.opening
FROM _h h
CROSS JOIN (VALUES ('HDFC-MAIN','HDFC Bank Current Account - Main', 8500000),('ICICI-COLL','ICICI Bank Collection Account', 2200000)) AS b(code,name,opening)
ON CONFLICT DO NOTHING;

INSERT INTO finance.bank_statement_line (id, hospital_id, bank_account_id, statement_date, amount_qar, reference, status, matched_at, matched_by, import_batch)
SELECT pg_temp.sq_id('bankline-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('bank-'||h.hcode||'-HDFC-MAIN'),
       CURRENT_DATE - (n.n*2), CASE n.n WHEN 1 THEN 185000 WHEN 2 THEN -92000 WHEN 3 THEN 245000 WHEN 4 THEN -45000 ELSE 68000 END,
       'NEFT-'||h.pfx||'-'||lpad(n.n::text,5,'0'), CASE WHEN n.n%3=0 THEN 'UNMATCHED' ELSE 'MATCHED' END,
       CASE WHEN n.n%3=0 THEN NULL ELSE now() - interval '1 day' END,
       CASE WHEN n.n%3=0 THEN NULL ELSE (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1) END,
       'STMT-'||h.pfx||'-'||to_char(CURRENT_DATE,'YYYYMM')
FROM _h h CROSS JOIN (VALUES (1),(2),(3),(4),(5)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.journal_entry (id, hospital_id, entry_no, entry_date, source_type, source_id, description, status, posted_at, posted_by, currency)
SELECT pg_temp.sq_id('jv-'||h.hcode||'-'||n.n), h.hid, 'JV-'||h.pfx||'-2026-'||lpad(n.n::text,4,'0'), CURRENT_DATE - n.n,
       n.stype, pg_temp.sq_id('jvsrc-'||h.hcode||'-'||n.n), n.descr, 'POSTED', now() - ((n.n) || ' days')::interval,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1), 'INR'
FROM _h h
CROSS JOIN (VALUES
 (1,'opd_collection','OPD consultation and pharmacy collections'),
 (2,'ipd_billing','Inpatient billing and deposit application'),
 (3,'pharmacy_purchase','Pharmacy stock purchase from distributor'),
 (4,'payroll','Monthly payroll and statutory deductions'),
 (5,'depreciation','Monthly depreciation on fixed assets')
) AS n(n,stype,descr)
ON CONFLICT DO NOTHING;

INSERT INTO finance.journal_line (id, hospital_id, entry_id, account_code, debit_qar, credit_qar, cost_centre, description)
SELECT pg_temp.sq_id('jvline-'||h.hcode||'-'||n.n||'-'||l.n), h.hid, pg_temp.sq_id('jv-'||h.hcode||'-'||n.n),
       CASE n.n WHEN 1 THEN CASE l.n WHEN 1 THEN '1010' ELSE '4100' END
                WHEN 2 THEN CASE l.n WHEN 1 THEN '1200' ELSE '4000' END
                WHEN 3 THEN CASE l.n WHEN 1 THEN '1300' ELSE '2000' END
                WHEN 4 THEN CASE l.n WHEN 1 THEN '5000' ELSE '1010' END
                ELSE CASE l.n WHEN 1 THEN '5300' ELSE '1600' END END,
       CASE l.n WHEN 1 THEN CASE n.n WHEN 1 THEN 285000 WHEN 2 THEN 640000 WHEN 3 THEN 172000 WHEN 4 THEN 1850000 ELSE 95000 END ELSE 0 END,
       CASE l.n WHEN 1 THEN 0 ELSE CASE n.n WHEN 1 THEN 285000 WHEN 2 THEN 640000 WHEN 3 THEN 172000 WHEN 4 THEN 1850000 ELSE 95000 END END,
       CASE n.n WHEN 1 THEN 'CLINICAL' WHEN 2 THEN 'CLINICAL' WHEN 3 THEN 'PHARMACY' WHEN 4 THEN 'ADMIN' ELSE 'FINANCE' END,
       CASE n.n WHEN 1 THEN 'OPD cash/UPI/card collection' WHEN 2 THEN 'IPD patient and insurer billing' WHEN 3 THEN 'Pharmacy purchase' WHEN 4 THEN 'Payroll disbursement' ELSE 'Depreciation charge' END
FROM _h h CROSS JOIN (VALUES (1),(2),(3),(4),(5)) AS n(n) CROSS JOIN (VALUES (1),(2)) AS l(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.ap_invoice (id, hospital_id, vendor_name, number, invoice_date, due_date, amount_qar, paid_qar, status, cost_centre, vendor_gstin, taxable_value_qar, tax_qar)
SELECT pg_temp.sq_id('apinv-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'Deccan Pharma Distributors' ELSE 'Sahyadri Medical Supplies Pvt Ltd' END,
       'AP-'||h.pfx||'-2026-'||lpad(n.n::text,4,'0'), CURRENT_DATE - 12*n.n, CURRENT_DATE + 18*n.n,
       CASE WHEN n.n=1 THEN 172000 ELSE 96000 END, CASE WHEN n.n=1 THEN 172000 ELSE 48000 END,
       CASE WHEN n.n=1 THEN 'PAID' ELSE 'PARTIAL' END, CASE WHEN n.n=1 THEN 'PHARMACY' ELSE 'OT' END,
       CASE WHEN n.n=1 THEN '27AABCD5678B1Z2' ELSE '27AAACS1234A1Z5' END,
       CASE WHEN n.n=1 THEN 152000 ELSE 85000 END, CASE WHEN n.n=1 THEN 20000 ELSE 11000 END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO finance.ap_payment (id, hospital_id, ap_invoice_id, amount_qar, paid_on, method)
SELECT pg_temp.sq_id('appay-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('apinv-'||h.hcode||'-'||n.n),
       CASE WHEN n.n=1 THEN 172000 ELSE 48000 END, CURRENT_DATE - 5*n.n, 'NEFT'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.fixed_asset (id, hospital_id, code, name, category, cost_qar, useful_life_months, acquired_on, accumulated_depreciation, status, cost_centre)
SELECT pg_temp.sq_id('assetfin-'||h.hcode||'-'||a.code), h.hid, a.code, a.name, a.cat, a.cost, a.life,
       CURRENT_DATE - 900, round(a.cost * 0.25, 0), 'active', a.cc
FROM _h h
CROSS JOIN (VALUES
 ('FA-CT-01','128-slice CT Scanner','imaging',18500000,120,'RAD'),
 ('FA-VENT-01','ICU Ventilators (4 units)','critical-care',6200000,96,'ICU'),
 ('FA-OT-01','Modular Operation Theatre','surgical',9800000,180,'OT'),
 ('FA-DIAL-01','Haemodialysis Machines (4 units)','dialysis',3200000,120,'CLINICAL'),
 ('FA-AMB-01','Advanced Life Support Ambulance','transport',2800000,96,'ADMIN')
) AS a(code,name,cat,cost,life,cc)
ON CONFLICT DO NOTHING;

INSERT INTO finance.depreciation_run (id, hospital_id, period, total_qar, posted_at, posted_by)
SELECT pg_temp.sq_id('deprun-'||h.hcode||'-'||to_char(CURRENT_DATE,'YYYY-MM')), h.hid, to_char(CURRENT_DATE,'YYYY-MM'),
       95000, now() - interval '2 days', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1)
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO finance.budget (id, hospital_id, account_code, period, amount_qar, cost_centre)
SELECT pg_temp.sq_id('budget-'||h.hcode||'-'||b.code||'-'||b.cc||'-'||to_char(CURRENT_DATE,'YYYY-MM')), h.hid, b.code, to_char(CURRENT_DATE,'YYYY-MM'), b.amt, b.cc
FROM _h h
CROSS JOIN (VALUES ('5000','ADMIN',2200000),('5100','PHARMACY',950000),('5200','ADMIN',380000),('4000','CLINICAL',6500000),('4300','RAD',900000)) AS b(code,cc,amt)
ON CONFLICT DO NOTHING;

INSERT INTO finance.tds_record (id, hospital_id, section, deductee_name, deductee_pan, deductee_type, gross_amount_qar, rate_pct, tds_amount_qar, period, status, challan_no, deposited_on, notes)
SELECT pg_temp.sq_id('tds-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN '194J' ELSE '194C' END,
       CASE WHEN n.n=1 THEN 'Dr Arjun Menon' ELSE 'Sahyadri Medical Supplies Pvt Ltd' END, CASE WHEN n.n=1 THEN 'ABCDE1234F' ELSE 'AAACS1234A' END,
       CASE WHEN n.n=1 THEN 'professional' ELSE 'contractor' END, CASE WHEN n.n=1 THEN 144000 ELSE 96000 END,
       CASE WHEN n.n=1 THEN 10 ELSE 2 END, CASE WHEN n.n=1 THEN 14400 ELSE 1920 END, to_char(CURRENT_DATE,'YYYY-MM'),
       CASE WHEN n.n=1 THEN 'DEPOSITED' ELSE 'PENDING' END, CASE WHEN n.n=1 THEN 'CHALAN-'||h.pfx||'-2026-01' ELSE NULL END,
       CASE WHEN n.n=1 THEN CURRENT_DATE - 5 ELSE NULL END, 'TDS deducted on professional/contractor payment'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.gst_return (id, hospital_id, period, status, taxable_value, cgst_qar, sgst_qar, igst_qar, total_tax_qar, payload, generated_at, filed_at, return_type)
SELECT pg_temp.sq_id('gstret-'||h.hcode||'-'||to_char(CURRENT_DATE,'YYYY-MM')), h.hid, to_char(CURRENT_DATE,'YYYY-MM'), 'FILED',
       2850000, 142500, 142500, 0, 285000, '{"gstr":"GSTR-3B","outward_taxable":2850000}'::jsonb, now() - interval '5 days', now() - interval '4 days', 'GSTR-3B'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO finance.period_close (id, hospital_id, period, status, operational_total, gl_total, variance_qar, trial_balance, closed_at, closed_by)
SELECT pg_temp.sq_id('periodclose-'||h.hcode||'-'||to_char(CURRENT_DATE - interval '1 month','YYYY-MM')), h.hid, to_char(CURRENT_DATE - interval '1 month','YYYY-MM'),
       'CLOSED', 8620000, 8620000, 0, '{"debit":8620000,"credit":8620000}'::jsonb, now() - interval '3 days',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1)
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO finance.accounting_adapter_config (id, hospital_id, provider, mode, endpoint_url, client_id, company_code, enabled, notes)
SELECT pg_temp.sq_id('acctadapter-'||h.hcode), h.hid, 'TALLY', 'SANDBOX', 'https://tally-sandbox.squamed.in/xml', 'sq-'||lower(h.pfx), 'SQ'||h.pfx, true, 'Tally accounting connector in sandbox mode'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO finance.accounting_export (id, hospital_id, provider, period, format, status, record_count, total_debit_qar, total_credit_qar, payload, generated_by, generated_at, exported_at, submission_mode, external_reference, response_payload)
SELECT pg_temp.sq_id('acctexport-'||h.hcode||'-'||n.n), h.hid, 'TALLY', to_char(CURRENT_DATE - (n.n-1) * interval '1 month','YYYY-MM'), 'XML', 'EXPORTED',
       180 + n.n*20, 8620000, 8620000, '{"vouchers":200}'::jsonb,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1), now() - interval '4 days', now() - interval '4 days',
       'SANDBOX', 'TALLY-'||h.pfx||'-'||n.n, '{"status":"accepted"}'::jsonb
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.statutory_submission (id, hospital_id, submission_type, reference_type, reference_id, period, mode, status, portal_reference, request_payload, response_payload, submitted_by, submitted_at)
SELECT pg_temp.sq_id('statsub-'||h.hcode||'-'||s.n), h.hid, s.stype, 'return', pg_temp.sq_id('gstret-'||h.hcode||'-'||to_char(CURRENT_DATE,'YYYY-MM')), to_char(CURRENT_DATE,'YYYY-MM'),
       'SANDBOX', 'SUBMITTED', s.stype||'-'||h.pfx||'-'||to_char(CURRENT_DATE,'YYYYMM'), '{"period":"current"}'::jsonb, '{"status":"filed"}'::jsonb,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1), now() - interval '4 days'
FROM _h h CROSS JOIN (VALUES (1,'GST'),(2,'TDS')) AS s(n,stype)
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.intercompany_transaction (id, group_id, from_hospital_id, to_hospital_id, amount, currency, description, status, counterparty_amount, counterparty_confirmed_at, counterparty_confirmed_by)
SELECT pg_temp.sq_id('interco-'||p.seq), (SELECT id FROM grp.hospital_group WHERE code='SQUAMED-IN'),
       (SELECT hid FROM _h WHERE hcode='KOCHI'), (SELECT hid FROM _h WHERE hcode='DEMO'), 185000, 'INR',
       'Inter-hospital teleradiology and shared service settlement', 'CONFIRMED', 185000, now() - interval '4 days',
       (SELECT user_id FROM _staff st WHERE st.hcode='DEMO' LIMIT 1)
FROM _pat p WHERE p.hcode='KOCHI' AND p.seq % 47 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO finance.fx_rate (id, base_currency, quote_currency, rate, as_of, source)
VALUES
 (pg_temp.sq_id('fx-USD-INR'), 'USD', 'INR', 83.45, CURRENT_DATE, 'RBI reference rate'),
 (pg_temp.sq_id('fx-EUR-INR'), 'EUR', 'INR', 90.12, CURRENT_DATE, 'RBI reference rate'),
 (pg_temp.sq_id('fx-GBP-INR'), 'GBP', 'INR', 105.30, CURRENT_DATE, 'RBI reference rate')
ON CONFLICT DO NOTHING;

INSERT INTO finance.fx_forward (id, hospital_id, counterparty, base_currency, quote_currency, notional, contracted_rate, maturity, status)
SELECT pg_temp.sq_id('fxforward-'||h.hcode), h.hid, 'HDFC Bank Treasury', 'USD', 'INR', 50000, 83.60, CURRENT_DATE + 90, 'ACTIVE'
FROM _h h
ON CONFLICT (id) DO NOTHING;

-- Billing depth: tax profile, cash handover, reconciliation, reminders, estimates, e-invoice, e-way bill, doctor payout payments
INSERT INTO billing.hospital_tax_profile (id, hospital_id, gstin, state_code, is_gst_registered, e_invoice_threshold_qar)
SELECT pg_temp.sq_id('taxprof-'||h.hcode), h.hid, h.gstin, CASE h.hcode WHEN 'DEMO' THEN '27' WHEN 'KOCHI' THEN '32' ELSE '07' END, true, 50000
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO billing.cashier_handover (id, hospital_id, cashup_id, from_cashier_id, to_cashier_id, cash_handed_qar, denominations, status, handed_at, acknowledged_at, note)
SELECT pg_temp.sq_id('cashhand-'||h.hcode), h.hid, pg_temp.sq_id('cashup-'||h.hcode||'-1'),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE 'Front Office%' LIMIT 1),
       COALESCE((SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1), (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)),
       17300, '{"2000":5,"500":8,"200":10,"100":20}'::jsonb, 'ACKNOWLEDGED', now() - interval '1 day', now() - interval '23 hours', 'Shift cash handover to finance'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.recon_statement (id, hospital_id, method, period_start, period_end, statement_total_qar, recorded_total_qar, variance_qar, status, resolution_note, resolved_at, resolved_by)
SELECT pg_temp.sq_id('recon-'||h.hcode||'-'||m.method), h.hid, m.method, now() - interval '7 days', now(), m.total, m.total - m.var, m.var,
       CASE WHEN m.var = 0 THEN 'MATCHED' ELSE 'VARIANCE' END, CASE WHEN m.var = 0 THEN NULL ELSE 'Settlement timing difference identified and resolved' END,
       CASE WHEN m.var = 0 THEN NULL ELSE now() - interval '1 day' END,
       CASE WHEN m.var = 0 THEN NULL ELSE (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Finance%' LIMIT 1) END
FROM _h h
CROSS JOIN (VALUES ('cash', 185000, 0), ('upi', 412000, 0), ('card', 268000, 1500)) AS m(method,total,var)
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.collection_reminder (id, hospital_id, patient_id, invoice_id, channel, status, due_date, amount_due_qar, message, sent_at, sent_by)
SELECT pg_temp.sq_id('reminder-'||i.id), i.hospital_id, i.patient_id, i.id,
       CASE (abs(hashtext(i.id::text))%4) WHEN 0 THEN 'SMS' WHEN 1 THEN 'WHATSAPP' WHEN 2 THEN 'CALL' ELSE 'EMAIL' END,
       CASE WHEN (abs(hashtext(i.id::text))%3)=0 THEN 'SENT' ELSE 'PENDING' END, (i.issued_at + interval '7 days')::date, i.amount_due_qar,
       'Gentle reminder for outstanding hospital bill '||i.invoice_number, CASE WHEN (abs(hashtext(i.id::text))%3)=0 THEN i.issued_at + interval '2 days' ELSE NULL END,
       i.created_by
FROM billing.invoice i
WHERE i.hospital_id IN (SELECT hid FROM _h) AND i.amount_due_qar > 0 AND i.invoice_number LIKE 'INV-IPD-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.credit_follow_up (id, hospital_id, patient_id, invoice_id, owner_id, status, promised_amount_qar, promised_date, next_follow_up_date, last_contact_at, notes)
SELECT pg_temp.sq_id('creditfu-'||i.id), i.hospital_id, i.patient_id, i.id, i.created_by,
       CASE (abs(hashtext(i.id::text))%4) WHEN 0 THEN 'PROMISED' WHEN 1 THEN 'CONTACTED' WHEN 2 THEN 'ESCALATED' ELSE 'OPEN' END,
       CASE WHEN (abs(hashtext(i.id::text))%4)=0 THEN round(i.amount_due_qar*0.5,0) ELSE NULL END, CASE WHEN (abs(hashtext(i.id::text))%4)=0 THEN (CURRENT_DATE + 7) ELSE NULL END,
       CURRENT_DATE + 2, now() - interval '1 day', 'Credit follow-up for outstanding inpatient bill'
FROM billing.invoice i
WHERE i.hospital_id IN (SELECT hid FROM _h) AND i.amount_due_qar > 0 AND i.invoice_number LIKE 'INV-IPD-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.estimate (id, hospital_id, patient_id, estimate_number, items_json, total_qar, status, expires_at)
SELECT pg_temp.sq_id('estimate-'||p.seq), p.hid, p.pid, 'EST-OPD-'||p.pfx||'-'||lpad(p.seq::text,4,'0'),
       '[{"item":"Consultation","amount":800},{"item":"Investigations","amount":2200}]', 3000,
       CASE WHEN p.seq%3=0 THEN 'open' ELSE 'converted' END, now() + interval '15 days'
FROM _pat p WHERE p.seq % 27 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.e_invoice_submission (id, hospital_id, invoice_id, mode, status, irn, ack_no, request_payload, response_payload, error_message, submitted_at)
SELECT pg_temp.sq_id('einvoice-'||i.id), i.hospital_id, i.id, 'SANDBOX',
       CASE WHEN (abs(hashtext(i.id::text))%9)=0 THEN 'FAILED' ELSE 'GENERATED' END,
       CASE WHEN (abs(hashtext(i.id::text))%9)=0 THEN NULL ELSE 'IRN-'||upper(substr(md5(i.id::text),1,24)) END,
       CASE WHEN (abs(hashtext(i.id::text))%9)=0 THEN NULL ELSE 'ACK-'||lpad((abs(hashtext(i.id::text))%900000+100000)::text,6,'0') END,
       jsonb_build_object('invoice', i.invoice_number, 'total', i.total_qar),
       jsonb_build_object('status', CASE WHEN (abs(hashtext(i.id::text))%9)=0 THEN 'failed' ELSE 'generated' END),
       CASE WHEN (abs(hashtext(i.id::text))%9)=0 THEN 'IRP timeout - retry scheduled' ELSE NULL END, i.issued_at + interval '1 hour'
FROM billing.invoice i
WHERE i.hospital_id IN (SELECT hid FROM _h) AND i.e_invoice_required AND i.invoice_number LIKE 'INV-IPD-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.eway_bill (id, hospital_id, invoice_id, eway_bill_no, transporter_name, transporter_gstin, vehicle_no, distance_km, supply_type, document_no, document_date, taxable_value_qar, total_value_qar, status, valid_until, payload, generated_at)
SELECT pg_temp.sq_id('eway-'||i.id), i.hospital_id, i.id, 'EWB-'||lpad((abs(hashtext(i.id::text))%900000000+100000000)::text,9,'0'),
       'Sahyadri Logistics', '27AAACS1234A1Z5', 'MH-12-CC-4512', 18, 'outward', i.invoice_number, i.issued_at::date, i.total_qar, i.total_qar,
       'GENERATED', i.issued_at + interval '2 days', jsonb_build_object('invoice', i.invoice_number), i.issued_at + interval '2 hours'
FROM billing.invoice i
WHERE i.hospital_id IN (SELECT hid FROM _h) AND i.total_qar >= 50000 AND i.invoice_number LIKE 'INV-IPD-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.doctor_payout_payment (id, hospital_id, payout_id, amount_qar, method, reference, paid_on, note, paid_by)
SELECT pg_temp.sq_id('docpayoutpay-'||dp.id), dp.hospital_id, dp.id, dp.net_payout_qar, 'NEFT', 'NEFT-'||substr(md5(dp.id::text),1,12),
       CURRENT_DATE - 2, 'Consultant payout settled', dp.approved_by
FROM billing.doctor_payout dp
WHERE dp.status='PAID' AND dp.note='Consultant share for admission'
ON CONFLICT DO NOTHING;

-- ---------- Notifications, campaigns/feedback, patient portal, tasks, workflow, communication, kiosk ----------
INSERT INTO notifications.provider_config (id, hospital_id, channel, provider, enabled, config, failover_provider, failover_config)
SELECT pg_temp.sq_id('notifprov-'||h.hcode||'-'||p.ch), h.hid, p.ch, p.prov, true, p.cfg::jsonb, p.fail, '{}'::jsonb
FROM _h h
CROSS JOIN (VALUES
 ('SMS','MSG91','{"senderId":"SQAMED","route":"transactional"}','AWS SNS'),
 ('WHATSAPP','GUPSHUP','{"source":"919820010800","templateNamespace":"squamed"}','TWILIO'),
 ('EMAIL','AMAZON_SES','{"from":"care@squamed.in","region":"ap-south-1"}','SENDGRID'),
 ('PUSH','FIREBASE_FCM','{"projectId":"squamed-india"}','WEB_PUSH')
) AS p(ch,prov,cfg,fail)
ON CONFLICT DO NOTHING;

INSERT INTO notifications.template (id, hospital_id, code, name, subject, body, enabled)
SELECT pg_temp.sq_id('notiftmpl-'||h.hcode||'-'||t.code), h.hid, t.code, t.name, t.subject, t.body, true
FROM _h h
CROSS JOIN (VALUES
 ('APPT-REMINDER','Appointment Reminder','Reminder: {{patientName}} appointment on {{date}}','Dear {{patientName}}, your appointment with {{doctorName}} at {{hospitalName}} is scheduled on {{date}} at {{time}}. Reply CANCEL to reschedule.'),
 ('LAB-REPORT-READY','Lab Report Ready','Your lab report is ready','Dear {{patientName}}, your laboratory report {{orderNo}} is ready. View or download it from the Squamed patient portal.'),
 ('BILL-PAYMENT-LINK','Bill Payment Link','Outstanding hospital bill {{invoiceNo}}','Dear {{patientName}}, your outstanding bill {{invoiceNo}} for INR {{amount}} is due. Pay securely via the patient portal.'),
 ('DISCHARGE-SUMMARY','Discharge Summary','Discharge summary for your admission','Dear {{patientName}}, your discharge summary and follow-up instructions are available in the patient portal.')
) AS t(code,name,subject,body)
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _nreq AS
SELECT p.*, n.n, pg_temp.sq_id('nreq-'||p.seq||'-'||n.n) AS req_id
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE p.seq % 7 = 0;

INSERT INTO notifications.notification_request (id, hospital_id, patient_id, recipient_address, channel, type, title, body, status, provider_ref, requested_by, template_code, provider, attempt_count, max_attempts, last_attempt_at, payload, delivered_at, receipt_status)
SELECT r.req_id, r.hid, r.pid, r.phone, CASE r.n WHEN 1 THEN 'SMS' ELSE 'WHATSAPP' END,
       CASE r.seq%4 WHEN 0 THEN 'appointment_reminder' WHEN 1 THEN 'report_ready' WHEN 2 THEN 'payment_link' ELSE 'discharge_summary' END,
       CASE r.seq%4 WHEN 0 THEN 'Appointment Reminder' WHEN 1 THEN 'Lab Report Ready' WHEN 2 THEN 'Bill Payment Link' ELSE 'Discharge Summary' END,
       'Dear '||r.name||', this is a message from Squamed Hospitals regarding your '||CASE r.seq%4 WHEN 0 THEN 'upcoming appointment' WHEN 1 THEN 'laboratory report' WHEN 2 THEN 'outstanding bill' ELSE 'discharge summary' END||'.',
       CASE WHEN r.seq%11=0 THEN 'FAILED' WHEN r.seq%3=0 THEN 'SENT' ELSE 'DELIVERED' END,
       'PRV-'||r.pfx||'-'||lpad(r.seq::text,4,'0')||'-'||r.n,
       (SELECT user_id FROM _staff st WHERE st.hcode=r.hcode LIMIT 1),
       CASE r.seq%4 WHEN 0 THEN 'APPT-REMINDER' WHEN 1 THEN 'LAB-REPORT-READY' WHEN 2 THEN 'BILL-PAYMENT-LINK' ELSE 'DISCHARGE-SUMMARY' END,
       CASE r.n WHEN 1 THEN 'MSG91' ELSE 'GUPSHUP' END, 1, 3, now() - interval '1 day',
       '{"patientId":"'||r.pid||'"}', CASE WHEN r.seq%11=0 THEN NULL ELSE now() - interval '1 day' + interval '2 minutes' END,
       CASE WHEN r.seq%11=0 THEN 'FAILED' WHEN r.seq%3=0 THEN 'SENT' ELSE 'DELIVERED' END
FROM _nreq r
ON CONFLICT (id) DO NOTHING;

INSERT INTO notifications.delivery_receipt (id, hospital_id, request_id, provider, provider_ref, status, detail, received_at)
SELECT pg_temp.sq_id('nreceipt-'||r.seq||'-'||r.n), r.hid, r.req_id, CASE r.n WHEN 1 THEN 'MSG91' ELSE 'GUPSHUP' END,
       'PRV-'||r.pfx||'-'||lpad(r.seq::text,4,'0')||'-'||r.n,
       CASE WHEN r.seq%11=0 THEN 'FAILED' WHEN r.seq%2=0 THEN 'READ' ELSE 'DELIVERED' END,
       CASE WHEN r.seq%11=0 THEN 'Invalid mobile number' ELSE 'Delivery receipt from provider' END,
       now() - interval '1 day' + interval '3 minutes'
FROM _nreq r
ON CONFLICT (id) DO NOTHING;

INSERT INTO notifications.notification (id, hospital_id, recipient_id, channel, type, title, body, payload, read_at, delivered_at)
SELECT pg_temp.sq_id('notif-'||s.hcode||'-'||s.emp_id||'-'||n.n), s.hid, s.user_id, 'in_app',
       CASE n.n WHEN 1 THEN 'task_assigned' ELSE 'shift_roster' END,
       CASE n.n WHEN 1 THEN 'New task assigned' ELSE 'Weekly roster published' END,
       CASE n.n WHEN 1 THEN 'Please review the assigned clinical task in your worklist.' ELSE 'Your duty roster for this week has been published.' END,
       '{"screen":"worklist"}', CASE WHEN abs(hashtext(s.emp_id::text))%2=0 THEN now() - interval '2 hours' ELSE NULL END, now() - interval '1 day'
FROM _staff s CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO notifications.preference (id, hospital_id, patient_id, category, channel, enabled, quiet_start_hour, quiet_end_hour)
SELECT pg_temp.sq_id('notifpref-'||p.seq||'-'||c.cat||'-'||c.ch), p.hid, p.pid, c.cat, c.ch, NOT (c.ch='EMAIL' AND p.seq%3=0), 22, 7
FROM _pat p
CROSS JOIN (VALUES ('appointments','SMS'),('appointments','WHATSAPP'),('reports','EMAIL'),('billing','SMS')) AS c(cat,ch)
WHERE p.seq % 5 = 0
ON CONFLICT DO NOTHING;

-- CX: campaigns, feedback, interactions, omnichannel, IVR, international desk
INSERT INTO cx.campaign (id, hospital_id, name, goal, channel, template_code, days_ahead, status, sent_count, failed_count, last_run_at)
SELECT pg_temp.sq_id('campaign-'||h.hcode||'-'||c.n), h.hid, c.name, c.goal, c.ch, c.tmpl, c.days, 'completed', c.sent, c.fail, now() - interval '2 days'
FROM _h h
CROSS JOIN (VALUES
 (1,'Annual health check-up camp','Preventive health package awareness','WHATSAPP','APPT-REMINDER',7,420,12),
 (2,'Diabetes follow-up reminder','HbA1c review and diet counselling','SMS','APPT-REMINDER',3,185,4)
) AS c(n,name,goal,ch,tmpl,days,sent,fail)
ON CONFLICT (id) DO NOTHING;

INSERT INTO cx.contact_interaction (id, hospital_id, patient_id, channel, direction, subject, agent_id, status, resolution, ai_suggested_reply, closed_at, caller_number, queue_name, wait_seconds, talk_seconds, disposition, follow_up_at, recording_ref)
SELECT pg_temp.sq_id('cxc-'||p.seq||'-'||n.n), p.hid, p.pid, CASE n.n WHEN 1 THEN 'call' WHEN 2 THEN 'whatsapp' ELSE 'email' END,
       CASE WHEN p.seq%2=0 THEN 'inbound' ELSE 'outbound' END,
       CASE n.n WHEN 1 THEN 'Appointment rescheduling request' WHEN 2 THEN 'Report enquiry' ELSE 'Insurance preauth query' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE 'Front Office%' LIMIT 1),
       CASE WHEN p.seq%3=0 THEN 'open' ELSE 'closed' END,
       CASE WHEN p.seq%3=0 THEN NULL ELSE 'Resolved and patient informed' END,
       'Suggested reply drafted from knowledge base', CASE WHEN p.seq%3=0 THEN NULL ELSE now() - interval '1 day' END,
       p.phone, CASE n.n WHEN 1 THEN 'Appointments' WHEN 2 THEN 'Reports' ELSE 'Insurance Desk' END,
       20 + p.seq%40, 90 + p.seq%120, 'resolved', CURRENT_DATE + 2, 'REC-'||p.pfx||'-'||p.seq||'-'||n.n
FROM _pat p CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
WHERE p.seq % 19 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO cx.feedback (id, hospital_id, patient_id, score, category, comment, status, resolution, resolved_at)
SELECT pg_temp.sq_id('feedback-'||p.seq), p.hid, p.pid, 1 + (p.seq % 5),
       CASE p.seq%4 WHEN 0 THEN 'OPD experience' WHEN 1 THEN 'Nursing care' WHEN 2 THEN 'Billing' ELSE 'Pharmacy' END,
       CASE WHEN p.seq%5=0 THEN 'Long waiting time at billing counter' WHEN p.seq%5=1 THEN 'Doctors and nurses were very supportive' WHEN p.seq%5=2 THEN 'Clean and well maintained facility' WHEN p.seq%5=3 THEN 'Pharmacy dispensing was quick' ELSE 'Need better signages near lifts' END,
       CASE WHEN p.seq%3=0 THEN 'new' ELSE 'resolved' END,
       CASE WHEN p.seq%3=0 THEN NULL ELSE 'Feedback acknowledged and corrective action taken' END,
       CASE WHEN p.seq%3=0 THEN NULL ELSE now() - interval '1 day' END
FROM _pat p WHERE p.seq % 6 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO cx.omnichannel_message (id, hospital_id, patient_id, channel, direction, thread_key, from_address, to_address, subject, body, status, provider, provider_ref, agent_id)
SELECT pg_temp.sq_id('omni-'||p.seq||'-'||n.n), p.hid, p.pid, CASE n.n WHEN 1 THEN 'WHATSAPP' WHEN 2 THEN 'EMAIL' ELSE 'SMS' END,
       CASE WHEN n.n=1 THEN 'inbound' ELSE 'outbound' END, 'THREAD-'||p.pfx||'-'||p.seq,
       CASE WHEN n.n=1 THEN p.phone ELSE 'care@squamed.in' END, CASE WHEN n.n=1 THEN 'care@squamed.in' ELSE p.phone END,
       CASE n.n WHEN 1 THEN 'Appointment query' WHEN 2 THEN 'Lab report copy' ELSE 'Follow-up reminder' END,
       'Patient communication message captured from omnichannel inbox', 'delivered', 'GUPSHUP', 'OMNI-'||p.pfx||'-'||p.seq||'-'||n.n,
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode AND st.designation LIKE 'Front Office%' LIMIT 1)
FROM _pat p CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
WHERE p.seq % 23 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO cx.ivr_flow (id, hospital_id, name, description, greeting, menu, after_hours_message, enabled)
SELECT pg_temp.sq_id('ivr-'||h.hcode), h.hid, 'Main Hospital IVR', 'Primary inbound IVR menu for appointments, reports and emergency',
       'Welcome to Squamed Hospitals. For emergency press 1. For appointments press 2. For reports press 3. For billing press 4.',
       '{"1":"Emergency","2":"Appointments","3":"Reports","4":"Billing","0":"Operator"}'::jsonb,
       'Our OPD is currently closed. For emergencies please press 1 or visit the Emergency Department.', true
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO cx.intl_case (id, hospital_id, patient_id, country, language, interpreter_needed, coordinator_id, status, notes, closed_at, visa_support_needed, visa_status, translator_language, translator_assigned, translator_contact, airport_pickup_required, package_estimate_needed, package_estimate_inr, records_requested, records_status)
SELECT pg_temp.sq_id('intlcase-'||h.hcode), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq DESC LIMIT 1),
       CASE WHEN h.hcode='DELHI' THEN 'United Arab Emirates' WHEN h.hcode='KOCHI' THEN 'United Kingdom' ELSE 'United States' END,
       'English', false, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), 'open', 'International patient enquiry for elective procedure',
       NULL, true, 'applied', 'Arabic', 'Not required', NULL, true, true, 185000, 'Passport, visa and previous medical records', 'received'
FROM _h h
ON CONFLICT (id) DO NOTHING;

-- Patient portal accounts, caregiver access, loyalty, reminders, service requests
CREATE TEMP TABLE _puser AS
SELECT p.*, pg_temp.sq_id('puser-'||p.seq) AS user_id, 'patient.'||lower(p.pfx)||p.seq||'@example.in' AS email
FROM _pat p WHERE p.seq IN (6, 12, 18, 126, 132, 162);

INSERT INTO identity.user (id, email, phone, password_hash, status, mfa_enabled, failed_login_attempts, auth_provider)
SELECT u.user_id, u.email, u.phone, crypt('Demo@12345', gen_salt('bf', 10)), 'active', false, 0, 'LOCAL'
FROM _puser u
ON CONFLICT (email) DO NOTHING;

INSERT INTO identity.user_profile (id, user_id, first_name, last_name, display_name, language_preference, timezone, theme_preference)
SELECT pg_temp.sq_id('puserprof-'||u.seq), u.user_id, u.first_name, u.last_name, u.name, CASE u.lang WHEN 'Marathi' THEN 'mr' WHEN 'Malayalam' THEN 'ml' ELSE 'hi' END, 'Asia/Kolkata', 'patient'
FROM _puser u
WHERE NOT EXISTS (SELECT 1 FROM identity.user_profile p WHERE p.user_id=u.user_id);

INSERT INTO identity.user_role (id, user_id, role_id, hospital_id)
SELECT pg_temp.sq_id('puserrole-'||u.seq), u.user_id, r.id, u.hid
FROM _puser u JOIN identity.role r ON r.name='PATIENT'
ON CONFLICT (id) DO NOTHING;

INSERT INTO portal.patient_account (id, user_id, patient_id, hospital_id, abha_number, abha_address, status)
SELECT pg_temp.sq_id('paccount-'||u.seq), u.user_id, u.pid, u.hid, u.abha, lower(replace(u.name,' ','.'))||'@abdm', 'active'
FROM _puser u
ON CONFLICT DO NOTHING;

INSERT INTO portal.caregiver_access (id, hospital_id, patient_id, name, relation, phone, email, access_level, status, invite_code, invited_at, accepted_at)
SELECT pg_temp.sq_id('caregiver-'||u.seq), u.hid, u.pid, COALESCE(u.spouse_name, u.emergency_contact_name), CASE WHEN u.spouse_name IS NOT NULL THEN 'spouse' ELSE 'parent' END,
       u.emergency_contact_phone, 'caregiver'||u.seq||'@example.in', 'view_reports', 'accepted', 'INV-'||u.pfx||'-'||lpad(u.seq::text,4,'0'),
       now() - interval '10 days', now() - interval '9 days'
FROM _puser u
ON CONFLICT DO NOTHING;

INSERT INTO portal.loyalty_account (id, hospital_id, patient_id, points, tier)
SELECT pg_temp.sq_id('loyalty-'||p.seq), p.hid, p.pid, 100 + (p.seq*7)%900, CASE WHEN p.seq%5=0 THEN 'platinum' WHEN p.seq%3=0 THEN 'gold' ELSE 'silver' END
FROM _pat p WHERE p.seq % 8 = 0
ON CONFLICT DO NOTHING;

INSERT INTO portal.loyalty_ledger (id, hospital_id, patient_id, points, reason, reference_type, reference_id)
SELECT pg_temp.sq_id('loyaltyled-'||p.seq||'-'||n.n), p.hid, p.pid, CASE n.n WHEN 1 THEN 50 ELSE -20 END,
       CASE n.n WHEN 1 THEN 'OPD visit points' ELSE 'Points redeemed for pharmacy discount' END, 'invoice', NULL
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE p.seq % 8 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO portal.reminder (id, hospital_id, patient_id, title, remind_at, channel, category, status, source)
SELECT pg_temp.sq_id('portrem-'||p.seq||'-'||n.n), p.hid, p.pid,
       CASE n.n WHEN 1 THEN 'Upcoming follow-up appointment' ELSE 'Take prescribed medicines' END,
       now() + ((n.n*2) || ' days')::interval, CASE WHEN n.n=1 THEN 'push' ELSE 'sms' END,
       CASE WHEN n.n=1 THEN 'appointment' ELSE 'medication' END, CASE WHEN p.seq%3=0 THEN 'pending' ELSE 'sent' END, 'care_plan'
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE p.seq % 9 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO portal.service_request (id, hospital_id, patient_id, request_type, reference_id, details, status)
SELECT pg_temp.sq_id('portreq-'||p.seq), p.hid, p.pid,
       CASE p.seq%4 WHEN 0 THEN 'medical_records' WHEN 1 THEN 'ambulance' WHEN 2 THEN 'home_collection' ELSE 'dietary' END,
       NULL, 'Patient requested service through portal', CASE WHEN p.seq%3=0 THEN 'pending' ELSE 'completed' END
FROM _pat p WHERE p.seq % 25 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO portal.teleconsult_request (id, hospital_id, patient_id, preferred_at, mode, reason, status, notes)
SELECT pg_temp.sq_id('telecreq-'||p.seq), p.hid, p.pid, now() + ((p.seq%5 + 1) || ' days')::interval, 'video',
       'Follow-up consultation for chronic condition review', CASE WHEN p.seq%3=0 THEN 'pending' ELSE 'scheduled' END, 'Patient requested teleconsultation slot'
FROM _pat p WHERE p.seq % 31 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO portal.push_subscription (id, user_id, endpoint, p256dh, auth, platform, device_name, last_seen_at, active, user_agent, failure_count)
SELECT pg_temp.sq_id('pushsub-'||u.seq), u.user_id, 'https://push.squamed.in/sub/'||u.pfx||'/'||u.seq,
       'BOr'||substr(md5(u.email||'p256'),1,30), substr(md5(u.email||'auth'),1,16), 'web', 'Chrome on Android', now() - interval '2 hours', true, 'Mozilla/5.0', 0
FROM _puser u
ON CONFLICT DO NOTHING;

-- Tasks, workflow, communication, kiosk
INSERT INTO tasks.task (id, hospital_id, title, description, assignee_id, assigner_id, status, priority, due_at, related_type, related_id, completed_at)
SELECT pg_temp.sq_id('task-'||h.hcode||'-'||t.n), h.hid, t.title, t.descr,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY st.emp_id OFFSET (t.n-1) LIMIT 1),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY st.emp_id DESC LIMIT 1),
       CASE WHEN t.n=4 THEN 'OPEN' ELSE 'COMPLETED' END, CASE WHEN t.n=1 THEN 'HIGH' WHEN t.n=2 THEN 'MEDIUM' ELSE 'LOW' END,
       now() + ((t.n) || ' days')::interval, CASE WHEN t.n=1 THEN 'patient' ELSE 'incident' END,
       CASE WHEN t.n=1 THEN (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1) ELSE pg_temp.sq_id('incident-'||h.hcode||'-1') END,
       CASE WHEN t.n=4 THEN NULL ELSE now() - interval '1 day' END
FROM _h h
CROSS JOIN (VALUES
 (1,'Review critical lab result','Contact patient and document critical result acknowledgement'),
 (2,'Complete discharge summary','Finalise discharge summary and medications'),
 (3,'Close QMS CAPA action','Upload evidence of corrective action completion'),
 (4,'Verify pharmacy near-expiry stock','Complete near-expiry stock return or redistribution')
) AS t(n,title,descr)
ON CONFLICT (id) DO NOTHING;

INSERT INTO tasks.task_link (id, hospital_id, task_id, subject_type, subject_id)
SELECT pg_temp.sq_id('tasklink-'||h.hcode||'-'||t.n), h.hid, pg_temp.sq_id('task-'||h.hcode||'-'||t.n),
       CASE WHEN t.n=1 THEN 'patient' ELSE 'incident' END,
       CASE WHEN t.n=1 THEN (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1) ELSE pg_temp.sq_id('incident-'||h.hcode||'-1') END
FROM _h h CROSS JOIN (VALUES (1),(2),(3),(4)) AS t(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO workflow.workflow_definition (id, hospital_id, code, name, description, trigger_type, definition_json, status, version)
VALUES
 (pg_temp.sq_id('wfdef-admission'), NULL, 'ADMISSION_APPROVAL', 'Inpatient Admission Approval', 'Approval workflow for planned admissions and package authorization', 'admission.created', '{"steps":[{"key":"cmo_review","type":"approval"},{"key":"billing_confirm","type":"task"}]}', 'active', 1),
 (pg_temp.sq_id('wfdef-credit'), NULL, 'CREDIT_APPROVAL', 'Corporate Credit Approval', 'Approval workflow for credit patients and credit limit enhancement', 'credit.requested', '{"steps":[{"key":"finance_review","type":"approval"}]}', 'active', 1)
ON CONFLICT DO NOTHING;

INSERT INTO workflow.workflow_instance (id, hospital_id, definition_id, definition_code, status, trigger_payload, current_step_key, started_at, ended_at)
SELECT pg_temp.sq_id('wfinst-'||h.hcode||'-'||n.n), h.hid,
       pg_temp.sq_id(CASE WHEN n.n=1 THEN 'wfdef-admission' ELSE 'wfdef-credit' END), CASE WHEN n.n=1 THEN 'ADMISSION_APPROVAL' ELSE 'CREDIT_APPROVAL' END,
       CASE WHEN n.n=1 THEN 'completed' ELSE 'running' END, '{"trigger":"seed"}', CASE WHEN n.n=1 THEN 'billing_confirm' ELSE 'finance_review' END,
       now() - interval '2 days', CASE WHEN n.n=1 THEN now() - interval '1 day' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO workflow.workflow_step_instance (id, instance_id, step_key, step_type, status, step_config, result, sequence_order, started_at, ended_at)
SELECT pg_temp.sq_id('wfstep-'||h.hcode||'-'||n.n||'-'||s.n), pg_temp.sq_id('wfinst-'||h.hcode||'-'||n.n), s.skey, s.stype,
       CASE WHEN n.n=1 THEN 'completed' ELSE 'running' END, '{}', '{"approved":true}', s.n,
       now() - interval '2 days' + ((s.n-1) || ' hours')::interval,
       CASE WHEN n.n=1 THEN now() - interval '1 day' + ((s.n-1) || ' hours')::interval ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1,'cmo_review','approval'),(2,'billing_confirm','task')) AS s(n,skey,stype)
WHERE n.n=1 OR s.n=1
ON CONFLICT (id) DO NOTHING;

INSERT INTO workflow.workflow_approval (id, step_instance_id, approver_id, status, comments, decided_by, decided_at)
SELECT pg_temp.sq_id('wfapp-'||h.hcode||'-1'), pg_temp.sq_id('wfstep-'||h.hcode||'-1-1'),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), 'approved', 'Approved after clinical and financial review',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '1 day'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO communication.channel (id, hospital_id, name, type, description, owner_id, patient_id, is_archived)
SELECT pg_temp.sq_id('channel-'||h.hcode||'-'||c.n), h.hid,
       CASE c.n WHEN 1 THEN 'Ward Coordination' ELSE 'Patient Care - '||h.city END,
       CASE c.n WHEN 1 THEN 'department' ELSE 'patient_care' END, 'Clinical coordination channel',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       CASE WHEN c.n=2 THEN (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1) ELSE NULL END, false
FROM _h h CROSS JOIN (VALUES (1),(2)) AS c(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO communication.channel_member (id, channel_id, user_id, role, last_read_at, notifications_enabled)
SELECT pg_temp.sq_id('chmember-'||h.hcode||'-'||c.n||'-'||s.n), pg_temp.sq_id('channel-'||h.hcode||'-'||c.n),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY st.emp_id OFFSET (s.n-1) LIMIT 1), CASE WHEN s.n=1 THEN 'owner' ELSE 'member' END,
       now() - interval '1 hour', true
FROM _h h CROSS JOIN (VALUES (1),(2)) AS c(n) CROSS JOIN (VALUES (1),(2)) AS s(n)
ON CONFLICT DO NOTHING;

INSERT INTO communication.message (id, channel_id, sender_id, body, message_type, attachment_count)
SELECT pg_temp.sq_id('chmsg-'||h.hcode||'-'||c.n||'-'||m.n), pg_temp.sq_id('channel-'||h.hcode||'-'||c.n),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY st.emp_id OFFSET (m.n-1) LIMIT 1),
       CASE m.n WHEN 1 THEN 'Shift handover completed for all patients.' WHEN 2 THEN 'Critical lab report reviewed and informed to consultant.' ELSE 'Discharge summary signed and shared with patient.' END,
       'text', CASE WHEN m.n=1 THEN 1 ELSE 0 END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS c(n) CROSS JOIN (VALUES (1),(2),(3)) AS m(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO communication.message_attachment (id, message_id, file_name, content_type, size_bytes, storage_object_key)
SELECT pg_temp.sq_id('chattach-'||h.hcode||'-'||c.n), pg_temp.sq_id('chmsg-'||h.hcode||'-'||c.n||'-1'),
       'handover-sheet.pdf', 'application/pdf', 24500, 'comm/'||h.pfx||'/handover-'||c.n||'.pdf'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS c(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO communication.message_read (id, message_id, user_id, read_at)
SELECT pg_temp.sq_id('chread-'||h.hcode||'-'||c.n||'-'||m.n), pg_temp.sq_id('chmsg-'||h.hcode||'-'||c.n||'-'||m.n),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY st.emp_id LIMIT 1), now() - interval '30 minutes'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS c(n) CROSS JOIN (VALUES (1),(2)) AS m(n)
ON CONFLICT DO NOTHING;

INSERT INTO kiosk.campus (id, hospital_id, code, name)
SELECT pg_temp.sq_id('kioskcampus-'||h.hcode), h.hid, 'MAIN', CASE h.hcode WHEN 'DEMO' THEN 'Pune Main Campus' WHEN 'KOCHI' THEN 'Kochi Campus' ELSE 'Delhi Campus' END
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO kiosk.map_node (id, hospital_id, campus_id, code, name, node_type, floor, x, y)
SELECT pg_temp.sq_id('kiosknode-'||h.hcode||'-'||n.code), h.hid, pg_temp.sq_id('kioskcampus-'||h.hcode), n.code, n.name, n.ntype, n.flr, n.x, n.y
FROM _h h
CROSS JOIN (VALUES
 ('ENTRANCE','Main Entrance','entrance','G',0,0),('RECEPTION','Reception','reception','G',5,0),
 ('LAB','Laboratory','lab','1',10,5),('PHARMACY','Pharmacy','pharmacy','G',5,8)
) AS n(code,name,ntype,flr,x,y)
ON CONFLICT DO NOTHING;

INSERT INTO kiosk.map_edge (id, hospital_id, campus_id, from_node_id, to_node_id, distance_m, accessible, bidirectional)
SELECT pg_temp.sq_id('kioskedge-'||h.hcode||'-'||e.n), h.hid, pg_temp.sq_id('kioskcampus-'||h.hcode),
       pg_temp.sq_id('kiosknode-'||h.hcode||'-'||e.f), pg_temp.sq_id('kiosknode-'||h.hcode||'-'||e.t), e.dist, true, true
FROM _h h
CROSS JOIN (VALUES (1,'ENTRANCE','RECEPTION',30),(2,'RECEPTION','PHARMACY',25),(3,'RECEPTION','LAB',45)) AS e(n,f,t,dist)
ON CONFLICT DO NOTHING;

INSERT INTO kiosk.payment_receipt (id, hospital_id, patient_id, invoice_id, payment_id, amount_qar, method, receipt_number)
SELECT pg_temp.sq_id('kioskpay-'||p.id), inv.hospital_id, p.patient_id, p.invoice_id, p.id, p.amount_qar, p.method, 'KPR-'||substr(md5(p.id::text),1,10)
FROM billing.payment p JOIN billing.invoice inv ON inv.id=p.invoice_id
WHERE inv.hospital_id IN (SELECT hid FROM _h) AND p.amount_qar > 0
  AND p.id IN (SELECT p2.id FROM billing.payment p2 JOIN billing.invoice inv2 ON inv2.id=p2.invoice_id WHERE inv2.hospital_id IN (SELECT hid FROM _h) ORDER BY p2.received_at DESC LIMIT 9)
ON CONFLICT DO NOTHING;

INSERT INTO kiosk.report_collection (id, hospital_id, patient_id, report_type, report_id, receipt_number, collected_at)
SELECT pg_temp.sq_id('kioskrep-'||lr.id), lr.hospital_id, lo.patient_id, 'LAB', lr.id, 'KRC-'||substr(md5(lr.id::text),1,10), lr.published_at
FROM laboratory.lab_report lr JOIN laboratory.lab_order lo ON lo.id=lr.lab_order_id
WHERE lr.hospital_id IN (SELECT hid FROM _h)
  AND lr.id IN (SELECT id FROM laboratory.lab_report WHERE hospital_id IN (SELECT hid FROM _h) ORDER BY published_at DESC LIMIT 6)
ON CONFLICT DO NOTHING;

-- ---------- AI outputs/evals/governance, onboarding, data platform, BI, platform ops, integrations, ecosystem ----------
INSERT INTO ai.gateway_policy (id, hospital_id, capability, enabled, daily_token_cap)
SELECT pg_temp.sq_id('aipolicy-'||h.hcode||'-'||c.cap), h.hid, c.cap, true, c.cap_tok
FROM _h h
CROSS JOIN (VALUES ('scribe', 500000),('discharge_summary', 400000),('coding', 250000)) AS c(cap,cap_tok)
ON CONFLICT DO NOTHING;

INSERT INTO ai.cost_budget (id, hospital_id, capability, daily_cost_cap_usd, monthly_cost_cap_usd)
SELECT pg_temp.sq_id('aicost-'||h.hcode||'-'||c.cap), h.hid, c.cap, 25, 600
FROM _h h CROSS JOIN (VALUES ('scribe'),('discharge_summary'),('coding')) AS c(cap)
ON CONFLICT DO NOTHING;

INSERT INTO ai.kill_switch (id, hospital_id, engaged, reason)
SELECT pg_temp.sq_id('aikill-'||h.hcode), h.hid, false, NULL FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO ai.model_config (id, hospital_id, name, provider, model_name, base_url, api_key, temperature, max_tokens, enabled, is_default, cost_per_1k_tokens)
SELECT pg_temp.sq_id('aimodel-'||h.hcode), h.hid, 'Squamed Clinical LLM (India)', 'AZURE_OPENAI', 'squamed-clinical-llm-v2', 'https://ai.squamed.in/v1', 'secret-ref/ai/'||lower(h.pfx), 0.2, 2048, true, true, 0.0004
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.model_card (id, hospital_id, model_key, name, provider, model_version, purpose, risk_class, validation_status, bias_assessment, explainability_method, eval_score, approved_by, approved_at, metadata)
SELECT pg_temp.sq_id('aimcard-'||h.hcode||'-'||m.mkey), h.hid, m.mkey, m.name, 'Squamed AI', m.ver, m.purpose, m.risk, 'validated',
       'Evaluated across Hindi, Marathi, Malayalam and English datasets; no significant subgroup disparity', 'Citation-backed output with confidence score', m.score,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '20 days', '{"modelFamily":"clinical-llm"}'
FROM _h h
CROSS JOIN (VALUES
 ('scribe-asr-india','Indian-accented Clinical Scribe','v2.1','Ambient OPD consultation transcription and note drafting','medium',0.93),
 ('discharge-summary-india','Discharge Summary Generator','v1.4','Draft discharge summary from inpatient record','medium',0.91)
) AS m(mkey,name,ver,purpose,risk,score)
ON CONFLICT DO NOTHING;

INSERT INTO ai.clinical_validation (id, hospital_id, model_key, model_version, device_class, cdsco_registration_no, intended_use, validation_summary, status, reviewer_notes, approved_by, approved_at)
SELECT pg_temp.sq_id('aicv-'||h.hcode), h.hid, 'discharge-summary-india', 'v1.4', 'Class B', 'CDSCO-MD-'||h.pfx||'-2026-01',
       'Clinical documentation support with mandatory clinician review', 'Validated on 120 retrospective discharge summaries with clinician adjudication', 'approved',
       'Approved for clinical documentation support only; not for standalone diagnosis', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '15 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.validation_run (id, hospital_id, model_key, model_version, validation_type, protocol_ref, dataset_ref, cases_total, cases_passed, sensitivity, specificity, ppv, npv, auc, verdict, cdsco_class, cdsco_registration_no, evidence_json, status, notes, run_by, run_at)
SELECT pg_temp.sq_id('aival-'||h.hcode), h.hid, 'discharge-summary-india', 'v1.4', 'retrospective', 'PROTO-DS-2026-01', 'IN-DISCHARGE-GOLD-v1',
       120, 112, 0.93, 0.95, 0.92, 0.96, 0.94, 'PASS', 'Class B', 'CDSCO-MD-'||h.pfx||'-2026-01', '{"passed":112,"total":120}', 'completed',
       'Validation completed with clinician adjudication', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '18 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.model_evaluation (id, hospital_id, model_key, model_version, evaluation_type, dataset_name, dataset_size, metrics_json, subgroup_json, fairness_score, verdict, notes, evaluated_by, evaluated_at)
SELECT pg_temp.sq_id('aievalmodel-'||h.hcode), h.hid, 'scribe-asr-india', 'v2.1', 'clinical_accuracy', 'IN-OPD-SCRIBE-GOLD', 150,
       '{"wer":0.08,"clinical_fact_recall":0.94}', '{"marathi":0.92,"hindi":0.93,"malayalam":0.91,"english":0.95}', 0.93, 'PASS',
       'Subgroup performance within acceptable range', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '12 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _evalds AS
SELECT h.hcode, h.hid, pg_temp.sq_id('evalds-'||h.hcode) AS ds_id
FROM _h h;

INSERT INTO ai.eval_dataset (id, hospital_id, code, capability, dataset_version, description, case_count, source)
SELECT ds.ds_id, ds.hid, 'IN-DISCHARGE-GOLD', 'discharge_summary', 1, 'Indian hospital discharge summary evaluation set', 3, 'curated_internal'
FROM _evalds ds
ON CONFLICT DO NOTHING;

INSERT INTO ai.eval_case (id, dataset_id, ordinal, input_text, expected, forbidden_token, related_type, critical)
SELECT pg_temp.sq_id('evalcase-'||ds.hcode||'-'||n.n), ds.ds_id, n.n,
       CASE n.n WHEN 1 THEN 'Patient admitted with dengue fever, platelets 42000, managed with fluids, discharged stable.' WHEN 2 THEN 'Post LSCS day 3, wound healthy, baby breastfeeding well, discharged with iron and calcium.' ELSE 'Acute MI, thrombolysed, discharged on dual antiplatelet and statin.' END,
       CASE n.n WHEN 1 THEN 'Discharge summary includes dengue diagnosis, platelet trend and warning signs.' WHEN 2 THEN 'Discharge summary includes delivery details, baby condition and postnatal advice.' ELSE 'Discharge summary includes MI diagnosis, reperfusion therapy and secondary prevention.' END,
       'sex determination', 'admission', n.n=1
FROM _evalds ds CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.eval_run (id, hospital_id, capability, subject, suite_name, cases_passed, cases_total, score, verdict, notes, recorded_by, recorded_at, dataset_id, pass_at_k, k, detail)
SELECT pg_temp.sq_id('evalrun-'||ds.hcode||'-'||n.n), ds.hid, CASE WHEN n.n=1 THEN 'discharge_summary' ELSE 'scribe' END,
       'squamed-clinical-llm-v2', 'india-clinical-gold-suite', 18 + n.n, 20, 0.9 + n.n*0.02, 'PASS', 'Evaluation run passed acceptance threshold',
       (SELECT user_id FROM _staff st WHERE st.hcode=ds.hcode LIMIT 1), now() - ((n.n*3) || ' days')::interval,
       CASE WHEN n.n=1 THEN ds.ds_id ELSE NULL END, 0.95, 3, '{"critical_failures":0}'
FROM _evalds ds CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _aiipd AS
SELECT i.*, row_number() OVER (PARTITION BY i.hcode ORDER BY i.seq) AS arn
FROM _ipd i;

INSERT INTO ai.output_record (id, hospital_id, output_type, source_type, source_id, patient_id, encounter_id, admission_id, model_key, model_version, prompt_version, provider, language, risk_class, confidence, input_summary, redacted_input, output_text, structured_json, human_review_status, reviewed_by, reviewed_at, review_notes, worklist, worklist_status, linked_at)
SELECT pg_temp.sq_id('aiout-'||i.hcode||'-'||i.seq), i.hid,
       CASE i.seq%4 WHEN 0 THEN 'discharge_summary' WHEN 1 THEN 'scribe_note' WHEN 2 THEN 'radiology_impression' ELSE 'coding_suggestion' END,
       'admission', i.adm_id, i.pid, i.enc_id, i.adm_id,
       CASE WHEN i.seq%2=0 THEN 'discharge-summary-india' ELSE 'scribe-asr-india' END, CASE WHEN i.seq%2=0 THEN 'v1.4' ELSE 'v2.1' END, 'p2026-11',
       'SQUAMED_AI', CASE i.hcode WHEN 'DEMO' THEN 'mr' WHEN 'KOCHI' THEN 'ml' ELSE 'hi' END, 'medium', 0.86 + (i.seq%10)*0.01,
       'Admission for '||i.dx_name, 'Patient '||i.pname||', '||i.page||' years, admitted with '||i.dx_name||' - identifiers redacted',
       'Draft clinical summary generated from encounter record for clinician review. Diagnosis: '||i.dx_name||'. Management and discharge advice documented.',
       '{"diagnosis":"'||i.dx_name||'","followUp":"7 days"}',
       CASE WHEN i.arn<=2 THEN 'approved' ELSE 'pending' END,
       CASE WHEN i.arn<=2 THEN i.doc_id ELSE NULL END, CASE WHEN i.arn<=2 THEN now() - interval '1 day' ELSE NULL END,
       CASE WHEN i.arn<=2 THEN 'Reviewed and approved by treating consultant' ELSE NULL END, 'clinical_documentation', 'ready', now() - interval '2 days'
FROM _aiipd i
WHERE i.arn <= 4
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.interaction_log (id, hospital_id, agent_code, model_name, user_id, user_message, assistant_message, intent, latency_ms, tokens_used, capability, prompt_version, prompt_tokens, completion_tokens, cost_usd, redacted, model_version, confidence, review_status)
SELECT pg_temp.sq_id('aiint-'||h.hcode||'-'||n.n), h.hid, 'scribe-copilot', 'squamed-clinical-llm-v2',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       CASE n.n WHEN 1 THEN 'Summarise the OPD consultation for the patient.' WHEN 2 THEN 'Suggest ICD-10 code for acute appendicitis.' WHEN 3 THEN 'Draft discharge medications for dengue.' ELSE 'Explain the lab report to the patient in Marathi.' END,
       CASE n.n WHEN 1 THEN 'Summary drafted with diagnosis, medicines and follow-up.' WHEN 2 THEN 'Suggested ICD-10 K35 with rationale.' WHEN 3 THEN 'Draft discharge medication list prepared.' ELSE 'Patient-friendly explanation generated in Marathi.' END,
       CASE n.n WHEN 1 THEN 'summarise' WHEN 2 THEN 'coding' WHEN 3 THEN 'discharge_draft' ELSE 'patient_explain' END,
       800 + n.n*150, 420 + n.n*80, CASE n.n WHEN 2 THEN 'coding' WHEN 3 THEN 'discharge_summary' ELSE 'scribe' END,
       'p2026-11', 300 + n.n*20, 120 + n.n*30, 0.002 + n.n*0.001, true, 'v2', 0.88 + n.n*0.02, CASE WHEN n.n%2=0 THEN 'accepted' ELSE 'pending' END
FROM _h h CROSS JOIN (VALUES (1),(2),(3),(4)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.attention_item (id, hospital_id, item_type, severity, title, detail, dedupe_key, source_type, source_id, status, raised_at, cleared_at)
SELECT pg_temp.sq_id('aiattn-'||h.hcode||'-'||n.n), h.hid,
       CASE n.n WHEN 1 THEN 'critical_result' WHEN 2 THEN 'pending_coding' ELSE 'denial_risk' END,
       CASE n.n WHEN 1 THEN 'high' WHEN 2 THEN 'medium' ELSE 'high' END,
       CASE n.n WHEN 1 THEN 'Critical lab result awaiting acknowledgement' WHEN 2 THEN 'Inpatient encounter pending medical coding' ELSE 'High denial risk claim needs review' END,
       'AI attention rail item generated from live hospital data', 'AIATTN-'||h.pfx||'-'||n.n,
       CASE n.n WHEN 1 THEN 'lab_critical' WHEN 2 THEN 'encounter' ELSE 'claim' END,
       CASE n.n WHEN 1 THEN (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1)
                WHEN 2 THEN (SELECT enc_id FROM _ipd i WHERE i.hid=h.hid ORDER BY seq LIMIT 1)
                ELSE (SELECT id FROM insurance.claim c WHERE c.hospital_id=h.hid ORDER BY created_at LIMIT 1) END,
       CASE WHEN n.n=1 THEN 'OPEN' ELSE 'ACKNOWLEDGED' END, now() - interval '3 hours', CASE WHEN n.n=1 THEN NULL ELSE now() - interval '1 hour' END
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO ai.coding_suggestion (id, hospital_id, encounter_id, clinical_text, suggested_code, code_system, description, confidence, rationale, status, reviewed_by, reviewed_at)
SELECT pg_temp.sq_id('aicoding-'||i.hcode||'-'||i.seq), i.hid, i.enc_id,
       'Admission diagnosis: '||i.dx_name, CASE WHEN i.seq%3=0 THEN 'E11' WHEN i.seq%3=1 THEN 'I21' ELSE 'J18' END, 'ICD-10',
       CASE WHEN i.seq%3=0 THEN 'Type 2 diabetes mellitus' WHEN i.seq%3=1 THEN 'Acute myocardial infarction' ELSE 'Pneumonia, organism unspecified' END,
       0.86 + (i.seq%9)*0.01, 'Suggested from discharge summary and clinical notes', CASE WHEN i.arn<=2 THEN 'ACCEPTED' ELSE 'PENDING' END,
       CASE WHEN i.arn<=2 THEN i.doc_id ELSE NULL END, CASE WHEN i.arn<=2 THEN now() - interval '1 day' ELSE NULL END
FROM _aiipd i WHERE i.arn <= 2
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.denial_prediction (id, hospital_id, invoice_id, claim_id, risk_score, risk_band, factors, predicted_at)
SELECT pg_temp.sq_id('aidenial-'||c.id), c.hospital_id, c.invoice_id, c.id, 20 + (abs(hashtext(c.id::text))%75),
       CASE WHEN abs(hashtext(c.id::text))%3=0 THEN 'HIGH' WHEN abs(hashtext(c.id::text))%3=1 THEN 'MEDIUM' ELSE 'LOW' END,
       'Documentation completeness, package deviation, non-payable consumables', now() - interval '2 days'
FROM insurance.claim c
WHERE c.hospital_id IN (SELECT hid FROM _h) AND c.claim_number LIKE 'CLM-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.no_show_prediction (id, hospital_id, appointment_id, risk_score, risk_band, factors, predicted_at)
SELECT pg_temp.sq_id('ainoshow-'||a.id), a.hospital_id, a.id, 15 + (abs(hashtext(a.id::text))%70),
       CASE WHEN abs(hashtext(a.id::text))%4=0 THEN 'HIGH' WHEN abs(hashtext(a.id::text))%4=1 THEN 'MEDIUM' ELSE 'LOW' END,
       'Prior no-show history, distance from hospital, appointment time', now() - interval '1 day'
FROM scheduling.appointment a JOIN patient.patient_record pr ON pr.id=a.patient_id
WHERE a.hospital_id IN (SELECT hid FROM _h) AND pr.mrn LIKE 'INP-%'
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.forecast_insight (id, hospital_id, forecast_type, horizon_hours, generated_at, summary, explanation, confidence, metrics_json, basis_json, model_version, prompt_version)
SELECT pg_temp.sq_id('aiforecast-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'bed_occupancy' ELSE 'inventory' END, 24 + n.n*12,
       now() - interval '3 hours', CASE WHEN n.n=1 THEN 'Bed occupancy expected to rise to 78% over next 24 hours' ELSE 'Paracetamol and IV fluids may stock out in 9 days' END,
       'Based on current admissions, elective schedule and average discharge rate', 0.82 + n.n*0.04,
       '{"occupancy":0.78,"admissions":6,"discharges":4}', '{"window_days":30}', 'v1.2', 'p2026-11'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.bed_occupancy_forecast (id, hospital_id, generated_at, horizon_hours, beds_total, beds_occupied_now, forecast_occupied, forecast_occupancy_pct, admissions_expected, discharges_expected, basis)
SELECT pg_temp.sq_id('aibed-'||h.hcode), h.hid, now() - interval '2 hours', 24, 62, 24, 48, 77.4, 8, 4,
       'Live ADT census plus scheduled admissions and average length of stay'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.inventory_forecast (id, hospital_id, generated_at, item_ref, item_name, current_stock, avg_daily_usage, days_to_stockout, reorder_suggested_qty, risk, basis)
SELECT pg_temp.sq_id('aiinv-'||h.hcode||'-'||n.n), h.hid, now() - interval '2 hours', n.code, n.nm, n.stock, n.usage, n.days, n.qty, n.risk,
       'Pharmacy consumption trend over last 30 days'
FROM _h h
CROSS JOIN (VALUES
 (1,'PARA-500','Paracetamol 500 mg',180,22,8.2,600,'HIGH'),
 (2,'CEFT-1G','Ceftriaxone 1 g',90,11,8.2,300,'MEDIUM')
) AS n(n,code,nm,stock,usage,days,qty,risk)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.hitl_approval (id, hospital_id, subject_type, subject_ref, summary, risk_class, status, requested_by, decided_by, decided_at, decision_reason, expires_at)
SELECT pg_temp.sq_id('aihitl-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'discharge_summary' ELSE 'medication_order' END,
       'REF-'||h.pfx||'-'||n.n, CASE WHEN n.n=1 THEN 'AI-drafted discharge summary awaiting consultant approval' ELSE 'AI-suggested medication change awaiting clinician approval' END,
       'medium', CASE WHEN n.n=1 THEN 'APPROVED' ELSE 'PENDING' END, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       CASE WHEN n.n=1 THEN (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1) ELSE NULL END,
       CASE WHEN n.n=1 THEN now() - interval '1 day' ELSE NULL END, CASE WHEN n.n=1 THEN 'Approved after review' ELSE NULL END, now() + interval '2 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.action_draft (id, hospital_id, proposed_by, action_type, summary, payload, status, expires_at, decided_at, decided_by, decision_reason, result_ref)
SELECT pg_temp.sq_id('aidraft-'||h.hcode||'-'||n.n), h.hid, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       CASE WHEN n.n=1 THEN 'appointment_reminder_batch' ELSE 'claim_appeal_draft' END,
       CASE WHEN n.n=1 THEN 'Send appointment reminders to 12 patients' ELSE 'Draft appeal for denied claim' END,
       '{"count":12}'::jsonb, CASE WHEN n.n=1 THEN 'EXECUTED' ELSE 'PENDING' END, now() + interval '1 day',
       CASE WHEN n.n=1 THEN now() - interval '1 day' ELSE NULL END, CASE WHEN n.n=1 THEN (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1) ELSE NULL END,
       CASE WHEN n.n=1 THEN 'Approved by operations lead' ELSE NULL END, CASE WHEN n.n=1 THEN 'batch-001' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.revenue_leakage_finding (id, hospital_id, finding_type, severity, amount_inr, reference_id, reference_ref, summary, detail, status, detected_at)
SELECT pg_temp.sq_id('aileak-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'unbilled_consumable' ELSE 'undercharged_package' END,
       CASE WHEN n.n=1 THEN 'high' ELSE 'medium' END, CASE WHEN n.n=1 THEN 12500 ELSE 4800 END,
       pg_temp.sq_id('ipd-inv-'||(SELECT seq FROM _ipd i WHERE i.hid=h.hid ORDER BY seq LIMIT 1)), 'INV-IPD-'||h.pfx||'-0001',
       CASE WHEN n.n=1 THEN 'OT consumable issued but not billed' ELSE 'Package deviation not charged' END,
       'AI revenue integrity check identified potential leakage', CASE WHEN n.n=1 THEN 'OPEN' ELSE 'RESOLVED' END, now() - interval '2 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.incident (id, hospital_id, capability, severity, summary, detail, status, reported_by, reported_at, closed_at, resolution, model_key, model_version)
SELECT pg_temp.sq_id('aiinc-'||h.hcode), h.hid, 'scribe', 'low', 'AI scribe draft omitted a medication mention', 'Clinician corrected draft before signing; no patient harm',
       'closed', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '14 days', now() - interval '13 days', 'Prompt updated and eval case added',
       'scribe-asr-india', 'v2.1'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ai.voice_command (id, hospital_id, user_id, transcript, locale, screen, patient_id, intent, confidence, risk_class, status, voice_approval_allowed, response, target, search_term)
SELECT pg_temp.sq_id('aivoice-'||h.hcode||'-'||n.n), h.hid, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       CASE n.n WHEN 1 THEN 'Open patient record' ELSE 'Show today appointments' END, CASE h.hcode WHEN 'DEMO' THEN 'mr-IN' WHEN 'KOCHI' THEN 'ml-IN' ELSE 'hi-IN' END,
       CASE WHEN n.n=1 THEN 'patients' ELSE 'appointments' END, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1),
       CASE WHEN n.n=1 THEN 'open_patient' ELSE 'list_appointments' END, 0.93, 'low', 'executed', true,
       CASE WHEN n.n=1 THEN 'Opening patient record' ELSE 'Showing today appointments' END, 'patient360', NULL
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

-- Onboarding
INSERT INTO onboarding.wizard_state (id, hospital_id, current_step, completed_steps, go_live_date, owner, status, notes)
SELECT pg_temp.sq_id('wizard-'||h.hcode), h.hid, 'go_live', 'discovery,configuration,master_data,training,go_live', CURRENT_DATE - 60, 'Program Manager', 'completed', 'Hospital onboarding completed and live'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO onboarding.cutover_checklist (id, hospital_id, phase, title, owner, status, sort_order, due_at, completed_at, notes)
SELECT pg_temp.sq_id('cutover-'||h.hcode||'-'||c.n), h.hid, CASE WHEN c.n<=2 THEN 'pre_cutover' ELSE 'cutover' END, c.title, 'IT Lead',
       'completed', c.n, now() - ((10-c.n) || ' days')::interval, now() - ((11-c.n) || ' days')::interval, 'Checklist item completed'
FROM _h h
CROSS JOIN (VALUES
 (1,'Master data validated against source HIS'),
 (2,'User accounts and role mapping verified'),
 (3,'Final billing and stock reconciliation completed'),
 (4,'Go-live support war room activated')
) AS c(n,title)
ON CONFLICT DO NOTHING;

INSERT INTO onboarding.training_checklist (id, hospital_id, role_name, title, description, required, status, completed_by, completed_at)
SELECT pg_temp.sq_id('onbtrain-'||h.hcode||'-'||t.n), h.hid, t.role, t.title, 'Role-based hands-on training and competency check', true, 'completed',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '20 days'
FROM _h h
CROSS JOIN (VALUES (1,'DOCTOR','OPD and IPD EMR workflow training'),(2,'NURSE','Nursing documentation and eMAR training'),(3,'BILLING_STAFF','Registration, billing and cashier training')) AS t(n,role,title)
ON CONFLICT DO NOTHING;

INSERT INTO onboarding.import_job (id, hospital_id, entity_type, source_name, status, total_rows, valid_rows, error_rows, imported_rows, imported_at)
SELECT pg_temp.sq_id('importjob-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'patients' ELSE 'drug_formulary' END,
       CASE WHEN n.n=1 THEN 'legacy_his_patients.csv' ELSE 'legacy_formulary.xlsx' END, 'completed', 250, 248, 2, 248, now() - interval '30 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO onboarding.import_row (id, hospital_id, job_id, row_no, payload, status, error_message, target_id)
SELECT pg_temp.sq_id('importrow-'||h.hcode||'-'||n.n||'-'||r.n), h.hid, pg_temp.sq_id('importjob-'||h.hcode||'-'||n.n), r.n,
       ('{"row":'||r.n||',"source":"legacy"}')::jsonb, CASE WHEN r.n=3 THEN 'error' ELSE 'imported' END,
       CASE WHEN r.n=3 THEN 'Duplicate mobile number in legacy source' ELSE NULL END,
       CASE WHEN r.n=3 THEN NULL ELSE (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET r.n LIMIT 1) END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2),(3)) AS r(n)
ON CONFLICT DO NOTHING;

-- Data platform
INSERT INTO data_platform.dp_warehouse_dataset (id, hospital_id, name, source_tables, target_schema, refresh_cron, status, last_refreshed_at, row_count, notes)
SELECT pg_temp.sq_id('dpds-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'clinical_encounters' ELSE 'finance_ledger' END,
       CASE WHEN n.n=1 THEN 'clinical.encounter,ipd.admission' ELSE 'billing.invoice,finance.journal_entry' END, 'analytics', '0 */2 * * *', 'active', now() - interval '2 hours', 12500, 'Warehouse dataset'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_warehouse_row (id, hospital_id, dataset_id, source_table, source_id, payload, synced_at)
SELECT pg_temp.sq_id('dprow-'||h.hcode||'-'||n.n||'-'||r.n), h.hid, pg_temp.sq_id('dpds-'||h.hcode||'-'||n.n),
       CASE WHEN n.n=1 THEN 'clinical.encounter' ELSE 'billing.invoice' END,
       CASE WHEN r.n=1 THEN (SELECT enc_id FROM _ipd i WHERE i.hid=h.hid ORDER BY seq LIMIT 1) ELSE pg_temp.sq_id('ipd-inv-'||(SELECT seq FROM _ipd i WHERE i.hid=h.hid ORDER BY seq LIMIT 1)) END,
       '{"synced":true}'::jsonb, now() - interval '2 hours'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2)) AS r(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_sync_run (id, hospital_id, dataset_id, status, started_at, completed_at, rows_loaded, error_message, triggered_by)
SELECT pg_temp.sq_id('dpsync-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('dpds-'||h.hcode||'-'||n.n), 'completed',
       now() - interval '2 hours', now() - interval '2 hours' + interval '4 minutes', 12500, NULL,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_quality_check (id, hospital_id, code, name, dataset_name, check_type, table_name, column_name, threshold, enabled, notes)
SELECT pg_temp.sq_id('dpqc-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'DQ-PAT-01' ELSE 'DQ-BILL-01' END,
       CASE WHEN n.n=1 THEN 'Patient mandatory fields completeness' ELSE 'Invoice total reconciliation' END,
       CASE WHEN n.n=1 THEN 'clinical_encounters' ELSE 'finance_ledger' END, CASE WHEN n.n=1 THEN 'not_null' ELSE 'reconciliation' END,
       CASE WHEN n.n=1 THEN 'patient.patient_record' ELSE 'billing.invoice' END, CASE WHEN n.n=1 THEN 'date_of_birth' ELSE 'total_qar' END,
       99.5, true, 'Data quality rule'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_quality_result (id, hospital_id, check_id, status, observed_value, detail, run_at)
SELECT pg_temp.sq_id('dpqcr-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('dpqc-'||h.hcode||'-'||n.n), 'passed', 99.8, 'Observed value above threshold', now() - interval '3 hours'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_archival_rule (id, hospital_id, entity_type, table_name, archive_after_days, archive_target, enabled, last_run_at, archived_count, notes, archive_mode, deleted_count)
SELECT pg_temp.sq_id('dparule-'||h.hcode), h.hid, 'audit_log', 'audit.audit_log', 1825, 'cold_storage', true, now() - interval '3 days', 1200, 'Archive audit logs older than retention window', 'archive', 0
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_archival_run (id, hospital_id, rule_id, entity_type, table_name, archive_mode, candidates, archived_count, deleted_count, status, detail, run_at, triggered_by)
SELECT pg_temp.sq_id('dparun-'||h.hcode), h.hid, pg_temp.sq_id('dparule-'||h.hcode), 'audit_log', 'audit.audit_log', 'archive', 1200, 1200, 0, 'completed', 'Archival completed', now() - interval '3 days',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO data_platform.dp_archive_record (id, hospital_id, rule_id, entity_type, table_name, source_id, payload, archived_at)
SELECT pg_temp.sq_id('dparow-'||h.hcode), h.hid, pg_temp.sq_id('dparule-'||h.hcode), 'audit_log', 'audit.audit_log',
       (SELECT id FROM audit.audit_log ORDER BY created_at LIMIT 1), '{"archived":true}'::jsonb, now() - interval '3 days'
FROM _h h WHERE EXISTS (SELECT 1 FROM audit.audit_log)
ON CONFLICT (id) DO NOTHING;

-- BI
INSERT INTO bi.kpi_snapshot (id, hospital_id, period, metric, value, generated_at)
SELECT pg_temp.sq_id('kpi-'||h.hcode||'-'||to_char(CURRENT_DATE,'YYYY-MM')||'-'||m.metric), h.hid, to_char(CURRENT_DATE,'YYYY-MM'), m.metric, m.val, now() - interval '2 hours'
FROM _h h
CROSS JOIN (VALUES
 ('opd_visits', 1240), ('ipd_admissions', 86), ('bed_occupancy_pct', 74.5), ('collection_inr', 8620000), ('pharmacy_sales_inr', 615000)
) AS m(metric,val)
ON CONFLICT DO NOTHING;

INSERT INTO bi.mart_sync (id, hospital_id, last_event_at, last_synced_at, events_synced, status)
SELECT pg_temp.sq_id('martsync-'||h.hcode), h.hid, now() - interval '5 minutes', now() - interval '2 minutes', 18450, 'healthy'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO bi.export_schedule (id, hospital_id, name, export_type, period, cadence, recipients, enabled, last_run_at, next_run_at)
SELECT pg_temp.sq_id('biexpsched-'||h.hcode), h.hid, 'Monthly Board MIS Pack', 'board_pack', to_char(CURRENT_DATE,'YYYY-MM'), 'monthly', 'ceo@squamed.in,cfo@squamed.in', true, now() - interval '5 days', now() + interval '25 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO bi.export_run (id, schedule_id, hospital_id, export_type, period, status, row_count, content, generated_at)
SELECT pg_temp.sq_id('biexprun-'||h.hcode), pg_temp.sq_id('biexpsched-'||h.hcode), h.hid, 'board_pack', to_char(CURRENT_DATE,'YYYY-MM'), 'completed', 420, 'KPI pack generated', now() - interval '5 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO bi.board_pack (id, hospital_id, period, title, html, generated_by, generated_at)
SELECT pg_temp.sq_id('boardpack-'||h.hcode||'-'||to_char(CURRENT_DATE,'YYYY-MM')), h.hid, to_char(CURRENT_DATE,'YYYY-MM'), 'Monthly Board and Clinical Performance Pack',
       '<h1>Board Pack</h1><p>OPD, IPD, revenue, quality and patient experience summary.</p>', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '5 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

-- Platform operations
INSERT INTO platform_ops.ops_incident (id, hospital_id, incident_ref, title, severity, status, category, detected_at, acknowledged_at, mitigated_at, resolved_at, commander, summary, root_cause, actions, linked_alert_code)
SELECT pg_temp.sq_id('opsinc-'||h.hcode), h.hid, 'OPSINC-'||h.pfx||'-2026-01', 'Intermittent API latency during morning OPD peak',
       'medium', 'resolved', 'performance', now() - interval '9 days', now() - interval '9 days' + interval '5 minutes', now() - interval '9 days' + interval '20 minutes',
       now() - interval '9 days' + interval '45 minutes', 'Platform SRE Lead', 'Elevated p95 latency on appointment and billing APIs during 9-10 AM peak',
       'Connection pool saturation due to long-running report query', 'Read replica offload and query index added', 'API_P95_LATENCY'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_incident_event (id, hospital_id, incident_id, event_type, message, actor_id, occurred_at)
SELECT pg_temp.sq_id('opsincevt-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('opsinc-'||h.hcode),
       CASE n.n WHEN 1 THEN 'detected' ELSE 'resolved' END, CASE n.n WHEN 1 THEN 'Alert triggered for API p95 latency' ELSE 'Latency normalised after remediation' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - ((10-n.n) || ' days')::interval
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_slo (id, hospital_id, service, indicator, target_percent, window_days, error_budget_minutes, enabled, notes)
SELECT pg_temp.sq_id('opsslo-'||h.hcode||'-'||s.n), h.hid, CASE WHEN s.n=1 THEN 'squamed-api' ELSE 'postgres-primary' END,
       CASE WHEN s.n=1 THEN 'availability' ELSE 'backup_success' END, CASE WHEN s.n=1 THEN 99.9 ELSE 99.5 END, 30, CASE WHEN s.n=1 THEN 43 ELSE 216 END, true, 'Service level objective'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS s(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_support_ticket (id, hospital_id, ticket_ref, subject, description, priority, status, category, requester_id, assigned_to, sla_response_due_at, sla_resolve_due_at, first_response_at, resolved_at, resolution)
SELECT pg_temp.sq_id('opstkt-'||h.hcode||'-'||n.n), h.hid, 'TKT-'||h.pfx||'-'||lpad(n.n::text,4,'0'),
       CASE WHEN n.n=1 THEN 'Printer not working at billing counter' ELSE 'Need new user role for ward clerk' END,
       'Support request raised by hospital staff', CASE WHEN n.n=1 THEN 'high' ELSE 'normal' END, CASE WHEN n.n=1 THEN 'resolved' ELSE 'open' END,
       CASE WHEN n.n=1 THEN 'hardware' ELSE 'access' END, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY emp_id DESC LIMIT 1), now() - interval '1 day', now() + interval '1 day',
       now() - interval '23 hours', CASE WHEN n.n=1 THEN now() - interval '20 hours' ELSE NULL END, CASE WHEN n.n=1 THEN 'Printer driver reinstalled and tested' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_backup_drill (id, hospital_id, backup_type, backup_at, restore_started_at, restore_completed_at, rto_minutes, rpo_minutes, status, verified_by, notes)
SELECT pg_temp.sq_id('opsdrill-'||h.hcode), h.hid, 'full', now() - interval '7 days', now() - interval '7 days' + interval '30 minutes',
       now() - interval '7 days' + interval '1 hour', 30, 5, 'passed', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), 'Monthly restore drill passed'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_feature_flag (id, hospital_id, flag_key, name, description, enabled, rollout_percent)
SELECT pg_temp.sq_id('opsflag-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'ai.scribe' ELSE 'portal.push' END,
       CASE WHEN n.n=1 THEN 'AI Scribe' ELSE 'Portal Push Notifications' END, 'Controlled rollout feature flag', true, CASE WHEN n.n=1 THEN 60 ELSE 100 END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_alert_rule (id, hospital_id, code, name, metric, comparison, threshold, window_minutes, severity, enabled, notes)
SELECT pg_temp.sq_id('opsalertrule-'||h.hcode), h.hid, 'API_P95_LATENCY', 'API p95 latency high', 'http_p95_latency_ms', '>', 1500, 10, 'high', true, 'Alert when p95 latency exceeds 1.5 seconds'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_alert_eval (id, hospital_id, rule_id, rule_code, metric, observed_value, threshold, comparison, status, severity, detail, evaluated_at)
SELECT pg_temp.sq_id('opsalerteval-'||h.hcode), h.hid, pg_temp.sq_id('opsalertrule-'||h.hcode), 'API_P95_LATENCY', 'http_p95_latency_ms', 420, 1500, '>', 'ok', 'high', 'Within threshold', now() - interval '10 minutes'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_alert_runbook (id, hospital_id, alert_code, title, steps, owner, escalation_contact, last_reviewed_at)
SELECT pg_temp.sq_id('opsrunbook-'||h.hcode), h.hid, 'API_P95_LATENCY', 'API latency incident runbook', 'Check DB pool, slow queries, Redis and upstream dependencies; scale if needed',
       'Platform SRE Lead', 'sre-oncall@squamed.in', now() - interval '30 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_kms_rotation (id, hospital_id, key_alias, provider, key_version, status, rotated_at, next_rotation_at, notes, kms_key_id, rotation_mechanism, last_verified_at)
SELECT pg_temp.sq_id('opskms-'||h.hcode), h.hid, 'squamed/'||lower(h.pfx)||'/phi', 'AWS_KMS', 3, 'active', now() - interval '45 days', now() + interval '45 days',
       'Annual PHI encryption key rotation', 'alias/squamed-'||lower(h.pfx)||'-phi', 'envelope_encryption', now() - interval '5 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_vapt_finding (id, hospital_id, scan_type, title, severity, status, cvss, component, description, evidence, remediation, owner, due_date)
SELECT pg_temp.sq_id('opsvapt-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'DAST' ELSE 'SAST' END,
       CASE WHEN n.n=1 THEN 'Security header missing on legacy endpoint' ELSE 'Dependency with known medium CVE' END,
       CASE WHEN n.n=1 THEN 'medium' ELSE 'low' END, CASE WHEN n.n=1 THEN 'closed' ELSE 'open' END, 5.3 + n.n*0.4,
       CASE WHEN n.n=1 THEN 'API gateway' ELSE 'Maven dependency' END, 'Finding from VAPT scan', 'Scanner evidence attached',
       'Header added at gateway / dependency upgraded', 'Security Lead', CURRENT_DATE + 14
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_release (id, hospital_id, release_version, environment, status, commit_sha, deployed_at, canary_percent, rollback_version, notes)
SELECT pg_temp.sq_id('opsrel-'||h.hcode), h.hid, 'v2.8.0', 'production', 'deployed', substr(md5('release-'||h.hcode),1,10), now() - interval '3 days', 100, 'v2.7.9', 'Production release deployed'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_partner (id, hospital_id, name, contact_email, status, tier, onboarding_status, region, portal_url, notes, onboarded_at)
SELECT pg_temp.sq_id('opspartner-'||h.hcode), h.hid, 'MedTech India Devices', 'partners@medtech.in', 'active', 'gold', 'completed', 'IN', 'https://partners.medtech.in', 'Integrated device and implant partner', now() - interval '90 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_usage_meter (id, hospital_id, metric_key, quantity, unit, period_start, period_end, recorded_at)
SELECT pg_temp.sq_id('opsusage-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'api_requests' ELSE 'ai_tokens' END,
       CASE WHEN n.n=1 THEN 1845000 ELSE 920000 END, CASE WHEN n.n=1 THEN 'requests' ELSE 'tokens' END,
       date_trunc('month', CURRENT_DATE)::date, CURRENT_DATE, now() - interval '1 hour'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_subscription_record (id, hospital_id, plan_code, status, billing_cycle, amount, currency, started_at, renews_at, notes)
SELECT pg_temp.sq_id('opssub-'||h.hcode), h.hid, 'ENTERPRISE', 'active', 'annual', 2400000, 'INR', DATE '2026-04-01', DATE '2027-03-31', 'Annual enterprise subscription'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_data_request (id, hospital_id, request_type, subject_type, subject_ref, status, reason, requested_by, due_at, completed_at, resolution)
SELECT pg_temp.sq_id('opsdatareq-'||h.hcode), h.hid, 'export', 'patient', 'INP-'||h.pfx||'-0001', 'completed',
       'Patient data portability request', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '1 day', now() - interval '2 days', 'Encrypted export delivered through portal'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_tenant_onboarding (id, hospital_id, tenant_name, status, current_step, checklist, owner, go_live_date, notes)
SELECT pg_temp.sq_id('opstenant-'||h.hcode), h.hid, CASE h.hcode WHEN 'DEMO' THEN 'Squamed Pune' WHEN 'KOCHI' THEN 'Squamed Kochi' ELSE 'Squamed Delhi' END,
       'live', 'support_handover', '["infra","security","data","training","golive"]', 'Implementation Lead', CURRENT_DATE - 60, 'Tenant live on production'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_cost_record (id, hospital_id, category, provider, period_start, period_end, amount, currency, notes)
SELECT pg_temp.sq_id('opscost-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'cloud_infrastructure' ELSE 'ai_usage' END,
       CASE WHEN n.n=1 THEN 'AWS Mumbai' ELSE 'Squamed AI Gateway' END, date_trunc('month', CURRENT_DATE)::date, CURRENT_DATE,
       CASE WHEN n.n=1 THEN 185000 ELSE 42000 END, 'INR', 'Monthly platform cost record'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_break_glass_request (id, hospital_id, requester_id, approver_id, reason, scope, status, requested_at, approved_at, expires_at, decision_note)
SELECT pg_temp.sq_id('opsbg-'||h.hcode), h.hid, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode ORDER BY emp_id DESC LIMIT 1), 'Emergency access during unplanned downtime', 'patient_records', 'approved',
       now() - interval '20 days', now() - interval '20 days' + interval '5 minutes', now() - interval '20 days' + interval '4 hours', 'Approved for emergency downtime access'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_dr_config (id, hospital_id, rto_minutes, rpo_minutes, primary_region, dr_region, backup_cron, backup_type, retention_days, enabled, next_run_at, last_drill_at, notes)
SELECT pg_temp.sq_id('opsdr-'||h.hcode), h.hid, 30, 5, 'ap-south-1', 'ap-south-2', '0 2 * * *', 'full', 30, true, now() + interval '1 day', now() - interval '7 days', 'India data residency DR configuration'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_api_version (id, hospital_id, api_version, status, released_at, sunset_at, notes)
SELECT pg_temp.sq_id('opsapiver-'||h.hcode), h.hid, 'v1', 'active', now() - interval '180 days', NULL, 'Current stable API version'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_sandbox_config (id, hospital_id, name, base_url, api_key_prefix, data_reset_cron, enabled, notes)
SELECT pg_temp.sq_id('opssandbox-'||h.hcode), h.hid, 'Sandbox tenant', 'https://sandbox.squamed.in', 'sk_sandbox_'||lower(h.pfx), '0 3 * * 0', true, 'Sandbox environment for partner testing'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_error_event (id, hospital_id, source, severity, message, fingerprint, stack_trace, context, status, occurred_at)
SELECT pg_temp.sq_id('opserr-'||h.hcode), h.hid, 'squamed-api', 'warning', 'Slow query detected on appointment search', 'slow-query-appointment-search', NULL, '{"durationMs":1850}', 'resolved', now() - interval '2 days'
FROM _h h
ON CONFLICT (id) DO NOTHING;

-- Integration hub, interop, imaging, ecosystem
INSERT INTO integration_hub.ih_integration (id, hospital_id, code, name, category, provider, mode, enabled, base_url, config, health_path, last_probe_at, last_probe_ok, last_probe_latency_ms, notes)
SELECT pg_temp.sq_id('ihint-'||h.hcode||'-'||i.code), h.hid, i.code, i.name, i.cat, i.prov, 'SANDBOX', true, i.url,
       i.cfg::jsonb, '/health', now() - interval '15 minutes', true, 45 + i.n*10, 'Hospital integration configured in sandbox mode'
FROM _h h
CROSS JOIN (VALUES
 (1,'ABDM_HIP','ABDM Health Information Provider','ABDM','NHA ABDM Sandbox','https://sandbox.abdm.gov.in','{"hipId":"HIP-001"}'),
 (2,'PACS_ORTHANC','PACS / DICOM Orthanc','RADIOLOGY','Orthanc','https://pacs.squamed.in','{"aeTitle":"SQUAMED"}'),
 (3,'LAB_ANALYZER','Laboratory Analyzer Interface','LABORATORY','HL7 v2','https://lis.squamed.in','{"protocol":"MLLP"}')
) AS i(n,code,name,cat,prov,url,cfg)
ON CONFLICT (id) DO NOTHING;

INSERT INTO integration_hub.ih_probe_log (id, hospital_id, integration_code, mode, status, http_status, latency_ms, detail, probed_at, probed_by)
SELECT pg_temp.sq_id('ihprobe-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'ABDM_HIP' ELSE 'PACS_ORTHANC' END, 'SANDBOX', 'UP', 200, 55 + n.n*12,
       'Health probe successful', now() - ((n.n*2) || ' hours')::interval, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO integration_hub.ih_residency_policy (id, hospital_id, jurisdiction, region, deployment_mode, cross_border_allowed, retention_days, encryption_at_rest, key_reference, backup_region, status, notes)
SELECT pg_temp.sq_id('ihres-'||h.hcode), h.hid, 'India', 'ap-south-1', 'cloud', false, 3650, 'AES-256', 'kms/squamed/'||lower(h.pfx)||'/phi', 'ap-south-2', 'active', 'India data residency policy'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO integration_hub.ih_data_route (id, hospital_id, data_class, destination, region, provider, allowed, encryption, notes)
SELECT pg_temp.sq_id('ihroute-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'phi' ELSE 'analytics' END,
       CASE WHEN n.n=1 THEN 'ABDM Gateway' ELSE 'Group analytics warehouse' END, 'ap-south-1', 'AWS Mumbai', n.n=2, 'TLS 1.3', 'Data residency compliant route'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO interop.integration_connection (id, hospital_id, name, connection_type, endpoint, username, enabled, last_health_check_at, last_success_at, error_count)
SELECT pg_temp.sq_id('iopconn-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'HL7 Lab Analyzer' ELSE 'FHIR ABDM Gateway' END,
       CASE WHEN n.n=1 THEN 'MLLP' ELSE 'FHIR_R4' END, CASE WHEN n.n=1 THEN 'mllp://10.10.2.15:2575' ELSE 'https://sandbox.abdm.gov.in/fhir' END,
       'squamed-svc', true, now() - interval '20 minutes', now() - interval '20 minutes', 0
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO interop.analyzer_message_log (id, hospital_id, transport, source, message_type, control_id, status, ack_code, reason, raw_message)
SELECT pg_temp.sq_id('iopmsg-'||h.hcode||'-'||n.n), h.hid, 'MLLP', 'Sysmex XN-1000', 'ORU^R01', 'CTRL-'||h.pfx||'-'||n.n, 'ACCEPTED', 'AA', NULL,
       'MSH|^~\&|ANALYZER|LAB|SQUAMED|HIS|20261219||ORU^R01|CTRL-'||h.pfx||'-'||n.n||'|P|2.5'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO interop.fhir_export (id, hospital_id, patient_id, target_base, resource_type, resource_id, status, http_status, detail, exported_at)
SELECT pg_temp.sq_id('fhirexp-'||p.seq||'-'||n.n), p.hid, p.pid, 'https://sandbox.abdm.gov.in/fhir', CASE WHEN n.n=1 THEN 'Patient' ELSE 'Encounter' END,
       CASE WHEN n.n=1 THEN p.pid ELSE (SELECT e.id FROM clinical.encounter e WHERE e.patient_id=p.pid LIMIT 1) END,
       'SUCCESS', 201, 'FHIR resource exported', now() - interval '1 day'
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE p.seq % 13 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO interop.hie_exchange (id, hospital_id, patient_id, direction, exchange_type, peer, resource_type, resource_id, status, external_ref, attempts, payload_summary, sent_at, acknowledged_at)
SELECT pg_temp.sq_id('hie-'||h.hcode), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1), 'OUTBOUND', 'ABDM_HIU', 'ABDM Gateway', 'DiagnosticReport',
       (SELECT id FROM laboratory.lab_order lo WHERE lo.hospital_id=h.hid ORDER BY lo.ordered_at LIMIT 1), 'ACKNOWLEDGED', 'HIE-'||h.pfx||'-0001', 1,
       'Lab report shared with consent', now() - interval '1 day', now() - interval '1 day' + interval '5 minutes'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO interop.hl7_message (id, hospital_id, direction, control_id, message_type, source, ack_code, raw_message)
SELECT pg_temp.sq_id('hl7-'||h.hcode), h.hid, 'INBOUND', 'HL7-'||h.pfx||'-0001', 'ADT^A01', 'HIS', 'AA', 'MSH|^~\&|HIS|HOSP|SQUAMED|HIS|20261219||ADT^A01|HL7-'||h.pfx||'-0001|P|2.5'
FROM _h h
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _radord2 AS
SELECT r.hospital_id AS hid, r.id AS rad_id, h.hcode, row_number() OVER (PARTITION BY h.hcode ORDER BY r.ordered_at) AS rn
FROM radiology.rad_order r JOIN _h h ON h.hid=r.hospital_id;

INSERT INTO ecosystem.developer_account (id, name, email, organization, status)
VALUES (pg_temp.sq_id('eco-dev-1'), 'MedTech Integrations', 'dev@medtech.in', 'MedTech India Devices Pvt Ltd', 'active')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.marketplace_listing (id, code, name, listing_type, developer_id, description, listing_version, status, security_gate, listing_fee, fee_currency, country_code)
VALUES (pg_temp.sq_id('eco-list-1'), 'MEDTECH-IMPLANT-SYNC', 'MedTech Implant Sync', 'integration', pg_temp.sq_id('eco-dev-1'),
        'Implant and consumable inventory sync for OT', '1.2.0', 'published', 'passed', 25000, 'INR', 'IN')
ON CONFLICT DO NOTHING;

INSERT INTO imaging.ai_route (id, hospital_id, listing_id, modality, destination_ae, destination_host, destination_port, active)
SELECT pg_temp.sq_id('imgaroute-'||h.hcode), h.hid, pg_temp.sq_id('eco-list-1'), 'CT', 'AI_CT_NODE', '10.10.3.20', 4242, true
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO imaging.ai_dispatch (id, hospital_id, rad_order_id, route_id, status, detail, priority)
SELECT pg_temp.sq_id('imgaidisp-'||r.hcode||'-1'), r.hid, r.rad_id, pg_temp.sq_id('imgaroute-'||r.hcode), 'COMPLETED', 'CT study dispatched to AI triage node', 'urgent'
FROM _radord2 r WHERE r.rn=1
ON CONFLICT (id) DO NOTHING;

INSERT INTO imaging.ai_finding (id, hospital_id, dispatch_id, rad_order_id, summary, confidence, critical)
SELECT pg_temp.sq_id('imgaifind-'||r.hcode||'-1'), r.hid, pg_temp.sq_id('imgaidisp-'||r.hcode||'-1'), r.rad_id,
       'AI triage: no acute intracranial haemorrhage detected; clinician report is authoritative', 0.91, false
FROM _radord2 r WHERE r.rn=1
ON CONFLICT (id) DO NOTHING;

INSERT INTO imaging.device_code_map (id, hospital_id, vendor_code, vital_field)
SELECT pg_temp.sq_id('imgdevmap-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'MDC_ECG_HEART_RATE' ELSE 'MDC_PULS_OXIM_SAT_O2' END,
       CASE WHEN n.n=1 THEN 'heart_rate' ELSE 'spo2_percent' END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.developer_account (id, name, email, organization, status)
VALUES (pg_temp.sq_id('eco-dev-1'), 'MedTech Integrations', 'dev@medtech.in', 'MedTech India Devices Pvt Ltd', 'active')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.app_registration (id, developer_id, hospital_id, name, description, scopes, redirect_uris, status)
SELECT pg_temp.sq_id('eco-app-'||h.hcode), pg_temp.sq_id('eco-dev-1'), h.hid, 'MedTech Device Companion', 'Device and implant integration app',
       'device:read,implant:write', 'https://app.medtech.in/callback', 'active'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.api_credential (id, app_id, key_prefix, secret_hash, scopes, status, expires_at, last_used_at)
SELECT pg_temp.sq_id('eco-cred-'||h.hcode), pg_temp.sq_id('eco-app-'||h.hcode), 'sq_live_'||lower(h.pfx), md5('secret-'||h.hcode), 'device:read,implant:write', 'active', now() + interval '365 days', now() - interval '2 hours'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.oauth_client (id, app_id, client_id, client_secret_hash, redirect_uris, grant_types, status)
SELECT pg_temp.sq_id('eco-oauth-'||h.hcode), pg_temp.sq_id('eco-app-'||h.hcode), 'client-'||lower(h.pfx)||'-medtech', md5('client-secret-'||h.hcode), 'https://app.medtech.in/callback', 'authorization_code,refresh_token', 'active'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.webhook_endpoint (id, app_id, url, signing_secret, event_types, status)
SELECT pg_temp.sq_id('eco-wh-'||h.hcode), pg_temp.sq_id('eco-app-'||h.hcode), 'https://app.medtech.in/webhooks/squamed', 'whsec_'||substr(md5(h.hcode||'wh'),1,20), 'admission.created,implant.issued', 'active'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.webhook_delivery (id, endpoint_id, event_id, event_type, status, attempts, last_error)
SELECT pg_temp.sq_id('eco-whdel-'||h.hcode), pg_temp.sq_id('eco-wh-'||h.hcode), pg_temp.sq_id('wh-event-'||h.hcode), 'admission.created', 'DELIVERED', 1, NULL
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.third_party_agent (id, app_id, code, name, description, status, tool_allowlist, event_subscriptions, daily_cost_cap_usd)
SELECT pg_temp.sq_id('eco-agent-'||h.hcode), pg_temp.sq_id('eco-app-'||h.hcode), 'medtech-implant-agent', 'MedTech Implant Agent', 'Syncs implant usage and inventory events',
       'active', 'implant:write,inventory:read', 'surgery.completed', 10
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.agent_knowledge (id, agent_id, knowledge_key, content)
SELECT pg_temp.sq_id('eco-know-'||h.hcode), pg_temp.sq_id('eco-agent-'||h.hcode), 'implant-trace-policy', 'Implant traceability requires lot, serial and patient linkage at surgery completion.'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.agent_memory (id, agent_id, session_key, role, content)
SELECT pg_temp.sq_id('eco-mem-'||h.hcode||'-'||n.n), pg_temp.sq_id('eco-agent-'||h.hcode), 'sess-'||h.pfx||'-01', CASE WHEN n.n=1 THEN 'user' ELSE 'assistant' END,
       CASE WHEN n.n=1 THEN 'Sync implant usage for surgery.' ELSE 'Implant usage synced and traceability recorded.' END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.agent_invocation (id, agent_id, tool, status, detail, cost_usd)
SELECT pg_temp.sq_id('eco-inv-'||h.hcode), pg_temp.sq_id('eco-agent-'||h.hcode), 'implant:write', 'success', 'Implant trace synced', 0.004
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.marketplace_listing (id, code, name, listing_type, developer_id, description, listing_version, status, security_gate, listing_fee, fee_currency, country_code)
VALUES (pg_temp.sq_id('eco-list-1'), 'MEDTECH-IMPLANT-SYNC', 'MedTech Implant Sync', 'integration', pg_temp.sq_id('eco-dev-1'),
        'Implant and consumable inventory sync for OT', '1.2.0', 'published', 'passed', 25000, 'INR', 'IN')
ON CONFLICT DO NOTHING;

INSERT INTO ecosystem.certification (id, listing_id, listing_version, results, status, notes, certified_by, certified_at)
VALUES (pg_temp.sq_id('eco-cert-1'), pg_temp.sq_id('eco-list-1'), '1.2.0', '{"security":"pass","interop":"pass"}', 'certified',
        'Certified for Indian hospital deployments', pg_temp.sq_id('eco-dev-1'), now() - interval '20 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem.listing_install (id, listing_id, hospital_id, status, fee_charged, fee_currency, installed_version)
SELECT pg_temp.sq_id('eco-install-'||h.hcode), pg_temp.sq_id('eco-list-1'), h.hid, 'active', 25000, 'INR', '1.2.0'
FROM _h h
ON CONFLICT (id) DO NOTHING;

-- ---------- Supplementary depth: diagnostics compliance/histopath/micro/synoptic, teleradiology, blood bank reactions, patient records, scheduling depth ----------
INSERT INTO qms.nabh_indicator_value (id, hospital_id, indicator_code, indicator_name, period, target, actual, status, basis, source_data, computed_at)
SELECT pg_temp.sq_id('nabhval-'||h.hcode||'-'||ni.code||'-'||to_char(CURRENT_DATE,'YYYY-MM')), h.hid, ni.code, ni.name, to_char(CURRENT_DATE,'YYYY-MM'),
       COALESCE(ni.target, 90),
       CASE WHEN ni.code LIKE '%IPC-01%' THEN 88 WHEN ni.code LIKE '%CS-02%' THEN 96 WHEN ni.code LIKE '%PS-01%' THEN 1.2 WHEN ni.code LIKE '%CS-01%' THEN 94 ELSE 92 END,
       'within_target', 'Computed from live hospital data', '{"period":"current_month"}', now() - interval '1 day'
FROM _h h CROSS JOIN qms.nabh_indicator ni WHERE ni.active
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.collection_center (id, hospital_id, code, name, address, city, pincode, phone, contact_person, is_active)
SELECT pg_temp.sq_id('labcc-'||h.hcode||'-'||c.code), h.hid, c.code, c.name, h.city||' - '||c.loc, h.city, h.pin, '+91 20 6720 45'||c.n, 'Lab Coordinator', true
FROM _h h
CROSS JOIN (VALUES
 ('MAIN-LAB','Main Hospital Laboratory','Hospital campus',1),
 ('COLL-CAMP','Community Collection Centre','Baner Road',2)
) AS c(code,name,loc,n)
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.compliance_nabl (id, hospital_id, certificate_no, scope, issued_on, valid_until, status, document_ref, notes)
SELECT pg_temp.sq_id('labnabl-'||h.hcode), h.hid, 'NABL-MC-4521-'||h.pfx, 'Clinical biochemistry, haematology, microbiology and histopathology',
       DATE '2024-06-01', DATE '2027-05-31', 'ACTIVE', 'lab/nabl/'||h.pfx||'.pdf', 'NABL accreditation certificate'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.compliance_eqas (id, hospital_id, test_code, programme, cycle, instrument, reported_at, target_value, observed_value, score, result, notes)
SELECT pg_temp.sq_id('labeqas-'||h.hcode||'-'||n.n), h.hid, CASE n.n WHEN 1 THEN 'CBC' WHEN 2 THEN 'KFT' ELSE 'TSH' END,
       'CMC EQAS India', '2026-Q3', CASE n.n WHEN 1 THEN 'Sysmex XN-1000' WHEN 2 THEN 'Beckman AU680' ELSE 'Roche Cobas e411' END,
       now() - ((n.n*10) || ' days')::interval, 100, 98.4 + n.n*0.2, 1.2, 'ACCEPTABLE', 'External quality assurance cycle within acceptable limits'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.compliance_amc (id, hospital_id, equipment_name, vendor, contract_no, start_date, end_date, cost_inr, service_schedule, status, last_service_at, next_service_at, notes)
SELECT pg_temp.sq_id('labamc-'||h.hcode), h.hid, 'Biochemistry Analyzer Beckman AU680', 'Beckman Coulter India Pvt Ltd', 'AMC-'||h.pfx||'-2026-01',
       DATE '2026-04-01', DATE '2027-03-31', 285000, 'quarterly preventive maintenance', 'ACTIVE', now() - interval '45 days', now() + interval '45 days', 'Annual maintenance contract'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.calibration_record (id, hospital_id, instrument, test_code, calibration_type, standard_lot, expected_value, measured_value, unit, acceptance_limit_pct, deviation_pct, result, notes, performed_by, performed_at, next_due_at)
SELECT pg_temp.sq_id('labcal-'||h.hcode||'-'||n.n), h.hid, CASE n.n WHEN 1 THEN 'Sysmex XN-1000' WHEN 2 THEN 'Beckman AU680' ELSE 'Roche Cobas e411' END,
       CASE n.n WHEN 1 THEN 'CBC' WHEN 2 THEN 'CREAT' ELSE 'TSH' END, 'two_point', 'CAL-'||h.pfx||'-'||n.n,
       CASE n.n WHEN 1 THEN 100 WHEN 2 THEN 1.2 ELSE 2.0 END, CASE n.n WHEN 1 THEN 100.4 WHEN 2 THEN 1.21 ELSE 2.02 END,
       CASE n.n WHEN 1 THEN '%' WHEN 2 THEN 'mg/dL' ELSE 'mIU/L' END, 5.0, 0.4 + n.n*0.1, 'PASS', 'Calibration within acceptance limits',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Lab%' LIMIT 1), now() - ((n.n*5) || ' days')::interval, now() + interval '25 days'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.qc_run (id, hospital_id, instrument, test_code, level, observed_value, target_mean, target_sd, westgard_rules, status, note, run_by, run_at)
SELECT pg_temp.sq_id('labqc-'||h.hcode||'-'||n.n), h.hid, 'Beckman AU680', CASE n.n WHEN 1 THEN 'CREAT' WHEN 2 THEN 'KFT' ELSE 'LFT' END,
       CASE n.n WHEN 1 THEN 'LOW' WHEN 2 THEN 'NORMAL' ELSE 'HIGH' END, 0.9 + n.n*0.2, 0.95 + n.n*0.2, 0.05, '1-2s within control',
       'ACCEPTED', 'Daily internal quality control run within Westgard limits',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Lab%' LIMIT 1), now() - ((n.n) || ' days')::interval
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.analyzer_check_log (id, hospital_id, protocol, mode, status, issues, detail, checked_by, checked_at)
SELECT pg_temp.sq_id('labancheck-'||h.hcode), h.hid, 'ASTM_E1394', 'SANDBOX', 'OK', '[]'::jsonb, 'Analyzer connectivity and message protocol check passed',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Lab%' LIMIT 1), now() - interval '6 hours'
FROM _h h
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _pspec AS
SELECT h.hcode, h.hid, h.pfx, n.n, pg_temp.sq_id('pspec-'||h.hcode||'-'||n.n) AS spec_id,
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1) AS pid
FROM _h h CROSS JOIN (VALUES (1),(2),(3),(4),(5),(6)) AS n(n);

INSERT INTO laboratory.path_specimen (id, hospital_id, patient_id, accession_no, specimen_type, site, gross_description, grossed_by, grossed_at, status, diagnosis_code, diagnosis_text, signed_by, signed_at)
SELECT ps.spec_id, ps.hid, ps.pid, 'PS-'||ps.pfx||'-'||lpad(ps.n::text,4,'0'),
       CASE ps.n%3 WHEN 0 THEN 'core biopsy' WHEN 1 THEN 'resection specimen' ELSE 'excision biopsy' END,
       CASE ps.n%3 WHEN 0 THEN 'Breast' WHEN 1 THEN 'Colon' ELSE 'Lymph node' END,
       'Received in formalin, representative sections submitted for histopathology', ps.hid, now() - interval '5 days', 'signed',
       CASE ps.n%3 WHEN 0 THEN 'C50' WHEN 1 THEN 'C18' ELSE 'C77' END,
       CASE ps.n%3 WHEN 0 THEN 'Invasive ductal carcinoma of breast' WHEN 1 THEN 'Adenocarcinoma of colon' ELSE 'Reactive lymphoid hyperplasia' END,
       ps.hid, now() - interval '4 days'
FROM _pspec ps
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.path_slide (id, hospital_id, specimen_id, slide_no, stain, status, ready_at)
SELECT pg_temp.sq_id('pslide-'||ps.hcode||'-'||ps.n||'-'||s.n), ps.hid, ps.spec_id, s.n,
       CASE s.n WHEN 1 THEN 'H&E' ELSE 'IHC - ER/PR/HER2' END, 'ready', now() - interval '4 days' + ((s.n) || ' hours')::interval
FROM _pspec ps CROSS JOIN (VALUES (1),(2)) AS s(n)
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _micro AS
SELECT h.hcode, h.hid, pg_temp.sq_id('micro-'||h.hcode) AS culture_id,
       (SELECT lo.id FROM laboratory.lab_order lo WHERE lo.hospital_id=h.hid ORDER BY lo.ordered_at LIMIT 1) AS lab_id
FROM _h h;

INSERT INTO laboratory.micro_culture (id, hospital_id, lab_order_id, specimen_type, status, organism_code, organism_name, identified_at, identified_by, finalized_at, finalized_by, notes)
SELECT m.culture_id, m.hid, m.lab_id, 'Blood', 'finalized', 'ECOLI', 'Escherichia coli', now() - interval '2 days',
       (SELECT user_id FROM _staff st WHERE st.hcode=m.hcode AND st.designation LIKE '%Pathologist%' LIMIT 1),
       now() - interval '1 day', (SELECT user_id FROM _staff st WHERE st.hcode=m.hcode AND st.designation LIKE '%Pathologist%' LIMIT 1),
       'Blood culture grew Escherichia coli; sensitivity reported'
FROM _micro m WHERE m.lab_id IS NOT NULL
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.micro_ast (id, hospital_id, culture_id, antibiotic_code, antibiotic_name, susceptibility, mic, panel)
SELECT pg_temp.sq_id('microast-'||m.hcode||'-'||a.n), m.hid, m.culture_id, a.code, a.name, a.susc, a.mic, 'Enterobacterales'
FROM _micro m
CROSS JOIN (VALUES (1,'MEROPENEM','Meropenem','S',0.5),(2,'CEFTRIAXONE','Ceftriaxone','R',32),(3,'PIPTAZO','Piperacillin-Tazobactam','S',4)) AS a(n,code,name,susc,mic)
ON CONFLICT DO NOTHING;

INSERT INTO laboratory.synoptic_report (id, hospital_id, template_code, template_name, subject_type, path_specimen_id, lab_order_id, patient_id, data, status, signed_by, signed_at)
SELECT pg_temp.sq_id('synrep-'||ps.hcode||'-'||ps.n), ps.hid,
       CASE WHEN ps.n%2=0 THEN 'BREAST-RESECTION' ELSE 'COLON-RESECTION' END,
       CASE WHEN ps.n%2=0 THEN 'Breast Carcinoma Resection Synoptic Report' ELSE 'Colon Carcinoma Resection Synoptic Report' END,
       'HISTO', ps.spec_id, NULL, ps.pid,
       CASE WHEN ps.n%2=0 THEN '{"tumourSizeMm":22,"histology":"Invasive ductal carcinoma","grade":2,"margins":"free","nodesPositive":1,"nodesExamined":12,"stage":"pT2N1aM0"}'::jsonb
            ELSE '{"tumourSizeMm":35,"histology":"Adenocarcinoma","grade":2,"margins":"free","nodesPositive":2,"nodesExamined":14,"stage":"pT3N1bM0"}'::jsonb END,
       'FINAL', ps.hid, now() - interval '3 days'
FROM _pspec ps WHERE ps.n <= 4
ON CONFLICT (id) DO NOTHING;

INSERT INTO radiology.dicom_config (id, hospital_id, config_type, name, ae_title, host, port, tls_enabled, pacs_url, mwl_enabled, notes, is_active)
SELECT pg_temp.sq_id('dicomcfg-'||h.hcode||'-'||c.ctype), h.hid, c.ctype, c.name, 'SQUAMED_'||h.pfx||'_'||c.ctype, 'pacs.squamed.in', c.port, true,
       'https://pacs.squamed.in/dicomweb', true, 'DICOM configuration for PACS and modality worklist', true
FROM _h h
CROSS JOIN (VALUES ('PACS','PACS Server',8042),('MWL','Modality Worklist',4242)) AS c(ctype,name,port)
ON CONFLICT DO NOTHING;

INSERT INTO radiology.connector_check_log (id, hospital_id, connector_type, mode, status, issues, detail, checked_by, checked_at)
SELECT pg_temp.sq_id('radcheck-'||h.hcode||'-'||n.n), h.hid, CASE WHEN n.n=1 THEN 'PACS' ELSE 'MWL' END, 'SANDBOX', 'OK', '[]'::jsonb,
       'DICOM connector connectivity check passed', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Radiographer%' LIMIT 1), now() - interval '5 hours'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _telerad AS
SELECT h.hcode, h.hid, pg_temp.sq_id('telcred-'||h.hcode) AS cred_id,
       COALESCE((SELECT user_id FROM _doc d WHERE d.hcode=h.hcode AND d.dcode='RAD' LIMIT 1), (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)) AS rad_user_id,
       COALESCE((SELECT dname FROM _doc d WHERE d.hcode=h.hcode AND d.dcode='RAD' LIMIT 1), 'Dr Priya Sharma') AS rad_name,
       (SELECT d.reg_no FROM _doc d WHERE d.hcode=h.hcode AND d.dcode='RAD' LIMIT 1) AS reg_no
FROM _h h;

INSERT INTO radiology.teleradiologist_credential (id, hospital_id, user_id, radiologist_name, registration_no, council, qualification, valid_until, status, payout_rate_inr, payout_mode, notes)
SELECT t.cred_id, t.hid, t.rad_user_id, t.rad_name, COALESCE(t.reg_no, 'RMP-TR-'||t.hcode), 'State Medical Council', 'MBBS, MD (Radiology)', DATE '2028-12-31',
       'ACTIVE', 600, 'per_case', 'Teleradiology reporting credential'
FROM _telerad t
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _telerad_assign AS
SELECT r.hcode, r.hid, r.rad_id, r.rn, pg_temp.sq_id('telassign-'||r.hcode||'-'||r.rn) AS assign_id, t.cred_id, t.rad_user_id, t.rad_name
FROM _radord2 r JOIN _telerad t ON t.hid=r.hid
WHERE r.rn IN (2,3);

INSERT INTO radiology.teleradiology_assignment (id, hospital_id, order_id, assigned_to, assigned_by, assigned_at, status, remote_organization, due_at, accepted_at, started_at, completed_at, notes)
SELECT a.assign_id, a.hid, a.rad_id, a.rad_user_id,
       (SELECT user_id FROM _staff st WHERE st.hcode=a.hcode LIMIT 1), now() - interval '2 days',
       CASE WHEN a.rn=2 THEN 'COMPLETED' ELSE 'ACCEPTED' END, 'Squamed Teleradiology Network', now() - interval '1 day',
       now() - interval '2 days' + interval '30 minutes', now() - interval '2 days' + interval '1 hour',
       CASE WHEN a.rn=2 THEN now() - interval '1 day' ELSE NULL END, 'After-hours teleradiology assignment'
FROM _telerad_assign a
ON CONFLICT DO NOTHING;

INSERT INTO radiology.teleradiology_payout (id, hospital_id, assignment_id, credential_id, teleradiologist_user_id, amount_inr, status, period_start, period_end, approved_by, approved_at, paid_at, payment_reference, notes)
SELECT pg_temp.sq_id('telpayout-'||a.hcode), a.hid, a.assign_id, a.cred_id, a.rad_user_id, 600,
       CASE WHEN a.rn=2 THEN 'PAID' ELSE 'PENDING' END, CURRENT_DATE - 30, CURRENT_DATE - 1,
       (SELECT user_id FROM _staff st WHERE st.hcode=a.hcode LIMIT 1), now() - interval '1 day',
       CASE WHEN a.rn=2 THEN now() - interval '1 day' ELSE NULL END, CASE WHEN a.rn=2 THEN 'NEFT-TEL-'||a.hcode ELSE NULL END, 'Teleradiology per-case payout'
FROM _telerad_assign a WHERE a.rn=2
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.transfusion_reaction (id, hospital_id, patient_id, transfusion_record_id, reaction_type, severity, onset_at, symptoms, actions, reported_by, resolution, resolved_by, resolved_at)
SELECT pg_temp.sq_id('transreact-'||h.hcode||'-11'), tr.hospital_id, tr.patient_id, tr.id, 'Febrile non-haemolytic', 'mild',
       tr.transfusion_started_at + interval '1 hour', 'Fever 38.2 C with chills', 'Transfusion stopped; paracetamol given; blood bank informed',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), 'Resolved with symptomatic treatment',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), tr.transfusion_started_at + interval '3 hours'
FROM _h h JOIN bloodbank.transfusion_record tr ON tr.id = pg_temp.sq_id('transfusion-'||h.hcode||'-11')
ON CONFLICT (id) DO NOTHING;

INSERT INTO bloodbank.hemovigilance_report (id, hospital_id, reaction_id, transfusion_record_id, patient_id, report_date, reporter_name, imputability, severity_grade, outcome, investigation_summary, blood_bank_comment, reported_to_authority, authority_ref, status, closed_at, recorded_by)
SELECT pg_temp.sq_id('hemovig-'||h.hcode), tr.hospital_id, pg_temp.sq_id('transreact-'||h.hcode||'-11'), tr.id, tr.patient_id,
       CURRENT_DATE - 1, 'Dr Treating Consultant', 'Possible', 'Grade 1', 'Recovered', 'No clerical error; unit culture sterile', 'Reported as febrile non-haemolytic reaction',
       true, 'HV-'||h.pfx||'-2026-01', 'closed', tr.transfusion_started_at + interval '5 hours',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h JOIN bloodbank.transfusion_record tr ON tr.id = pg_temp.sq_id('transfusion-'||h.hcode||'-11')
ON CONFLICT (id) DO NOTHING;

-- Patient documents, notes, episodes, problem lists, referrals, external referrals
INSERT INTO patient.document (id, hospital_id, patient_id, name, category, content_type, size_bytes, storage_key, document_type, capture_source, captured_at, ocr_status, ocr_text, ocr_confidence, ocr_language, verified, verified_by, verified_at, notes)
SELECT pg_temp.sq_id('pdoc-'||p.seq||'-'||n.n), p.hid, p.pid,
       CASE n.n WHEN 1 THEN 'Aadhaar card (masked)' ELSE 'Previous discharge summary' END,
       CASE n.n WHEN 1 THEN 'identity' ELSE 'clinical' END, 'application/pdf', 185000 + p.seq*100,
       'patients/'||p.pfx||'/'||p.seq||'/doc-'||n.n||'.pdf',
       CASE n.n WHEN 1 THEN 'id_proof' ELSE 'discharge_summary' END, 'kiosk', now() - interval '30 days',
       'completed', CASE n.n WHEN 1 THEN 'Aadhaar XXXX-XXXX-'||lpad((1000+p.seq)::text,4,'0') ELSE 'Discharge summary scanned and indexed' END,
       0.96, CASE p.hcode WHEN 'KOCHI' THEN 'ml' WHEN 'DEMO' THEN 'mr' ELSE 'hi' END, true,
       (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1), now() - interval '29 days', 'Patient uploaded identity/clinical document'
FROM _pat p CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE p.seq % 5 = 0
ON CONFLICT DO NOTHING;

INSERT INTO patient.patient_note (id, patient_id, author_id, title, body, is_flagged)
SELECT pg_temp.sq_id('pnote-'||p.seq), p.pid, (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1),
       'Patient counselling note', 'Explained diagnosis, medication schedule, red-flag symptoms and follow-up plan to patient and family.', p.seq % 9 = 0
FROM _pat p WHERE p.seq % 8 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO patient.episode_of_care (id, patient_id, period_type, start_date, end_date, reason, care_team, status)
SELECT pg_temp.sq_id('pepisode-'||p.seq), p.pid, 'chronic', CURRENT_DATE - (300 + p.seq), NULL, 'Ongoing chronic disease management', 'General Medicine team', 'active'
FROM _pat p WHERE p.seq % 7 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.problem_list (id, hospital_id, patient_id, code, system, description, onset_date, status, priority, notes, recorded_by, recorded_at)
SELECT pg_temp.sq_id('pprob-'||p.seq), p.hid, p.pid,
       CASE p.seq%4 WHEN 0 THEN 'E11' WHEN 1 THEN 'I10' WHEN 2 THEN 'J45' ELSE 'M17' END, 'ICD-10',
       CASE p.seq%4 WHEN 0 THEN 'Type 2 diabetes mellitus' WHEN 1 THEN 'Essential hypertension' WHEN 2 THEN 'Bronchial asthma' ELSE 'Osteoarthritis of knee' END,
       CURRENT_DATE - (400 + p.seq), 'active', CASE WHEN p.seq%5=0 THEN 'high' ELSE 'medium' END, 'Active problem list entry',
       (SELECT user_id FROM _doc d WHERE d.hcode=p.hcode ORDER BY emp_id LIMIT 1), now() - interval '10 days'
FROM _pat p WHERE p.seq % 4 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.patient_history_entry (id, hospital_id, patient_id, history_type, category, description, onset_date, status, notes, recorded_by, recorded_at)
SELECT pg_temp.sq_id('phist-'||p.seq), p.hid, p.pid, 'past_medical', 'medical', 'No prior hospitalisation or major surgery',
       CURRENT_DATE - 500, 'active', 'History recorded during registration', (SELECT user_id FROM _staff st WHERE st.hcode=p.hcode LIMIT 1), now() - interval '15 days'
FROM _pat p WHERE p.seq % 5 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.referral (id, hospital_id, encounter_id, patient_id, from_doctor_id, to_department_id, to_specialty, target_facility, reason, urgency, status, notes)
SELECT pg_temp.sq_id('cliref-'||i.hcode||'-'||i.seq), i.hid, i.enc_id, i.pid, i.doc_id,
       (SELECT did FROM _d d WHERE d.hcode=i.hcode AND d.dcode='CARD' LIMIT 1), 'Cardiology', NULL,
       'Cardiology opinion for perioperative risk assessment', 'routine', 'completed', 'Referral reviewed by cardiologist'
FROM _ipd i WHERE i.seq % 7 = 0 AND i.dcode <> 'CARD'
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.referral_packet (id, hospital_id, referral_id, encounter_id, patient_id, target_facility, referral_level, reason_for_referral, diagnosis_summary, vitals_snapshot_json, investigations_summary, treatment_given, medications_json, allergies, pregnancy_status, consent_obtained, transport_mode, receiving_facility_contact, referring_doctor_id, referring_doctor_name, referring_doctor_registration, packet_status, sent_at, notes)
SELECT pg_temp.sq_id('clirefpkt-'||i.hcode||'-'||i.seq), i.hid, pg_temp.sq_id('cliref-'||i.hcode||'-'||i.seq), i.enc_id, i.pid,
       'Squamed Group Tertiary Centre', 'secondary', 'Cardiology opinion for perioperative risk assessment', i.dx_name,
       '{"bp":"120/76","hr":78,"spo2":97}', 'ECG and 2D echo reports attached', 'Optimised on medical therapy', '[]', 'No known allergy', 'not_applicable',
       true, 'hospital_ambulance', '+91 20 6720 4500', i.doc_id, i.dname, (SELECT reg_no FROM _doc d WHERE d.user_id=i.doc_id LIMIT 1), 'sent', now() - interval '2 days', 'Referral packet shared with receiving facility'
FROM _ipd i WHERE i.seq % 7 = 0 AND i.dcode <> 'CARD'
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _extref AS
SELECT h.hcode, h.hid, h.pfx, n.n, pg_temp.sq_id('extref-'||h.hcode||'-'||n.n) AS ref_id,
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1) AS pid
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n);

INSERT INTO reception.external_referral (id, hospital_id, patient_id, referral_number, referral_date, referring_doctor_name, referring_doctor_registration, referring_hospital, referring_phone, referring_email, referred_to_department_id, referred_to_doctor_name, referred_to_facility, diagnosis, reason, referral_letter, status, tracking_notes, closed_at)
SELECT r.ref_id, r.hid, r.pid, 'EREF-'||r.pfx||'-'||lpad(r.n::text,4,'0'), CURRENT_DATE - r.n*5,
       'Dr Referring Physician', 'RMP-EXT-'||r.n, CASE r.n WHEN 1 THEN 'Primary Health Centre, '||r.hcode ELSE 'District Hospital' END,
       '+91 98220 7710'||r.n, 'referral@phc.in', (SELECT did FROM _d d WHERE d.hcode=r.hcode AND d.dcode='IM' LIMIT 1),
       'Dr Arjun Menon', 'Squamed Hospital', 'Referred for specialist evaluation', 'Second opinion and further management',
       'Patient referred with clinical summary and investigation reports', 'closed', 'Consultation completed and reply sent to referring doctor', now() - interval '1 day'
FROM _extref r
ON CONFLICT DO NOTHING;

INSERT INTO reception.external_referral_commission (id, hospital_id, referral_id, referring_doctor_name, referring_doctor_registration, referring_hospital, commission_type, commission_value, base_amount_inr, commission_amount_inr, payout_status, payout_date, payout_reference, notes)
SELECT pg_temp.sq_id('extcomm-'||r.hcode||'-'||r.n), r.hid, r.ref_id, 'Dr Referring Physician', 'RMP-EXT-'||r.n,
       CASE r.n WHEN 1 THEN 'Primary Health Centre' ELSE 'District Hospital' END, 'percentage', 10, 15000, 1500,
       CASE WHEN r.n=1 THEN 'paid' ELSE 'pending' END, CASE WHEN r.n=1 THEN CURRENT_DATE - 1 ELSE NULL END,
       CASE WHEN r.n=1 THEN 'NEFT-COMM-'||r.hcode ELSE NULL END, 'Referral commission as per agreement'
FROM _extref r
ON CONFLICT (id) DO NOTHING;

INSERT INTO reception.visit_pass (id, hospital_id, visit_id, patient_id, pass_number, visitor_name, relation, phone, id_reference, status, issued_at, returned_at)
SELECT pg_temp.sq_id('visitpass-'||i.hcode||'-'||i.seq), i.hid, i.visit_id, i.pid, 'OVP-'||i.pfx||'-'||lpad(i.seq::text,4,'0'),
       i.pname, 'attendant', i.pphone, 'AADHAAR XXXX-XXXX-'||lpad((1000+i.seq)::text,4,'0'),
       CASE WHEN i.status='discharged' THEN 'returned' ELSE 'active' END, i.admitted_at, CASE WHEN i.status='discharged' THEN i.discharged_at ELSE NULL END
FROM _ipd i WHERE i.status='admitted'
ON CONFLICT (id) DO NOTHING;

-- Billing credit entries, admission requests/transfers, scheduling depth, ops mass casualty event, platform keys
INSERT INTO billing.patient_credit_entry (id, hospital_id, patient_id, entry_type, source_type, source_id, invoice_id, amount_qar, reason, occurred_at)
SELECT pg_temp.sq_id('patcredit-'||i.seq), i.hid, i.pid, 'CREDIT', 'invoice', pg_temp.sq_id('ipd-inv-'||i.seq), pg_temp.sq_id('ipd-inv-'||i.seq),
       i.estimated_cost, 'Inpatient charges posted to patient credit account', i.admitted_at
FROM _ipd i WHERE i.payer_type='credit' OR (i.status='discharged' AND i.seq % 13 = 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_request (id, hospital_id, patient_id, reason, priority, status, requested_by, decided_by, decided_at, admission_id, note)
SELECT pg_temp.sq_id('admreq-'||h.hcode||'-'||n.n), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1),
       'Planned elective admission for procedure', 'routine', 'approved',
       (SELECT user_id FROM _doc d WHERE d.hcode=h.hcode ORDER BY emp_id LIMIT 1),
       (SELECT user_id FROM _doc d WHERE d.hcode=h.hcode ORDER BY emp_id DESC LIMIT 1), now() - interval '2 days',
       (SELECT adm_id FROM _ipd i WHERE i.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1), 'Admission request approved and bed reserved'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_transfer (id, admission_id, from_bed_id, to_bed_id, reason, transferred_at, transferred_by)
SELECT pg_temp.sq_id('admtransfer-'||i.seq), i.adm_id, i.bed_id,
       (SELECT b.id FROM hospital_config.bed b WHERE b.hospital_id=i.hid AND b.id <> i.bed_id ORDER BY b.label OFFSET 20 LIMIT 1),
       'Step-down transfer after clinical improvement', i.admitted_at + interval '1 day', i.doc_id
FROM _ipd i WHERE (i.dcode='CARD' OR i.seq % 9 = 0) AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO scheduling.schedule_template (id, hospital_id, doctor_id, department_id, session_type, weekday, start_time, end_time, slot_minutes, capacity, valid_from, active)
SELECT pg_temp.sq_id('schtmpl-'||d.hcode||'-'||d.emp_id||'-'||n.n), d.hid, d.user_id, d.did,
       CASE WHEN n.n=1 THEN 'opd' ELSE 'opd' END, CASE WHEN n.n=1 THEN 1 ELSE 3 END,
       CASE WHEN n.n=1 THEN TIME '09:00' ELSE TIME '17:00' END, CASE WHEN n.n=1 THEN TIME '13:00' ELSE TIME '20:00' END,
       15, 24, CURRENT_DATE - 30, true
FROM _doc d CROSS JOIN (VALUES (1),(2)) AS n(n)
WHERE d.hcode='DEMO' OR d.hcode='KOCHI' AND n.n=1 OR d.hcode='DELHI' AND n.n=1
ON CONFLICT (id) DO NOTHING;

INSERT INTO scheduling.session_slot (id, hospital_id, template_id, doctor_id, department_id, session_type, slot_date, start_time, end_time, capacity, booked_count, no_show_count, status)
SELECT pg_temp.sq_id('slot-'||d.hcode||'-'||d.emp_id||'-'||s.n), d.hid, pg_temp.sq_id('schtmpl-'||d.hcode||'-'||d.emp_id||'-1'),
       d.user_id, d.did, 'opd', CURRENT_DATE + s.n, TIME '09:00' + ((s.n*15) || ' minutes')::interval,
       TIME '09:00' + ((s.n*15 + 15) || ' minutes')::interval, 1, CASE WHEN s.n<=2 THEN 1 ELSE 0 END, 0,
       CASE WHEN s.n<=2 THEN 'booked' ELSE 'open' END
FROM _doc d CROSS JOIN (VALUES (1),(2),(3)) AS s(n)
WHERE d.hcode='DEMO' AND d.dcode='IM'
ON CONFLICT DO NOTHING;

INSERT INTO scheduling.waitlist_entry (id, hospital_id, patient_id, doctor_id, department_id, priority, desired_date, status, notes)
SELECT pg_temp.sq_id('waitlist-'||h.hcode||'-'||n.n), h.hid, (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq OFFSET n.n LIMIT 1),
       (SELECT user_id FROM _doc d WHERE d.hcode=h.hcode ORDER BY emp_id LIMIT 1),
       (SELECT did FROM _d d WHERE d.hcode=h.hcode AND d.dcode='IM' LIMIT 1), 'routine', CURRENT_DATE + 3 + n.n, 'waiting',
       'Patient requested earlier appointment slot'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO scheduling.equipment_booking (id, hospital_id, equipment_name, equipment_code, patient_id, booked_from, booked_until, status, notes, booked_by)
SELECT pg_temp.sq_id('equipbook-'||h.hcode), h.hid, '128-slice CT Scanner', 'EQ-CT-01',
       (SELECT pid FROM _pat p WHERE p.hid=h.hid ORDER BY seq LIMIT 1), now() + interval '1 day', now() + interval '1 day 30 minutes',
       'booked', 'CT slot booked for inpatient', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Radiographer%' LIMIT 1)
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.mass_casualty_event (id, hospital_id, note, status, declared_by, declared_at, stood_down_at)
SELECT pg_temp.sq_id('opmci-'||h.hcode), h.hid, 'Mass casualty event declared and stood down after all casualties triaged', 'closed',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), now() - interval '12 days', now() - interval '12 days' + interval '4 hours'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_dev_api_key (id, hospital_id, developer_name, key_name, key_prefix, secret_hash, scopes, environment, status, expires_at, last_used_at)
SELECT pg_temp.sq_id('opsdevkey-'||h.hcode), h.hid, 'MedTech Integrations', 'Implant sync key', 'sq_dev_'||lower(h.pfx), md5('devkey-'||h.hcode), 'device:read,implant:write', 'sandbox', 'active', now() + interval '180 days', now() - interval '1 day'
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_listing_version (id, hospital_id, listing_code, listing_version, status, changelog, released_at, security_gate_passed, sandbox_key_prefix)
SELECT pg_temp.sq_id('opslistver-'||h.hcode), h.hid, 'MEDTECH-IMPLANT-SYNC', '1.2.0', 'published', 'Implant trace sync improvements', now() - interval '20 days', true, 'sq_sandbox_'||lower(h.pfx)
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_ops.ops_marketplace_billing (id, hospital_id, partner_id, listing_code, period_start, period_end, gross_amount, rev_share_percent, platform_fee, net_payout, currency, status, invoice_ref)
SELECT pg_temp.sq_id('opsmktbill-'||h.hcode), h.hid, pg_temp.sq_id('opspartner-'||h.hcode), 'MEDTECH-IMPLANT-SYNC',
       date_trunc('month', CURRENT_DATE - interval '1 month')::date, (date_trunc('month', CURRENT_DATE) - interval '1 day')::date,
       25000, 20, 5000, 20000, 'INR', 'paid', 'MKTINV-'||h.pfx||'-2026-01'
FROM _h h
ON CONFLICT (id) DO NOTHING;
