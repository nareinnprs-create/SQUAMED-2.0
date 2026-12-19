-- V299: Indian multispecialty hospital transactional demo data - foundation, patients, OPD, IPD, ED, pharmacy, diagnostics.
-- Idempotent: deterministic ids / natural keys with ON CONFLICT DO NOTHING. Compatible with V001-V298 and seed scripts.

CREATE OR REPLACE FUNCTION pg_temp.sq_id(txt text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$
  SELECT (substr(h,1,8)||'-'||substr(h,9,4)||'-4'||substr(h,14,3)||'-8'||substr(h,18,3)||'-'||substr(h,21,12))::uuid
  FROM (SELECT md5(txt) AS h) s
$$;

-- ---------- Hospitals (created only if the seed scripts have not run yet) ----------
INSERT INTO hospital_config.hospital (id, name, code, legal_name, country, region, city, address_line1, address_line2, postal_code, phone, email, license_number, timezone, currency, status, sandbox, benchmarks_opt_in)
VALUES
 (pg_temp.sq_id('hosp-DEMO'), 'Squamed Pune Multispecialty Hospital', 'DEMO', 'Squamed Healthcare Private Limited', 'India', 'Maharashtra', 'Pune', 'Survey No. 12, Baner Road, Baner', 'Near Balewadi High Street', '411045', '+91 20 6720 4500', 'care.pune@squamed.in', 'NABH-2024-0451 / MMCHS Reg 2019-1187', 'Asia/Kolkata', 'INR', 'active', false, true),
 (pg_temp.sq_id('hosp-DEMO-KOCHI'), 'Squamed Kochi Multispecialty Centre', 'DEMO-KOCHI', 'Squamed Healthcare Private Limited', 'India', 'Kerala', 'Kochi', 'NH 66, Kadavanthra Junction', 'Kadavanthra', '682020', '+91 484 280 1100', 'care.kochi@squamed.in', 'NABH-2023-0782 / KMC Reg 2015-4421', 'Asia/Kolkata', 'INR', 'active', false, true),
 (pg_temp.sq_id('hosp-DEMO-DELHI'), 'Squamed Delhi Clinic', 'DEMO-DELHI', 'Squamed Healthcare Private Limited', 'India', 'Delhi', 'New Delhi', 'C-12, Ring Road, Defence Colony', 'Defence Colony', '110024', '+91 11 4100 2200', 'care.delhi@squamed.in', 'NABH-2023-0319 / DMC Reg 2016-2207', 'Asia/Kolkata', 'INR', 'active', false, true)
ON CONFLICT (code) DO NOTHING;

CREATE TEMP TABLE _h AS
SELECT CASE code WHEN 'DEMO-KOCHI' THEN 'KOCHI' WHEN 'DEMO-DELHI' THEN 'DELHI' ELSE code END AS hcode,
       id AS hid, city, region AS state, postal_code AS pin,
       CASE code WHEN 'DEMO' THEN 'PUN' WHEN 'DEMO-KOCHI' THEN 'KOC' ELSE 'DEL' END AS pfx,
       CASE code WHEN 'DEMO' THEN '27AAECS1234A1Z5' WHEN 'DEMO-KOCHI' THEN '32AAECS1234A1Z8' ELSE '07AAECS1234A1Z2' END AS gstin
FROM hospital_config.hospital WHERE code IN ('DEMO','DEMO-KOCHI','DEMO-DELHI');

-- ---------- Departments & specialties ----------
INSERT INTO hospital_config.department (id, hospital_id, name, code, type, status, description)
SELECT pg_temp.sq_id('dept-'||h.hcode||'-'||d.code), h.hid, d.name, d.code, d.type, 'active', d.descr
FROM _h h
CROSS JOIN (VALUES
 ('IM','General Medicine','outpatient','Internal medicine outpatient and inpatient services'),
 ('SURG','General Surgery','surgical','General and laparoscopic surgery'),
 ('OBG','Obstetrics & Gynaecology','obstetrics','Antenatal, delivery and gynaecology care'),
 ('EMER','Emergency','emergency','24x7 emergency and trauma care'),
 ('CARD','Cardiology','cardiology','Interventional and non-invasive cardiology'),
 ('NEURO','Neurology','neurology','Stroke, epilepsy and neurology clinic'),
 ('ORTHO','Orthopaedics','orthopaedics','Trauma, joint replacement and sports injury'),
 ('ONCO','Oncology','oncology','Medical oncology and day-care chemotherapy'),
 ('NEPH','Nephrology & Dialysis','nephrology','Nephrology clinic and haemodialysis unit'),
 ('PAED','Paediatrics & NICU','paediatrics','Paediatric ward, OPD and NICU'),
 ('ICU','Critical Care & ICU','critical-care','Intensive care, ventilated and step-down beds'),
 ('ANES','Anaesthesiology','anaesthesiology','Operation theatre anaesthesia and pain service'),
 ('RAD','Radiology','radiology','X-ray, ultrasound, CT and MRI'),
 ('PATH','Pathology','pathology','Laboratory medicine and histopathology'),
 ('ENT','ENT','ent','Ear, nose and throat clinic'),
 ('OPHTH','Ophthalmology','ophthalmology','Eye clinic and cataract surgery'),
 ('DERM','Dermatology','dermatology','Skin, hair and nail clinic'),
 ('PSYCH','Psychiatry','psychiatry','Mental health outpatient services'),
 ('PHYSIO','Physiotherapy','physiotherapy','Rehabilitation and physiotherapy'),
 ('DENTAL','Dental','dental','Dental surgery and conservative dentistry')
) AS d(code,name,type,descr)
ON CONFLICT DO NOTHING;

INSERT INTO hospital_config.specialty (id, hospital_id, name, code, department_id, description)
SELECT pg_temp.sq_id('spec-'||d.hospital_id||'-'||d.code), d.hospital_id, d.name, 'SP-'||d.code, d.id, d.description
FROM hospital_config.department d JOIN _h h ON h.hid = d.hospital_id
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _d AS
SELECT h.hcode, d.code AS dcode, d.id AS did, d.name AS dname
FROM hospital_config.department d JOIN _h h ON h.hid = d.hospital_id;

-- ---------- Wards, rooms, beds (62 per hospital, aligned with seed-demo-master codes) ----------
INSERT INTO hospital_config.ward (id, hospital_id, department_id, name, code, type, room_count, bed_count)
SELECT pg_temp.sq_id('ward-'||h.hcode||'-'||w.code), h.hid,
       (SELECT id FROM hospital_config.department d WHERE d.hospital_id = h.hid AND d.code = w.dept LIMIT 1),
       w.name, w.code, w.type, w.rooms, w.beds
FROM _h h
CROSS JOIN (VALUES
 ('W-GEN','General Medicine Ward','general','IM',6,18),
 ('W-SURG','Surgical Ward','surgical','SURG',3,12),
 ('W-ICU','Intensive Care Unit','icu','ICU',1,8),
 ('W-NICU','Neonatal ICU','nicu','PAED',1,4),
 ('W-MAT','Maternity Ward','maternity','OBG',2,6),
 ('W-DIAL','Dialysis Unit','dialysis','NEPH',1,4),
 ('W-ONCO','Oncology Day Care','oncology','ONCO',1,4),
 ('W-PED','Paediatric Ward','pediatric','PAED',1,6)
) AS w(code,name,type,dept,rooms,beds)
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.ward x WHERE x.hospital_id=h.hid AND x.code=w.code);

INSERT INTO hospital_config.room (id, hospital_id, ward_id, floor, name, code, type, max_beds, tariff_per_day)
SELECT pg_temp.sq_id('room-'||h.hcode||'-'||r.rcode), h.hid,
       (SELECT w.id FROM hospital_config.ward w WHERE w.hospital_id=h.hid AND w.code=r.wcode LIMIT 1),
       r.floor, r.rname, r.rcode, r.rtype, r.maxbeds, r.tariff
FROM _h h
CROSS JOIN (VALUES
 ('W-GEN','R-GEN-A','General Ward A','general',6,1500,1),
 ('W-GEN','R-GEN-B','General Ward B','general',6,1500,1),
 ('W-GEN','R-SEMI-A','Semi-Private Room 101','semi-private',2,3000,1),
 ('W-GEN','R-SEMI-B','Semi-Private Room 102','semi-private',2,3000,1),
 ('W-GEN','R-PVT-A','Private Room 201','private',1,5000,2),
 ('W-GEN','R-PVT-B','Private Suite 202','private',1,8000,2),
 ('W-SURG','R-SURG-GEN','Surgical General Ward','general',6,1800,2),
 ('W-SURG','R-SURG-SEMI','Surgical Semi-Private','semi-private',4,3500,2),
 ('W-SURG','R-SURG-PVT','Surgical Private Room','private',2,5500,2),
 ('W-ICU','R-ICU','ICU Bay','icu',8,7500,3),
 ('W-NICU','R-NICU','NICU Bay','nicu',4,6000,3),
 ('W-MAT','R-MAT-GEN','Maternity General Ward','general',4,2000,4),
 ('W-MAT','R-MAT-PVT','Maternity Private Suite','private',2,5000,4),
 ('W-DIAL','R-DIAL','Dialysis Bay','dialysis',4,2500,3),
 ('W-ONCO','R-ONCO','Oncology Day-Care Bay','oncology',4,3500,4),
 ('W-PED','R-PED','Paediatric Ward','pediatric',6,1800,4)
) AS r(wcode,rcode,rname,rtype,maxbeds,tariff,floor)
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.room x WHERE x.hospital_id=h.hid AND x.code=r.rcode);

INSERT INTO hospital_config.bed (id, hospital_id, ward_id, room_id, label, type, status, isolation_type, gender_policy)
SELECT pg_temp.sq_id('bed-'||h.hcode||'-'||r.rcode||'-B'||lpad(g.n::text,2,'0')), h.hid,
       (SELECT w.id FROM hospital_config.ward w WHERE w.hospital_id=h.hid AND w.code=r.wcode LIMIT 1),
       (SELECT rm.id FROM hospital_config.room rm WHERE rm.hospital_id=h.hid AND rm.code=r.rcode LIMIT 1),
       r.rcode||'-B'||lpad(g.n::text,2,'0'), 'standard', 'available',
       CASE WHEN r.rcode='R-ICU' THEN 'CONTACT' WHEN r.rcode='R-NICU' THEN 'PROTECTIVE' ELSE 'NONE' END,
       CASE WHEN r.rcode IN ('R-MAT-GEN','R-MAT-PVT','R-PED','R-NICU') THEN 'FEMALE' ELSE 'ANY' END
FROM _h h
CROSS JOIN (VALUES
 ('W-GEN','R-GEN-A',6),('W-GEN','R-GEN-B',6),('W-GEN','R-SEMI-A',2),('W-GEN','R-SEMI-B',2),('W-GEN','R-PVT-A',1),('W-GEN','R-PVT-B',1),
 ('W-SURG','R-SURG-GEN',6),('W-SURG','R-SURG-SEMI',4),('W-SURG','R-SURG-PVT',2),
 ('W-ICU','R-ICU',8),('W-NICU','R-NICU',4),('W-MAT','R-MAT-GEN',4),('W-MAT','R-MAT-PVT',2),
 ('W-DIAL','R-DIAL',4),('W-ONCO','R-ONCO',4),('W-PED','R-PED',6)
) AS r(wcode,rcode,maxbeds)
CROSS JOIN LATERAL generate_series(1, r.maxbeds) AS g(n)
ON CONFLICT DO NOTHING;

-- ---------- Doctor & support staff users / employee directory ----------
CREATE TEMP TABLE _staff_specs (
  hcode text, code text, role_name text, first_name text, last_name text, gender text,
  designation text, dept_code text, qualification text, reg_no text
);
INSERT INTO _staff_specs VALUES
 ('DEMO','DOC-01','DOCTOR','Arjun','Menon','male','Consultant Physician','IM','MBBS, MD (Internal Medicine)','RMP-1001'),
 ('DEMO','DOC-02','DOCTOR','Kavita','Deshmukh','female','Consultant Cardiologist','CARD','MBBS, MD, DM (Cardiology)','RMP-1002'),
 ('DEMO','DOC-03','DOCTOR','Rohan','Kulkarni','male','Consultant Neurologist','NEURO','MBBS, MD, DM (Neurology)','RMP-1003'),
 ('DEMO','DOC-04','DOCTOR','Sneha','Iyer','female','Consultant Obstetrician & Gynaecologist','OBG','MBBS, MS (OBG)','RMP-1004'),
 ('DEMO','DOC-05','DOCTOR','Vikram','Patil','male','Consultant Orthopaedic Surgeon','ORTHO','MBBS, MS (Orthopaedics)','RMP-1005'),
 ('DEMO','DOC-06','DOCTOR','Ananya','Reddy','female','Consultant Paediatrician','PAED','MBBS, MD (Paediatrics)','RMP-1006'),
 ('DEMO','DOC-07','DOCTOR','Imran','Shaikh','male','Consultant Nephrologist','NEPH','MBBS, MD, DM (Nephrology)','RMP-1007'),
 ('DEMO','DOC-08','DOCTOR','Meera','Nair','female','Consultant Oncologist','ONCO','MBBS, MD, DM (Medical Oncology)','RMP-1008'),
 ('DEMO','DOC-09','DOCTOR','Sanjay','Gupta','male','Consultant Anaesthesiologist','ANES','MBBS, MD (Anaesthesiology)','RMP-1009'),
 ('DEMO','DOC-10','DOCTOR','Priya','Sharma','female','Consultant Radiologist','RAD','MBBS, MD (Radiology)','RMP-1010'),
 ('DEMO','DOC-11','DOCTOR','Neha','Joshi','female','Consultant Pathologist','PATH','MBBS, MD (Pathology)','RMP-1011'),
 ('DEMO','DOC-12','DOCTOR','Rajesh','Khanna','male','Consultant General Surgeon','SURG','MBBS, MS (General Surgery)','RMP-1012'),
 ('DEMO','NUR-01','NURSE','Lakshmi','Pillai','female','Nursing Superintendent','ICU','GNM, BSc Nursing',NULL),
 ('DEMO','NUR-02','NURSE','Fatima','Khan','female','Staff Nurse - ICU','ICU','GNM',NULL),
 ('DEMO','PHAR-01','PHARMACIST','Ravi','Kulkarni','male','Chief Pharmacist','IM','BPharm','MH-PH-2041'),
 ('DEMO','LAB-01','LAB_TECHNICIAN','Sunita','Rao','female','Senior Lab Technician','PATH','DMLT',NULL),
 ('DEMO','RADT-01','RADIOLOGY_TECHNICIAN','Amit','Singh','male','Radiographer','RAD','BSc Radiography',NULL),
 ('DEMO','BIL-01','BILLING_STAFF','Suresh','Chawla','male','Front Office Executive','IM','BCom',NULL),
 ('DEMO','FIN-01','FINANCE_MANAGER','Nilesh','Bhatt','male','Finance Manager','IM','MBA Finance, CA',NULL),
 ('DEMO','HR-01','HR_ADMIN','Shubhangi','Jadhav','female','HR Manager','IM','MBA HR',NULL),
 ('KOCHI','DOC-01','DOCTOR','Anand','Krishnan','male','Consultant Physician','IM','MBBS, MD (Internal Medicine)','KL-23456'),
 ('KOCHI','DOC-02','DOCTOR','Lakshmi','Menon','female','Consultant Obstetrician & Gynaecologist','OBG','MBBS, MS (OBG)','KL-23457'),
 ('KOCHI','DOC-03','DOCTOR','Thomas','Varghese','male','Consultant General Surgeon','SURG','MBBS, MS (General Surgery)','KL-23458'),
 ('KOCHI','DOC-04','DOCTOR','Reshma','Pillai','female','Consultant Paediatrician','PAED','MBBS, MD (Paediatrics)','KL-23459'),
 ('KOCHI','DOC-05','DOCTOR','Suresh','Kumar','male','Consultant Cardiologist','CARD','MBBS, MD, DM (Cardiology)','KL-23460'),
 ('KOCHI','DOC-06','DOCTOR','Fathima','Beevi','female','Consultant Pathologist','PATH','MBBS, MD (Pathology)','KL-23461'),
 ('KOCHI','DOC-07','DOCTOR','Anil','Joseph','male','Consultant Orthopaedic Surgeon','ORTHO','MBBS, MS (Orthopaedics)','KL-23462'),
 ('KOCHI','DOC-08','DOCTOR','Devi','Nair','female','Consultant Oncologist','ONCO','MBBS, MD, DM (Medical Oncology)','KL-23463'),
 ('KOCHI','NUR-01','NURSE','Anitha','Thomas','female','Staff Nurse','IM','GNM',NULL),
 ('KOCHI','PHAR-01','PHARMACIST','Latha','Pillai','female','Pharmacist','IM','BPharm','KL-PH-3312'),
 ('KOCHI','LAB-01','LAB_TECHNICIAN','Smitha','George','female','Lab Technician','PATH','DMLT',NULL),
 ('KOCHI','BIL-01','BILLING_STAFF','Meera','Nair','female','Front Office Executive','IM','BCom',NULL),
 ('DELHI','DOC-01','DOCTOR','Vikram','Sethi','male','Consultant Physician','IM','MBBS, MD (Internal Medicine)','DL-34567'),
 ('DELHI','DOC-02','DOCTOR','Sunita','Arora','female','Consultant Obstetrician & Gynaecologist','OBG','MBBS, MS (OBG)','DL-34568'),
 ('DELHI','DOC-03','DOCTOR','Harpreet','Singh','male','Consultant Orthopaedic Surgeon','ORTHO','MBBS, MS (Orthopaedics)','DL-34569'),
 ('DELHI','DOC-04','DOCTOR','Nidhi','Verma','female','Consultant Paediatrician','PAED','MBBS, MD (Paediatrics)','DL-34570'),
 ('DELHI','DOC-05','DOCTOR','Alok','Mittal','male','Consultant Cardiologist','CARD','MBBS, MD, DM (Cardiology)','DL-34571'),
 ('DELHI','DOC-06','DOCTOR','Ritu','Jain','female','Consultant Pathologist','PATH','MBBS, MD (Pathology)','DL-34572'),
 ('DELHI','DOC-07','DOCTOR','Sameer','Khan','male','Consultant General Surgeon','SURG','MBBS, MS (General Surgery)','DL-34573'),
 ('DELHI','DOC-08','DOCTOR','Pooja','Bansal','female','Consultant Oncologist','ONCO','MBBS, MD, DM (Medical Oncology)','DL-34574'),
 ('DELHI','NUR-01','NURSE','Pooja','Verma','female','Staff Nurse','IM','GNM',NULL),
 ('DELHI','PHAR-01','PHARMACIST','Rakesh','Gupta','male','Pharmacist','IM','BPharm','DL-PH-5510'),
 ('DELHI','LAB-01','LAB_TECHNICIAN','Nitin','Saxena','male','Lab Technician','PATH','DMLT',NULL),
 ('DELHI','BIL-01','BILLING_STAFF','Neelam','Kapoor','female','Front Office Executive','IM','BCom',NULL);

INSERT INTO identity.user (id, email, phone, password_hash, status, mfa_enabled, failed_login_attempts, auth_provider)
SELECT pg_temp.sq_id('user-'||s.hcode||'-'||s.code),
       lower(s.code)||'.'||lower(s.first_name)||'.'||lower(s.last_name)||'.'||h.pfx||'@squamed.in',
       '+91 9'||lpad(((abs(hashtext(s.hcode||s.code)) % 900000000)+100000000)::text, 9, '0'),
       crypt('Demo@12345', gen_salt('bf', 10)), 'active', false, 0, 'LOCAL'
FROM _staff_specs s JOIN _h h ON h.hcode = s.hcode
ON CONFLICT (email) DO NOTHING;

INSERT INTO identity.user_profile (id, user_id, first_name, last_name, display_name, language_preference, timezone, theme_preference, registration_number, qualification)
SELECT pg_temp.sq_id('uprof-'||s.hcode||'-'||s.code), u.id, s.first_name, s.last_name, s.first_name||' '||s.last_name,
       CASE s.hcode WHEN 'KOCHI' THEN 'ml' WHEN 'DEMO' THEN 'mr' ELSE 'hi' END, 'Asia/Kolkata', 'clinical', s.reg_no, s.qualification
FROM _staff_specs s
JOIN _h h ON h.hcode = s.hcode
JOIN identity.user u ON u.email = lower(s.code)||'.'||lower(s.first_name)||'.'||lower(s.last_name)||'.'||h.pfx||'@squamed.in'
WHERE NOT EXISTS (SELECT 1 FROM identity.user_profile p WHERE p.user_id = u.id);

INSERT INTO identity.user_role (id, user_id, role_id, hospital_id, department_id, scope)
SELECT pg_temp.sq_id('urole-'||s.hcode||'-'||s.code), u.id, r.id, h.hid, d.did, '{}'::jsonb
FROM _staff_specs s
JOIN _h h ON h.hcode = s.hcode
JOIN identity.user u ON u.email = lower(s.code)||'.'||lower(s.first_name)||'.'||lower(s.last_name)||'.'||h.pfx||'@squamed.in'
JOIN identity.role r ON r.name = s.role_name
LEFT JOIN _d d ON d.hcode = s.hcode AND d.dcode = s.dept_code
ON CONFLICT (id) DO NOTHING;

INSERT INTO master_data.employee (id, hospital_id, code, first_name, last_name, gender, phone, email, designation, department, qualification, license_number, license_expiry, is_active, user_id)
SELECT pg_temp.sq_id('emp-'||s.hcode||'-'||s.code), h.hid, 'TRX-'||h.pfx||'-'||s.code, s.first_name, s.last_name, s.gender,
       '+91 9'||lpad(((abs(hashtext(s.hcode||s.code)) % 900000000)+100000000)::text, 9, '0'),
       u.email, s.designation, d.dname, s.qualification, s.reg_no, CASE WHEN s.reg_no IS NOT NULL THEN DATE '2028-12-31' ELSE NULL END,
       true, u.id
FROM _staff_specs s
JOIN _h h ON h.hcode = s.hcode
JOIN identity.user u ON u.email = lower(s.code)||'.'||lower(s.first_name)||'.'||lower(s.last_name)||'.'||h.pfx||'@squamed.in'
LEFT JOIN _d d ON d.hcode = s.hcode AND d.dcode = s.dept_code
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _doc AS
SELECT h.hcode, h.hid, e.id AS emp_id, e.user_id, e.first_name||' '||e.last_name AS dname,
       substring(e.code from 'DOC-[0-9]+') AS dseq,
       (SELECT d.dcode FROM _d d WHERE d.hcode=h.hcode AND d.dname=e.department LIMIT 1) AS dcode,
       (SELECT d.did FROM _d d WHERE d.hcode=h.hcode AND d.dname=e.department LIMIT 1) AS did,
       e.license_number AS reg_no, e.qualification AS qual, e.email
FROM master_data.employee e JOIN _h h ON h.hid=e.hospital_id
WHERE e.code LIKE 'TRX-%' AND e.designation LIKE 'Consultant%' AND e.code LIKE '%DOC-%';

CREATE TEMP TABLE _staff AS
SELECT h.hcode, h.hid, e.id AS emp_id, e.user_id, e.first_name||' '||e.last_name AS sname, e.code, e.designation
FROM master_data.employee e JOIN _h h ON h.hid=e.hospital_id
WHERE e.code LIKE 'TRX-%';

-- ---------- Master catalogs used by transactions (aligned with seed-demo-master codes) ----------
INSERT INTO master_data.drug (id, code, name, generic_name, category, form, strength, unit, route, schedule, is_controlled, is_antibiotic, requires_prescription, is_active, hsn_code, gst_rate)
VALUES
 (pg_temp.sq_id('drug-PARA-500'),'PARA-500','Paracetamol','Paracetamol','Analgesic','Tablet','500 mg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-AMOX-500'),'AMOX-500','Amoxicillin','Amoxicillin','Antibiotic','Capsule','500 mg','capsule','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-AZITH-500'),'AZITH-500','Azithromycin','Azithromycin','Antibiotic','Tablet','500 mg','tablet','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-CEFT-1G'),'CEFT-1G','Ceftriaxone','Ceftriaxone','Antibiotic','Injection','1 g','vial','IV','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-AMOXCLAV-625'),'AMOXCLAV-625','Amoxicillin Clavulanate','Amoxicillin + Clavulanic Acid','Antibiotic','Tablet','625 mg','tablet','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-LEVO-500'),'LEVO-500','Levofloxacin','Levofloxacin','Antibiotic','Tablet','500 mg','tablet','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-METRO-400'),'METRO-400','Metronidazole','Metronidazole','Antibiotic','Tablet','400 mg','tablet','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-DOXY-100'),'DOXY-100','Doxycycline','Doxycycline','Antibiotic','Capsule','100 mg','capsule','oral','H',false,true,true,true,'3004',5),
 (pg_temp.sq_id('drug-IBU-400'),'IBU-400','Ibuprofen','Ibuprofen','Analgesic','Tablet','400 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-DICLO-50'),'DICLO-50','Diclofenac','Diclofenac','Analgesic','Tablet','50 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-TRAM-50'),'TRAM-50','Tramadol','Tramadol','Analgesic','Capsule','50 mg','capsule','oral','H',true,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-ONDA-4'),'ONDA-4','Ondansetron','Ondansetron','Antiemetic','Tablet','4 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-PANT-40'),'PANT-40','Pantoprazole','Pantoprazole','Gastro','Tablet','40 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-DOM-10'),'DOM-10','Domperidone','Domperidone','Antiemetic','Tablet','10 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-MET-500'),'MET-500','Metformin','Metformin','Antidiabetic','Tablet','500 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-GLIM-2'),'GLIM-2','Glimepiride','Glimepiride','Antidiabetic','Tablet','2 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-INSULIN-R'),'INSULIN-R','Insulin Human','Human Regular Insulin','Antidiabetic','Injection','100 IU/mL','vial','SC','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-AMLO-5'),'AMLO-5','Amlodipine','Amlodipine','Antihypertensive','Tablet','5 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-TELMI-40'),'TELMI-40','Telmisartan','Telmisartan','Antihypertensive','Tablet','40 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-LOSAR-50'),'LOSAR-50','Losartan','Losartan','Antihypertensive','Tablet','50 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-ATORVA-10'),'ATORVA-10','Atorvastatin','Atorvastatin','Statin','Tablet','10 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-ASA-75'),'ASA-75','Aspirin','Aspirin','Antiplatelet','Tablet','75 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-CLOPI-75'),'CLOPI-75','Clopidogrel','Clopidogrel','Antiplatelet','Tablet','75 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-FURO-40'),'FURO-40','Furosemide','Furosemide','Diuretic','Tablet','40 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-THYRO-50'),'THYRO-50','Levothyroxine','Levothyroxine','Hormone','Tablet','50 mcg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-PRED-10'),'PRED-10','Prednisolone','Prednisolone','Steroid','Tablet','10 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-DEXA-4'),'DEXA-4','Dexamethasone','Dexamethasone','Steroid','Injection','4 mg/mL','ampoule','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-SALB-2'),'SALB-2','Salbutamol','Salbutamol','Respiratory','Inhaler','100 mcg','inhaler','inhalation','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-BUDES-200'),'BUDES-200','Budesonide','Budesonide','Respiratory','Inhaler','200 mcg','inhaler','inhalation','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-CETI-10'),'CETI-10','Cetirizine','Cetirizine','Antihistamine','Tablet','10 mg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-DIAZ-5'),'DIAZ-5','Diazepam','Diazepam','Sedative','Tablet','5 mg','tablet','oral','H',true,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-WARF-5'),'WARF-5','Warfarin','Warfarin','Anticoagulant','Tablet','5 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-ENOX-40'),'ENOX-40','Enoxaparin','Enoxaparin','Anticoagulant','Injection','40 mg/0.4 mL','syringe','SC','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-NORAD-4'),'NORAD-4','Noradrenaline','Noradrenaline','ICU','Injection','4 mg/4 mL','ampoule','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-ORS-01'),'ORS-01','ORS','Oral Rehydration Salts','Electrolyte','Sachet','20.5 g','sachet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-IRON-FA'),'IRON-FA','Iron Folic Acid','Ferrous Fumarate + Folic Acid','Supplement','Tablet','100 mg + 500 mcg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-CALCIUM-500'),'CALCIUM-500','Calcium Carbonate','Calcium Carbonate + Vitamin D3','Supplement','Tablet','500 mg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-VITD-60K'),'VITD-60K','Vitamin D3','Cholecalciferol','Supplement','Sachet','60000 IU','sachet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-ZINC-20'),'ZINC-20','Zinc Sulphate','Zinc Sulphate','Supplement','Dispersible Tablet','20 mg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-ALBEN-400'),'ALBEN-400','Albendazole','Albendazole','Antiparasitic','Tablet','400 mg','tablet','oral','OTC',false,false,false,true,'3004',5),
 (pg_temp.sq_id('drug-FLUCO-150'),'FLUCO-150','Fluconazole','Fluconazole','Antifungal','Tablet','150 mg','tablet','oral','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-MORPH-10'),'MORPH-10','Morphine Sulphate','Morphine','Opioid Analgesic','Injection','10 mg/mL','ampoule','IV','X',true,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-FENT-100'),'FENT-100','Fentanyl Citrate','Fentanyl','Opioid Analgesic','Injection','100 mcg/2 mL','ampoule','IV','X',true,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-KETAM-50'),'KETAM-50','Ketamine','Ketamine','Anaesthetic','Injection','50 mg/mL','vial','IV','X',true,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-HYDRO-100'),'HYDRO-100','Hydrocortisone','Hydrocortisone','Steroid','Injection','100 mg','vial','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-HEPARIN-5000'),'HEPARIN-5000','Heparin Sodium','Heparin','Anticoagulant','Injection','5000 IU/mL','vial','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-CISPLAT-50'),'CISPLAT-50','Cisplatin','Cisplatin','Chemotherapy','Injection','50 mg/50 mL','vial','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-PACLI-300'),'PACLI-300','Paclitaxel','Paclitaxel','Chemotherapy','Injection','300 mg/50 mL','vial','IV','H',false,false,true,true,'3004',5),
 (pg_temp.sq_id('drug-EPO-4000'),'EPO-4000','Erythropoietin','Erythropoietin alfa','Dialysis','Injection','4000 IU','prefilled syringe','SC','H',false,false,true,true,'3004',5)
ON CONFLICT (code) DO NOTHING;

INSERT INTO master_data.lab_test (id, code, name, category, specimen_type, unit, reference_range, is_urgent, is_active, critical_low, critical_high, critical_sla_minutes)
VALUES
 (pg_temp.sq_id('lab-CBC'),'CBC','Complete Blood Count','Haematology','EDTA Blood','g/dL','13.0-17.0',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-HB'),'HB','Haemoglobin','Haematology','EDTA Blood','g/dL','13.0-17.0',false,true,7,20,60),
 (pg_temp.sq_id('lab-LFT'),'LFT','Liver Function Test','Biochemistry','Serum','U/L','Bilirubin 0.2-1.2; ALT 7-56',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-KFT'),'KFT','Kidney Function Test','Biochemistry','Serum','mg/dL','Urea 15-40; Creat 0.6-1.2',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-HBA1C'),'HBA1C','HbA1c','Biochemistry','EDTA Blood','%','4.0-5.6',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-LIPID'),'LIPID','Lipid Profile','Biochemistry','Serum','mg/dL','Total <200; LDL <100',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-TSH'),'TSH','Thyroid Stimulating Hormone','Immunoassay','Serum','mIU/L','0.4-4.0',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-TROPI'),'TROPI','Troponin I','Immunoassay','Serum','ng/mL','<0.04',true,true,NULL,0.5,30),
 (pg_temp.sq_id('lab-CRP'),'CRP','C-Reactive Protein','Immunoassay','Serum','mg/L','<5',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-PT'),'PT-INR','Prothrombin Time / INR','Haematology','Citrate Plasma','INR','0.8-1.2',true,true,NULL,4.0,30),
 (pg_temp.sq_id('lab-DDIMER'),'D-DIMER','D-Dimer','Haematology','Citrate Plasma','ng/mL','<500',true,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-UREA'),'UREA','Blood Urea','Biochemistry','Serum','mg/dL','15-40',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-CREAT'),'CREAT','Serum Creatinine','Biochemistry','Serum','mg/dL','0.6-1.2',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-NA'),'NA','Serum Sodium','Biochemistry','Serum','mmol/L','135-145',true,true,120,160,30),
 (pg_temp.sq_id('lab-K'),'K','Serum Potassium','Biochemistry','Serum','mmol/L','3.5-5.1',true,true,2.5,6.5,30),
 (pg_temp.sq_id('lab-ABG'),'ABG','Arterial Blood Gas','Biochemistry','Arterial Blood','pH','7.35-7.45',true,true,7.2,7.6,30),
 (pg_temp.sq_id('lab-LACT'),'LACTATE','Serum Lactate','Biochemistry','Plasma','mmol/L','0.5-2.2',true,true,NULL,4.0,30),
 (pg_temp.sq_id('lab-DENGUE'),'DENGUE-NS1','Dengue NS1 Antigen','Serology','Serum','Index','Negative',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-WIDAL'),'WIDAL','Widal Test','Serology','Serum','Titre','<1:80',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-MALARIA'),'MALARIA','Malaria Parasite Smear','Microbiology','EDTA Blood','/uL','Negative',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-URINE'),'URINE-RM','Urine Routine & Microscopy','Biochemistry','Urine','/hpf','WBC 0-5; RBC 0-2',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-CULTURE'),'BLOOD-CULTURE','Blood Culture & Sensitivity','Microbiology','Blood Culture Bottle','','No growth',true,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-TFT'),'TFT','Thyroid Function Test','Immunoassay','Serum','','TSH 0.4-4.0; T3 0.8-2.0; T4 5.1-14.1',false,true,NULL,NULL,60),
 (pg_temp.sq_id('lab-VITD'),'VITD','25-OH Vitamin D','Immunoassay','Serum','ng/mL','30-100',false,true,NULL,NULL,60)
ON CONFLICT (code) DO NOTHING;

INSERT INTO master_data.imaging_procedure (id, code, name, modality, body_part, preparation, price_qar, is_active)
VALUES
 (pg_temp.sq_id('img-XR-CHEST'),'XR-CHEST','X-ray Chest PA','X-RAY','Chest','No preparation',500,true),
 (pg_temp.sq_id('img-XR-KUB'),'XR-KUB','X-ray KUB','X-RAY','Abdomen','No preparation',550,true),
 (pg_temp.sq_id('img-XR-EXT'),'XR-EXTREMITY','X-ray Extremity','X-RAY','Limb','Remove jewellery',450,true),
 (pg_temp.sq_id('img-USG-ABD'),'USG-ABD','Ultrasound Abdomen & Pelvis','USG','Abdomen','Fasting 6 hours',1400,true),
 (pg_temp.sq_id('img-USG-OBS'),'USG-OBS','Obstetric Ultrasound','USG','Pelvis','Full bladder for early scan',1500,true),
 (pg_temp.sq_id('img-CT-HEAD'),'CT-HEAD','CT Head Plain','CT','Head','Remove metal objects',4500,true),
 (pg_temp.sq_id('img-CT-CHEST'),'CT-CHEST','CT Chest Plain','CT','Chest','No preparation',6500,true),
 (pg_temp.sq_id('img-CT-ABD'),'CT-ABD','CT Abdomen Contrast','CT','Abdomen','Fasting 4 hours; creatinine check',8500,true),
 (pg_temp.sq_id('img-MRI-BRAIN'),'MRI-BRAIN','MRI Brain Plain','MRI','Brain','No metal implants',9500,true),
 (pg_temp.sq_id('img-MRI-KNEE'),'MRI-KNEE','MRI Knee','MRI','Knee','No metal implants',10500,true),
 (pg_temp.sq_id('img-MAMMO'),'MAMMO','Mammography Bilateral','MAMMO','Breast','Avoid deodorant',2200,true),
 (pg_temp.sq_id('img-ECHO'),'ECHO','2D Echocardiography','USG','Heart','No preparation',2800,true)
ON CONFLICT (code) DO NOTHING;

INSERT INTO master_data.procedure_code (id, code, name, system, category, is_active)
VALUES
 (pg_temp.sq_id('proc-OTC'),'OTC','Over-the-counter medicines','LOCAL','Pharmacy',true),
 (pg_temp.sq_id('proc-CONS'),'CONS','Consultation','LOCAL','Consultation',true),
 (pg_temp.sq_id('proc-APP'),'APPENDECTOMY-LAP','Laparoscopic Appendectomy','ICD-9-PCS','Surgery',true),
 (pg_temp.sq_id('proc-CHOLE'),'CHOLECYSTECTOMY-LAP','Laparoscopic Cholecystectomy','ICD-9-PCS','Surgery',true),
 (pg_temp.sq_id('proc-HERNIA'),'HERNIOPLASTY','Inguinal Hernioplasty','ICD-9-PCS','Surgery',true),
 (pg_temp.sq_id('proc-TKR'),'TKR','Total Knee Replacement','ICD-9-PCS','Orthopaedics',true),
 (pg_temp.sq_id('proc-CABG'),'CABG','Coronary Artery Bypass Grafting','ICD-9-PCS','Cardiac Surgery',true),
 (pg_temp.sq_id('proc-PTCA'),'PTCA','Percutaneous Coronary Intervention','ICD-9-PCS','Cardiology',true),
 (pg_temp.sq_id('proc-LSCS'),'LSCS','Lower Segment Caesarean Section','ICD-9-PCS','Obstetrics',true),
 (pg_temp.sq_id('proc-NVD'),'NVD','Normal Vaginal Delivery','ICD-9-PCS','Obstetrics',true),
 (pg_temp.sq_id('proc-CATH'),'CATH','Cardiac Catheterisation','ICD-9-PCS','Cardiology',true),
 (pg_temp.sq_id('proc-DIAL'),'HAEMODIALYSIS','Haemodialysis Session','LOCAL','Nephrology',true),
 (pg_temp.sq_id('proc-CHEMO'),'CHEMO-DAYCARE','Chemotherapy Day-care','LOCAL','Oncology',true),
 (pg_temp.sq_id('proc-CATARACT'),'CATARACT-PHACO','Phacoemulsification Cataract Surgery','ICD-9-PCS','Ophthalmology',true),
 (pg_temp.sq_id('proc-ENDO'),'UGI-ENDOSCOPY','Upper GI Endoscopy','ICD-9-PCS','Gastroenterology',true)
ON CONFLICT (code) DO NOTHING;

INSERT INTO master_data.diagnosis_code (id, code, name, system, chapter, is_active)
VALUES
 (pg_temp.sq_id('dx-E11'),'E11','Type 2 diabetes mellitus','ICD-10','Endocrine',true),
 (pg_temp.sq_id('dx-I10'),'I10','Essential hypertension','ICD-10','Circulatory',true),
 (pg_temp.sq_id('dx-J18'),'J18','Pneumonia, organism unspecified','ICD-10','Respiratory',true),
 (pg_temp.sq_id('dx-A90'),'A90','Dengue fever','ICD-10','Infectious',true),
 (pg_temp.sq_id('dx-A01'),'A01','Typhoid and paratyphoid fevers','ICD-10','Infectious',true),
 (pg_temp.sq_id('dx-I21'),'I21','Acute myocardial infarction','ICD-10','Circulatory',true),
 (pg_temp.sq_id('dx-I63'),'I63','Cerebral infarction','ICD-10','Nervous',true),
 (pg_temp.sq_id('dx-N39'),'N39','Urinary tract infection','ICD-10','Genitourinary',true),
 (pg_temp.sq_id('dx-N18'),'N18','Chronic kidney disease','ICD-10','Genitourinary',true),
 (pg_temp.sq_id('dx-K80'),'K80','Cholelithiasis','ICD-10','Digestive',true),
 (pg_temp.sq_id('dx-K35'),'K35','Acute appendicitis','ICD-10','Digestive',true),
 (pg_temp.sq_id('dx-O80'),'O80','Single spontaneous delivery','ICD-10','Pregnancy',true),
 (pg_temp.sq_id('dx-C50'),'C50','Malignant neoplasm of breast','ICD-10','Neoplasms',true),
 (pg_temp.sq_id('dx-C34'),'C34','Malignant neoplasm of bronchus and lung','ICD-10','Neoplasms',true),
 (pg_temp.sq_id('dx-M17'),'M17','Osteoarthritis of knee','ICD-10','Musculoskeletal',true),
 (pg_temp.sq_id('dx-S72'),'S72','Fracture of femur','ICD-10','Injury',true),
 (pg_temp.sq_id('dx-J45'),'J45','Asthma','ICD-10','Respiratory',true),
 (pg_temp.sq_id('dx-J06'),'J06','Acute upper respiratory infection','ICD-10','Respiratory',true),
 (pg_temp.sq_id('dx-A09'),'A09','Infectious gastroenteritis and colitis','ICD-10','Digestive',true),
 (pg_temp.sq_id('dx-D50'),'D50','Iron deficiency anaemia','ICD-10','Blood',true)
ON CONFLICT (code) DO NOTHING;

INSERT INTO master_data.charge_item (id, code, name, category, price_qar, tax_rate, is_active)
VALUES
 (pg_temp.sq_id('chg-CONS-OPD'),'CONS-OPD','OPD Consultation','consultation',800,0,true),
 (pg_temp.sq_id('chg-CONS-FU'),'CONS-FU','Follow-up Consultation','consultation',500,0,true),
 (pg_temp.sq_id('chg-CONS-ER'),'CONS-ER','Emergency Consultation','consultation',1200,0,true),
 (pg_temp.sq_id('chg-BED-GEN'),'BED-GEN','General Ward Bed per day','room',1500,0,true),
 (pg_temp.sq_id('chg-BED-SEMI'),'BED-SEMI','Semi-Private Room per day','room',3000,0,true),
 (pg_temp.sq_id('chg-BED-PVT'),'BED-PVT','Private Room per day','room',5000,0,true),
 (pg_temp.sq_id('chg-BED-ICU'),'BED-ICU','ICU Bed per day','room',7500,0,true),
 (pg_temp.sq_id('chg-LAB-CBC'),'LAB-CBC','Complete Blood Count','lab',300,0,true),
 (pg_temp.sq_id('chg-LAB-LFT'),'LAB-LFT','Liver Function Test','lab',650,0,true),
 (pg_temp.sq_id('chg-RAD-XR-CHEST'),'RAD-XR-CHEST','X-ray Chest PA','radiology',500,0,true),
 (pg_temp.sq_id('chg-PROC-OT-MAJOR'),'PROC-OT-MAJOR','Major OT Charges','procedure',8500,0,true),
 (pg_temp.sq_id('chg-PHARM-DISP'),'PHARM-DISP','Pharmacy Dispensing Charge','pharmacy',100,5,true)
ON CONFLICT (code) DO NOTHING;

-- ---------- Insurance payers, tariffs, packages ----------
INSERT INTO insurance.payer (id, hospital_id, code, name, payer_type, active, scheme_code, empanelment_id, state_code, contact_email)
SELECT pg_temp.sq_id('payer-'||h.hcode||'-'||p.code), h.hid, p.code, p.name, p.ptype, true, p.scheme,
       h.pfx||'-EMP-'||p.code||'-'||lpad((abs(hashtext(h.hcode||p.code))%9000+1000)::text,4,'0'),
       CASE h.hcode WHEN 'DEMO' THEN '27' WHEN 'KOCHI' THEN '32' ELSE '07' END,
       lower(p.code)||'.desk@insurer.in'
FROM _h h
CROSS JOIN (VALUES
 ('STAR','Star Health and Allied Insurance','CORPORATE','STAR'),
 ('HDFC','HDFC ERGO General Insurance','CORPORATE','HDFC'),
 ('NEWIND','New India Assurance','GOVERNMENT','NEWIND'),
 ('NATINS','National Insurance Company','GOVERNMENT','NATINS'),
 ('MEDIASSIST','Medi Assist Healthcare TPA','TPA','MEDIASSIST'),
 ('CGHS','Central Government Health Scheme (CGHS)','CGHS','CGHS'),
 ('PMJAY','Ayushman Bharat PM-JAY','PMJAY','PMJAY'),
 ('ESIC','Employees State Insurance Corporation','GOVERNMENT','ESIC'),
 ('BAJAJ','Bajaj Allianz General Insurance','CORPORATE','BAJAJ'),
 ('ICICI','ICICI Lombard General Insurance','CORPORATE','ICICI')
) AS p(code,name,ptype,scheme)
ON CONFLICT DO NOTHING;

INSERT INTO billing.tariff_item (id, hospital_id, code, name, category, price_qar, insurance_applicable, is_active, hsn_code)
SELECT pg_temp.sq_id('tariff-'||h.hcode||'-'||t.code), h.hid, t.code, t.name, t.cat, t.price, true, true, t.hsn
FROM _h h
CROSS JOIN (VALUES
 ('CONS-OPD','OPD Consultation','consultation',800,'9993'),
 ('CONS-FU','Follow-up Consultation','consultation',500,'9993'),
 ('CONS-ER','Emergency Consultation','consultation',1200,'9993'),
 ('BED-GEN','General Ward Bed per day','room',1500,'9963'),
 ('BED-SEMI','Semi-Private Room per day','room',3000,'9963'),
 ('BED-PVT','Private Room per day','room',5000,'9963'),
 ('BED-ICU','ICU Bed per day','room',7500,'9963'),
 ('BED-NICU','NICU Bed per day','room',6000,'9963'),
 ('LAB-CBC','Complete Blood Count','lab',300,'9993'),
 ('LAB-LFT','Liver Function Test','lab',650,'9993'),
 ('LAB-KFT','Kidney Function Test','lab',650,'9993'),
 ('LAB-HBA1C','HbA1c','lab',450,'9993'),
 ('LAB-LIPID','Lipid Profile','lab',700,'9993'),
 ('LAB-TSH','Thyroid Function Test (TSH)','lab',350,'9993'),
 ('LAB-TROPI','Troponin I','lab',900,'9993'),
 ('RAD-XR-CHEST','X-ray Chest PA','radiology',500,'9993'),
 ('RAD-USG-ABD','Ultrasound Abdomen','radiology',1400,'9993'),
 ('RAD-CT-HEAD','CT Head Plain','radiology',4500,'9993'),
 ('RAD-MRI-BRAIN','MRI Brain Plain','radiology',9500,'9993'),
 ('PROC-OT-MAJOR','Major OT Charges','procedure',8500,'9993'),
 ('DIALYSIS-SESSION','Haemodialysis Session','procedure',2500,'9993'),
 ('PHYSIO-SESSION','Physiotherapy Session','procedure',600,'9993'),
 ('PHARM-DISP','Pharmacy Dispensing Charge','pharmacy',100,'3004'),
 ('AMBULANCE','Ambulance Charges','service',1500,'9993')
) AS t(code,name,cat,price,hsn)
WHERE NOT EXISTS (SELECT 1 FROM billing.tariff_item x WHERE x.hospital_id=h.hid AND x.code=t.code);

INSERT INTO billing.billing_package (id, hospital_id, code, name, is_active, scheme, description, inclusions, exclusions, package_type)
VALUES
 (pg_temp.sq_id('pkg-PMJAY-CATARACT'), NULL, 'TRX-PMJAY-CATARACT', 'PM-JAY Phaco Cataract Package', true, 'PMJAY', 'Unilateral phacoemulsification with foldable IOL', 'OT charges, IOL, consumables, 1-day stay, medicines', 'Premium IOL, spectacles', 'scheme'),
 (pg_temp.sq_id('pkg-PMJAY-DELIVERY'), NULL, 'TRX-PMJAY-DELIVERY', 'PM-JAY Normal Delivery Package', true, 'PMJAY', 'Normal vaginal delivery with newborn care', 'Labour room, delivery charges, routine medicines, 2-day stay', 'NICU admission, blood products', 'scheme'),
 (pg_temp.sq_id('pkg-CGHS-CHOLE'), NULL, 'TRX-CGHS-CHOLE', 'CGHS Laparoscopic Cholecystectomy Package', true, 'CGHS', 'Laparoscopic cholecystectomy with 3-day stay', 'Surgeon, anaesthesia, OT, ward bed, routine investigations', 'ERCP, conversion to open surgery', 'scheme'),
 (pg_temp.sq_id('pkg-CGHS-APPENDIX'), NULL, 'TRX-CGHS-APPENDIX', 'CGHS Laparoscopic Appendectomy Package', true, 'CGHS', 'Laparoscopic appendectomy with 3-day stay', 'Surgeon, anaesthesia, OT, ward bed, routine medicines', 'ICU stay, histopathology add-on', 'scheme'),
 (pg_temp.sq_id('pkg-CORP-MATERNITY'), NULL, 'TRX-CORP-MATERNITY', 'Corporate Maternity Package', true, 'CORPORATE', 'Maternity package for corporate employees', 'ANC visits, delivery, 3-day stay, newborn screening', 'NICU, complications, higher room category', 'corporate'),
 (pg_temp.sq_id('pkg-TKR'), NULL, 'TRX-TKR-PACKAGE', 'Total Knee Replacement Package', true, 'SELF', 'TKR with standard implant and 5-day stay', 'Surgery, implant, OT, physiotherapy, 5-day ward stay', 'Extended stay, revision implant, complications', 'self')
ON CONFLICT (code) DO NOTHING;

INSERT INTO billing.package_version (id, package_id, package_version, price_qar, effective_from, is_active)
SELECT pg_temp.sq_id('pkgv-'||p.code||'-1'), p.id, 1, v.price, DATE '2025-04-01', true
FROM billing.billing_package p
JOIN (VALUES ('TRX-PMJAY-CATARACT',15000),('TRX-PMJAY-DELIVERY',18000),('TRX-CGHS-CHOLE',42000),('TRX-CGHS-APPENDIX',28000),('TRX-CORP-MATERNITY',55000),('TRX-TKR-PACKAGE',185000)) AS v(code,price) ON v.code=p.code
WHERE NOT EXISTS (SELECT 1 FROM billing.package_version x WHERE x.package_id=p.id AND x.package_version=1);

-- ---------- 180 Indian patients across the three hospitals ----------
CREATE TEMP TABLE _pat (
  seq int, hcode text, pfx text, hid uuid, pid uuid, mrn text, name text, first_name text, last_name text,
  gender text, dob date, age int, phone text, email text, address text, city text, state text, pin text,
  blood text, lang text, religion text, occupation text, marital text, father text, spouse text,
  emergency_name text, emergency_phone text, emergency_rel text,
  payer_code text, insurer text, policy_no text, member_id text, plan text, abha text, aadhaar text,
  title text
);

DO $$
DECLARE
  i int; v_hcode text; v_hid uuid; v_pfx text; v_age int; v_gender text; v_female boolean; v_first text; v_last text; v_mid text;
  v_father_first text; v_spouse text; v_title text; v_married boolean; v_city text; v_state text; v_pin text;
  v_phone text; v_alt text; v_email text; v_addr text; v_blood text; v_lang text; v_rel text; v_occ text;
  v_payer text; v_insurer text; v_policy text; v_member text; v_plan text; v_abha text; v_aadhaar text;
  v_em_name text; v_em_rel text; v_em_phone text; v_pin_num int;
  male_first text[] := ARRAY['Aarav','Vivaan','Aditya','Arjun','Rohan','Rahul','Rajesh','Suresh','Ramesh','Mahesh','Anil','Sunil','Vijay','Ajay','Sanjay','Vikram','Amit','Sumit','Nikhil','Rohit','Karan','Manish','Pankaj','Deepak','Ashok','Rakesh','Imran','Salman','Aamir','Farhan','Joseph','Thomas','Mathew','George','Anoop','Harpreet','Gurpreet','Manpreet','Debashish','Subrata','Pradeep','Santosh','Ganesh','Dattatreya','Shrikant','Prashant','Yash','Omkar','Karthik','Naveen'];
  female_first text[] := ARRAY['Aanya','Saanvi','Ananya','Aditi','Priya','Sneha','Kavita','Sunita','Meera','Lakshmi','Deepa','Pooja','Neha','Ritu','Nisha','Shruti','Swati','Anjali','Divya','Aishwarya','Shweta','Manisha','Rekha','Geeta','Sita','Radha','Fatima','Ayesha','Zoya','Mariam','Anitha','Reshma','Fathima','Mary','Elizabeth','Simran','Harleen','Rupali','Madhuri','Shubhangi','Vaishali','Asha','Nandini','Bhavana','Sowmya','Kavya','Meenakshi','Gayatri','Lata','Padmini'];
  last_names text[] := ARRAY['Sharma','Verma','Gupta','Singh','Patel','Shah','Mehta','Desai','Joshi','Kulkarni','Deshmukh','Patil','Jadhav','Shinde','Chavan','Sawant','Gokhale','Iyer','Krishnan','Menon','Nair','Pillai','Nambiar','Varghese','Thomas','Joseph','Mathew','George','Khan','Shaikh','Ansari','Qureshi','Syed','Reddy','Rao','Naidu','Kumar','Murthy','Hegde','Shetty','Kamath','Bose','Chatterjee','Banerjee','Mukherjee','Das','Mishra','Tiwari','Pandey','Yadav','Chauhan','Rathore','Arora','Kapoor','Malhotra','Sethi','Bansal','Jain','Agarwal','Mittal','Kaur','Gill','Sandhu','Baruah','Deka','Mahanta','Behera','Mohanty','Sahu','Panda','Dubey','Shukla','Srivastava','Tripathi'];
  local_cities text[]; local_states text[]; local_pins text[];
  other_cities text[] := ARRAY['Mumbai','Nagpur','Nashik','Bengaluru','Mysuru','Chennai','Coimbatore','Hyderabad','Warangal','Ahmedabad','Surat','Jaipur','Jodhpur','Lucknow','Varanasi','Patna','Kolkata','Bhubaneswar','Bhopal','Indore','Amritsar','Chandigarh','Guwahati','Thiruvananthapuram','Kozhikode','Mangaluru'];
  other_states text[] := ARRAY['Maharashtra','Maharashtra','Maharashtra','Karnataka','Karnataka','Tamil Nadu','Tamil Nadu','Telangana','Telangana','Gujarat','Gujarat','Rajasthan','Rajasthan','Uttar Pradesh','Uttar Pradesh','Bihar','West Bengal','Odisha','Madhya Pradesh','Madhya Pradesh','Punjab','Chandigarh','Assam','Kerala','Kerala','Karnataka'];
  other_pins text[] := ARRAY['400001','440010','422001','560001','570001','600001','641001','500001','506002','380001','395003','302001','342001','226001','221001','800001','700001','751001','462001','452001','143001','160001','781001','695001','673001','575001'];
  bloods text[] := ARRAY['A+','B+','O+','AB+','A-','B-','O-','AB-'];
  langs text[] := ARRAY['Marathi','Hindi','English','Malayalam','Tamil','Telugu','Kannada','Gujarati','Bengali','Punjabi','Odia'];
  religions text[] := ARRAY['Hindu','Hindu','Hindu','Muslim','Christian','Sikh','Jain','Buddhist','Parsi'];
  occs text[] := ARRAY['Farmer','Teacher','Software Engineer','Homemaker','Retired','Businessman','Shopkeeper','Driver','Nurse','Police Constable','Bank Clerk','Accountant','Daily Wage Worker','Student','Engineer','Lawyer','Tailor','Electrician','Auto Driver','Government Officer','Private Employee','Chef','Sales Executive','Labourer'];
  societies text[] := ARRAY['Shanti Nagar','Gokul Residency','Sai Kripa Apartments','Laxmi Vihar','Green Park Society','Shivneri Heights','Palm Meadows','Krishna Kunj','Radha Krishna Residency','Sunrise Enclave'];
BEGIN
  FOR i IN 1..180 LOOP
    IF i <= 110 THEN v_pin_num := 1; ELSIF i <= 150 THEN v_pin_num := 2; ELSE v_pin_num := 3; END IF;
    IF v_pin_num = 1 THEN
      SELECT hcode,hid,pfx INTO v_hcode,v_hid,v_pfx FROM _h WHERE hcode='DEMO';
      local_cities := ARRAY['Pune','Pune','Pune','Pimpri-Chinchwad','Pune']; local_states := ARRAY['Maharashtra','Maharashtra','Maharashtra','Maharashtra','Maharashtra']; local_pins := ARRAY['411045','411004','411038','411057','411007'];
    ELSIF v_pin_num = 2 THEN
      SELECT hcode,hid,pfx INTO v_hcode,v_hid,v_pfx FROM _h WHERE hcode='KOCHI';
      local_cities := ARRAY['Kochi','Kochi','Kochi','Ernakulam','Thrippunithura']; local_states := ARRAY['Kerala','Kerala','Kerala','Kerala','Kerala']; local_pins := ARRAY['682020','682016','682024','682035','682030'];
    ELSE
      SELECT hcode,hid,pfx INTO v_hcode,v_hid,v_pfx FROM _h WHERE hcode='DELHI';
      local_cities := ARRAY['New Delhi','New Delhi','New Delhi','Noida','Gurugram']; local_states := ARRAY['Delhi','Delhi','Delhi','Uttar Pradesh','Haryana']; local_pins := ARRAY['110024','110001','110016','110025','110048'];
    END IF;

    v_female := (i % 2 = 0);
    IF i % 10 = 2 THEN v_female := true; END IF;
    v_gender := CASE WHEN v_female THEN 'female' ELSE 'male' END;
    IF i % 10 = 1 THEN v_age := 1 + (i*3 % 12);
    ELSIF i % 10 = 2 THEN v_age := 20 + (i % 18);
    ELSIF i % 5 = 0 THEN v_age := 60 + (i % 25);
    ELSE v_age := 18 + (i % 45); END IF;

    IF v_female THEN v_first := female_first[1 + (i % array_length(female_first,1))];
    ELSE v_first := male_first[1 + (i % array_length(male_first,1))]; END IF;
    v_last := last_names[1 + ((i*7) % array_length(last_names,1))];
    v_father_first := male_first[1 + ((i*11) % array_length(male_first,1))];
    v_mid := CASE WHEN i % 3 = 0 THEN v_father_first ELSE NULL END;
    v_married := (v_age >= 22 AND i % 4 <> 0) OR v_age >= 30;
    IF v_married AND v_age >= 22 THEN
      IF v_female THEN v_spouse := male_first[1 + ((i*13) % array_length(male_first,1))]||' '||v_last;
      ELSE v_spouse := female_first[1 + ((i*17) % array_length(female_first,1))]||' '||v_last; END IF;
    ELSE v_spouse := NULL; END IF;
    IF v_age < 13 THEN v_title := CASE WHEN v_female THEN 'Miss' ELSE 'Master' END;
    ELSIF v_female THEN v_title := CASE WHEN v_married THEN 'Mrs.' ELSE 'Ms.' END;
    ELSE v_title := 'Mr.'; END IF;

    IF i % 4 = 0 THEN
      v_city := other_cities[1 + ((i*3) % array_length(other_cities,1))];
      v_state := other_states[1 + ((i*3) % array_length(other_states,1))];
      v_pin := other_pins[1 + ((i*3) % array_length(other_pins,1))];
    ELSE
      v_city := local_cities[1 + (i % 5)]; v_state := local_states[1 + (i % 5)]; v_pin := local_pins[1 + (i % 5)];
    END IF;
    v_phone := '+91 ' || (7000000000::bigint + i::bigint*7919)::text;
    v_alt := '+91 ' || (8000000000::bigint + i::bigint*6151)::text;
    v_email := lower(v_first)||'.'||lower(v_last)||i||'@example.in';
    v_addr := ((i % 90)+1)||', '||societies[1 + (i % array_length(societies,1))]||', '||CASE WHEN i%3=0 THEN 'Near Bus Stand' WHEN i%3=1 THEN 'Main Road' ELSE 'Sector '||(i%12+1) END;
    v_blood := bloods[1 + (i % array_length(bloods,1))];
    v_lang := CASE WHEN i % 4 = 0 THEN langs[1 + (i % array_length(langs,1))] ELSE CASE v_hcode WHEN 'DEMO' THEN 'Marathi' WHEN 'KOCHI' THEN 'Malayalam' ELSE 'Hindi' END END;
    v_rel := religions[1 + (i % array_length(religions,1))];
    IF v_age < 6 THEN v_occ := 'Child'; ELSIF v_age < 18 THEN v_occ := 'Student'; ELSIF v_age >= 60 THEN v_occ := CASE WHEN i%3=0 THEN 'Retired' ELSE occs[1 + (i % array_length(occs,1))] END; ELSE v_occ := occs[1 + (i % array_length(occs,1))]; END IF;
    IF v_married AND v_gender='female' AND i%3=0 THEN v_occ := 'Homemaker'; END IF;

    v_payer := NULL; v_insurer := NULL; v_policy := NULL; v_member := NULL; v_plan := NULL;
    IF i % 10 >= 6 THEN
      CASE i % 10
        WHEN 6 THEN v_payer:='STAR'; v_insurer:='Star Health and Allied Insurance'; v_plan:='Family Health Optima';
        WHEN 7 THEN v_payer:='HDFC'; v_insurer:='HDFC ERGO General Insurance'; v_plan:='Optima Secure';
        WHEN 8 THEN v_payer:='ICICI'; v_insurer:='ICICI Lombard General Insurance'; v_plan:='Health Shield';
        WHEN 9 THEN CASE i % 40
            WHEN 9 THEN v_payer:='BAJAJ'; v_insurer:='Bajaj Allianz General Insurance'; v_plan:='Health Guard';
            WHEN 19 THEN v_payer:='NEWIND'; v_insurer:='New India Assurance'; v_plan:='Mediclaim Policy';
            WHEN 29 THEN v_payer:='MEDIASSIST'; v_insurer:='Medi Assist Healthcare TPA'; v_plan:='Corporate TPA Plan';
            WHEN 39 THEN v_payer:='PMJAY'; v_insurer:='Ayushman Bharat PM-JAY'; v_plan:='Ayushman Bharat';
            ELSE v_payer:='CGHS'; v_insurer:='Central Government Health Scheme (CGHS)'; v_plan:='CGHS Central Govt'; END CASE;
        ELSE v_payer:='ESIC'; v_insurer:='Employees State Insurance Corporation'; v_plan:='ESIC';
      END CASE;
      IF v_payer IS NULL THEN v_payer:='STAR'; v_insurer:='Star Health and Allied Insurance'; v_plan:='Family Health Optima'; END IF;
      v_policy := 'POL-'||v_pfx||'-'||lpad(i::text,4,'0');
      v_member := 'MEM-'||v_pfx||'-'||lpad((i*13)::text,6,'0');
    END IF;

    v_abha := '91-'||lpad((1000+i)::text,4,'0')||'-'||lpad(((i*37)%10000)::text,4,'0')||'-'||lpad(((i*91+7)%10000)::text,4,'0');
    v_aadhaar := 'XXXX-XXXX-'||lpad((1000+i)::text,4,'0');
    v_em_name := CASE WHEN v_married THEN v_spouse ELSE v_father_first||' '||v_last END;
    v_em_rel := CASE WHEN v_married AND v_gender='female' THEN 'Husband' WHEN v_married THEN 'Wife' WHEN v_age<18 THEN 'Father' ELSE 'Brother' END;
    v_em_phone := '+91 ' || (9000000000::bigint + i::bigint*3571)::text;

    INSERT INTO patient.patient_record (
      id, hospital_id, mrn, title, first_name, middle_name, last_name, preferred_name, date_of_birth, gender, blood_group,
      nationality, religion, marital_status, occupation, phone, alternate_phone, email, address_line1, city, country, postal_code,
      emergency_contact_name, emergency_contact_phone, emergency_contact_relation, id_type, id_number,
      insurance_company, insurance_member_id, insurance_policy_no, insurance_plan, language_preference, communication_preference,
      registration_channel, records_status, is_deceased, is_unknown, age_years, dob_estimated, father_name, spouse_name
    ) VALUES (
      pg_temp.sq_id('pat-INP-'||v_hcode||'-'||lpad(i::text,4,'0')), v_hid, 'INP-'||v_pfx||'-'||lpad(i::text,4,'0'), v_title, v_first, v_mid, v_last, v_first,
      CURRENT_DATE - (v_age*365 + (i*17 % 300)), v_gender, v_blood,
      'Indian', v_rel, CASE WHEN v_age<18 THEN 'Unmarried' WHEN v_married THEN 'Married' ELSE 'Unmarried' END, v_occ,
      v_phone, v_alt, v_email, v_addr, v_city, 'India', v_pin,
      v_em_name, v_em_phone, v_em_rel, 'AADHAAR', v_aadhaar,
      v_insurer, v_member, v_policy, v_plan, v_lang, 'sms',
      CASE i % 4 WHEN 0 THEN 'reception' WHEN 1 THEN 'app' WHEN 2 THEN 'walk_in' ELSE 'referral' END,
      'active', false, false, v_age, false, v_father_first||' '||v_last, v_spouse
    ) ON CONFLICT DO NOTHING;

    INSERT INTO _pat VALUES (
      i, v_hcode, v_pfx, v_hid, pg_temp.sq_id('pat-INP-'||v_hcode||'-'||lpad(i::text,4,'0')), 'INP-'||v_pfx||'-'||lpad(i::text,4,'0'),
      v_first||COALESCE(' '||v_mid,'')||' '||v_last, v_first, v_last, v_gender, CURRENT_DATE - (v_age*365 + (i*17 % 300)), v_age,
      v_phone, v_email, v_addr, v_city, v_state, v_pin, v_blood, v_lang, v_rel, v_occ,
      CASE WHEN v_age<18 THEN 'Unmarried' WHEN v_married THEN 'Married' ELSE 'Unmarried' END,
      v_father_first||' '||v_last, v_spouse, v_em_name, v_em_phone, v_em_rel,
      v_payer, v_insurer, v_policy, v_member, v_plan, v_abha, v_aadhaar, v_title
    );
  END LOOP;
END $$;

INSERT INTO patient.address (id, patient_id, type, line1, city, state_province, country, postal_code, is_primary)
SELECT pg_temp.sq_id('paddr-'||p.seq), p.pid, 'home', p.address, p.city, p.state, 'India', p.pin, true FROM _pat p
ON CONFLICT DO NOTHING;

INSERT INTO patient.contact_point (id, patient_id, type, value, purpose, is_primary)
SELECT pg_temp.sq_id('pcp-phone-'||p.seq), p.pid, 'phone', p.phone, 'primary', true FROM _pat p
ON CONFLICT DO NOTHING;
INSERT INTO patient.contact_point (id, patient_id, type, value, purpose, is_primary)
SELECT pg_temp.sq_id('pcp-email-'||p.seq), p.pid, 'email', p.email, 'primary', false FROM _pat p
ON CONFLICT DO NOTHING;

INSERT INTO patient.patient_identifier (id, patient_id, id_type, id_value, issuing_authority, primary_flag)
SELECT pg_temp.sq_id('pid-abha-'||p.seq), p.pid, 'ABHA', p.abha, 'ABDM', true FROM _pat p
ON CONFLICT DO NOTHING;
INSERT INTO patient.patient_identifier (id, patient_id, id_type, id_value, issuing_authority, primary_flag)
SELECT pg_temp.sq_id('pid-aadhaar-'||p.seq), p.pid, 'AADHAAR', p.aadhaar, 'UIDAI (masked demo)', false FROM _pat p
ON CONFLICT DO NOTHING;

INSERT INTO patient.allergy (id, patient_id, allergen, reaction, severity, recorded_date, is_active, notes)
SELECT pg_temp.sq_id('pall-'||p.seq), p.pid, a.allergen, a.reaction, a.sev, CURRENT_DATE - 30, true, 'Documented during OPD registration'
FROM _pat p
CROSS JOIN LATERAL (
  SELECT CASE p.seq % 7 WHEN 0 THEN 'Penicillin' WHEN 1 THEN 'Sulfa drugs' WHEN 2 THEN 'Aspirin' WHEN 3 THEN 'Dust mite' WHEN 4 THEN 'Peanuts' WHEN 5 THEN 'Iodinated contrast' ELSE 'NKA' END AS allergen,
         CASE p.seq % 7 WHEN 0 THEN 'Rash' WHEN 1 THEN 'Urticaria' WHEN 2 THEN 'Bronchospasm' WHEN 3 THEN 'Rhinitis' WHEN 4 THEN 'Angioedema' WHEN 5 THEN 'Mild reaction' ELSE 'No known allergies' END AS reaction,
         CASE p.seq % 7 WHEN 0 THEN 'warn' WHEN 1 THEN 'mild' WHEN 2 THEN 'warn' WHEN 3 THEN 'mild' WHEN 4 THEN 'warn' WHEN 5 THEN 'mild' ELSE 'none' END AS sev
) a
WHERE p.seq % 3 <> 0
ON CONFLICT DO NOTHING;

INSERT INTO patient.medical_history (id, patient_id, condition_name, diagnosis_code, diagnosis_system, onset_date, notes)
SELECT pg_temp.sq_id('pmh-'||p.seq), p.pid, m.cond, m.code, 'ICD-10', CURRENT_DATE - (m.years*365), 'Known comorbidity'
FROM _pat p
CROSS JOIN LATERAL (
  SELECT CASE p.seq % 8 WHEN 0 THEN 'Type 2 diabetes mellitus' WHEN 1 THEN 'Essential hypertension' WHEN 2 THEN 'Bronchial asthma' WHEN 3 THEN 'Chronic kidney disease stage 3' WHEN 4 THEN 'Hypothyroidism' WHEN 5 THEN 'Ischaemic heart disease' WHEN 6 THEN 'Osteoarthritis knee' ELSE 'Iron deficiency anaemia' END AS cond,
         CASE p.seq % 8 WHEN 0 THEN 'E11' WHEN 1 THEN 'I10' WHEN 2 THEN 'J45' WHEN 3 THEN 'N18' WHEN 4 THEN 'E03' WHEN 5 THEN 'I25' WHEN 6 THEN 'M17' ELSE 'D50' END AS code,
         2 + (p.seq % 9) AS years
) m
WHERE p.age > 25 AND p.seq % 2 = 0
ON CONFLICT DO NOTHING;

INSERT INTO insurance.policy (id, hospital_id, patient_id, payer_id, policy_number, valid_from, valid_to, coverage_limit, status)
SELECT pg_temp.sq_id('pol-'||p.seq), p.hid, p.pid, pay.id, p.policy_no, DATE '2026-04-01', DATE '2027-03-31',
       CASE p.payer_code WHEN 'PMJAY' THEN 500000 WHEN 'CGHS' THEN 1000000 WHEN 'ESIC' THEN 300000 ELSE 500000 END, 'active'
FROM _pat p JOIN insurance.payer pay ON pay.hospital_id=p.hid AND pay.code=p.payer_code
WHERE p.payer_code IS NOT NULL
ON CONFLICT DO NOTHING;

INSERT INTO patient.patient_relationship (id, hospital_id, patient_id, related_patient_id, relationship_type, is_primary_guardian)
SELECT pg_temp.sq_id('prel-'||a.seq||'-'||b.seq), a.hid, a.pid, b.pid, 'spouse', true
FROM _pat a JOIN _pat b ON b.hid=a.hid AND b.seq = a.seq + 1
WHERE a.seq % 20 = 5 AND a.seq < 180
ON CONFLICT DO NOTHING;

-- ---------- OPD visits: appointments, registrations, encounters, case papers, billing ----------
CREATE TEMP TABLE _opd (
  seq int, hcode text, hid uuid, pfx text, pid uuid, pname text, pgender text, pphone text, pabha text, page int,
  vid int, visit_id uuid, enc_id uuid, appt_id uuid, doc_id uuid, doc_name text, doc_reg text, doc_qual text,
  did uuid, dcode text, dname text, scheduled_at timestamptz, appt_status text, visit_status text, enc_status text,
  case_type text, chief text, dx_code text, dx_name text, consult_fee numeric, case_fee numeric, total_fee numeric,
  pay_mode text, receipt_no text, visit_no text, inv_no text, payer_class text, priority text, source text,
  follow_up_of uuid, follow_up_date date, room_no text, created_at timestamptz
);

DO $$
DECLARE
  p record; v int; vcnt int; v_doc record; v_cnt int; v_off int;
  v_days int; v_ts timestamptz; v_appt_status text; v_visit_status text; v_enc_status text;
  v_case text; v_chief text; v_dxcode text; v_dxname text; v_fee numeric; v_casefee numeric; v_mode text;
  v_payer text; v_priority text; v_source text; v_room text; v_fu uuid; v_fudate date; v_vno text; v_inv text; v_rcpt text;
  v_visit uuid; v_enc uuid; v_appt uuid; v_key text;
BEGIN
  FOR p IN SELECT * FROM _pat ORDER BY seq LOOP
    SELECT count(*) INTO v_cnt FROM _doc WHERE hcode=p.hcode;
    vcnt := 1 + (p.seq % 3);
    FOR v IN 1..vcnt LOOP
      v_off := (p.seq*3 + v*2) % v_cnt;
      SELECT * INTO v_doc FROM _doc WHERE hcode=p.hcode ORDER BY emp_id OFFSET v_off LIMIT 1;
      IF p.seq % 23 = 0 AND v = 1 THEN v_days := 0; ELSE v_days := (p.seq*7 + v*31) % 120 + 1; END IF;
      v_ts := (CURRENT_DATE - v_days)::timestamp + interval '9 hours' + ((p.seq % 8) * 30) * interval '1 minute' + ((v-1) * 75) * interval '1 minute';
      IF v_days = 0 THEN
        IF (p.seq/23) % 3 = 0 THEN v_appt_status := 'scheduled'; v_visit_status := 'registered'; v_enc_status := 'scheduled';
        ELSIF (p.seq/23) % 3 = 1 THEN v_appt_status := 'checked_in'; v_visit_status := 'in_consultation'; v_enc_status := 'in_progress';
        ELSE v_appt_status := 'completed'; v_visit_status := 'completed'; v_enc_status := 'completed'; END IF;
      ELSE v_appt_status := 'completed'; v_visit_status := 'completed'; v_enc_status := 'completed'; END IF;

      v_case := CASE WHEN v > 1 OR p.seq % 4 = 0 THEN 'follow_up' ELSE 'new_case' END;
      CASE v_doc.dcode
        WHEN 'CARD' THEN v_chief := 'Chest pain and breathlessness on exertion'; v_dxcode := 'I21'; v_dxname := 'Acute myocardial infarction'; v_fee := 1500;
        WHEN 'NEURO' THEN v_chief := 'Recurrent headache with giddiness'; v_dxcode := 'I63'; v_dxname := 'Cerebral infarction'; v_fee := 1400;
        WHEN 'OBG' THEN v_chief := 'Antenatal check-up, 28 weeks gestation'; v_dxcode := 'O80'; v_dxname := 'Single spontaneous delivery'; v_fee := 1200;
        WHEN 'ORTHO' THEN v_chief := 'Knee pain with difficulty climbing stairs'; v_dxcode := 'M17'; v_dxname := 'Osteoarthritis of knee'; v_fee := 1200;
        WHEN 'PAED' THEN v_chief := 'Fever and cough for 3 days'; v_dxcode := 'J06'; v_dxname := 'Acute upper respiratory infection'; v_fee := 900;
        WHEN 'NEPH' THEN v_chief := 'Swelling of feet with reduced urine output'; v_dxcode := 'N18'; v_dxname := 'Chronic kidney disease'; v_fee := 1300;
        WHEN 'ONCO' THEN v_chief := 'Post-chemotherapy follow-up'; v_dxcode := 'C50'; v_dxname := 'Malignant neoplasm of breast'; v_fee := 1600;
        WHEN 'SURG' THEN v_chief := 'Right upper abdominal pain after fatty meals'; v_dxcode := 'K80'; v_dxname := 'Cholelithiasis'; v_fee := 1200;
        WHEN 'ANES' THEN v_chief := 'Pre-anaesthetic evaluation for elective surgery'; v_dxcode := 'M17'; v_dxname := 'Osteoarthritis of knee'; v_fee := 900;
        WHEN 'RAD' THEN v_chief := 'Referred for imaging review'; v_dxcode := 'M17'; v_dxname := 'Osteoarthritis of knee'; v_fee := 900;
        WHEN 'PATH' THEN v_chief := 'Referred for laboratory report review'; v_dxcode := 'D50'; v_dxname := 'Iron deficiency anaemia'; v_fee := 800;
        ELSE
          CASE p.seq % 4
            WHEN 0 THEN v_chief := 'Known type 2 diabetes, review with reports'; v_dxcode := 'E11'; v_dxname := 'Type 2 diabetes mellitus';
            WHEN 1 THEN v_chief := 'Fever with chills and body ache for 4 days'; v_dxcode := 'A90'; v_dxname := 'Dengue fever';
            WHEN 2 THEN v_chief := 'Loose motions and vomiting since yesterday'; v_dxcode := 'A09'; v_dxname := 'Infectious gastroenteritis and colitis';
            ELSE v_chief := 'Elevated blood pressure with mild headache'; v_dxcode := 'I10'; v_dxname := 'Essential hypertension';
          END CASE;
          v_fee := 800;
      END CASE;
      v_casefee := CASE WHEN v_case = 'new_case' THEN 200 ELSE 0 END;
      IF v_case = 'follow_up' THEN v_fee := 500; END IF;
      v_mode := (CASE (p.seq + v) % 3 WHEN 0 THEN 'cash' WHEN 1 THEN 'upi' ELSE 'card' END);
      v_payer := CASE WHEN p.payer_code IS NULL THEN 'general' WHEN p.payer_code='PMJAY' THEN 'pmjay' WHEN p.payer_code='CGHS' THEN 'cghs' WHEN p.payer_code='ESIC' THEN 'esic' WHEN p.payer_code='MEDIASSIST' THEN 'tpa' ELSE 'corporate' END;
      v_priority := CASE WHEN v_days = 0 THEN 'routine' WHEN (p.seq+v) % 11 = 0 THEN 'urgent' ELSE 'routine' END;
      v_source := CASE (p.seq+v) % 4 WHEN 0 THEN 'walk-in' WHEN 1 THEN 'app' WHEN 2 THEN 'call_centre' ELSE 'referral' END;
      v_room := CASE WHEN v_doc.dcode IN ('IM','CARD') THEN 'OPD-101' WHEN v_doc.dcode='OBG' THEN 'OPD-204' WHEN v_doc.dcode='PAED' THEN 'OPD-108' ELSE 'OPD-2'||lpad(((p.seq%5)+1)::text,2,'0') END;
      v_vno := 'OPD-'||p.pfx||'-'||lpad((p.seq*10+v)::text,5,'0');
      v_inv := 'INV-OPD-'||p.pfx||'-'||lpad((p.seq*10+v)::text,5,'0');
      v_rcpt := 'RCPT-'||p.pfx||'-'||lpad((p.seq*10+v)::text,5,'0');
      v_visit := pg_temp.sq_id('opd-visit-'||p.seq||'-'||v);
      v_enc := pg_temp.sq_id('opd-enc-'||p.seq||'-'||v);
      v_appt := pg_temp.sq_id('opd-appt-'||p.seq||'-'||v);
      v_fu := CASE WHEN v > 1 THEN pg_temp.sq_id('opd-visit-'||p.seq||'-'||(v-1)) ELSE NULL END;
      v_fudate := CASE WHEN v_days > 0 AND (p.seq+v)%3=0 THEN (v_ts + interval '10 days')::date ELSE NULL END;
      INSERT INTO _opd VALUES (
        p.seq, p.hcode, p.hid, p.pfx, p.pid, p.name, p.gender, p.phone, p.abha, p.age,
        v, v_visit, v_enc, v_appt, v_doc.user_id, v_doc.dname, v_doc.reg_no, v_doc.qual,
        v_doc.did, v_doc.dcode, v_doc.dname, v_ts, v_appt_status, v_visit_status, v_enc_status,
        v_case, v_chief, v_dxcode, v_dxname, v_fee, v_casefee, v_fee+v_casefee,
        v_mode, v_rcpt, v_vno, v_inv, v_payer, v_priority, v_source, v_fu, v_fudate, v_room, v_ts - interval '15 minutes'
      );
    END LOOP;
  END LOOP;
END $$;

INSERT INTO scheduling.appointment (id, hospital_id, patient_id, department_id, doctor_id, appointment_type, scheduled_start, scheduled_end, duration_minutes, status, reason, notes, visit_type, priority, telemedicine, room_id, source, checked_in_at, confirmed_at, completed_at, cancelled_at, no_show_at)
SELECT o.appt_id, o.hid, o.pid, o.did, o.doc_id,
       CASE WHEN o.case_type='follow_up' THEN 'followup' ELSE 'new' END,
       o.scheduled_at, o.scheduled_at + interval '20 minutes', 20, o.appt_status, o.chief,
       'Booked via '||o.source, 'opd', o.priority, false, NULL, o.source,
       CASE WHEN o.appt_status IN ('checked_in','completed') THEN o.scheduled_at - interval '10 minutes' ELSE NULL END,
       o.scheduled_at - interval '1 day',
       CASE WHEN o.appt_status='completed' THEN o.scheduled_at + interval '25 minutes' ELSE NULL END,
       NULL, NULL
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO reception.visit_registration (id, hospital_id, patient_id, appointment_id, visit_number, visit_type, department_id, doctor_id, reason, priority, source, status, insurance_verification, insurance_verified_at, registration_started_at, registered_at, fee_waived, follow_up_of, case_type, consultation_fee_inr, case_paper_fee_inr, total_fee_inr)
SELECT o.visit_id, o.hid, o.pid, o.appt_id, o.visit_no, 'opd', o.did, o.doc_id, o.chief, o.priority, o.source,
       o.visit_status, CASE WHEN o.payer_class='general' THEN 'not_required' ELSE 'verified' END,
       CASE WHEN o.payer_class<>'general' THEN o.scheduled_at - interval '20 minutes' ELSE NULL END,
       o.created_at, o.scheduled_at - interval '5 minutes', false, o.follow_up_of, o.case_type,
       o.consult_fee, o.case_fee, o.total_fee
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO reception.consult_receipt (id, hospital_id, visit_id, patient_id, receipt_number, amount_qar, mode, status, issued_at)
SELECT pg_temp.sq_id('opd-rcpt-'||o.seq||'-'||o.vid), o.hid, o.visit_id, o.pid, o.receipt_no, o.total_fee, o.pay_mode, 'issued', o.scheduled_at
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.encounter (id, hospital_id, visit_id, patient_id, doctor_id, department_id, encounter_type, status, reason, chief_complaint, started_at, ended_at, follow_up_date, follow_up_advice)
SELECT o.enc_id, o.hid, o.visit_id, o.pid, o.doc_id, o.did, 'opd', o.enc_status, o.chief, o.chief, o.scheduled_at,
       CASE WHEN o.enc_status='completed' THEN o.scheduled_at + interval '20 minutes' ELSE NULL END,
       o.follow_up_date, CASE WHEN o.follow_up_date IS NOT NULL THEN 'Review with reports; continue prescribed medicines' ELSE NULL END
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.vital_sign (id, encounter_id, patient_id, recorded_at, recorded_by, blood_pressure_systolic, blood_pressure_diastolic, heart_rate, respiratory_rate, temperature_c, spo2_percent, height_cm, weight_kg, bmi, pain_score, notes)
SELECT pg_temp.sq_id('opd-vital-'||o.seq||'-'||o.vid), o.enc_id, o.pid, o.scheduled_at - interval '2 minutes', o.doc_id,
       100 + (o.seq*7 + o.vid*3) % 55, 64 + (o.seq*5 + o.vid) % 28,
       66 + (o.seq*3 + o.vid*5) % 45, 14 + (o.seq + o.vid) % 8,
       97.0 + ((o.seq*3 + o.vid) % 35)::numeric / 10, 94 + (o.seq + o.vid*2) % 6,
       CASE WHEN o.page < 13 THEN 95 + (o.seq % 40) ELSE 150 + (o.seq % 35) END,
       CASE WHEN o.page < 13 THEN 12 + (o.seq % 28) ELSE 45 + (o.seq % 40) END,
       round((CASE WHEN o.page < 13 THEN 12 + (o.seq % 28) ELSE 45 + (o.seq % 40) END)::numeric / power((CASE WHEN o.page < 13 THEN 0.95 + (o.seq % 40)*0.01 ELSE 1.5 + (o.seq % 35)*0.01 END),2), 1),
       (o.seq + o.vid) % 5, 'OPD vitals at triage'
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.clinical_note (id, encounter_id, patient_id, note_type, title, subjective, objective, assessment, plan, is_signed, signed_at, signed_by, signature_method, body)
SELECT pg_temp.sq_id('opd-note-'||o.seq||'-'||o.vid), o.enc_id, o.pid, 'progress', 'OPD consultation note',
       o.chief||'. No significant past drug allergy. Appetite and sleep normal.',
       'Vitals recorded. Systemic examination unremarkable. No pedal oedema.',
       o.dx_name||' ('||o.dx_code||'). Stable at presentation.',
       'Investigations advised as indicated. Medical management explained. Review in '||CASE WHEN o.follow_up_date IS NOT NULL THEN '10 days' ELSE '1 week or earlier if symptoms worsen' END||'.',
       true, o.scheduled_at + interval '12 minutes', o.doc_id, 'PIN', 'Signed electronically by '||o.doc_name||' ('||o.doc_reg||')'
FROM _opd o
WHERE o.enc_status='completed'
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.diagnosis (id, encounter_id, patient_id, code, system, name, type, notes, is_active)
SELECT pg_temp.sq_id('opd-dx-'||o.seq||'-'||o.vid), o.enc_id, o.pid, o.dx_code, 'ICD-10', o.dx_name, 'primary', 'Clinical diagnosis at OPD', true
FROM _opd o
WHERE o.enc_status IN ('completed','in_progress')
ON CONFLICT (id) DO NOTHING;

INSERT INTO reception.opd_case_paper (id, hospital_id, visit_id, patient_id, doctor_id, department_id, chief_complaint, history, examination, diagnosis, advice, investigations, follow_up_date, follow_up_instructions)
SELECT pg_temp.sq_id('opd-paper-'||o.seq||'-'||o.vid), o.hid, o.visit_id, o.pid, o.doc_id, o.did, o.chief,
       'No major comorbidities requiring admission. Medication history reviewed.',
       'Afebrile, haemodynamically stable. CVS: S1S2 normal. RS: clear. P/A: soft, non-tender.',
       o.dx_name||' ('||o.dx_code||')',
       'Take medicines as prescribed. Adequate hydration and rest. Return immediately if red-flag symptoms occur.',
       CASE WHEN (o.seq+o.vid)%2=0 THEN 'CBC, CRP; review in 48 hours' ELSE 'Targeted blood investigations as advised' END,
       o.follow_up_date, CASE WHEN o.follow_up_date IS NOT NULL THEN 'Carry reports and medicine strips' ELSE NULL END
FROM _opd o
WHERE o.enc_status='completed'
ON CONFLICT DO NOTHING;

INSERT INTO queue.queue_entry (id, hospital_id, queue_type, department_id, service_point_id, service_point_name, visit_id, patient_id, appointment_id, token_number, patient_name, priority, status, served_by, called_at, started_at, completed_at, estimated_wait_minutes, queue_date, doctor_id)
SELECT pg_temp.sq_id('opd-queue-'||o.seq||'-'||o.vid), o.hid, 'consult', o.did, 'SP-'||o.dcode||'-'||o.pfx, o.dname||' OPD',
       o.visit_id, o.pid, o.appt_id, o.pfx||'-'||lpad((o.seq*3+o.vid)::text,3,'0'), o.pname, o.priority,
       CASE o.visit_status WHEN 'completed' THEN 'completed' WHEN 'in_consultation' THEN 'in_progress' ELSE 'waiting' END,
       o.doc_id, o.scheduled_at - interval '8 minutes', o.scheduled_at, CASE WHEN o.visit_status='completed' THEN o.scheduled_at + interval '20 minutes' ELSE NULL END,
       10 + (o.seq % 25), o.scheduled_at::date, o.doc_id
FROM _opd o
WHERE (o.seq + o.vid) % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.charge (id, hospital_id, visit_id, encounter_id, patient_id, charge_code, charge_name, category, quantity, unit_price_qar, total_qar, status, insurance_claimable, posted_by, posted_at, entry_mode, tax_category, hsn_code)
SELECT pg_temp.sq_id('opd-chg-'||o.seq||'-'||o.vid), o.hid, o.visit_id, o.enc_id, o.pid,
       CASE WHEN o.case_type='follow_up' THEN 'CONS-FU' ELSE 'CONS-OPD' END,
       CASE WHEN o.case_type='follow_up' THEN 'Follow-up Consultation' ELSE 'OPD Consultation' END,
       'consultation', 1, o.consult_fee, o.consult_fee, 'posted', o.payer_class<>'general', o.doc_id, o.scheduled_at, 'manual', 'healthcare_exempt', '9993'
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.charge (id, hospital_id, visit_id, encounter_id, patient_id, charge_code, charge_name, category, quantity, unit_price_qar, total_qar, status, insurance_claimable, posted_by, posted_at, entry_mode, tax_category, hsn_code)
SELECT pg_temp.sq_id('opd-chg-case-'||o.seq||'-'||o.vid), o.hid, o.visit_id, o.enc_id, o.pid, 'CASE-PAPER', 'OPD Case Paper Fee', 'consultation', 1, o.case_fee, o.case_fee, 'posted', false, o.doc_id, o.scheduled_at, 'manual', 'healthcare_exempt', '9993'
FROM _opd o WHERE o.case_fee > 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.invoice (id, hospital_id, visit_id, patient_id, invoice_number, subtotal_qar, discount_qar, tax_qar, total_qar, amount_paid_qar, amount_due_qar, status, insurance_claim_status, issued_at, payer_class, e_invoice_required, currency, invoice_type)
SELECT pg_temp.sq_id('opd-inv-'||o.seq||'-'||o.vid), o.hid, o.visit_id, o.pid, o.inv_no, o.total_fee, 0, 0, o.total_fee,
       CASE WHEN o.visit_status='completed' THEN o.total_fee ELSE 0 END,
       CASE WHEN o.visit_status='completed' THEN 0 ELSE o.total_fee END,
       CASE WHEN o.visit_status='completed' THEN 'paid' ELSE 'issued' END,
       CASE WHEN o.payer_class='general' THEN NULL ELSE 'not_submitted' END,
       o.scheduled_at, o.payer_class, false, 'INR', 'opd'
FROM _opd o
ON CONFLICT DO NOTHING;

INSERT INTO billing.invoice_line (id, invoice_id, charge_id, description, quantity, unit_price_qar, total_qar, base_price_qar, hsn_code)
SELECT pg_temp.sq_id('opd-invline-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-inv-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-chg-'||o.seq||'-'||o.vid),
       CASE WHEN o.case_type='follow_up' THEN 'Follow-up Consultation' ELSE 'OPD Consultation' END, 1, o.consult_fee, o.consult_fee, o.consult_fee, '9993'
FROM _opd o
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.invoice_line (id, invoice_id, charge_id, description, quantity, unit_price_qar, total_qar, base_price_qar, hsn_code)
SELECT pg_temp.sq_id('opd-invline-case-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-inv-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-chg-case-'||o.seq||'-'||o.vid),
       'OPD Case Paper Fee', 1, o.case_fee, o.case_fee, o.case_fee, '9993'
FROM _opd o WHERE o.case_fee > 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.payment (id, invoice_id, patient_id, amount_qar, method, reference, status, received_by, received_at, counter_code, counter_name)
SELECT pg_temp.sq_id('opd-pay-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-inv-'||o.seq||'-'||o.vid), o.pid, o.total_fee,
       CASE o.pay_mode WHEN 'cash' THEN 'cash' WHEN 'card' THEN 'card' ELSE 'upi' END,
       CASE o.pay_mode WHEN 'cash' THEN 'CASH-'||o.pfx||'-'||lpad((o.seq*10+o.vid)::text,5,'0')
                       WHEN 'card' THEN 'CARD-'||o.pfx||'-'||lpad((o.seq*10+o.vid)::text,5,'0')
                       ELSE 'UPI-'||o.pfx||lower(o.pname)||'@okhdfc' END,
       'captured', o.doc_id, o.scheduled_at + interval '1 minute',
       CASE WHEN o.pfx='PUN' THEN 'OPD-C1' WHEN o.pfx='KOC' THEN 'OPD-K1' ELSE 'OPD-D1' END,
       CASE WHEN o.pfx='PUN' THEN 'OPD Counter 1 - Pune' WHEN o.pfx='KOC' THEN 'OPD Counter 1 - Kochi' ELSE 'OPD Counter 1 - Delhi' END
FROM _opd o
WHERE o.visit_status IN ('completed','in_consultation')
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.tax_line (id, invoice_id, hsn_code, tax_category, taxable_qar, rate_pct, tax_qar, is_exempt)
SELECT pg_temp.sq_id('opd-tax-'||o.seq||'-'||o.vid), pg_temp.sq_id('opd-inv-'||o.seq||'-'||o.vid), '9993', 'healthcare_exempt', o.total_fee, 0, 0, true
FROM _opd o
ON CONFLICT (id) DO NOTHING;

-- OPD fee rules per hospital/department
INSERT INTO reception.opd_fee_rule (id, hospital_id, department_id, case_type, consultation_fee_inr, case_paper_fee_inr, free_follow_up_days, active)
SELECT pg_temp.sq_id('opd-fee-'||h.hcode||'-'||d.dcode), h.hid, d.did, ct.ct,
       CASE d.dcode WHEN 'CARD' THEN 1500 WHEN 'NEURO' THEN 1400 WHEN 'ONCO' THEN 1600 WHEN 'NEPH' THEN 1300 WHEN 'OBG' THEN 1200 WHEN 'ORTHO' THEN 1200 WHEN 'SURG' THEN 1200 WHEN 'PAED' THEN 900 ELSE 800 END
       - CASE WHEN ct.ct='follow_up' THEN 300 ELSE 0 END,
       CASE WHEN ct.ct='new_case' THEN 200 ELSE 0 END, 15, true
FROM _h h CROSS JOIN _d d CROSS JOIN (VALUES ('new_case'),('follow_up')) AS ct(ct)
WHERE d.hcode = h.hcode AND d.dcode IN ('IM','CARD','NEURO','OBG','ORTHO','PAED','NEPH','ONCO','SURG')
ON CONFLICT (id) DO NOTHING;

-- Cashier shift cashups and OPD counter shifts
INSERT INTO billing.shift_cashup (id, hospital_id, cashier_id, opened_at, closed_at, opening_float_qar, cash_collected_qar, counted_cash_qar, variance_qar, status, note, counter_code, counter_name, total_collected_qar, method_breakdown)
SELECT pg_temp.sq_id('cashup-'||h.hcode||'-'||d.d), h.hid, (SELECT user_id FROM _staff WHERE hcode=h.hcode AND designation LIKE 'Front Office%' LIMIT 1),
       (CURRENT_DATE - d.d)::timestamptz + interval '8 hours', (CURRENT_DATE - d.d)::timestamptz + interval '20 hours',
       5000, 15000 + d.d*2300, 15000 + d.d*2300, 0, 'CLOSED', 'End of day cash tally',
       CASE h.pfx WHEN 'PUN' THEN 'OPD-C1' WHEN 'KOC' THEN 'OPD-K1' ELSE 'OPD-D1' END,
       CASE h.pfx WHEN 'PUN' THEN 'OPD Counter 1 - Pune' WHEN 'KOC' THEN 'OPD Counter 1 - Kochi' ELSE 'OPD Counter 1 - Delhi' END,
       48000 + d.d*4100, jsonb_build_object('cash', 15000 + d.d*2300, 'upi', 22000 + d.d*1100, 'card', 11000 + d.d*700)
FROM _h h CROSS JOIN generate_series(1,3) AS d(d)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.opd_counter_shift (id, hospital_id, counter_name, cashier_id, opened_at, closed_at, opening_float, cash_collected, card_collected, upi_collected, other_collected, refunds, total_collected, counted_cash, variance, status, notes)
SELECT pg_temp.sq_id('phshift-'||h.hcode||'-'||d.d), h.hid, 'Pharmacy OPD Counter '||h.pfx, (SELECT user_id FROM _staff WHERE hcode=h.hcode AND designation LIKE '%Pharmacist%' LIMIT 1),
       (CURRENT_DATE - d.d)::timestamptz + interval '8 hours', (CURRENT_DATE - d.d)::timestamptz + interval '21 hours',
       2000, 8600 + d.d*1100, 5200 + d.d*800, 9300 + d.d*1250, 400, 150, 23350 + d.d*3150, 8600 + d.d*1100, 0, 'CLOSED', 'Pharmacy counter day close'
FROM _h h CROSS JOIN generate_series(1,3) AS d(d)
ON CONFLICT (id) DO NOTHING;

-- ---------- OPD prescriptions ----------
CREATE TEMP TABLE _rx AS
SELECT o.seq, o.vid, o.hid, o.hcode, o.pfx, o.pid, o.pname, o.enc_id, o.doc_id, o.doc_name, o.doc_reg, o.doc_qual,
       o.scheduled_at, o.enc_status, g.n,
       pg_temp.sq_id('opd-rx-'||o.seq||'-'||o.vid||'-'||g.n) AS rx_id,
       d.id AS drug_id, d.code AS drug_code, d.name AS drug_name, d.strength, d.form, d.generic_name, d.schedule AS schedule_class,
       CASE g.n WHEN 1 THEN '1 tablet' ELSE '1 tablet' END AS dose,
       CASE (o.seq + o.vid + g.n) % 3 WHEN 0 THEN 'Once daily' WHEN 1 THEN 'Twice daily' ELSE 'Thrice daily' END AS frequency,
       CASE (o.seq + o.vid + g.n) % 3 WHEN 0 THEN 'OD' WHEN 1 THEN 'BD' ELSE 'TDS' END AS frequency_code,
       d.route,
       CASE WHEN (o.seq+o.vid+g.n)%2=0 THEN '10 days' ELSE '5 days' END AS duration,
       CASE WHEN (o.seq+o.vid+g.n)%2=0 THEN 10 ELSE 5 END AS duration_days,
       CASE WHEN (o.seq+o.vid+g.n)%2=0 THEN 20 ELSE 10 END AS qty,
       CASE WHEN (o.seq+o.vid+g.n)%2=0 THEN 'After food' ELSE 'After food; complete the course' END AS instructions
FROM _opd o
CROSS JOIN LATERAL generate_series(1, 2 + ((o.seq + o.vid) % 2)) AS g(n)
JOIN LATERAL (
  SELECT * FROM master_data.drug d2
  WHERE d2.code = (ARRAY['PARA-500','PANT-40','MET-500','AMLO-5','TELMI-40','ATORVA-10','AMOX-500','AZITH-500','CETI-10','ORS-01','ONDA-4','DOM-10','IBU-400','THYRO-50','CALCIUM-500','IRON-FA','SALB-2','BUDES-200','CLOPI-75','ASA-75'])[1 + ((o.seq*3 + o.vid*5 + g.n*7) % 20)]
  LIMIT 1
) d ON true
WHERE o.enc_status IN ('completed','in_progress');

INSERT INTO clinical.prescription (id, encounter_id, patient_id, drug_id, drug_name, strength, form, dose, frequency, frequency_code, route, duration, duration_days, instructions, quantity, is_prn, status, prescribed_by, prescribed_at, allergy_status, prescriber_registration, prescriber_qualification, generic_name, schedule_class, high_alert, chemo)
SELECT rx_id, enc_id, pid, drug_id, drug_name, strength, form, dose, frequency, frequency_code, route, duration, duration_days, instructions, qty,
       false, 'active', doc_id, scheduled_at + interval '10 minutes', 'checked', doc_reg, doc_qual, generic_name, schedule_class, false, false
FROM _rx rx
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_entry (id, hospital_id, encounter_id, patient_id, order_type, order_code, order_name, status, priority, instructions, ordered_by, ordered_at)
SELECT pg_temp.sq_id('opd-order-rx-'||rx.seq||'-'||rx.vid||'-'||rx.n), rx.hid, rx.enc_id, rx.pid, 'medication', rx.drug_code, rx.drug_name,
       'completed', 'routine', rx.instructions, rx.doc_id, rx.scheduled_at + interval '10 minutes'
FROM _rx rx
ON CONFLICT (id) DO NOTHING;

-- ---------- Laboratory orders, results, reports, critical results ----------
CREATE TEMP TABLE _labord AS
SELECT o.seq, o.vid, o.hid, o.hcode, o.pfx, o.pid, o.pname, o.enc_id, o.doc_id, o.doc_name, o.scheduled_at, o.enc_status, o.priority,
       pg_temp.sq_id('labord-'||o.seq||'-'||o.vid) AS lab_id,
       'LAB-'||o.pfx||'-'||lpad((o.seq*10+o.vid)::text,5,'0') AS order_no,
       CASE WHEN o.enc_status='in_progress' THEN 'collected' ELSE 'completed' END AS lab_status,
       CASE WHEN o.enc_status='in_progress' THEN 'pending' ELSE 'released' END AS result_status,
       o.scheduled_at + interval '25 minutes' AS collected_at,
       o.scheduled_at + interval '50 minutes' AS received_at,
       o.scheduled_at + interval '65 minutes' AS started_at,
       CASE WHEN o.enc_status='in_progress' THEN NULL ELSE o.scheduled_at + interval '3 hours' END AS completed_at,
       CASE WHEN o.enc_status='in_progress' THEN NULL ELSE o.scheduled_at + interval '3 hours 20 minutes' END AS verified_at,
       CASE WHEN o.enc_status='in_progress' THEN NULL ELSE o.scheduled_at + interval '3 hours 35 minutes' END AS released_at
FROM _opd o
WHERE o.enc_status IN ('completed','in_progress') AND (o.seq + o.vid) % 2 = 0;

INSERT INTO laboratory.lab_order (id, hospital_id, encounter_id, patient_id, order_number, priority, status, clinical_note, ordered_by, ordered_at, specimen_taken_at, received_at, started_at, completed_at, result_status, verified_at, verified_by, released_at, released_by, barcode_id, accession_id, collection_mode, outsourced, label_printed_at)
SELECT l.lab_id, l.hid, l.enc_id, l.pid, l.order_no,
       CASE WHEN l.priority='urgent' OR (l.seq % 9 = 0) THEN 'urgent' ELSE 'routine' END,
       l.lab_status, 'OPD diagnostic workup for '||l.pname, l.doc_id, l.scheduled_at + interval '15 minutes',
       l.collected_at, l.received_at, l.started_at, l.completed_at, l.result_status, l.verified_at,
       (SELECT user_id FROM _staff WHERE hcode=l.hcode AND designation LIKE '%Lab Technician%' LIMIT 1),
       l.released_at, (SELECT user_id FROM _staff WHERE hcode=l.hcode AND designation LIKE '%Pathologist%' LIMIT 1),
       'BC-'||l.pfx||'-'||lpad((l.seq*10+l.vid)::text,5,'0'), 'ACC-'||l.pfx||'-'||lpad((l.seq*10+l.vid)::text,5,'0'),
       CASE WHEN l.seq % 5 = 0 THEN 'home_collection' ELSE 'walk_in' END, false, l.scheduled_at + interval '16 minutes'
FROM _labord l
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _labreq AS
WITH base AS (
  SELECT l.seq, l.vid, l.hid, l.hcode, l.pfx, l.pid, l.lab_id, l.enc_status, l.scheduled_at, l.completed_at,
         g.n, t.id AS test_id, t.code AS test_code, t.name AS test_name, t.unit, t.reference_range,
         pg_temp.sq_id('labreq-'||l.seq||'-'||l.vid||'-'||g.n) AS req_id
  FROM _labord l
  CROSS JOIN LATERAL generate_series(1, 1 + ((l.seq + l.vid) % 2)) AS g(n)
  JOIN LATERAL (
    SELECT * FROM master_data.lab_test lt
    WHERE lt.code = (ARRAY['CBC','HB','LFT','KFT','HBA1C','LIPID','TSH','TROPI','CRP','PT-INR','D-DIMER','UREA','CREAT','NA','K','DENGUE-NS1','WIDAL','URINE-RM','VITD','TFT'])[1 + ((l.seq*3 + l.vid*5 + g.n*7) % 20)]
    LIMIT 1
  ) t ON true
)
SELECT b.*,
  CASE b.test_code
    WHEN 'CBC' THEN (CASE WHEN b.seq % 13 = 0 THEN '6.2' ELSE (11.8 + ((b.seq*7+b.vid)%40)*0.1)::numeric(4,1)::text END)||' g/dL; WBC '||(4800 + (b.seq*37+b.vid*11)%7000)||'/uL; Platelets '||(140000 + (b.seq*211+b.vid*97)%140000)||'/uL'
    WHEN 'HB' THEN CASE WHEN b.seq % 13 = 0 THEN '6.2' ELSE (11.8 + ((b.seq*7+b.vid)%40)*0.1)::numeric(4,1)::text END
    WHEN 'LFT' THEN 'Bilirubin '||((b.seq%15)*0.1 + 0.4)::numeric(3,1)||' mg/dL; ALT '||(22 + (b.seq*3)%45)||' U/L; AST '||(20 + (b.seq*5)%40)||' U/L; ALP '||(80 + (b.seq*7)%70)||' U/L'
    WHEN 'KFT' THEN 'Urea '||(18 + (b.seq*3)%35)||' mg/dL; Creatinine '||(0.7 + ((b.seq*11+b.vid)%20)*0.05)::numeric(4,2)||' mg/dL'
    WHEN 'HBA1C' THEN (5.2 + ((b.seq*7+b.vid)%45)*0.1)::numeric(3,1)::text
    WHEN 'LIPID' THEN 'Total '||(160 + (b.seq*7)%70)||' mg/dL; LDL '||(85 + (b.seq*11)%60)||' mg/dL; HDL '||(38 + (b.seq*3)%22)||' mg/dL; TG '||(110 + (b.seq*13)%120)||' mg/dL'
    WHEN 'TSH' THEN (0.6 + ((b.seq*5+b.vid)%45)*0.12)::numeric(4,2)::text
    WHEN 'TFT' THEN 'TSH '||(0.6 + ((b.seq*5+b.vid)%45)*0.12)::numeric(4,2)||' mIU/L; T3 1.1 ng/mL; T4 8.4 ug/dL'
    WHEN 'TROPI' THEN CASE WHEN b.seq % 3 = 0 THEN '1.20' ELSE (0.01 + ((b.seq*3+b.vid)%3)*0.01)::numeric(3,2)::text END
    WHEN 'CRP' THEN (2 + (b.seq*7)%85)::numeric(4,1)::text
    WHEN 'PT-INR' THEN (0.95 + ((b.seq*3+b.vid)%25)*0.02)::numeric(3,2)::text
    WHEN 'D-DIMER' THEN (180 + (b.seq*97)%1200)::text
    WHEN 'UREA' THEN (16 + (b.seq*3)%38)::text
    WHEN 'CREAT' THEN (0.7 + ((b.seq*11+b.vid)%20)*0.05)::numeric(4,2)::text
    WHEN 'NA' THEN CASE WHEN b.seq % 17 = 0 THEN '118' ELSE (136 + (b.seq*3)%8)::text END
    WHEN 'K' THEN CASE WHEN b.seq % 11 = 0 THEN '6.8' WHEN b.seq % 19 = 0 THEN '2.9' ELSE (3.6 + ((b.seq*3+b.vid)%13)*0.1)::numeric(3,1)::text END
    WHEN 'DENGUE-NS1' THEN CASE WHEN b.seq % 5 = 0 THEN 'Positive (Index 6.4)' ELSE 'Negative' END
    WHEN 'WIDAL' THEN CASE WHEN b.seq % 7 = 0 THEN 'TO 1:160; TH 1:80' ELSE 'Non-reactive (<1:80)' END
    WHEN 'URINE-RM' THEN 'Colour pale yellow; Albumin trace; WBC '||(2 + (b.seq%8))||'-'||(4 + (b.seq%8))||'/hpf; RBC 0-2/hpf'
    WHEN 'VITD' THEN (14 + (b.seq*3)%55)::text
    ELSE 'Normal'
  END AS result_value
FROM base b;

INSERT INTO laboratory.lab_test_request (id, lab_order_id, test_code, test_name, status, result_value, unit, reference_range, is_abnormal, notes, result_entered_by, result_entered_at, entered_via, is_delta_blocked)
SELECT r.req_id, r.lab_id, r.test_code, r.test_name,
       CASE WHEN r.enc_status='in_progress' THEN 'pending' ELSE 'verified' END,
       CASE WHEN r.enc_status='in_progress' THEN NULL ELSE r.result_value END,
       r.unit, r.reference_range,
       CASE WHEN r.enc_status<>'in_progress' AND (
         (r.test_code IN ('CBC','HB') AND r.result_value LIKE '6.2%') OR
         (r.test_code='TROPI' AND r.result_value::numeric > 0.04) OR
         (r.test_code='K' AND (r.result_value::numeric > 5.1 OR r.result_value::numeric < 3.5)) OR
         (r.test_code='HBA1C' AND r.result_value::numeric > 5.6) OR
         (r.test_code='DENGUE-NS1' AND r.result_value LIKE 'Positive%') OR
         (r.test_code='WIDAL' AND r.result_value LIKE 'TO 1:160%')
       ) THEN true ELSE false END,
       CASE WHEN r.enc_status='in_progress' THEN NULL ELSE 'Result verified by pathologist' END,
       (SELECT user_id FROM _staff WHERE hcode=r.hcode AND designation LIKE '%Lab Technician%' LIMIT 1),
       r.completed_at, 'MANUAL', false
FROM _labreq r
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.lab_report (id, hospital_id, lab_order_id, report_version, storage_key, published_by, published_at, delivered_via, delivered_at, language, delivery_channel)
SELECT pg_temp.sq_id('labrep-'||l.seq||'-'||l.vid), l.hid, l.lab_id, 1, 'reports/'||l.pfx||'/'||l.order_no||'.pdf',
       (SELECT user_id FROM _staff WHERE hcode=l.hcode AND designation LIKE '%Pathologist%' LIMIT 1),
       l.released_at, CASE WHEN l.seq%3=0 THEN 'WHATSAPP' WHEN l.seq%3=1 THEN 'PORTAL' ELSE 'COUNTER' END,
       l.released_at, 'en', CASE WHEN l.seq%3=0 THEN 'WHATSAPP' ELSE 'PORTAL' END
FROM _labord l WHERE l.result_status='released'
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.specimen_custody (id, lab_order_id, event, actor_id, note, occurred_at)
SELECT pg_temp.sq_id('labcust-'||l.seq||'-'||l.vid||'-'||e.n), l.lab_id, e.evt,
       (SELECT user_id FROM _staff WHERE hcode=l.hcode AND designation LIKE '%Lab Technician%' LIMIT 1), e.note,
       l.collected_at + ((e.n-1) * interval '20 minutes')
FROM _labord l
CROSS JOIN (VALUES (1,'COLLECTED','Sample collected and barcoded'),(2,'RECEIVED','Sample received in laboratory'),(3,'PROCESSED','Sample processed on analyser')) AS e(n,evt,note)
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.traceability_record (id, hospital_id, lab_order_id, lab_test_request_id, barcode, specimen_type, instrument, reagent_lot, calibrator_lot, performed_by, performed_at, notes)
SELECT pg_temp.sq_id('labtrace-'||r.seq||'-'||r.vid||'-'||r.n), r.hid, r.lab_id, r.req_id, 'BC-'||r.pfx||'-'||lpad((r.seq*10+r.vid)::text,5,'0'),
       CASE WHEN r.test_code IN ('CBC','HB','PT-INR','D-DIMER') THEN 'EDTA/Citrate Blood' WHEN r.test_code='URINE-RM' THEN 'Urine' ELSE 'Serum' END,
       CASE WHEN r.test_code IN ('CBC','HB','PT-INR','D-DIMER') THEN 'Sysmex XN-1000' WHEN r.test_code IN ('TROPI','TSH','TFT','HBA1C') THEN 'Roche Cobas e411' ELSE 'Beckman AU680' END,
       'RGT-'||lpad(((r.seq*13)%900+100)::text,4,'0'), 'CAL-'||lpad(((r.seq*7)%90+10)::text,3,'0'),
       (SELECT user_id FROM _staff WHERE hcode=r.hcode AND designation LIKE '%Lab Technician%' LIMIT 1),
       r.completed_at, 'Analyte traceability record'
FROM _labreq r WHERE r.enc_status='completed'
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _crit AS
SELECT r.*, pg_temp.sq_id('crit-'||r.seq||'-'||r.vid||'-'||r.n) AS crit_id,
       CASE WHEN r.test_code='TROPI' THEN 'CRITICAL_HIGH' WHEN r.test_code='K' AND r.result_value::numeric > 5.1 THEN 'CRITICAL_HIGH'
            WHEN r.test_code='K' THEN 'CRITICAL_LOW' WHEN r.test_code IN ('CBC','HB') THEN 'CRITICAL_LOW' ELSE 'CRITICAL_HIGH' END AS criticality
FROM _labreq r
WHERE r.enc_status='completed' AND (
  (r.test_code='TROPI' AND r.result_value::numeric > 0.5) OR
  (r.test_code='K' AND r.result_value::numeric = 6.8) OR
  (r.test_code IN ('CBC','HB') AND r.result_value LIKE '6.2%')
);

INSERT INTO laboratory.critical_result (id, hospital_id, lab_order_id, lab_test_request_id, patient_id, test_code, test_name, result_value, criticality, status, sla_minutes, acked_by, acked_at, escalated_level, treating_consultant_id, consultant_notified_at, closed_at)
SELECT c.crit_id, c.hid, c.lab_id, c.req_id, c.pid, c.test_code, c.test_name, c.result_value, c.criticality,
       CASE WHEN c.seq % 2 = 0 THEN 'OPEN' ELSE 'ACKNOWLEDGED' END, 30,
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE (SELECT user_id FROM _doc WHERE hcode=c.hcode ORDER BY emp_id LIMIT 1) END,
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE c.completed_at + interval '10 minutes' END,
       CASE WHEN c.seq % 4 = 0 THEN 2 ELSE 1 END,
       (SELECT user_id FROM _doc WHERE hcode=c.hcode ORDER BY emp_id LIMIT 1),
       c.completed_at + interval '5 minutes',
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE c.completed_at + interval '25 minutes' END
FROM _crit c
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.critical_result_communication (id, hospital_id, critical_result_id, recipient_type, recipient_id, recipient_name, channel, status, message, attempted_by, attempted_at, acknowledged_at, notes)
SELECT pg_temp.sq_id('critcomm-'||c.seq||'-'||c.vid||'-'||c.n), c.hid, c.crit_id, 'CONSULTANT',
       (SELECT user_id FROM _doc WHERE hcode=c.hcode ORDER BY emp_id LIMIT 1),
       (SELECT dname FROM _doc WHERE hcode=c.hcode ORDER BY emp_id LIMIT 1),
       CASE WHEN c.seq%2=0 THEN 'PHONE' ELSE 'SMS' END, CASE WHEN c.seq%2=0 THEN 'NOTIFIED' ELSE 'ACKNOWLEDGED' END,
       'Critical '||c.test_name||' value '||c.result_value||' - immediate clinical review requested',
       (SELECT user_id FROM _staff WHERE hcode=c.hcode AND designation LIKE '%Lab Technician%' LIMIT 1),
       c.completed_at + interval '5 minutes', CASE WHEN c.seq%2=1 THEN c.completed_at + interval '12 minutes' ELSE NULL END, 'Critical result escalation'
FROM _crit c
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.critical_result_ack (id, critical_result_id, actor_id, note, occurred_at)
SELECT pg_temp.sq_id('critack-'||c.seq||'-'||c.vid||'-'||c.n), c.crit_id, (SELECT user_id FROM _doc WHERE hcode=c.hcode ORDER BY emp_id LIMIT 1),
       'Received and acknowledged by treating consultant', c.completed_at + interval '10 minutes'
FROM _crit c WHERE c.seq % 2 = 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.lab_result_amendment (id, hospital_id, lab_order_id, lab_test_request_id, old_value, new_value, reason, amended_by, amended_at)
SELECT pg_temp.sq_id('labamend-'||r.seq||'-'||r.vid||'-'||r.n), r.hid, r.lab_id, r.req_id,
       CASE WHEN r.test_code='K' THEN '5.4' ELSE '11.9' END, r.result_value, 'Repeat analysis after sample re-run and QC review',
       (SELECT user_id FROM _staff WHERE hcode=r.hcode AND designation LIKE '%Pathologist%' LIMIT 1), r.completed_at + interval '2 hours'
FROM _labreq r WHERE r.enc_status='completed' AND r.seq % 29 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO laboratory.lab_referral (id, hospital_id, lab_order_id, referral_no, external_lab_name, external_lab_code, external_lab_nabl, reason, status, tracking_no, sent_at, received_at, result_summary, cost_inr, notes)
SELECT pg_temp.sq_id('labref-'||l.seq||'-'||l.vid), l.hid, l.lab_id, 'LREF-'||l.pfx||'-'||lpad((l.seq*10+l.vid)::text,5,'0'),
       CASE WHEN l.pfx='PUN' THEN 'Metropolis Healthcare Ltd, Pune' WHEN l.pfx='KOC' THEN 'Amrita Institute Reference Lab, Kochi' ELSE 'Dr Lal PathLabs, New Delhi' END,
       'EXT-'||l.pfx, 'NABL-MC-4521', 'Specialised assay not available in-house', 'RECEIVED',
       'TRK-'||l.pfx||'-'||lpad((l.seq*10+l.vid)::text,5,'0'), l.collected_at, l.received_at,
       'Report received and uploaded to patient record', 1850, 'Outsourced reference laboratory test'
FROM _labord l WHERE l.seq % 37 = 0
ON CONFLICT DO NOTHING;

-- ---------- Radiology orders, studies, reports, doses ----------
CREATE TEMP TABLE _radord AS
SELECT o.seq, o.vid, o.hid, o.hcode, o.pfx, o.pid, o.pname, o.enc_id, o.doc_id, o.doc_name, o.scheduled_at, o.enc_status,
       pg_temp.sq_id('radord-'||o.seq||'-'||o.vid) AS rad_id,
       pg_temp.sq_id('radstudy-'||o.seq||'-'||o.vid) AS study_id,
       pg_temp.sq_id('radrep-'||o.seq||'-'||o.vid) AS report_id,
       'RAD-'||o.pfx||'-'||lpad((o.seq*10+o.vid)::text,5,'0') AS accession,
       '1.2.826.0.1.3680043.8.498.'||(100000000 + o.seq*1000 + o.vid)::text AS study_uid,
       CASE (o.seq + o.vid) % 6
         WHEN 0 THEN 'X-RAY' WHEN 1 THEN 'USG' WHEN 2 THEN 'CT' WHEN 3 THEN 'MRI' WHEN 4 THEN 'X-RAY' ELSE 'USG' END AS modality,
       CASE (o.seq + o.vid) % 6
         WHEN 0 THEN 'Chest' WHEN 1 THEN 'Abdomen' WHEN 2 THEN 'Head' WHEN 3 THEN 'Brain' WHEN 4 THEN 'Knee' ELSE 'Pelvis' END AS body_part,
       CASE (o.seq + o.vid) % 6
         WHEN 0 THEN 'Bilateral lung fields clear. Cardiothoracic ratio normal. No pleural effusion or pneumothorax.'
         WHEN 1 THEN 'Liver and spleen normal in size. No biliary calculi. Both kidneys normal. No free fluid.'
         WHEN 2 THEN CASE WHEN o.seq % 11 = 0 THEN 'Acute hyperdense right middle cerebral artery territory infarct with mass effect.' ELSE 'No acute intracranial haemorrhage or infarct. Ventricles normal.' END
         WHEN 3 THEN 'Age-related cerebral atrophy. No acute infarct or bleed. No mass lesion.'
         WHEN 4 THEN 'No fracture or dislocation. Mild medial joint space narrowing with osteophytes.'
         ELSE 'Uterus normal in size. Endometrial stripe normal. Bilateral ovaries unremarkable.' END AS findings,
       CASE (o.seq + o.vid) % 6
         WHEN 0 THEN 'No active pulmonary disease.'
         WHEN 1 THEN 'Normal ultrasound abdomen.'
         WHEN 2 THEN CASE WHEN o.seq % 11 = 0 THEN 'Acute right MCA territory infarct.' ELSE 'Normal CT head.' END
         WHEN 3 THEN 'Mild cerebral atrophy.'
         WHEN 4 THEN 'Mild osteoarthritic changes of knee.'
         ELSE 'Normal pelvic ultrasound.' END AS impression,
       (o.seq + o.vid) % 6 IN (2,3) AS contrast_req,
       o.scheduled_at + interval '40 minutes' AS performed_at
FROM _opd o
WHERE o.enc_status IN ('completed','in_progress') AND (o.seq + o.vid) % 4 = 0;

INSERT INTO radiology.rad_order (id, hospital_id, patient_id, encounter_id, accession, modality, body_part, priority, status, clinical_note, ordered_by, ordered_at, scheduled_at, contrast_required, contrast_agent)
SELECT r.rad_id, r.hid, r.pid, r.enc_id, r.accession, r.modality, r.body_part,
       CASE WHEN r.seq % 7 = 0 THEN 'urgent' ELSE 'routine' END,
       CASE WHEN r.enc_status='in_progress' THEN 'in_progress' ELSE 'signed' END,
       'Clinical evaluation and imaging correlation', r.doc_id, r.scheduled_at + interval '15 minutes', r.scheduled_at + interval '30 minutes',
       r.contrast_req, CASE WHEN r.contrast_req THEN 'Iohexol 350 mgI/mL' ELSE NULL END
FROM _radord r
ON CONFLICT DO NOTHING;

INSERT INTO radiology.study (id, order_id, hospital_id, study_instance_uid, orthanc_study_id, series_count, completed_at, completed_by, pacs_url)
SELECT r.study_id, r.rad_id, r.hid, r.study_uid, 'ORTH-'||lpad((r.seq*10+r.vid)::text,6,'0'),
       CASE r.modality WHEN 'X-RAY' THEN 1 WHEN 'USG' THEN 1 WHEN 'CT' THEN 3 ELSE 6 END,
       r.performed_at, (SELECT user_id FROM _staff WHERE hcode=r.hcode AND designation LIKE '%Radiographer%' LIMIT 1),
       'https://pacs.squamed.in/studies/'||r.study_uid
FROM _radord r
ON CONFLICT DO NOTHING;

INSERT INTO radiology.report (id, study_id, order_id, hospital_id, report_version, template_code, findings, impression, icd_codes, status, signed_by, signed_at)
SELECT r.report_id, r.study_id, r.rad_id, r.hid, 1,
       CASE r.modality WHEN 'X-RAY' THEN 'XR-GENERAL' WHEN 'USG' THEN 'USG-GENERAL' WHEN 'CT' THEN 'CT-GENERAL' ELSE 'MRI-GENERAL' END,
       r.findings, r.impression, NULL, 'signed',
       (SELECT user_id FROM _doc WHERE hcode=r.hcode AND dcode='RAD' LIMIT 1), r.performed_at + interval '45 minutes'
FROM _radord r
WHERE r.enc_status='completed'
ON CONFLICT DO NOTHING;

INSERT INTO radiology.radiation_dose (id, hospital_id, order_id, study_id, patient_id, modality, body_part, dose_length_product, ctdi_vol, dose_area_product, entrance_skin_dose, effective_dose, exposure_count, acquisition_datetime, recorded_by, notes)
SELECT pg_temp.sq_id('raddose-'||r.seq||'-'||r.vid), r.hid, r.rad_id, r.study_id, r.pid, r.modality, r.body_part,
       CASE WHEN r.modality='CT' THEN 620 + (r.seq%20)*15 ELSE NULL END,
       CASE WHEN r.modality='CT' THEN 42 + (r.seq%12)::numeric ELSE NULL END,
       CASE WHEN r.modality IN ('X-RAY','USG') THEN 1.8 + (r.seq%9)*0.2 ELSE NULL END,
       CASE WHEN r.modality='X-RAY' THEN 0.8 + (r.seq%5)*0.1 ELSE NULL END,
       CASE r.modality WHEN 'CT' THEN 4.2 + (r.seq%8)*0.3 WHEN 'X-RAY' THEN 0.04 + (r.seq%5)*0.01 WHEN 'MRI' THEN 0 ELSE 0.08 END,
       CASE WHEN r.modality='MRI' THEN 6 ELSE 1 + (r.seq%3) END, r.performed_at,
       (SELECT user_id FROM _staff WHERE hcode=r.hcode AND designation LIKE '%Radiographer%' LIMIT 1), 'DICOM RDSR dose record'
FROM _radord r
ON CONFLICT (id) DO NOTHING;

INSERT INTO radiology.contrast_consent (id, hospital_id, order_id, patient_id, contrast_agent, status, signed_by_name, witness_name, renal_check_note, allergy_screen, signed_at, notes)
SELECT pg_temp.sq_id('radconsent-'||r.seq||'-'||r.vid), r.hid, r.rad_id, r.pid, 'Iohexol 350 mgI/mL',
       CASE WHEN r.seq % 9 = 0 THEN 'PENDING' ELSE 'SIGNED' END, r.pname, 'Staff Nurse',
       'eGFR within acceptable range; hydration advised', 'No prior contrast reaction',
       CASE WHEN r.seq % 9 = 0 THEN NULL ELSE r.performed_at - interval '30 minutes' END, 'Contrast consent for '||r.modality||' '||r.body_part
FROM _radord r WHERE r.contrast_req
ON CONFLICT (order_id) DO NOTHING;

CREATE TEMP TABLE _radcrit AS
SELECT r.*, pg_temp.sq_id('radcrit-'||r.seq||'-'||r.vid) AS crit_id
FROM _radord r WHERE r.enc_status='completed' AND r.modality='CT' AND r.seq % 11 = 0;

INSERT INTO radiology.critical_finding (id, report_id, hospital_id, severity, finding, sla_minutes, status, raised_by, raised_at, acknowledged_by, acknowledged_at, ack_note, treating_consultant_id, consultant_notified_at, closed_at, escalated_level)
SELECT c.crit_id, c.report_id, c.hid, 'critical', 'Acute intracranial bleed/infarct with mass effect requiring urgent neurosurgical review', 30,
       CASE WHEN c.seq % 2 = 0 THEN 'OPEN' ELSE 'ACKNOWLEDGED' END,
       (SELECT user_id FROM _doc WHERE hcode=c.hcode AND dcode='RAD' LIMIT 1), c.performed_at + interval '45 minutes',
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE c.doc_id END, CASE WHEN c.seq % 2 = 0 THEN NULL ELSE c.performed_at + interval '55 minutes' END,
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE 'Consultant informed telephonically and acknowledged' END,
       c.doc_id, c.performed_at + interval '50 minutes',
       CASE WHEN c.seq % 2 = 0 THEN NULL ELSE c.performed_at + interval '70 minutes' END, 1
FROM _radcrit c
ON CONFLICT (id) DO NOTHING;

INSERT INTO radiology.critical_finding_communication (id, hospital_id, critical_finding_id, recipient_type, recipient_id, recipient_name, channel, status, message, attempted_by, attempted_at, acknowledged_at, notes)
SELECT pg_temp.sq_id('radcritcomm-'||c.seq||'-'||c.vid), c.hid, c.crit_id, 'CONSULTANT', c.doc_id, c.doc_name,
       'PHONE', CASE WHEN c.seq%2=0 THEN 'NOTIFIED' ELSE 'ACKNOWLEDGED' END,
       'Critical CT finding - urgent review requested', (SELECT user_id FROM _doc WHERE hcode=c.hcode AND dcode='RAD' LIMIT 1),
       c.performed_at + interval '50 minutes', CASE WHEN c.seq%2=1 THEN c.performed_at + interval '55 minutes' ELSE NULL END, 'Critical imaging communication'
FROM _radcrit c
ON CONFLICT (id) DO NOTHING;

INSERT INTO radiology.critical_finding_ack (id, critical_finding_id, actor_id, note, occurred_at)
SELECT pg_temp.sq_id('radcritack-'||c.seq||'-'||c.vid), c.crit_id, c.doc_id, 'Acknowledged by treating consultant', c.performed_at + interval '55 minutes'
FROM _radcrit c WHERE c.seq % 2 = 1
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_entry (id, hospital_id, encounter_id, patient_id, order_type, order_code, order_name, status, priority, instructions, ordered_by, ordered_at)
SELECT pg_temp.sq_id('opd-order-rad-'||r.seq||'-'||r.vid), r.hid, r.enc_id, r.pid, 'imaging', r.modality||'-'||r.body_part, r.modality||' '||r.body_part,
       'completed', 'routine', 'Radiology order raised from OPD', r.doc_id, r.scheduled_at + interval '15 minutes'
FROM _radord r
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_entry (id, hospital_id, encounter_id, patient_id, order_type, order_code, order_name, status, priority, instructions, ordered_by, ordered_at)
SELECT pg_temp.sq_id('opd-order-lab-'||l.seq||'-'||l.vid), l.hid, l.enc_id, l.pid, 'lab', 'LAB', 'Laboratory investigations',
       'completed', l.priority, 'Lab order raised from OPD', l.doc_id, l.scheduled_at + interval '15 minutes'
FROM _labord l
ON CONFLICT (id) DO NOTHING;

-- ---------- IPD admissions, packages, deposits, billing, TPA/claims ----------
CREATE TEMP TABLE _beds AS
SELECT h.hcode, h.hid, b.id AS bed_id, b.ward_id, w.code AS wcode, w.name AS wname, b.room_id, r.code AS rcode,
       r.type AS rtype, r.tariff_per_day AS tariff, b.label,
       row_number() OVER (PARTITION BY h.hcode ORDER BY b.label) AS rn
FROM _h h
JOIN hospital_config.bed b ON b.hospital_id = h.hid
JOIN hospital_config.ward w ON w.id = b.ward_id
JOIN hospital_config.room r ON r.id = b.room_id;

CREATE TEMP TABLE _ipd (
  seq int, hcode text, hid uuid, pfx text, pid uuid, pname text, pgender text, page int, pphone text, pblood text,
  adm_id uuid, visit_id uuid, enc_id uuid, inv_id uuid, preauth_id uuid, claim_id uuid, packet_id uuid,
  admitted_at timestamptz, discharged_at timestamptz, status text, admission_type text, discharge_type text, outcome text,
  bed_id uuid, bed_label text, ward_id uuid, ward_code text, ward_name text, room_id uuid, room_code text, room_type text, room_tariff numeric,
  doc_id uuid, doc_name text, doc_reg text, dcode text, dname text, dx_code text, dx_name text,
  payer_type text, payer_name text, payer_id uuid, policy_id uuid, policy_no text, member_id text,
  package_id uuid, package_version_id uuid, package_code text, package_name text, package_price numeric,
  est_cost numeric, advance numeric, los_days int, total numeric, paid numeric, due numeric,
  inv_no text, claim_no text, preauth_no text, packet_no text, visit_no text, is_insured boolean, insurer_share numeric, patient_share numeric
);

DO $$
DECLARE
  p record; v_bed record; v_doc record; v_dcode text; v_dx_code text; v_dx_name text; v_status text; v_dtype text; v_outcome text;
  v_los int; v_admit timestamptz; v_disch timestamptz; v_payer_type text; v_payer_code text; v_payer_name text; v_payer_id uuid;
  v_policy_id uuid; v_policy_no text; v_pkg record; v_roomtariff numeric; v_est numeric; v_adv numeric; v_total numeric; v_paid numeric; v_due numeric;
  v_insurer numeric; v_patient numeric; v_bed_rn int; v_act_rn int; v_adm uuid; v_inv uuid; v_claim uuid; v_preauth uuid; v_packet uuid;
  v_visit uuid; v_enc uuid; v_pkg_id uuid; v_pkg_ver uuid; v_pkg_code text; v_pkg_name text; v_pkg_price numeric; v_admtype text;
BEGIN
  CREATE TEMP TABLE IF NOT EXISTS _actcnt (hcode text PRIMARY KEY, n int);
  INSERT INTO _actcnt SELECT hcode, 0 FROM _h ON CONFLICT DO NOTHING;

  FOR p IN SELECT * FROM _pat WHERE seq % 5 IN (1,2) ORDER BY seq LOOP
    v_status := CASE WHEN p.seq % 3 = 0 THEN 'admitted' ELSE 'discharged' END;
    v_admtype := CASE WHEN p.seq % 3 = 1 THEN 'emergency' ELSE 'planned' END;
    v_los := 2 + (p.seq % 7);
    IF v_status = 'admitted' THEN
      v_admit := (CURRENT_DATE - (1 + p.seq % 8))::timestamp + interval '8 hours' + ((p.seq%6)*40) * interval '1 minute';
      v_disch := NULL;
    ELSE
      v_admit := (CURRENT_DATE - (v_los + 4 + p.seq % 25))::timestamp + interval '9 hours' + ((p.seq%6)*35) * interval '1 minute';
      v_disch := v_admit + (v_los || ' days')::interval + interval '4 hours';
    END IF;
    v_dtype := CASE WHEN v_status='discharged' AND p.seq % 23 = 0 THEN 'dama' WHEN v_status='discharged' AND p.seq % 31 = 0 THEN 'transfer' WHEN v_status='discharged' AND p.seq % 47 = 0 THEN 'expired' ELSE 'routine' END;
    v_outcome := CASE v_dtype WHEN 'expired' THEN 'deceased' WHEN 'dama' THEN 'against_advice' WHEN 'transfer' THEN 'transferred' ELSE 'improved' END;

    -- Bed: active admissions get distinct low-numbered beds, discharged reuse others
    IF v_status = 'admitted' THEN
      UPDATE _actcnt SET n = n + 1 WHERE hcode = p.hcode RETURNING n INTO v_act_rn;
      SELECT * INTO v_bed FROM _beds WHERE hcode = p.hcode AND rn = v_act_rn;
    ELSE
      v_bed_rn := 1 + ((p.seq*3) % 30);
      SELECT * INTO v_bed FROM _beds WHERE hcode = p.hcode AND rn = v_bed_rn;
    END IF;
    v_roomtariff := COALESCE(v_bed.tariff, 1500);

    -- Specialty / doctor / diagnosis
    CASE p.seq % 6
      WHEN 0 THEN v_dcode := 'OBG'; v_dx_code := 'O80'; v_dx_name := 'Single spontaneous delivery';
      WHEN 1 THEN v_dcode := 'CARD'; v_dx_code := 'I21'; v_dx_name := 'Acute myocardial infarction';
      WHEN 2 THEN v_dcode := 'ORTHO'; v_dx_code := CASE WHEN p.seq%4=0 THEN 'S72' ELSE 'M17' END; v_dx_name := CASE WHEN p.seq%4=0 THEN 'Fracture of femur' ELSE 'Osteoarthritis of knee' END;
      WHEN 3 THEN v_dcode := 'SURG'; v_dx_code := CASE WHEN p.seq%2=0 THEN 'K35' ELSE 'K80' END; v_dx_name := CASE WHEN p.seq%2=0 THEN 'Acute appendicitis' ELSE 'Cholelithiasis' END;
      WHEN 4 THEN v_dcode := 'IM'; v_dx_code := CASE WHEN p.seq%3=0 THEN 'A90' WHEN p.seq%3=1 THEN 'J18' ELSE 'E11' END; v_dx_name := CASE WHEN p.seq%3=0 THEN 'Dengue fever' WHEN p.seq%3=1 THEN 'Pneumonia, organism unspecified' ELSE 'Type 2 diabetes mellitus' END;
      ELSE v_dcode := CASE WHEN p.age < 13 THEN 'PAED' WHEN p.seq%2=0 THEN 'ONCO' ELSE 'NEPH' END;
           v_dx_code := CASE WHEN p.age < 13 THEN 'J18' WHEN p.seq%2=0 THEN 'C50' ELSE 'N18' END;
           v_dx_name := CASE WHEN p.age < 13 THEN 'Pneumonia, organism unspecified' WHEN p.seq%2=0 THEN 'Malignant neoplasm of breast' ELSE 'Chronic kidney disease' END;
    END CASE;
    SELECT * INTO v_doc FROM _doc WHERE hcode=p.hcode AND dcode=v_dcode ORDER BY emp_id LIMIT 1;
    IF v_doc IS NULL THEN SELECT * INTO v_doc FROM _doc WHERE hcode=p.hcode ORDER BY emp_id LIMIT 1; END IF;

    -- Payer / policy / package
    v_payer_type := 'cash'; v_payer_code := NULL; v_payer_name := 'Self Pay'; v_payer_id := NULL;
    IF p.payer_code IS NOT NULL THEN
      v_payer_code := p.payer_code;
      SELECT id, name INTO v_payer_id, v_payer_name FROM insurance.payer WHERE hospital_id=p.hid AND code=p.payer_code;
      v_payer_type := CASE p.payer_code WHEN 'PMJAY' THEN 'pmjay' WHEN 'CGHS' THEN 'cghs' WHEN 'ESIC' THEN 'esic' WHEN 'MEDIASSIST' THEN 'tpa' ELSE 'tpa' END;
      SELECT id, policy_number INTO v_policy_id, v_policy_no FROM insurance.policy WHERE hospital_id=p.hid AND patient_id=p.pid LIMIT 1;
    ELSIF p.seq % 13 = 0 THEN
      v_payer_type := 'credit'; v_payer_name := CASE p.seq%3 WHEN 0 THEN 'Tata Motors Ltd (Corporate Credit)' WHEN 1 THEN 'Infosys BPM Ltd (Corporate Credit)' ELSE 'Bajaj Auto Ltd (Corporate Credit)' END;
      SELECT id, policy_number INTO v_policy_id, v_policy_no FROM insurance.policy WHERE hospital_id=p.hid AND patient_id=p.pid LIMIT 1;
    END IF;

    v_pkg_id := NULL; v_pkg_ver := NULL; v_pkg_code := NULL; v_pkg_name := NULL; v_pkg_price := NULL;
    IF v_payer_code = 'PMJAY' THEN
      v_pkg_code := CASE WHEN v_dcode='OBG' THEN 'TRX-PMJAY-DELIVERY' ELSE 'TRX-PMJAY-CATARACT' END;
    ELSIF v_payer_code = 'CGHS' THEN
      v_pkg_code := CASE WHEN v_dcode='SURG' THEN 'TRX-CGHS-APPENDIX' ELSE 'TRX-CGHS-CHOLE' END;
    ELSIF v_payer_code IS NOT NULL AND p.seq % 7 = 0 THEN
      v_pkg_code := CASE WHEN v_dcode='OBG' THEN 'TRX-CORP-MATERNITY' ELSE 'TRX-TKR-PACKAGE' END;
    END IF;
    IF v_pkg_code IS NOT NULL THEN
      SELECT bp.id, bp.name, pv.id AS ver, pv.price_qar INTO v_pkg_id, v_pkg_name, v_pkg_ver, v_pkg_price
      FROM billing.billing_package bp JOIN billing.package_version pv ON pv.package_id=bp.id AND pv.package_version=1
      WHERE bp.code=v_pkg_code LIMIT 1;
    END IF;

    v_est := CASE WHEN v_pkg_price IS NOT NULL THEN v_pkg_price ELSE round((v_roomtariff * v_los + 8500 + 2500 + 1800)::numeric,0) END;
    v_adv := CASE WHEN v_payer_type IN ('tpa','cghs','pmjay','esic') THEN 0 WHEN v_payer_type='credit' THEN 0 ELSE round(v_est * 0.4, -2) END;
    v_total := v_est + CASE WHEN p.seq%4=0 THEN 2650 ELSE 1250 END;
    IF v_status='discharged' THEN
      IF v_payer_type IN ('tpa','cghs','pmjay','esic') THEN
        v_patient := round(v_total * 0.2, -1); v_insurer := v_total - v_patient;
        v_paid := v_patient; v_due := 0;
      ELSE
        v_insurer := 0; v_patient := v_total; v_paid := v_total; v_due := 0;
      END IF;
    ELSE
      v_insurer := CASE WHEN v_payer_type IN ('tpa','cghs','pmjay','esic') THEN round(v_total*0.8, -1) ELSE 0 END;
      v_patient := v_total - v_insurer; v_paid := LEAST(v_adv, v_total); v_due := GREATEST(v_total - v_paid, 0);
    END IF;

    v_adm := pg_temp.sq_id('ipd-adm-'||p.seq); v_inv := pg_temp.sq_id('ipd-inv-'||p.seq);
    v_claim := CASE WHEN v_payer_type IN ('tpa','cghs','pmjay','esic') THEN pg_temp.sq_id('ipd-claim-'||p.seq) ELSE NULL END;
    v_preauth := CASE WHEN v_payer_type IN ('tpa','cghs','pmjay','esic') THEN pg_temp.sq_id('ipd-preauth-'||p.seq) ELSE NULL END;
    v_packet := CASE WHEN v_payer_type IN ('tpa','cghs','pmjay','esic') THEN pg_temp.sq_id('ipd-packet-'||p.seq) ELSE NULL END;
    v_visit := pg_temp.sq_id('ipd-visit-'||p.seq); v_enc := pg_temp.sq_id('ipd-enc-'||p.seq);

    INSERT INTO _ipd VALUES (
      p.seq, p.hcode, p.hid, p.pfx, p.pid, p.name, p.gender, p.age, p.phone, p.blood,
      v_adm, v_visit, v_enc, v_inv, v_preauth, v_claim, v_packet,
      v_admit, v_disch, v_status, v_admtype, v_dtype, v_outcome,
      v_bed.bed_id, v_bed.label, v_bed.ward_id, v_bed.wcode, v_bed.wname, v_bed.room_id, v_bed.rcode, v_bed.rtype, v_roomtariff,
      v_doc.user_id, v_doc.dname, v_doc.reg_no, v_doc.dcode, v_doc.dname, v_dx_code, v_dx_name,
      v_payer_type, v_payer_name, v_payer_id, v_policy_id, v_policy_no, p.member_id,
      v_pkg_id, v_pkg_ver, v_pkg_code, v_pkg_name, v_pkg_price,
      v_est, v_adv, v_los, v_total, v_paid, v_due,
      'INV-IPD-'||p.pfx||'-'||lpad(p.seq::text,4,'0'),
      CASE WHEN v_claim IS NOT NULL THEN 'CLM-'||p.pfx||'-'||lpad(p.seq::text,4,'0') ELSE NULL END,
      CASE WHEN v_preauth IS NOT NULL THEN 'PA-'||p.pfx||'-'||lpad(p.seq::text,4,'0') ELSE NULL END,
      CASE WHEN v_packet IS NOT NULL THEN 'PKT-'||p.pfx||'-'||lpad(p.seq::text,4,'0') ELSE NULL END,
      'IPD-'||p.pfx||'-'||lpad(p.seq::text,5,'0'),
      v_payer_type IN ('tpa','cghs','pmjay','esic'), v_insurer, v_patient
    );
  END LOOP;
END $$;

INSERT INTO reception.visit_registration (id, hospital_id, patient_id, visit_number, visit_type, department_id, doctor_id, reason, priority, source, status, registration_started_at, registered_at, case_type, consultation_fee_inr, case_paper_fee_inr, total_fee_inr)
SELECT i.visit_id, i.hid, i.pid, i.visit_no, 'ipd', (SELECT id FROM hospital_config.department d WHERE d.hospital_id=i.hid AND d.code=i.dcode LIMIT 1),
       i.doc_id, 'Admission for '||i.dx_name, CASE WHEN i.admission_type='emergency' THEN 'urgent' ELSE 'routine' END, 'ipd',
       CASE WHEN i.status='discharged' THEN 'completed' ELSE 'admitted' END, i.admitted_at - interval '30 minutes', i.admitted_at,
       'new_case', 0, 0, 0
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.encounter (id, hospital_id, visit_id, patient_id, doctor_id, department_id, encounter_type, status, reason, chief_complaint, started_at, ended_at)
SELECT i.enc_id, i.hid, i.visit_id, i.pid, i.doc_id, (SELECT id FROM hospital_config.department d WHERE d.hospital_id=i.hid AND d.code=i.dcode LIMIT 1),
       'ipd', CASE WHEN i.status='discharged' THEN 'completed' ELSE 'in_progress' END, i.dx_name, i.dx_name, i.admitted_at, i.discharged_at
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission (id, hospital_id, patient_id, admission_type, status, bed_id, ward_id, room_id, attending_doctor_id, admitting_consultant_id, treating_consultant_id, admission_diagnosis, source, admitted_at, admitted_by, discharged_at, discharge_type, discharge_notes, expected_discharge_at, isolation_type, payer_type, payer_name, policy_id, policy_number, member_id, preauth_id, preauth_number, package_id, package_version_id, package_code, estimated_cost, advance_deposit, credit_limit, room_category, admission_consent_signed, admission_consent_at, admission_consent_by_name)
SELECT i.adm_id, i.hid, i.pid, i.admission_type, i.status, i.bed_id, i.ward_id, i.room_id, i.doc_id, i.doc_id, i.doc_id,
       i.dx_name||' ('||i.dx_code||')', 'opd_referral', i.admitted_at, i.doc_id, i.discharged_at, CASE WHEN i.status='discharged' THEN i.discharge_type ELSE NULL END,
       CASE WHEN i.status='discharged' THEN 'Discharged in stable condition. Advice and follow-up explained.' ELSE NULL END,
       i.admitted_at + (i.los_days || ' days')::interval, CASE WHEN i.ward_code='W-ICU' THEN 'CONTACT' ELSE 'NONE' END,
       i.payer_type, i.payer_name, i.policy_id, i.policy_no, i.member_id, i.preauth_id, i.preauth_no,
       i.package_id, i.package_version_id, i.package_code, i.est_cost, i.advance, CASE WHEN i.payer_type='credit' THEN 500000 ELSE 0 END,
       i.room_type, true, i.admitted_at - interval '20 minutes', i.pname
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

UPDATE hospital_config.bed b SET status = 'occupied', updated_at = now()
FROM _ipd i WHERE b.id = i.bed_id AND i.status='admitted';
UPDATE hospital_config.bed b SET status = 'cleaning', updated_at = now()
FROM _ipd i WHERE b.id = i.bed_id AND i.status='discharged' AND i.seq % 4 = 0;
UPDATE hospital_config.bed b SET status = 'available', updated_at = now()
FROM _ipd i WHERE b.id = i.bed_id AND i.status='discharged' AND i.seq % 4 <> 0;

INSERT INTO ipd.admission_consent (id, hospital_id, admission_id, patient_id, consent_type, language, signed_by_name, relationship, witness_name, witness_relationship, signature_data, notes, signed_at)
SELECT pg_temp.sq_id('ipd-consent-'||i.seq), i.hid, i.adm_id, i.pid, 'general_admission',
       CASE i.hfc WHEN 'KOCHI' THEN 'Malayalam' WHEN 'DEMO' THEN 'Marathi' ELSE 'Hindi' END, i.pname, 'Self',
       'Staff Nurse', 'Hospital staff', 'signed_demo_'||i.seq, 'General admission and treatment consent explained in regional language', i.admitted_at - interval '20 minutes'
FROM (SELECT x.*, x.hcode AS hfc FROM _ipd x) i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.treating_team (id, hospital_id, admission_id, doctor_id, doctor_name, role, department, active, added_by, added_at)
SELECT pg_temp.sq_id('ipd-team-'||i.seq||'-1'), i.hid, i.adm_id, i.doc_id, i.doc_name, 'primary_consultant', i.dname, true, i.doc_id, i.admitted_at + interval '30 minutes'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.treating_team (id, hospital_id, admission_id, doctor_id, doctor_name, role, department, active, added_by, added_at)
SELECT pg_temp.sq_id('ipd-team-'||i.seq||'-2'), i.hid, i.adm_id, s.user_id, s.sname, 'consultant', 'Internal Medicine', true, i.doc_id, i.admitted_at + interval '35 minutes'
FROM _ipd i
JOIN LATERAL (SELECT st.user_id, st.sname FROM _staff st WHERE st.hcode=i.hcode AND st.user_id <> i.doc_id AND st.designation LIKE 'Consultant%' ORDER BY st.emp_id LIMIT 1) s ON true
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.attendant (id, admission_id, name, relationship, phone, notes)
SELECT pg_temp.sq_id('ipd-att-'||i.seq), i.adm_id, i.pname, 'Self / family attendant', i.pphone, 'Primary attendant contact'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.attendant_pass (id, hospital_id, admission_id, patient_id, pass_number, attendant_name, relationship, phone, id_proof_type, id_proof_number, valid_from, valid_until, status, issued_by, issued_at, returned_at, notes)
SELECT pg_temp.sq_id('ipd-pass-'||i.seq), i.hid, i.adm_id, i.pid, 'ATP-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), i.pname,
       'family', i.pphone, 'AADHAAR', 'XXXX-XXXX-'||lpad((1000+i.seq)::text,4,'0'), i.admitted_at, i.admitted_at + interval '10 days',
       CASE WHEN i.status='discharged' THEN 'returned' ELSE 'active' END, i.doc_id, i.admitted_at,
       CASE WHEN i.status='discharged' THEN i.discharged_at ELSE NULL END, 'Attendant pass issued at admission counter'
FROM _ipd i
ON CONFLICT DO NOTHING;

INSERT INTO ipd.admission_deposit (id, hospital_id, admission_id, patient_id, deposit_id, receipt_number, amount, method, reference, status, received_by, received_at, applied_invoice_id, applied_at, notes)
SELECT pg_temp.sq_id('ipd-dep-'||i.seq), i.hid, i.adm_id, i.pid, pg_temp.sq_id('bill-dep-'||i.seq), 'DEP-'||i.pfx||'-'||lpad(i.seq::text,4,'0'),
       GREATEST(i.advance, 5000), CASE i.seq % 3 WHEN 0 THEN 'cash' WHEN 1 THEN 'upi' ELSE 'card' END,
       'DEPREF-'||i.pfx||'-'||lpad(i.seq::text,4,'0'),
       CASE WHEN i.status='discharged' THEN 'applied' ELSE 'held' END, i.doc_id, i.admitted_at + interval '15 minutes',
       CASE WHEN i.status='discharged' THEN i.inv_id ELSE NULL END, CASE WHEN i.status='discharged' THEN i.discharged_at - interval '2 hours' ELSE NULL END,
       'Advance deposit at admission'
FROM _ipd i
ON CONFLICT DO NOTHING;

INSERT INTO billing.deposit (id, hospital_id, patient_id, amount_qar, method, reference, status, received_by, received_at, applied_invoice_id, applied_at)
SELECT pg_temp.sq_id('bill-dep-'||i.seq), i.hid, i.pid, GREATEST(i.advance, 5000), CASE i.seq % 3 WHEN 0 THEN 'cash' WHEN 1 THEN 'upi' ELSE 'card' END,
       'DEPREF-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), CASE WHEN i.status='discharged' THEN 'applied' ELSE 'held' END,
       i.doc_id, i.admitted_at + interval '15 minutes', CASE WHEN i.status='discharged' THEN i.inv_id ELSE NULL END,
       CASE WHEN i.status='discharged' THEN i.discharged_at - interval '2 hours' ELSE NULL END
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_estimate (id, hospital_id, admission_id, patient_id, estimate_number, package_amount, room_amount, doctor_amount, other_amount, total, items_json, notes)
SELECT pg_temp.sq_id('ipd-est-'||i.seq), i.hid, i.adm_id, i.pid, 'EST-'||i.pfx||'-'||lpad(i.seq::text,4,'0'),
       COALESCE(i.package_price,0), round(i.room_tariff * i.los_days,0), 6500, 4300, i.est_cost,
       '[{"item":"Room and nursing","amount":'||round(i.room_tariff*i.los_days,0)||'},{"item":"Doctor and OT","amount":10800}]',
       'Estimated cost shared with patient/attendant at admission'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_package (id, hospital_id, admission_id, package_id, package_version_id, package_code, package_name, package_type, scheme, package_price, package_days, inclusions, exclusions, room_category, status, deviation_allowed, selected_by, selected_at, notes)
SELECT pg_temp.sq_id('ipd-pkg-'||i.seq), i.hid, i.adm_id, i.package_id, i.package_version_id, i.package_code, i.package_name,
       'scheme', CASE WHEN i.package_code LIKE '%PMJAY%' THEN 'PMJAY' WHEN i.package_code LIKE '%CGHS%' THEN 'CGHS' WHEN i.package_code LIKE '%CORP%' THEN 'CORPORATE' ELSE 'SELF' END,
       i.package_price, i.los_days, 'Room, nursing, surgeon, anaesthesia, OT, routine medicines, investigations', 'Implants beyond package, ICU beyond 24h, non-formulary drugs',
       i.room_type, 'active', true, i.doc_id, i.admitted_at + interval '40 minutes', 'Package selected at admission'
FROM _ipd i WHERE i.package_id IS NOT NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.diet_order (id, hospital_id, admission_id, patient_id, diet_type, restrictions, notes, is_active, ordered_by, ordered_at)
SELECT pg_temp.sq_id('ipd-diet-'||i.seq), i.hid, i.adm_id, i.pid,
       CASE WHEN i.dx_code='E11' THEN 'diabetic' WHEN i.dx_code='N18' THEN 'renal' WHEN i.dx_code IN ('K35','K80') THEN 'soft' ELSE 'normal' END,
       CASE WHEN i.dx_code='E11' THEN 'No added sugar; low GI' WHEN i.dx_code='N18' THEN 'Low potassium, low sodium' ELSE 'None' END,
       'Diet ordered by treating consultant', i.status='admitted', i.doc_id, i.admitted_at + interval '1 hour'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.doctor_visit_charge (id, hospital_id, admission_id, patient_id, doctor_id, doctor_name, visit_date, visit_type, visit_charge, notes, billed_by, billed_at)
SELECT pg_temp.sq_id('ipd-visit-'||i.seq||'-'||d.n), i.hid, i.adm_id, i.pid, i.doc_id, i.doc_name,
       (i.admitted_at + ((d.n-1) || ' days')::interval)::date, CASE WHEN d.n=1 THEN 'admission' ELSE 'daily_round' END, 800,
       'Consultant bedside round', i.doc_id, i.admitted_at + ((d.n-1) || ' days')::interval
FROM _ipd i
CROSS JOIN LATERAL generate_series(1, LEAST(i.los_days, 4)) AS d(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.charge (id, hospital_id, visit_id, encounter_id, patient_id, charge_code, charge_name, category, quantity, unit_price_qar, total_qar, status, insurance_claimable, posted_by, posted_at, entry_mode, tax_category, hsn_code)
SELECT pg_temp.sq_id('ipd-chg-room-'||i.seq), i.hid, i.visit_id, i.enc_id, i.pid,
       CASE i.room_type WHEN 'icu' THEN 'BED-ICU' WHEN 'private' THEN 'BED-PVT' WHEN 'semi-private' THEN 'BED-SEMI' ELSE 'BED-GEN' END,
       CASE i.room_type WHEN 'icu' THEN 'ICU Bed per day' WHEN 'private' THEN 'Private Room per day' WHEN 'semi-private' THEN 'Semi-Private Room per day' ELSE 'General Ward Bed per day' END,
       'room', i.los_days, i.room_tariff, i.room_tariff * i.los_days, 'posted', true, i.doc_id, COALESCE(i.discharged_at, now()),
       'manual', 'healthcare_exempt', '9963'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.charge (id, hospital_id, visit_id, encounter_id, patient_id, charge_code, charge_name, category, quantity, unit_price_qar, total_qar, status, insurance_claimable, posted_by, posted_at, entry_mode, tax_category, hsn_code)
SELECT pg_temp.sq_id('ipd-chg-prof-'||i.seq), i.hid, i.visit_id, i.enc_id, i.pid, 'PROC-OT-MAJOR', 'Major OT Charges / Professional Fees', 'procedure', 1, 8500, 8500,
       'posted', true, i.doc_id, COALESCE(i.discharged_at, now()), 'manual', 'healthcare_exempt', '9993'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.invoice (id, hospital_id, visit_id, patient_id, invoice_number, subtotal_qar, discount_qar, tax_qar, total_qar, amount_paid_qar, amount_due_qar, status, insurance_claim_status, issued_at, payer_class, e_invoice_required, currency, invoice_type)
SELECT i.inv_id, i.hid, i.visit_id, i.pid, i.inv_no, i.total, 0, 0, i.total, i.paid, i.due,
       CASE WHEN i.status='admitted' THEN 'issued' WHEN i.due > 0 THEN 'partially_paid' ELSE 'paid' END,
       CASE WHEN i.is_insured THEN CASE WHEN i.status='discharged' THEN 'submitted' ELSE 'preauth_approved' END ELSE NULL END,
       CASE WHEN i.status='discharged' THEN i.discharged_at ELSE now() END,
       CASE WHEN i.is_insured THEN 'tpa' WHEN i.payer_type='credit' THEN 'corporate' ELSE 'general' END,
       i.total >= 50000, 'INR', 'ipd'
FROM _ipd i
ON CONFLICT DO NOTHING;

INSERT INTO billing.invoice_line (id, invoice_id, charge_id, description, quantity, unit_price_qar, total_qar, base_price_qar, hsn_code)
SELECT pg_temp.sq_id('ipd-invline-room-'||i.seq), i.inv_id, pg_temp.sq_id('ipd-chg-room-'||i.seq),
       CASE i.room_type WHEN 'icu' THEN 'ICU Bed per day' WHEN 'private' THEN 'Private Room per day' WHEN 'semi-private' THEN 'Semi-Private Room per day' ELSE 'General Ward Bed per day' END,
       i.los_days, i.room_tariff, i.room_tariff * i.los_days, i.room_tariff, '9963'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.invoice_line (id, invoice_id, charge_id, description, quantity, unit_price_qar, total_qar, base_price_qar, hsn_code)
SELECT pg_temp.sq_id('ipd-invline-prof-'||i.seq), i.inv_id, pg_temp.sq_id('ipd-chg-prof-'||i.seq), 'Major OT Charges / Professional Fees', 1, 8500, 8500, 8500, '9993'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.invoice_line (id, invoice_id, description, quantity, unit_price_qar, total_qar, base_price_qar, hsn_code)
SELECT pg_temp.sq_id('ipd-invline-other-'||i.seq), i.inv_id, 'Pharmacy, laboratory and consumables', 1, i.total - i.room_tariff*i.los_days - 8500,
       i.total - i.room_tariff*i.los_days - 8500, i.total - i.room_tariff*i.los_days - 8500, '9993'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.payment (id, invoice_id, patient_id, amount_qar, method, reference, status, received_by, received_at, counter_code, counter_name)
SELECT pg_temp.sq_id('ipd-pay-'||i.seq), i.inv_id, i.pid, i.paid,
       CASE i.seq % 4 WHEN 0 THEN 'cash' WHEN 1 THEN 'upi' WHEN 2 THEN 'card' ELSE 'bank_transfer' END,
       'IPD-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), 'captured', i.doc_id,
       CASE WHEN i.status='discharged' THEN i.discharged_at - interval '1 hour' ELSE i.admitted_at + interval '30 minutes' END,
       'IPD-C1', 'IPD Billing Counter'
FROM _ipd i WHERE i.paid > 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.tax_line (id, invoice_id, hsn_code, tax_category, taxable_qar, rate_pct, tax_qar, is_exempt)
SELECT pg_temp.sq_id('ipd-tax-'||i.seq), i.inv_id, '9993', 'healthcare_exempt', i.total, 0, 0, true
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_billing_link (id, hospital_id, admission_id, patient_id, charge_id, invoice_id, package_version_id, category, description, amount, included_in_package, deviation)
SELECT pg_temp.sq_id('ipd-billink-'||i.seq), i.hid, i.adm_id, i.pid, pg_temp.sq_id('ipd-chg-room-'||i.seq), i.inv_id, i.package_version_id,
       'room', 'Room and nursing charges', i.room_tariff*i.los_days, i.package_id IS NOT NULL, false
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

-- Preauth, claims, denials, packets, remittances
INSERT INTO insurance.preauth (id, hospital_id, policy_id, patient_id, encounter_id, requested_amount, approved_amount, status, reason, requested_at, decided_at, admission_id)
SELECT i.preauth_id, i.hid, i.policy_id, i.pid, i.enc_id, round(i.est_cost*0.9,0),
       CASE WHEN i.seq % 17 = 0 THEN round(i.est_cost*0.7,0) ELSE round(i.est_cost*0.9,0) END,
       CASE WHEN i.seq % 17 = 0 THEN 'PARTIALLY_APPROVED' WHEN i.seq % 5 = 0 THEN 'QUERY_RAISED' ELSE 'APPROVED' END,
       'Planned admission for '||i.dx_name, i.admitted_at - interval '1 day', i.admitted_at - interval '4 hours', i.adm_id
FROM _ipd i WHERE i.preauth_id IS NOT NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.claim (id, hospital_id, policy_id, patient_id, payer_id, invoice_id, claim_number, total_amount, settled_amount, status, submitted_at, settled_at, icd_codes, denial_risk, admission_id)
SELECT i.claim_id, i.hid, i.policy_id, i.pid, i.payer_id, i.inv_id, i.claim_no, i.total,
       CASE WHEN i.status='discharged' AND i.seq % 11 <> 0 THEN i.insurer_share - CASE WHEN i.seq%9=0 THEN round(i.insurer_share*0.08,0) ELSE 0 END ELSE NULL END,
       CASE WHEN i.status='admitted' THEN 'PREAUTH_APPROVED'
            WHEN i.seq % 11 = 0 THEN 'DENIED'
            WHEN i.seq % 9 = 0 THEN 'PARTIALLY_SETTLED'
            ELSE 'SETTLED' END,
       CASE WHEN i.status='discharged' THEN i.discharged_at + interval '1 day' ELSE NULL END,
       CASE WHEN i.status='discharged' AND i.seq % 11 <> 0 THEN i.discharged_at + interval '9 days' ELSE NULL END,
       i.dx_code, 15 + (i.seq % 70), i.adm_id
FROM _ipd i WHERE i.claim_id IS NOT NULL
ON CONFLICT DO NOTHING;

INSERT INTO insurance.claim_line (id, claim_id, ordinal, description, quantity, unit_price, total_amount)
SELECT pg_temp.sq_id('claimline-'||i.seq||'-'||l.n), i.claim_id, l.n, l.descr, l.qty, l.price, l.total
FROM _ipd i
CROSS JOIN LATERAL (
  SELECT 1 AS n, 'Room and nursing charges' AS descr, i.los_days AS qty, i.room_tariff AS price, i.room_tariff*i.los_days AS total
  UNION ALL SELECT 2, 'Professional and OT charges', 1, 8500, 8500
  UNION ALL SELECT 3, 'Pharmacy, lab and consumables', 1, i.total - i.room_tariff*i.los_days - 8500, i.total - i.room_tariff*i.los_days - 8500
) l
WHERE i.claim_id IS NOT NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.claim_status_history (id, claim_id, status, note, changed_at)
SELECT pg_temp.sq_id('claimhist-'||i.seq||'-'||h.n), i.claim_id, h.st,
       CASE h.st WHEN 'SUBMITTED' THEN 'Claim packet submitted to payer portal' WHEN 'QUERY_RAISED' THEN 'Payer raised clinical query' WHEN 'APPROVED' THEN 'Claim approved for settlement' WHEN 'DENIED' THEN 'Claim denied for non-payable items' WHEN 'SETTLED' THEN 'Remittance received and posted' ELSE 'Claim status updated' END,
       i.discharged_at + ((h.n) * interval '2 days')
FROM _ipd i
CROSS JOIN LATERAL (VALUES (1,'SUBMITTED'),(2,'UNDER_REVIEW'),(3, CASE WHEN i.seq%11=0 THEN 'DENIED' WHEN i.seq%9=0 THEN 'PARTIALLY_SETTLED' ELSE 'SETTLED' END)) AS h(n,st)
WHERE i.claim_id IS NOT NULL AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.claim_scrub_run (id, hospital_id, claim_id, status, score, issues, scrubbed_by, scrubbed_at)
SELECT pg_temp.sq_id('claimscrub-'||i.seq), i.hid, i.claim_id,
       CASE WHEN i.seq%11=0 THEN 'WARN' WHEN i.seq%9=0 THEN 'WARN' ELSE 'PASSED' END, 82 + (i.seq % 17),
       CASE WHEN i.seq%11=0 THEN '[{"code":"DOC_MISSING","message":"Discharge summary not attached"}]' ELSE '[]'::jsonb END,
       i.doc_id, i.discharged_at + interval '6 hours'
FROM _ipd i WHERE i.claim_id IS NOT NULL AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.denial (id, claim_id, code, reason, resolved, hospital_id, status, priority, assigned_to, due_date, notes, invoice_id)
SELECT pg_temp.sq_id('denial-'||i.seq), i.claim_id, CASE i.seq%3 WHEN 0 THEN 'CO-16' WHEN 1 THEN 'CO-97' ELSE 'CO-50' END,
       CASE i.seq%3 WHEN 0 THEN 'Non-payable consumables billed separately' WHEN 1 THEN 'Room category exceeds entitlement' ELSE 'Medical necessity documentation incomplete' END,
       false, i.hid, 'OPEN', CASE WHEN i.seq%2=0 THEN 'HIGH' ELSE 'MEDIUM' END, i.doc_id, (CURRENT_DATE + 5),
       'Denial received in remittance; appeal to be filed', i.inv_id
FROM _ipd i WHERE i.claim_id IS NOT NULL AND i.seq % 11 = 0 AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.remittance_batch (id, hospital_id, payer_id, batch_number, remittance_date, total_billed_qar, total_allowed_qar, total_paid_qar, total_patient_resp_qar, status, source_reference, notes)
SELECT pg_temp.sq_id('rembatch-'||i.hid||'-'||i.payer_id), i.hid, i.payer_id,
       'REM-'||min(i.pfx)||'-'||substr(md5(i.payer_id::text||i.hid::text),1,8), CURRENT_DATE - 7,
       sum(i.total), sum(i.total - CASE WHEN i.seq%11=0 THEN round(i.total*0.3,0) WHEN i.seq%9=0 THEN round(i.total*0.08,0) ELSE 0 END),
       sum(CASE WHEN i.seq%11=0 THEN 0 WHEN i.seq%9=0 THEN i.insurer_share - round(i.insurer_share*0.08,0) ELSE i.insurer_share END),
       sum(i.patient_share), 'POSTED', 'TPA_PORTAL_REM-'||substr(md5(i.payer_id::text||i.hid::text),9,8), 'Weekly remittance advice'
FROM _ipd i WHERE i.claim_id IS NOT NULL AND i.status='discharged'
GROUP BY i.hid, i.payer_id
ON CONFLICT DO NOTHING;

INSERT INTO insurance.remittance_line (id, hospital_id, batch_id, claim_id, claim_number, invoice_id, billed_amount_qar, allowed_amount_qar, paid_amount_qar, patient_responsibility_qar, denial_code, denial_reason, status, posted_at)
SELECT pg_temp.sq_id('remline-'||i.seq), i.hid, pg_temp.sq_id('rembatch-'||i.hid||'-'||i.payer_id), i.claim_id, i.claim_no, i.inv_id,
       i.total,
       i.total - CASE WHEN i.seq%11=0 THEN round(i.total*0.3,0) WHEN i.seq%9=0 THEN round(i.total*0.08,0) ELSE 0 END,
       CASE WHEN i.seq%11=0 THEN 0 WHEN i.seq%9=0 THEN i.insurer_share - round(i.insurer_share*0.08,0) ELSE i.insurer_share END,
       i.patient_share,
       CASE WHEN i.seq%11=0 THEN 'CO-16' ELSE NULL END, CASE WHEN i.seq%11=0 THEN 'Non-payable consumables' ELSE NULL END,
       CASE WHEN i.seq%11=0 THEN 'DENIED' ELSE 'POSTED' END, i.discharged_at + interval '9 days'
FROM _ipd i WHERE i.claim_id IS NOT NULL AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.settlement_recon (id, hospital_id, payer_id, period_start, period_end, expected_amount_qar, posted_amount_qar, variance_qar, status, notes)
SELECT pg_temp.sq_id('settlerecon-'||h.hcode||'-'||p.code), h.hid, p.id, CURRENT_DATE - 30, CURRENT_DATE - 1,
       sum(i.insurer_share), sum(CASE WHEN i.seq%11=0 THEN 0 WHEN i.seq%9=0 THEN i.insurer_share - round(i.insurer_share*0.08,0) ELSE i.insurer_share END),
       sum(CASE WHEN i.seq%11=0 THEN i.insurer_share WHEN i.seq%9=0 THEN round(i.insurer_share*0.08,0) ELSE 0 END),
       CASE WHEN sum(CASE WHEN i.seq%11=0 THEN i.insurer_share WHEN i.seq%9=0 THEN round(i.insurer_share*0.08,0) ELSE 0 END) > 0 THEN 'VARIANCE' ELSE 'MATCHED' END,
       'Remittance vs expected settlement reconciliation'
FROM _ipd i JOIN _h h ON h.hid=i.hid JOIN insurance.payer p ON p.id=i.payer_id
WHERE i.claim_id IS NOT NULL AND i.status='discharged'
GROUP BY h.hid, h.hcode, p.id, p.code
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.ar_follow_up (id, hospital_id, claim_id, invoice_id, payer_id, owner_id, status, promised_amount_qar, next_follow_up_date, last_contact_at, notes)
SELECT pg_temp.sq_id('arfu-'||i.seq), i.hid, i.claim_id, i.inv_id, i.payer_id, i.doc_id,
       CASE WHEN i.seq%11=0 THEN 'ESCALATED' WHEN i.seq%3=0 THEN 'PROMISED' ELSE 'CONTACTED' END,
       CASE WHEN i.seq%3=0 THEN round(i.insurer_share*0.9,0) ELSE NULL END, CURRENT_DATE + 3, now() - interval '1 day',
       'Follow-up with TPA desk for claim '||i.claim_no
FROM _ipd i WHERE i.claim_id IS NOT NULL AND i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO insurance.portal_submission (id, hospital_id, scheme_code, state_code, submission_type, preauth_id, claim_id, admission_id, mode, status, portal_reference, request_payload, response_payload, submitted_by, submitted_at)
SELECT pg_temp.sq_id('portal-sub-'||i.seq), i.hid, COALESCE((SELECT p.code FROM insurance.payer p WHERE p.id=i.payer_id), i.payer_type), CASE i.hcode WHEN 'DEMO' THEN '27' WHEN 'KOCHI' THEN '32' ELSE '07' END,
       CASE WHEN i.status='admitted' THEN 'PREAUTH' ELSE 'CLAIM' END, i.preauth_id, CASE WHEN i.status='discharged' THEN i.claim_id ELSE NULL END, i.adm_id,
       'SANDBOX', CASE WHEN i.status='admitted' THEN 'SUBMITTED' ELSE 'ACKNOWLEDGED' END,
       'PORTAL-'||i.pfx||'-'||lpad(i.seq::text,5,'0'),
       jsonb_build_object('admissionId', i.adm_id, 'patientName', i.pname, 'amount', i.total, 'diagnosis', i.dx_code),
       jsonb_build_object('status', 'acknowledged', 'reference', 'PORTAL-'||i.pfx||'-'||lpad(i.seq::text,5,'0')),
       i.doc_id, i.admitted_at
FROM _ipd i WHERE i.claim_id IS NOT NULL
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.discharge_claim_packet (id, hospital_id, admission_id, patient_id, packet_number, policy_id, preauth_id, preauth_closure_status, preauth_closure_ref, preauth_closure_amount, preauth_closure_at, claim_id, invoice_id, gross_amount, package_amount, deduction_amount, short_payment_amount, insurer_share, patient_share, net_payable, status, payload_json, notes, assembled_by, assembled_at, submitted_at, settled_at)
SELECT i.packet_id, i.hid, i.adm_id, i.pid, i.packet_no, i.policy_id, i.preauth_id,
       CASE WHEN i.seq%11=0 THEN 'QUERIED' ELSE 'CLOSED' END, 'PAC-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), i.insurer_share, i.discharged_at + interval '1 day',
       i.claim_id, i.inv_id, i.total, COALESCE(i.package_price,0),
       CASE WHEN i.seq%11=0 THEN round(i.total*0.3,0) WHEN i.seq%9=0 THEN round(i.total*0.08,0) ELSE 0 END,
       CASE WHEN i.seq%11=0 THEN 0 ELSE 0 END, i.insurer_share, i.patient_share,
       CASE WHEN i.seq%11=0 THEN 0 ELSE i.insurer_share END,
       CASE WHEN i.seq%11=0 THEN 'DENIED' WHEN i.seq%9=0 THEN 'PARTIALLY_SETTLED' ELSE 'SETTLED' END,
       jsonb_build_object('invoice', i.inv_no, 'claim', i.claim_no, 'diagnosis', i.dx_code), 'Discharge claim packet',
       i.doc_id, i.discharged_at + interval '6 hours', i.discharged_at + interval '1 day', CASE WHEN i.seq%11<>0 THEN i.discharged_at + interval '9 days' ELSE NULL END
FROM _ipd i WHERE i.packet_id IS NOT NULL AND i.status='discharged'
ON CONFLICT DO NOTHING;

INSERT INTO ipd.claim_deduction (id, hospital_id, admission_id, packet_id, entry_type, code, reason, amount, status, recorded_by, recorded_at, resolution_note)
SELECT pg_temp.sq_id('claimded-'||i.seq), i.hid, i.adm_id, i.packet_id, 'deduction',
       CASE WHEN i.seq%11=0 THEN 'CO-16' ELSE 'CO-97' END,
       CASE WHEN i.seq%11=0 THEN 'Non-payable consumables' ELSE 'Room upgrade disallowed' END,
       CASE WHEN i.seq%11=0 THEN round(i.total*0.3,0) ELSE round(i.total*0.08,0) END,
       CASE WHEN i.seq%11=0 THEN 'OPEN' ELSE 'ACCEPTED' END, i.doc_id, i.discharged_at + interval '9 days',
       CASE WHEN i.seq%11=0 THEN NULL ELSE 'Deduction accepted as per tariff' END
FROM _ipd i WHERE i.packet_id IS NOT NULL AND i.status='discharged' AND (i.seq%11=0 OR i.seq%9=0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.discharge_summary (id, admission_id, summary_text, follow_up_plan, medications_at_discharge, instructions, prepared_by, prepared_at, status, icd_codes, signed_by, signed_at, submitted_at, submitted_by)
SELECT pg_temp.sq_id('ipd-dsum-'||i.seq), i.adm_id,
       'Patient '||i.pname||' ('||i.page||' yrs) admitted with '||i.dx_name||'. Managed conservatively with IV antibiotics/analgesics and supportive care. Condition improved, haemodynamically stable at discharge.',
       'Review in OPD after 7 days with reports. SOS if fever, breathlessness or chest pain.',
       'Tab Paracetamol 500 mg SOS; Tab Pantoprazole 40 mg OD; continue home medications.',
       'Wound care and diet advice explained. Discharge medications explained to patient/attendant.',
       i.doc_id, i.discharged_at - interval '3 hours', 'signed', i.dx_code, i.doc_id, i.discharged_at - interval '2 hours', i.discharged_at - interval '2 hours', i.doc_id
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (admission_id) DO NOTHING;

INSERT INTO ipd.discharge_checklist (id, admission_id, pharmacy_return_done, final_bill_verified, completed_by, completed_at, med_rec_done, med_rec_at, preauth_closure_done, preauth_closure_at, summary_submitted, summary_submitted_at, claim_packet_assembled, claim_packet_at, final_bill_reconciled, final_bill_reconciled_at)
SELECT pg_temp.sq_id('ipd-dchk-'||i.seq), i.adm_id, true, true, i.doc_id, i.discharged_at - interval '2 hours',
       true, i.discharged_at - interval '3 hours', i.is_insured, CASE WHEN i.is_insured THEN i.discharged_at - interval '2 hours' ELSE NULL END,
       true, i.discharged_at - interval '2 hours', i.is_insured, CASE WHEN i.is_insured THEN i.discharged_at - interval '1 hour' ELSE NULL END,
       true, i.discharged_at - interval '1 hour'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (admission_id) DO NOTHING;

INSERT INTO ipd.discharge_clearance (id, hospital_id, admission_id, status, pharmacy_cleared, billing_cleared, nursing_cleared, diet_cleared, records_cleared, admin_cleared, notes, cleared_by, cleared_at)
SELECT pg_temp.sq_id('ipd-dclr-'||i.seq), i.hid, i.adm_id, 'CLEARED', true, i.due=0, true, true, true, true,
       'All discharge clearances completed', i.doc_id, i.discharged_at - interval '1 hour'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (admission_id) DO NOTHING;

INSERT INTO ipd.final_bill_reconciliation (id, hospital_id, admission_id, patient_id, invoice_id, packet_id, gross_amount, package_amount, deviation_amount, deduction_amount, short_payment_amount, insurer_share, patient_share, deposit_held, deposit_applied, amount_paid, balance_due, status, notes, reconciled_by, reconciled_at)
SELECT pg_temp.sq_id('ipd-recon-'||i.seq), i.hid, i.adm_id, i.pid, i.inv_id, i.packet_id, i.total, COALESCE(i.package_price,0),
       CASE WHEN i.seq%9=0 THEN 2650 ELSE 0 END,
       CASE WHEN i.seq%11=0 THEN round(i.total*0.3,0) WHEN i.seq%9=0 THEN round(i.total*0.08,0) ELSE 0 END, 0,
       i.insurer_share, i.patient_share, GREATEST(i.advance,5000), LEAST(GREATEST(i.advance,5000), i.patient_share), i.paid, i.due,
       CASE WHEN i.due=0 THEN 'RECONCILED' ELSE 'BALANCE_DUE' END, 'Final bill reconciled with deposit and TPA packet',
       i.doc_id, i.discharged_at - interval '1 hour'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (admission_id) DO NOTHING;

INSERT INTO ipd.bed_housekeeping (id, hospital_id, bed_id, admission_id, status, priority, assigned_to, notes, requested_at, started_at, completed_at, turnaround_minutes)
SELECT pg_temp.sq_id('ipd-hk-'||i.seq), i.hid, i.bed_id, i.adm_id,
       CASE WHEN i.seq%4=0 THEN 'IN_PROGRESS' ELSE 'COMPLETED' END, CASE WHEN i.seq%5=0 THEN 'HIGH' ELSE 'NORMAL' END,
       i.doc_id, 'Terminal cleaning after discharge', i.discharged_at, i.discharged_at + interval '5 minutes',
       CASE WHEN i.seq%4=0 THEN NULL ELSE i.discharged_at + interval '40 minutes' END, CASE WHEN i.seq%4=0 THEN NULL ELSE 35 END
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.bed_reservation (id, hospital_id, bed_id, patient_id, admission_id, reserved_from, reserved_until, status, reason, reserved_by, released_at)
SELECT pg_temp.sq_id('ipd-bres-'||i.seq), i.hid, i.bed_id, i.pid, i.adm_id, i.admitted_at - interval '2 hours', i.admitted_at + interval '1 day',
       CASE WHEN i.status='admitted' THEN 'ACTIVE' ELSE 'RELEASED' END, 'Bed reserved for planned admission', i.doc_id,
       CASE WHEN i.status='discharged' THEN i.admitted_at + interval '1 hour' ELSE NULL END
FROM _ipd i WHERE i.seq % 4 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.admission_transfer (id, admission_id, from_bed_id, to_bed_id, reason, transferred_at, transferred_by)
SELECT pg_temp.sq_id('ipd-transfer-'||i.seq), i.adm_id, i.bed_id,
       (SELECT b2.id FROM hospital_config.bed b2 WHERE b2.hospital_id=i.hid AND b2.id <> i.bed_id ORDER BY b2.label OFFSET 5 LIMIT 1),
       'Step-down transfer after clinical improvement', i.admitted_at + interval '1 day', i.doc_id
FROM _ipd i WHERE i.ward_code='W-ICU' AND i.seq % 2 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.credit_patient (id, hospital_id, patient_id, credit_limit, outstanding, status, approved_by, approved_at, notes)
SELECT pg_temp.sq_id('credit-'||i.seq), i.hid, i.pid, 500000, i.due, 'active', i.doc_id, i.admitted_at, i.payer_name||' corporate credit patient'
FROM _ipd i WHERE i.payer_type='credit'
ON CONFLICT DO NOTHING;

INSERT INTO ipd.credit_ledger_entry (id, hospital_id, credit_patient_id, patient_id, admission_id, entry_type, amount, balance_after, reference, note, recorded_by, recorded_at)
SELECT pg_temp.sq_id('creditled-'||i.seq||'-'||l.n), i.hid, pg_temp.sq_id('credit-'||i.seq), i.pid, i.adm_id, l.etype, l.amt, l.bal, i.inv_no, l.note, i.doc_id, i.admitted_at + (l.n || ' days')::interval
FROM _ipd i
CROSS JOIN LATERAL (
  SELECT 1 AS n, 'CHARGE' AS etype, i.total AS amt, i.total AS bal, 'Admission charges posted to corporate credit' AS note
  UNION ALL SELECT 2, 'PAYMENT', LEAST(i.paid, i.total), GREATEST(i.total - i.paid, 0), 'Part payment received from corporate'
) l
WHERE i.payer_type='credit'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.split_bill_allocation (id, hospital_id, invoice_id, payer_type, payer_name, payer_id, amount_qar, percentage, status, note)
SELECT pg_temp.sq_id('splitbill-'||i.seq), i.hid, i.inv_id, CASE WHEN i.is_insured THEN 'INSURER' ELSE 'PATIENT' END,
       i.payer_name, i.payer_id, CASE WHEN i.is_insured THEN i.insurer_share ELSE i.total END,
       CASE WHEN i.is_insured THEN round((i.insurer_share/i.total)*100,2) ELSE 100 END, 'active', 'Split between payer and patient share'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.credit_note (id, hospital_id, invoice_id, note_number, amount_qar, reason, status, issued_by, issued_at)
SELECT pg_temp.sq_id('creditnote-'||i.seq), i.hid, i.inv_id, 'CN-'||i.pfx||'-'||lpad(i.seq::text,4,'0'), round(i.total*0.02,0),
       'Tariff rounding adjustment', 'issued', i.doc_id, i.discharged_at
FROM _ipd i WHERE i.status='discharged' AND i.seq % 19 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.refund (id, hospital_id, payment_id, invoice_id, amount_qar, reason, status, issued_by, issued_at)
SELECT pg_temp.sq_id('refund-'||i.seq), i.hid, pg_temp.sq_id('ipd-pay-'||i.seq), i.inv_id, round(i.total*0.03,0),
       'Excess deposit refunded to patient', 'issued', i.doc_id, i.discharged_at
FROM _ipd i WHERE i.status='discharged' AND i.seq % 29 = 0 AND i.paid > 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.final_bill_audit (id, hospital_id, invoice_id, status, score, findings, checklist, audited_by, audited_at, approved_by, approved_at, note)
SELECT pg_temp.sq_id('billaudit-'||i.seq), i.hid, i.inv_id,
       CASE WHEN i.seq%13=0 THEN 'FLAGGED' ELSE 'PASSED' END, 88 + (i.seq % 12),
       CASE WHEN i.seq%13=0 THEN '[{"item":"Consumables","finding":"Unbilled OT consumable quantity mismatch"}]'::jsonb ELSE '[]'::jsonb END,
       '{"roomCharges":true,"otCharges":true,"pharmacy":true,"deposits":true}'::jsonb,
       i.doc_id, i.discharged_at - interval '2 hours', i.doc_id, i.discharged_at - interval '1 hour', 'Final bill pre-audit'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.doctor_share_rule (id, hospital_id, doctor_id, doctor_name, service_code, category, share_pct, tds_pct, is_active, gst_applicable)
SELECT pg_temp.sq_id('docshare-'||d.hcode||'-'||d.emp_id), d.hid, d.user_id, d.dname, 'CONS-OPD', 'consultation', 60, 10, true, false
FROM _doc d
ON CONFLICT (id) DO NOTHING;

INSERT INTO billing.doctor_payout (id, hospital_id, doctor_id, doctor_name, period, invoice_id, gross_amount_qar, share_pct, share_amount_qar, tds_pct, tds_amount_qar, net_payout_qar, status, approved_by, approved_at, paid_at, note, source_type, source_id, tds_section, gst_rate_pct, gst_amount_qar)
SELECT pg_temp.sq_id('docpayout-'||i.seq), i.hid, i.doc_id, i.doc_name, to_char(CURRENT_DATE - 20, 'YYYY-MM'),
       i.inv_id, i.total, 60, round(i.total*0.6,0), 10, round(i.total*0.06,0), round(i.total*0.54,0),
       CASE WHEN i.seq%2=0 THEN 'PAID' ELSE 'APPROVED' END, i.doc_id, i.discharged_at + interval '1 day',
       CASE WHEN i.seq%2=0 THEN i.discharged_at + interval '3 days' ELSE NULL END, 'Consultant share for admission',
       'IPD', i.adm_id, '194J', 0, 0
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT DO NOTHING;

-- ---------- Nursing, ICU, surgery/OT, anaesthesia, IPC, HIM, outcome registry ----------
INSERT INTO nursing.vitals_entry (id, hospital_id, patient_id, admission_id, systolic, diastolic, heart_rate, respiratory_rate, temperature, oxygen_saturation, gcs, recorded_by, recorded_at)
SELECT pg_temp.sq_id('nur-vital-'||i.seq||'-'||n.n), i.hid, i.pid, i.adm_id,
       104 + (i.seq*3 + n.n*7) % 42, 66 + (i.seq + n.n*3) % 20, 72 + (i.seq*5 + n.n*9) % 38,
       15 + (i.seq + n.n) % 6, 97.2 + ((i.seq*3+n.n*7)%30)::numeric/10, 94 + (i.seq + n.n*2) % 6,
       15, COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + ((n.n-1)*8 || ' hours')::interval
FROM _ipd i
CROSS JOIN generate_series(1,3) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.medication_administration_record (id, hospital_id, patient_id, admission_id, medication_name, dose, route, scheduled_at, administered_at, administered_by, omitted_reason, status, barcode_verified, is_prn, high_alert, omission_code)
SELECT pg_temp.sq_id('mar-'||i.seq||'-'||m.n), i.hid, i.pid, i.adm_id, m.drug, m.dose, m.route,
       i.admitted_at + ((m.n-1)*8 || ' hours')::interval,
       CASE WHEN i.seq % 17 = 0 AND m.n = 2 THEN NULL ELSE i.admitted_at + ((m.n-1)*8 || ' hours')::interval + interval '10 minutes' END,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       CASE WHEN i.seq % 17 = 0 AND m.n = 2 THEN 'Patient nil by mouth for procedure' ELSE NULL END,
       CASE WHEN i.seq % 17 = 0 AND m.n = 2 THEN 'OMITTED' ELSE 'ADMINISTERED' END,
       true, false, m.high_alert, CASE WHEN i.seq % 17 = 0 AND m.n = 2 THEN 'NPO' ELSE NULL END
FROM _ipd i
CROSS JOIN (VALUES (1,'Inj Ceftriaxone','1 g','IV',false),(2,'Inj Pantoprazole','40 mg','IV',false),(3,'Inj Enoxaparin','40 mg','SC',true)) AS m(n,drug,dose,route,high_alert)
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.nursing_note (id, hospital_id, patient_id, admission_id, note_type, content, authored_by, authored_at)
SELECT pg_temp.sq_id('nurnote-'||i.seq), i.hid, i.pid, i.adm_id, 'shift_note',
       'Patient conscious, oriented, afebrile. Vitals stable. Oral intake adequate. IV fluids and medications administered as per chart. No fresh complaints.',
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + interval '6 hours'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.nursing_assessment (id, hospital_id, patient_id, admission_id, assessment_type, findings, risk_level, assessed_by, assessed_at, template_code)
SELECT pg_temp.sq_id('nurassess-'||i.seq), i.hid, i.pid, i.adm_id, 'admission_assessment',
       'Skin intact, no pressure ulcer. Mobility independent. Fall risk assessed. Pain score 2/10.',
       CASE WHEN i.page > 65 THEN 'MODERATE' ELSE 'LOW' END,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + interval '30 minutes', 'ADULT-ADM'
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.early_warning_score (id, hospital_id, patient_id, admission_id, score_type, respiratory_rate, oxygen_saturation, supplemental_oxygen, systolic, heart_rate, temperature, consciousness, gcs, score, risk_level, escalation, bundle_triggered, recorded_by, recorded_at)
SELECT pg_temp.sq_id('ews-'||i.seq||'-'||n.n), i.hid, i.pid, i.adm_id, 'NEWS2',
       16 + (i.seq + n.n) % 8, 93 + (i.seq + n.n*3) % 6, n.n=2 AND i.seq%9=0,
       100 + (i.seq*3 + n.n*7) % 45, 72 + (i.seq*5 + n.n*9) % 42,
       97.4 + ((i.seq+n.n*3)%28)::numeric/10, 'Alert', 15,
       CASE WHEN i.seq%9=0 AND n.n=2 THEN 6 WHEN i.seq%5=0 THEN 3 ELSE 1 END,
       CASE WHEN i.seq%9=0 AND n.n=2 THEN 'HIGH' WHEN i.seq%5=0 THEN 'MEDIUM' ELSE 'LOW' END,
       CASE WHEN i.seq%9=0 AND n.n=2 THEN 'Escalated to RMO and treating consultant' ELSE 'Continue routine monitoring' END,
       (i.seq%9=0 AND n.n=2),
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + ((n.n*6) || ' hours')::interval
FROM _ipd i
CROSS JOIN generate_series(1,2) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.risk_assessment (id, hospital_id, patient_id, admission_id, risk_type, score, level, assessed_by, assessed_at, scale_code)
SELECT pg_temp.sq_id('nurrisk-'||i.seq||'-'||r.n), i.hid, i.pid, i.adm_id, r.rtype, r.score, r.lvl,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + interval '45 minutes', r.scale
FROM _ipd i
CROSS JOIN LATERAL (VALUES (1,'falls',3+(i.seq%4),'LOW','MORSE'),(2,'vte',2+(i.seq%3),'MODERATE','PADUA'),(3,'pressure_ulcer',14+(i.seq%6),'MODERATE','BRADEN')) AS r(n,rtype,score,lvl,scale)
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.nursing_careplan (id, hospital_id, patient_id, admission_id, title, goal, interventions, status, problem, template_code, created_by)
SELECT pg_temp.sq_id('nurcare-'||i.seq), i.hid, i.pid, i.adm_id, 'Nursing care plan - '||i.dx_name,
       'Patient remains stable, pain controlled, no hospital-acquired complications',
       'Monitor vitals 4-hourly; administer medications on time; encourage mobilisation and deep breathing exercises; maintain intake-output chart',
       'active', 'Acute illness with risk of immobility and infection', 'GEN-ACUTE', i.doc_id
FROM _ipd i
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.infusion_pump_record (id, hospital_id, patient_id, admission_id, device_id, drug_name, dose, rate_ml_per_hour, volume_ml, route, status, started_at, recorded_by)
SELECT pg_temp.sq_id('pump-'||i.seq||'-'||p.n), i.hid, i.pid, i.adm_id, 'PUMP-'||i.pfx||'-'||lpad(p.n::text,2,'0'),
       p.drug, p.dose, p.rate, p.vol, 'IV', CASE WHEN i.status='discharged' THEN 'STOPPED' ELSE 'RUNNING' END,
       i.admitted_at + ((p.n-1)*4 || ' hours')::interval,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id)
FROM _ipd i
CROSS JOIN (VALUES (1,'Inj Noradrenaline','0.1 mcg/kg/min',6.0,50),(2,'Inj Heparin','5000 IU',10.0,50)) AS p(n,drug,dose,rate,vol)
WHERE i.ward_code='W-ICU' OR i.dx_code='I21' OR i.seq%7=0
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.nursing_handover (id, hospital_id, ward_id, shift, situation, background, assessment, recommendation, authored_by, authored_at)
SELECT pg_temp.sq_id('handover-'||i.hid||'-'||i.ward_id||'-'||s.n), i.hid, i.ward_id, s.shift,
       count(*)||' patients in '||min(i.ward_name)||' handed over; all vitals charted.',
       'Admissions, discharges and pending investigations reviewed.',
       'No critical deterioration except patients on escalation bundle.', 'Continue 4-hourly monitoring; review pending reports.',
       (array_agg(i.doc_id))[1],
       now() - interval '2 hours'
FROM _ipd i
CROSS JOIN (VALUES (1,'morning'),(2,'evening')) AS s(n,shift)
GROUP BY i.hid, i.hcode, i.ward_id, s.n, s.shift
ON CONFLICT (id) DO NOTHING;

INSERT INTO nursing.deterioration_bundle (id, hospital_id, patient_id, admission_id, trigger_type, status, checklist_json, notes, opened_at, recorded_by)
SELECT pg_temp.sq_id('bundle-'||i.seq), i.hid, i.pid, i.adm_id, 'NEWS2_HIGH',
       CASE WHEN i.status='discharged' THEN 'CLOSED' ELSE 'OPEN' END,
       '{"vitals":true,"escalation":true,"oxygen":true,"iv_access":true,"investigations":true}'::jsonb,
       'Deterioration bundle triggered for high early warning score', i.admitted_at + interval '12 hours',
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id)
FROM _ipd i WHERE i.seq % 9 = 0
ON CONFLICT (id) DO NOTHING;

-- ICU records for critical admissions
CREATE TEMP TABLE _icu AS
SELECT * FROM _ipd WHERE dcode='CARD' OR dx_code IN ('I21','J18') OR seq % 9 = 0;

INSERT INTO icu.icu_vitals_entry (id, hospital_id, patient_id, admission_id, systolic, diastolic, heart_rate, respiratory_rate, temperature, oxygen_saturation, map, gcs, recorded_by, recorded_at)
SELECT pg_temp.sq_id('icuvital-'||i.seq||'-'||n.n), i.hid, i.pid, i.adm_id,
       96 + (i.seq*3+n.n*5)%40, 58 + (i.seq+n.n)%22, 80 + (i.seq*7+n.n*11)%45, 16 + (i.seq+n.n)%7,
       98.0 + ((i.seq+n.n*3)%22)::numeric/10, 92 + (i.seq+n.n)%7, 70 + (i.seq+n.n*3)%25, 14 + (i.seq+n.n)%3,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + ((n.n*2) || ' hours')::interval
FROM _icu i CROSS JOIN generate_series(1,4) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.icu_ventilation_record (id, hospital_id, patient_id, admission_id, mode, fio2_percent, peep, tidal_volume_ml, respiratory_rate_set, oxygen_saturation, status, recorded_by, recorded_at)
SELECT pg_temp.sq_id('icuvent-'||i.seq||'-'||n.n), i.hid, i.pid, i.adm_id, CASE WHEN n.n%2=0 THEN 'SIMV' ELSE 'VC-AC' END,
       40 + (i.seq%3)*10, 5 + (i.seq%3), 420 + (i.seq%5)*20, 14 + (i.seq%4), 94 + (i.seq+n.n)%5,
       CASE WHEN i.status='discharged' THEN 'WEANED' ELSE 'ACTIVE' END,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id),
       i.admitted_at + ((n.n*4) || ' hours')::interval
FROM _icu i CROSS JOIN generate_series(1,2) AS n(n)
WHERE i.dx_code IN ('I21','J18') OR i.seq%5=0
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.icu_infusion_record (id, hospital_id, patient_id, admission_id, drug_name, dose, rate_ml_per_hour, route, started_at, stopped_at, status, recorded_by)
SELECT pg_temp.sq_id('icuinf-'||i.seq||'-'||d.n), i.hid, i.pid, i.adm_id, d.drug, d.dose, d.rate, 'IV',
       i.admitted_at + ((d.n-1)*3 || ' hours')::interval,
       CASE WHEN i.status='discharged' THEN i.admitted_at + interval '18 hours' ELSE NULL END,
       CASE WHEN i.status='discharged' THEN 'STOPPED' ELSE 'RUNNING' END,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id)
FROM _icu i
CROSS JOIN (VALUES (1,'Inj Noradrenaline','0.1 mcg/kg/min',6.0),(2,'Inj Heparin','5000 IU',10.0),(3,'Inj Insulin','2 IU/hr',4.0)) AS d(n,drug,dose,rate)
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.icu_fluid_balance (id, hospital_id, patient_id, admission_id, input_ml, output_ml, input_type, output_type, balance_at, recorded_by)
SELECT pg_temp.sq_id('icufluid-'||i.seq||'-'||n.n), i.hid, i.pid, i.adm_id, 1800 + n.n*250 + (i.seq%4)*100,
       1100 + n.n*180 + (i.seq%3)*80, 'IV fluids + oral', 'Urine + drain', i.admitted_at + ((n.n*8) || ' hours')::interval,
       COALESCE((SELECT user_id FROM _staff s WHERE s.hcode=i.hcode AND s.designation LIKE '%Nurse%' LIMIT 1), i.doc_id)
FROM _icu i CROSS JOIN generate_series(1,3) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.severity_score (id, hospital_id, patient_id, admission_id, score_type, respiration, coagulation, liver, cardiovascular, cns, renal, total, inputs_json, recorded_by, recorded_at)
SELECT pg_temp.sq_id('sofa-'||i.seq), i.hid, i.pid, i.adm_id, 'SOFA', 2, 1, 0, 2 + (i.seq%2), 1, 1 + (i.seq%3), 7 + (i.seq%5),
       '{"pao2Fio2":"240","platelets":"110","bilirubin":"1.1","map":"68","gcs":"14","creatinine":"1.6"}', i.doc_id, i.admitted_at + interval '2 hours'
FROM _icu i
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.apache_score (id, hospital_id, patient_id, admission_id, age_years, temperature, mean_arterial_pressure, heart_rate, respiratory_rate, fio2, pao2, ph, sodium, potassium, creatinine, hematocrit, wbc, gcs, chronic_health_points, acute_physiology_score, age_points, chronic_points, total, risk_of_death_percent, inputs_json, recorded_by, recorded_at)
SELECT pg_temp.sq_id('apache-'||i.seq), i.hid, i.pid, i.adm_id, i.page, 37.4, 72, 98, 22, 0.4, 86, 7.36, 138, 4.2, 1.4, 34, 11.2, 14,
       CASE WHEN i.page>=70 THEN 5 WHEN i.page>=50 THEN 3 ELSE 0 END, 16, CASE WHEN i.page>=70 THEN 5 WHEN i.page>=50 THEN 3 ELSE 0 END,
       CASE WHEN i.page>=70 THEN 5 WHEN i.page>=50 THEN 3 ELSE 0 END, 28, 18.5,
       '{"age":'||i.page||',"gcs":14,"creatinine":1.4}', i.doc_id, i.admitted_at + interval '3 hours'
FROM _icu i
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.icu_critical_alert (id, hospital_id, patient_id, admission_id, alert_type, severity, message, payload, triggered_at, status, acknowledged_by, acknowledged_at)
SELECT pg_temp.sq_id('icualert-'||i.seq), i.hid, i.pid, i.adm_id, CASE WHEN i.seq%2=0 THEN 'SPO2_LOW' ELSE 'HYPOTENSION' END,
       'HIGH', CASE WHEN i.seq%2=0 THEN 'SpO2 fell below 90% on monitor' ELSE 'Mean arterial pressure below 65 mmHg' END,
       '{"value":"88","unit":"%" }', i.admitted_at + interval '5 hours',
       CASE WHEN i.seq%3=0 THEN 'OPEN' ELSE 'ACKNOWLEDGED' END, CASE WHEN i.seq%3=0 THEN NULL ELSE i.doc_id END,
       CASE WHEN i.seq%3=0 THEN NULL ELSE i.admitted_at + interval '5 hours 10 minutes' END
FROM _icu i
ON CONFLICT (id) DO NOTHING;

INSERT INTO icu.code_team_event (id, hospital_id, patient_id, admission_id, event_type, location, called_at, responded_at, team_lead, outcome, notes, status, recorded_by)
SELECT pg_temp.sq_id('codeblue-'||i.seq), i.hid, i.pid, i.adm_id, 'code_blue', 'ICU',
       i.admitted_at + interval '7 hours', i.admitted_at + interval '7 hours 2 minutes', 'Dr Code Team Lead',
       CASE WHEN i.seq%5=0 THEN 'ROSC' ELSE 'STABLE' END, 'Code blue activated; ACLS protocol followed.', 'CLOSED', i.doc_id
FROM _icu i WHERE i.seq % 11 = 0
ON CONFLICT (id) DO NOTHING;

-- OT rooms and surgical cases
INSERT INTO surgery.ot_room (id, hospital_id, name, code, status)
SELECT pg_temp.sq_id('otroom-'||h.hcode||'-'||o.code), h.hid, o.name, o.code, 'available'
FROM _h h CROSS JOIN (VALUES ('OT-1','Modular OT 1 - General Surgery'),('OT-2','OT 2 - Orthopaedics'),('OT-3','OT 3 - Obstetrics & Gynaecology'),('OT-4','OT 4 - Cardiac & Emergency')) AS o(code,name)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _surg AS
SELECT i.*, pg_temp.sq_id('surg-'||i.seq) AS surg_id, pg_temp.sq_id('otsch-'||i.seq) AS otsch_id,
       pg_temp.sq_id('otalloc-'||i.seq) AS alloc_id,
       'SUR-'||i.pfx||'-'||lpad(i.seq::text,4,'0') AS booking_no,
       CASE i.dcode
         WHEN 'SURG' THEN CASE WHEN i.seq%2=0 THEN 'Laparoscopic Appendectomy' ELSE 'Laparoscopic Cholecystectomy' END
         WHEN 'ORTHO' THEN CASE WHEN i.seq%2=0 THEN 'Total Knee Replacement' ELSE 'ORIF Femur' END
         WHEN 'OBG' THEN CASE WHEN i.seq%2=0 THEN 'Lower Segment Caesarean Section' ELSE 'Normal Vaginal Delivery' END
         WHEN 'CARD' THEN CASE WHEN i.seq%2=0 THEN 'Coronary Angioplasty (PTCA)' ELSE 'Coronary Artery Bypass Grafting' END
         ELSE 'Inguinal Hernioplasty' END AS proc_name,
       CASE i.dcode
         WHEN 'SURG' THEN CASE WHEN i.seq%2=0 THEN 'APPENDECTOMY-LAP' ELSE 'CHOLECYSTECTOMY-LAP' END
         WHEN 'ORTHO' THEN CASE WHEN i.seq%2=0 THEN 'TKR' ELSE 'ORIF-FEMUR' END
         WHEN 'OBG' THEN CASE WHEN i.seq%2=0 THEN 'LSCS' ELSE 'NVD' END
         WHEN 'CARD' THEN CASE WHEN i.seq%2=0 THEN 'PTCA' ELSE 'CABG' END
         ELSE 'HERNIOPLASTY' END AS proc_code,
       CASE i.dcode WHEN 'SURG' THEN 'OT-1' WHEN 'ORTHO' THEN 'OT-2' WHEN 'OBG' THEN 'OT-3' WHEN 'CARD' THEN 'OT-4' ELSE 'OT-1' END AS theatre,
       CASE WHEN i.status='discharged' THEN 'completed' WHEN i.seq%3=0 THEN 'in_progress' ELSE 'scheduled' END AS surg_status,
       COALESCE((SELECT user_id FROM _doc d WHERE d.hcode=i.hcode AND d.dcode='ANES' LIMIT 1), i.doc_id) AS anes_id,
       COALESCE((SELECT dname FROM _doc d WHERE d.hcode=i.hcode AND d.dcode='ANES' LIMIT 1), 'Dr Sanjay Gupta') AS anes_name,
       i.admitted_at + interval '6 hours' AS surg_start,
       i.admitted_at + interval '8 hours' AS surg_end
FROM _ipd i
WHERE i.dcode IN ('SURG','ORTHO','OBG','CARD') OR i.seq % 4 = 0;

INSERT INTO surgery.surgery_schedule (id, hospital_id, patient_id, admission_id, booking_number, procedure_name, procedure_code, specialty, surgeon_id, status, scheduled_start_at, scheduled_end_at, actual_start_at, actual_end_at, notes)
SELECT s.surg_id, s.hid, s.pid, s.adm_id, s.booking_no, s.proc_name, s.proc_code, s.dname, s.doc_id, s.surg_status,
       s.surg_start, s.surg_end,
       CASE WHEN s.surg_status IN ('completed','in_progress') THEN s.surg_start + interval '10 minutes' ELSE NULL END,
       CASE WHEN s.surg_status='completed' THEN s.surg_end ELSE NULL END,
       'Surgery scheduled under '||s.dname||'; anaesthesia fitness obtained'
FROM _surg s
ON CONFLICT (id) DO NOTHING;

INSERT INTO scheduling.ot_schedule (id, hospital_id, patient_id, surgeon_id, anaesthetist_id, theatre, procedure_name, scheduled_start_at, scheduled_end_at, status, priority, notes)
SELECT s.otsch_id, s.hid, s.pid, s.doc_id, s.anes_id, s.theatre, s.proc_name, s.surg_start, s.surg_end,
       CASE s.surg_status WHEN 'completed' THEN 'completed' WHEN 'in_progress' THEN 'in_progress' ELSE 'scheduled' END,
       CASE WHEN s.admission_type='emergency' THEN 'emergency' ELSE 'routine' END, 'Linked to admission '||s.adm_id
FROM _surg s
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.ot_allocation (id, hospital_id, ot_room_id, surgery_schedule_id, start_time, end_time, status)
SELECT s.alloc_id, s.hid, (SELECT id FROM surgery.ot_room r WHERE r.hospital_id=s.hid AND r.code=s.theatre LIMIT 1), s.surg_id,
       s.surg_start, s.surg_end, CASE WHEN s.surg_status='completed' THEN 'RELEASED' ELSE 'ALLOCATED' END
FROM _surg s
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.surgical_team (id, hospital_id, surgery_schedule_id, staff_name, role, joined_at)
SELECT pg_temp.sq_id('surgteam-'||s.seq||'-'||t.n), s.hid, s.surg_id, t.nm, t.role, s.surg_start
FROM _surg s
CROSS JOIN LATERAL (VALUES (1,s.doc_name,'primary_surgeon'),(2,s.anes_name,'anaesthetist'),(3,'Scrub Nurse','scrub_nurse')) AS t(n,nm,role)
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.pre_op_checklist (id, hospital_id, surgery_schedule_id, checklist_item, category, checked, checked_by, checked_at, stage)
SELECT pg_temp.sq_id('preop-'||s.seq||'-'||c.n), s.hid, s.surg_id, c.item, 'safety', true, s.doc_id, s.surg_start - interval '30 minutes', 'pre_op'
FROM _surg s
CROSS JOIN (VALUES (1,'Identity and consent verified'),(2,'NPO status confirmed'),(3,'Surgical site marked'),(4,'Allergies and prosthesis check')) AS c(n,item)
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.instrument_tracking (id, hospital_id, surgery_schedule_id, instrument_name, set_name, status, counted_by)
SELECT pg_temp.sq_id('instr-'||s.seq||'-'||c.n), s.hid, s.surg_id, c.item, c.setnm, 'COUNTED_CORRECT', s.doc_id
FROM _surg s
CROSS JOIN (VALUES (1,'Mayo scissors','Major Lap Set'),(2,'Needle holder','Major Lap Set'),(3,'Sponge count 10','General Set')) AS c(n,item,setnm)
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.intra_op_record (id, hospital_id, surgery_schedule_id, event_name, notes, recorded_by, recorded_at)
SELECT pg_temp.sq_id('intraop-'||s.seq||'-'||c.n), s.hid, s.surg_id, c.evt, c.note, s.doc_id, s.surg_start + ((c.n*20) || ' minutes')::interval
FROM _surg s
CROSS JOIN (VALUES (1,'Incision','Surgical timeout performed; incision given'),(2,'Closure','Haemostasis achieved; layers closed')) AS c(n,evt,note)
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.post_op_record (id, hospital_id, surgery_schedule_id, patient_condition, destination, pain_score, drain_output_ml, complications, recorded_by, recorded_at)
SELECT pg_temp.sq_id('postop-'||s.seq), s.hid, s.surg_id, 'Stable', CASE WHEN s.surg_status='completed' THEN 'Ward' ELSE 'PACU' END, 3, 20, 'None', s.doc_id, s.surg_end
FROM _surg s
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.surgical_consumable (id, hospital_id, surgery_schedule_id, name, quantity, unit_price_qar, recorded_by, recorded_at)
SELECT pg_temp.sq_id('surgcons-'||s.seq||'-'||c.n), s.hid, s.surg_id, c.nm, c.qty, c.price, s.doc_id, s.surg_start + interval '30 minutes'
FROM _surg s
CROSS JOIN (VALUES (1,'Sterile surgical gloves',2,120),(2,'Absorbable suture 2-0',2,450),(3,'Suction liner',1,250)) AS c(n,nm,qty,price)
ON CONFLICT (id) DO NOTHING;

INSERT INTO surgery.implant_record (id, hospital_id, surgery_schedule_id, implant_name, catalog_number, lot_number, expiry_date, quantity, implanted_by, notes)
SELECT pg_temp.sq_id('implant-'||s.seq||'-'||c.n), s.hid, s.surg_id, c.nm, c.cat, 'LOT-'||lpad(s.seq::text,4,'0')||'-'||c.n, DATE '2028-06-30', 1, s.doc_id, 'Implant traceability record'
FROM _surg s
CROSS JOIN (VALUES (1,'Titanium knee femoral component','CAT-KNEE-FEM'),(2,'Tibial insert UHMWPE','CAT-KNEE-INS')) AS c(n,nm,cat)
WHERE s.proc_code IN ('TKR','ORIF-FEMUR')
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.anaesthesia_evaluation (id, hospital_id, surgery_schedule_id, patient_id, asa_status, airway_assessment, allergies, medical_conditions, medications, previous_anaesthesia_complications, fasting_hours, lab_notes, risk_level, status, evaluated_by, evaluated_at)
SELECT pg_temp.sq_id('anestev-'||s.seq), s.hid, s.surg_id, s.pid, CASE WHEN s.page>65 THEN 'ASA3' ELSE 'ASA2' END,
       'Mallampati II; mouth opening adequate', 'No known drug allergy', 'Controlled hypertension', 'Tab Telmisartan 40 mg',
       'None', 8, 'Hb, coagulation and renal parameters within acceptable limits', 'MODERATE', 'FIT', s.anes_id, s.surg_start - interval '1 day'
FROM _surg s
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.anaesthesia_record (id, hospital_id, surgery_schedule_id, patient_id, anaesthetist_id, airway_device, intubation_grade, status, started_at, ended_at)
SELECT pg_temp.sq_id('anesrec-'||s.seq), s.hid, s.surg_id, s.pid, s.anes_id, 'Endotracheal tube cuffed', 'Grade I', 'COMPLETED',
       s.surg_start, s.surg_end
FROM _surg s WHERE s.surg_status IN ('completed','in_progress')
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.anaesthesia_medication (id, hospital_id, surgery_schedule_id, anaesthesia_record_id, patient_id, medication_name, dose, route, given_at, given_by, notes)
SELECT pg_temp.sq_id('anesmed-'||s.seq||'-'||c.n), s.hid, s.surg_id, pg_temp.sq_id('anesrec-'||s.seq), s.pid, c.nm, c.dose, 'IV',
       s.surg_start + ((c.n-1)*10 || ' minutes')::interval, s.anes_id, 'Induction agent'
FROM _surg s
CROSS JOIN (VALUES (1,'Propofol','2 mg/kg'),(2,'Fentanyl','2 mcg/kg'),(3,'Rocuronium','0.6 mg/kg')) AS c(n,nm,dose)
WHERE s.surg_status IN ('completed','in_progress')
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.intra_op_monitoring (id, hospital_id, surgery_schedule_id, anaesthesia_record_id, patient_id, monitored_at, systolic, diastolic, heart_rate, oxygen_saturation, etco2, temperature, hourly_urine_ml, anaesthesia_depth, recorded_by)
SELECT pg_temp.sq_id('anesmon-'||s.seq||'-'||n.n), s.hid, s.surg_id, pg_temp.sq_id('anesrec-'||s.seq), s.pid,
       s.surg_start + ((n.n*15) || ' minutes')::interval, 110 - n.n*3, 68 - n.n*2, 76 + n.n*2, 99, 34 + n.n, 36.2,
       40 + n.n*10, 'Surgical anaesthesia', s.anes_id
FROM _surg s CROSS JOIN generate_series(1,3) AS n(n)
WHERE s.surg_status IN ('completed','in_progress')
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.pacu_record (id, hospital_id, surgery_schedule_id, patient_id, nurse_assignment, pain_score, nausea_score, bleeding_notes, oxygen_saturation, heart_rate, systolic, diastolic, notes, recorded_by, recorded_at)
SELECT pg_temp.sq_id('pacu-'||s.seq), s.hid, s.surg_id, s.pid, 'PACU Nurse', 2, 0, 'Minimal soakage', 98, 74, 118, 72, 'Stable in PACU', s.anes_id, s.surg_end + interval '20 minutes'
FROM _surg s WHERE s.surg_status='completed'
ON CONFLICT (id) DO NOTHING;

INSERT INTO anaesthesia.recovery_record (id, hospital_id, surgery_schedule_id, patient_id, aldrete_score, discharge_criteria_met, recovery_started_at, recovery_ended_at, observations, recorded_by)
SELECT pg_temp.sq_id('recovery-'||s.seq), s.hid, s.surg_id, s.pid, 9, true, s.surg_end, s.surg_end + interval '45 minutes', 'Alert, oriented, pain controlled', s.anes_id
FROM _surg s WHERE s.surg_status='completed'
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.procedure (id, hospital_id, encounter_id, patient_id, procedure_code, procedure_name, status, performed_at, performed_by, outcome, notes)
SELECT pg_temp.sq_id('clinproc-'||s.seq), s.hid, s.enc_id, s.pid, s.proc_code, s.proc_name,
       CASE WHEN s.surg_status='completed' THEN 'completed' ELSE 'planned' END, s.surg_start, s.doc_id, 'Successful', 'Procedure performed in '||s.theatre
FROM _surg s
ON CONFLICT (id) DO NOTHING;

-- IPC, HIM coding, outcome registry
INSERT INTO ipc.antibiotic_stewardship (id, hospital_id, patient_id, antibiotic, indication, dose, route, start_date, planned_end_date, actual_end_date, culture_sent, culture_result, de_escalation, approval_status, approved_by, review_notes, status, recorded_by)
SELECT pg_temp.sq_id('steward-'||i.seq), i.hid, i.pid, 'Ceftriaxone', CASE WHEN i.dx_code='J18' THEN 'Community acquired pneumonia' ELSE 'Empirical sepsis cover' END,
       '1 g', 'IV', i.admitted_at::date, (i.admitted_at + interval '5 days')::date, i.discharged_at::date,
       true, CASE WHEN i.seq%4=0 THEN 'Blood culture: E. coli (ESBL)' ELSE 'No growth at 48 hours' END,
       CASE WHEN i.seq%4=0 THEN 'De-escalated to culture-directed therapy' ELSE 'Continue empirical therapy' END,
       CASE WHEN i.seq%3=0 THEN 'PENDING' ELSE 'APPROVED' END, i.doc_id, 'Antibiotic stewardship review', 'active', i.doc_id
FROM _ipd i WHERE i.seq % 3 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipc.hai_surveillance (id, hospital_id, patient_id, admission_id, infection_type, site, organism, multidrug_resistant, device_associated, device_type, identified_on, status, resolved_on, isolation_required, notes, recorded_by)
SELECT pg_temp.sq_id('hai-'||i.seq), i.hid, i.pid, i.adm_id, 'CAUTI', 'Urinary tract', 'Klebsiella pneumoniae', true, true, 'Foley catheter',
       (i.admitted_at + interval '3 days')::date, 'active', NULL, true, 'Device-associated infection surveillance', i.doc_id
FROM _ipd i WHERE i.ward_code='W-ICU' OR i.seq % 29 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipc.isolation_management (id, hospital_id, patient_id, admission_id, isolation_type, reason, start_date, end_date, status, bed_label, precautions, notes, recorded_by)
SELECT pg_temp.sq_id('isolation-'||i.seq), i.hid, i.pid, i.adm_id, CASE WHEN i.seq%2=0 THEN 'CONTACT' ELSE 'DROPLET' END,
       'Suspected multidrug-resistant organism', i.admitted_at::date, CASE WHEN i.status='discharged' THEN i.discharged_at::date ELSE NULL END,
       CASE WHEN i.status='discharged' THEN 'ended' ELSE 'active' END, i.bed_label, 'Contact precautions, dedicated equipment, hand hygiene', 'Isolation precautions initiated', i.doc_id
FROM _ipd i WHERE i.seq % 13 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO him.coding_assignment (id, hospital_id, encounter_id, icd_codes, snomed_codes, coder_id, coded_at)
SELECT pg_temp.sq_id('himcode-'||i.seq), i.hid, i.enc_id, i.dx_code, NULL, i.doc_id, i.admitted_at + interval '1 day'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT DO NOTHING;

INSERT INTO him.coder_query (id, hospital_id, encounter_id, question, status, raised_by, raised_at, answer, answered_by, answered_at)
SELECT pg_temp.sq_id('himquery-'||i.seq), i.hid, i.enc_id, 'Please confirm whether secondary diagnosis was documented and managed during admission.',
       CASE WHEN i.seq%3=0 THEN 'OPEN' ELSE 'ANSWERED' END, i.doc_id, i.discharged_at + interval '1 day',
       CASE WHEN i.seq%3=0 THEN NULL ELSE 'Confirmed and documented in discharge summary.' END,
       CASE WHEN i.seq%3=0 THEN NULL ELSE i.doc_id END, CASE WHEN i.seq%3=0 THEN NULL ELSE i.discharged_at + interval '2 days' END
FROM _ipd i WHERE i.status='discharged' AND i.seq % 5 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.outcome_registry_event (id, hospital_id, patient_id, encounter_id, admission_id, event_type, event_date, category, severity, outcome, readmission_within_days, ssi_grade, reaction_type, details_json, reported_by, reported_at, notes)
SELECT pg_temp.sq_id('outcome-'||i.seq), i.hid, i.pid, i.enc_id, i.adm_id,
       CASE WHEN i.discharge_type='expired' THEN 'mortality' WHEN i.seq%13=0 THEN 'readmission' WHEN i.seq%11=0 THEN 'ssi' WHEN i.seq%17=0 THEN 'transfusion_reaction' ELSE 'discharge' END,
       CASE WHEN i.status='discharged' THEN i.discharged_at::date ELSE i.admitted_at::date END,
       'inpatient', CASE WHEN i.discharge_type='expired' THEN 'high' ELSE 'low' END, i.outcome,
       CASE WHEN i.seq%13=0 THEN 14 ELSE NULL END, CASE WHEN i.seq%11=0 THEN 'Grade II' ELSE NULL END, CASE WHEN i.seq%17=0 THEN 'Febrile non-haemolytic' ELSE NULL END,
       '{"source":"IPD discharge"}', i.doc_id, COALESCE(i.discharged_at, now()), 'Outcome registry event'
FROM _ipd i WHERE i.status='discharged'
ON CONFLICT (id) DO NOTHING;

-- ---------- Emergency department: triage, MLC, brought dead, trauma, EMS, cashless ----------
INSERT INTO emergency.ambulance (id, hospital_id, vehicle_number, call_sign, type, make_model, capacity, status, driver_name, driver_phone, last_location_label)
SELECT pg_temp.sq_id('amb-'||h.hcode||'-'||a.n), h.hid, a.vehicle, a.sign, a.atype, a.model, 4,
       CASE WHEN a.n=1 THEN 'available' ELSE 'on_call' END, a.driver, a.phone, h.city||' Central'
FROM _h h
CROSS JOIN (VALUES
 (1,'MH-12-AB-1234','ALS-1','ALS','Force Traveller', 'Ramesh Pawar','+91 98220 11001'),
 (2,'MH-12-CD-5678','BLS-1','BLS','Tata Winger','Santosh More','+91 98220 11002')
) AS a(n,vehicle,sign,atype,model,driver,phone)
WHERE h.hcode='DEMO'
UNION ALL
SELECT pg_temp.sq_id('amb-'||h.hcode||'-'||a.n), h.hid, a.vehicle, a.sign, a.atype, a.model, 4,
       CASE WHEN a.n=1 THEN 'available' ELSE 'on_call' END, a.driver, a.phone, h.city||' Central'
FROM _h h
CROSS JOIN (VALUES
 (1,'KL-07-CD-5678','KOC-ALS-1','ALS','Force Traveller', 'Biju Thomas','+91 98470 22001'),
 (2,'KL-07-EF-9012','KOC-BLS-1','BLS','Tata Winger','Shaji Joseph','+91 98470 22002')
) AS a(n,vehicle,sign,atype,model,driver,phone)
WHERE h.hcode='KOCHI'
UNION ALL
SELECT pg_temp.sq_id('amb-'||h.hcode||'-'||a.n), h.hid, a.vehicle, a.sign, a.atype, a.model, 4,
       CASE WHEN a.n=1 THEN 'available' ELSE 'on_call' END, a.driver, a.phone, h.city||' Central'
FROM _h h
CROSS JOIN (VALUES
 (1,'DL-01-EF-9012','DEL-ALS-1','ALS','Force Traveller', 'Balbir Singh','+91 98110 33001'),
 (2,'DL-01-GH-3456','DEL-BLS-1','BLS','Tata Winger','Rakesh Kumar','+91 98110 33002')
) AS a(n,vehicle,sign,atype,model,driver,phone)
WHERE h.hcode='DELHI'
ON CONFLICT DO NOTHING;

INSERT INTO emergency.emt (id, hospital_id, full_name, role, certification_no, certification_expiry, phone, status, ambulance_id)
SELECT pg_temp.sq_id('emt-'||h.hcode||'-'||e.n), h.hid, e.nm, e.role, 'EMT-'||h.pfx||'-'||lpad(e.n::text,2,'0'), DATE '2027-12-31',
       '+91 9'||lpad((200000000 + abs(hashtext(h.hcode||e.n)) % 99999999)::text,9,'0'), 'active',
       (SELECT id FROM emergency.ambulance a WHERE a.hospital_id=h.hid ORDER BY a.vehicle_number OFFSET (e.n-1) LIMIT 1)
FROM _h h
CROSS JOIN (VALUES (1,'Sagar Kadam','paramedic'),(2,'Nitin Bhosale','emt')) AS e(n,nm,role)
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.mass_casualty_incident (id, hospital_id, incident_code, title, incident_type, declared_at, declared_by, status, command_lead, triage_zone, total_casualties, red_count, yellow_count, green_count, black_count, beds_required, notes, stood_down_at)
SELECT pg_temp.sq_id('mci-'||h.hcode), h.hid, 'MCI-'||h.pfx||'-2026-01', CASE WHEN h.hcode='DEMO' THEN 'Highway bus collision - Mumbai-Pune Expressway' WHEN h.hcode='KOCHI' THEN 'Boat capsize near Vembanad Lake' ELSE 'Building fire - Lajpat Nagar' END,
       CASE WHEN h.hcode='DEMO' THEN 'road_traffic_accident' WHEN h.hcode='KOCHI' THEN 'drowning' ELSE 'fire' END,
       now() - interval '12 days', (SELECT user_id FROM _staff s WHERE s.hcode=h.hcode LIMIT 1), 'STOOD_DOWN', 'Dr CMO / Emergency Lead',
       'Red zone - Emergency', 9, 3, 4, 2, 0, 6, 'Mass casualty protocol activated; triage and bed escalation completed', now() - interval '12 days' + interval '4 hours'
FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO emergency.protocol (id, hospital_id, code, name, category, summary, steps, linked_order_set_code, stock_keywords, is_active)
SELECT pg_temp.sq_id('edproto-'||h.hcode||'-'||p.code), h.hid, p.code, p.name, p.cat, p.summary, p.steps, p.oset, p.stock, true
FROM _h h
CROSS JOIN (VALUES
 ('ED-POLYTRAUMA','Polytrauma Primary Survey','trauma','ATLS primary survey and resuscitation','["Airway with c-spine control","Breathing and oxygen","Circulation and IV access","Disability GCS","Exposure and log roll"]','OS-SEPSIS6','crystalloid,blood'),
 ('ED-STEMI','STEMI Code','cardiac','Chest pain STEMI pathway','["ECG within 10 minutes","Aspirin loading","Cardiology call","Activate cath lab"]','OS-AMI','aspirin,heparin'),
 ('ED-STROKE','Acute Stroke Code','neuro','Stroke thrombolysis pathway','["CT head stat","NIHSS","Door-to-CT < 25 min","Thrombolysis decision"]','OS-DKA','alteplase')
) AS p(code,name,cat,summary,steps,oset,stock)
ON CONFLICT (id) DO NOTHING;

CREATE TEMP TABLE _ed AS
SELECT p.seq, p.hcode, p.hid, p.pfx, p.pid, p.name AS pname, p.gender AS pgender, p.age AS page, p.phone AS pphone, p.blood AS pblood,
       pg_temp.sq_id('ed-reg-'||p.seq) AS reg_id,
       pg_temp.sq_id('ed-triage-'||p.seq) AS triage_id,
       pg_temp.sq_id('ed-mlc-'||p.seq) AS mlc_id,
       pg_temp.sq_id('ed-bd-'||p.seq) AS bd_id,
       pg_temp.sq_id('ed-trauma-'||p.seq) AS trauma_id,
       pg_temp.sq_id('ed-traumawf-'||p.seq) AS trauma_wf_id,
       pg_temp.sq_id('ed-ems-'||p.seq) AS ems_id,
       pg_temp.sq_id('ed-disp-'||p.seq) AS dispatch_id,
       pg_temp.sq_id('ed-cashless-'||p.seq) AS cashless_id,
       pg_temp.sq_id('ed-waiver-'||p.seq) AS waiver_id,
       CASE p.seq % 5 WHEN 0 THEN 'ambulance' WHEN 1 THEN 'walk_in' WHEN 2 THEN 'private_vehicle' WHEN 3 THEN 'police' ELSE 'ambulance' END AS arrival_mode,
       (CURRENT_DATE - (p.seq % 20))::timestamp + interval '10 hours' + ((p.seq%9)*25) * interval '1 minute' AS arrival_at,
       CASE p.seq % 8
         WHEN 0 THEN 'Chest pain with sweating and radiation to left arm'
         WHEN 1 THEN 'Road traffic accident - multiple injuries, bleeding from right thigh'
         WHEN 2 THEN 'High-grade fever with altered sensorium for 2 days'
         WHEN 3 THEN 'Acute breathlessness and wheeze'
         WHEN 4 THEN 'Severe abdominal pain with vomiting'
         WHEN 5 THEN 'Alleged consumption of organophosphate poison'
         WHEN 6 THEN 'Sudden weakness of left side of body since 2 hours'
         ELSE 'Febrile seizure in child' END AS complaint,
       CASE WHEN p.seq % 5 = 0 THEN 1 WHEN p.seq % 5 = 1 THEN 2 WHEN p.seq % 5 = 2 THEN 3 WHEN p.seq % 5 = 3 THEN 4 ELSE 5 END AS esi,
       CASE WHEN p.seq % 29 = 0 THEN true ELSE false END AS is_bd,
       CASE WHEN p.seq % 5 = 0 THEN true ELSE false END AS is_mlc,
       CASE WHEN p.seq % 4 IN (1,2) OR p.seq % 5 = 0 THEN true ELSE false END AS is_trauma,
       CASE WHEN p.seq % 17 = 0 THEN true ELSE false END AS is_mass
FROM _pat p
WHERE p.seq % 6 = 0 OR p.seq % 13 = 0;

UPDATE _ed SET is_bd = true WHERE seq % 29 = 0;
UPDATE _ed SET esi = 1, complaint = 'Brought dead to emergency - unresponsive, no pulse, no spontaneous respiration' WHERE is_bd;
UPDATE _ed SET arrival_mode = 'brought_dead' WHERE is_bd;

INSERT INTO emergency.emergency_registration (id, hospital_id, patient_id, arrival_mode, arrival_at, presenting_complaint, status, triage_esi, priority, registered_by, admitted_admission_id, discharged_at, ems_agency, ems_unit, ems_contact, mlc_flag, mlc_notes, police_intimated_at, mass_casualty_incident_id, brought_dead)
SELECT e.reg_id, e.hid, e.pid, e.arrival_mode, e.arrival_at, e.complaint,
       CASE WHEN e.is_bd THEN 'brought_dead' WHEN e.seq % 12 = 0 AND e.arrival_at::date = CURRENT_DATE THEN 'in_treatment'
            WHEN EXISTS (SELECT 1 FROM _ipd i WHERE i.pid=e.pid) THEN 'admitted' ELSE 'discharged' END,
       e.esi, CASE WHEN e.esi <= 2 THEN 'critical' WHEN e.esi=3 THEN 'urgent' ELSE 'routine' END,
       (SELECT user_id FROM _staff s WHERE s.hcode=e.hcode AND s.designation LIKE 'Front Office%' LIMIT 1),
       (SELECT i.adm_id FROM _ipd i WHERE i.pid=e.pid LIMIT 1),
       CASE WHEN e.is_bd THEN e.arrival_at + interval '30 minutes' WHEN EXISTS (SELECT 1 FROM _ipd i WHERE i.pid=e.pid) THEN NULL ELSE e.arrival_at + interval '4 hours' END,
       CASE WHEN e.arrival_mode='ambulance' THEN 'Ziqitza Healthcare Ltd (108)' ELSE NULL END,
       CASE WHEN e.arrival_mode='ambulance' THEN 'AMB-'||e.pfx||'-'||lpad(e.seq::text,2,'0') ELSE NULL END,
       CASE WHEN e.arrival_mode='ambulance' THEN '+91 98200 10800' ELSE NULL END,
       e.is_mlc, CASE WHEN e.is_mlc THEN 'MLC registered; police intimation sent' ELSE NULL END,
       CASE WHEN e.is_mlc THEN e.arrival_at + interval '20 minutes' ELSE NULL END,
       CASE WHEN e.is_mass THEN pg_temp.sq_id('mci-'||e.hcode) ELSE NULL END,
       e.is_bd
FROM _ed e
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.triage_assessment (id, hospital_id, registration_id, patient_id, esi_level, triage_category, pain_scale, vital_triggers, acuity_notes, assessed_by, assessed_at)
SELECT e.triage_id, e.hid, e.reg_id, e.pid, e.esi,
       CASE e.esi WHEN 1 THEN 'resuscitation' WHEN 2 THEN 'emergent' WHEN 3 THEN 'urgent' WHEN 4 THEN 'less_urgent' ELSE 'non_urgent' END,
       CASE WHEN e.is_bd THEN 0 ELSE 3 + (e.seq % 7) END, e.esi <= 2,
       'ESI level '||e.esi||' assigned at triage', (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), e.arrival_at + interval '5 minutes'
FROM _ed e
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.mlc_record (id, hospital_id, registration_id, patient_id, mlc_number, incident_type, police_station, fir_number, informed_officer, informed_at, injury_description, samples_collected, samples_handed_over_at, handed_over_to, court_requisition, status, notes, recorded_by, admission_id)
SELECT e.mlc_id, e.hid, e.reg_id, e.pid, 'MLC-'||e.pfx||'-'||lpad(e.seq::text,4,'0'),
       CASE WHEN e.complaint LIKE 'Road traffic%' THEN 'road_traffic_accident' WHEN e.complaint LIKE 'Alleged%' THEN 'poisoning' ELSE 'assault' END,
       CASE e.hcode WHEN 'DEMO' THEN 'Baner Police Station, Pune' WHEN 'KOCHI' THEN 'Kadavanthra Police Station, Kochi' ELSE 'Defence Colony Police Station, Delhi' END,
       'FIR-'||e.pfx||'-'||lpad((e.seq*7 % 900+100)::text,3,'0'),
       'SI '||CASE e.hcode WHEN 'DEMO' THEN 'R. Mane' WHEN 'KOCHI' THEN 'K. Suresh' ELSE 'A. Kumar' END,
       e.arrival_at + interval '20 minutes', 'Injuries documented on body chart; photographs taken after consent',
       true, e.arrival_at + interval '2 hours', 'Police Constable on duty', false, 'registered',
       'MLC intimation and samples handed over to police', (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), (SELECT i.adm_id FROM _ipd i WHERE i.pid=e.pid LIMIT 1)
FROM _ed e WHERE e.is_mlc
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.brought_dead_record (id, hospital_id, registration_id, patient_id, record_type, brought_by_name, brought_from, brought_by_phone, declared_at, declared_by, police_case, mlc_record_id, death_certificate_number, mrd_status, cause_of_death, antecedent_cause, manner, informant, notes, status)
SELECT e.bd_id, e.hid, e.reg_id, e.pid, 'brought_dead', 'Relative / Police', e.pname||' residence', e.pphone,
       e.arrival_at + interval '15 minutes', (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), e.is_mlc,
       CASE WHEN e.is_mlc THEN e.mlc_id ELSE NULL END, 'DC-'||e.pfx||'-'||lpad(e.seq::text,4,'0'), 'NOTIFIED',
       'Cardiorespiratory arrest - brought dead', 'Unknown', 'Natural', 'Attendant present', 'Brought dead record created; MRD notified', 'closed'
FROM _ed e WHERE e.is_bd
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.death_summary (id, hospital_id, patient_id, admission_id, death_datetime, death_type, immediate_cause, antecedent_cause, underlying_cause, duration_of_illness, manner_of_death, place_of_death, mlc_number, postmortem_required, informant_name, informant_relation, informant_phone, body_handed_to, declared_by_doctor_id, declared_by_doctor_name, notes, status, finalized_at, recorded_by, recorded_at)
SELECT pg_temp.sq_id('deathsum-'||e.seq), e.hid, e.pid, (SELECT i.adm_id FROM _ipd i WHERE i.pid=e.pid LIMIT 1),
       e.arrival_at + interval '15 minutes', 'brought_dead', 'Cardiorespiratory arrest', 'Myocardial infarction', 'Coronary artery disease', '1 hour',
       CASE WHEN e.is_mlc THEN 'Unnatural - under police investigation' ELSE 'Natural' END, 'Emergency Department',
       CASE WHEN e.is_mlc THEN 'MLC-'||e.pfx||'-'||lpad(e.seq::text,4,'0') ELSE NULL END, e.is_mlc,
       'Attendant', 'Relative', e.pphone, 'Attendant after documentation',
       (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       (SELECT dname FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       'Death declared on arrival; body handed over after completion of formalities', 'finalized', e.arrival_at + interval '1 hour', e.hid, e.arrival_at + interval '20 minutes'
FROM _ed e WHERE e.is_bd
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.trauma_registry (id, hospital_id, patient_id, registration_id, mechanism, injury_type, body_region, injury_severity_score, glasgow_coma_scale, trauma_team_activated, date_of_injury, arrival_time, outcome, disposition, notes, recorded_by, mass_casualty_incident_id, triage_color, admission_id, ot_requested, blood_group, blood_units_required, billing_activated)
SELECT e.trauma_id, e.hid, e.pid, e.reg_id,
       CASE WHEN e.complaint LIKE 'Road traffic%' THEN 'Road traffic accident - two wheeler vs car' WHEN e.complaint LIKE 'Alleged%' THEN 'Poisoning' ELSE 'Fall from height' END,
       'blunt', CASE e.seq%3 WHEN 0 THEN 'Head and lower limb' WHEN 1 THEN 'Chest and abdomen' ELSE 'Spine and pelvis' END,
       16 + (e.seq % 14), CASE WHEN e.esi=1 THEN 8 ELSE 15 END, e.esi <= 2, e.arrival_at - interval '30 minutes', e.arrival_at,
       CASE WHEN e.is_bd THEN 'died' ELSE 'improved' END, CASE WHEN e.is_bd THEN 'mortuary' ELSE 'admitted' END,
       'Trauma registry entry with primary and secondary survey', (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       CASE WHEN e.is_mass THEN pg_temp.sq_id('mci-'||e.hcode) ELSE NULL END,
       CASE WHEN e.esi=1 THEN 'RED' WHEN e.esi=2 THEN 'YELLOW' ELSE 'GREEN' END,
       (SELECT i.adm_id FROM _ipd i WHERE i.pid=e.pid LIMIT 1), e.seq % 2 = 0, e.pblood, CASE WHEN e.seq%2=0 THEN 2 ELSE 0 END, true
FROM _ed e WHERE e.is_trauma
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.trauma_workflow (id, hospital_id, registration_id, patient_id, survey_phase, airway, breathing, circulation, disability, exposure, survey_notes, activated_by, activated_at, completed_at)
SELECT e.trauma_wf_id, e.hid, e.reg_id, e.pid, 'secondary_survey', 'Patent, c-spine immobilised', 'Equal air entry, SpO2 96% on oxygen',
       'IV access secured, fluids running', 'GCS 15/15', 'Log rolled, warm blankets applied', 'ATLS survey completed', 
       (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), e.arrival_at + interval '5 minutes',
       CASE WHEN e.is_bd THEN NULL ELSE e.arrival_at + interval '40 minutes' END
FROM _ed e WHERE e.is_trauma
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.ambulance_dispatch (id, hospital_id, dispatch_number, ambulance_id, emt_lead_id, call_type, priority, patient_id, registration_id, pickup_location, drop_location, destination_hospital, request_source, requester_name, requester_phone, status, dispatched_at, en_route_at, on_scene_at, patient_picked_at, arrived_at, handover_at, notes)
SELECT e.dispatch_id, e.hid, 'EMS-'||e.pfx||'-'||lpad(e.seq::text,4,'0'),
       (SELECT id FROM emergency.ambulance a WHERE a.hospital_id=e.hid ORDER BY a.vehicle_number LIMIT 1),
       (SELECT id FROM emergency.emt t WHERE t.hospital_id=e.hid ORDER BY t.full_name LIMIT 1),
       'emergency', CASE WHEN e.esi<=2 THEN 'priority_1' ELSE 'priority_2' END, e.pid, e.reg_id,
       CASE e.hcode WHEN 'DEMO' THEN 'Baner Road, Pune' WHEN 'KOCHI' THEN 'Kadavanthra, Kochi' ELSE 'Defence Colony, New Delhi' END,
       CASE e.hcode WHEN 'DEMO' THEN 'Squamed Pune Multispecialty Hospital' WHEN 'KOCHI' THEN 'Squamed Kochi Multispecialty Centre' ELSE 'Squamed Delhi Clinic' END,
       CASE e.hcode WHEN 'DEMO' THEN 'Squamed Pune' WHEN 'KOCHI' THEN 'Squamed Kochi' ELSE 'Squamed Delhi' END,
       '108_call_centre', 'Emergency Control Room', '+91 98200 10800', 'COMPLETED',
       e.arrival_at - interval '45 minutes', e.arrival_at - interval '38 minutes', e.arrival_at - interval '25 minutes',
       e.arrival_at - interval '20 minutes', e.arrival_at - interval '5 minutes', e.arrival_at, 'Ambulance dispatch completed and patient handed over to ED team'
FROM _ed e WHERE e.arrival_mode='ambulance' OR e.is_mlc
ON CONFLICT DO NOTHING;

INSERT INTO emergency.ems_handover (id, hospital_id, registration_id, patient_id, agency, ambulance_unit, crew_lead, eta, handover_at, prehospital_vitals, interventions, gcs, mechanism, status, notes, recorded_by, dispatch_id, ambulance_id, emt_id)
SELECT e.ems_id, e.hid, e.reg_id, e.pid, 'Ziqitza Healthcare Ltd (108)', 'AMB-'||e.pfx||'-'||lpad(e.seq::text,2,'0'),
       'EMT Sagar Kadam', e.arrival_at - interval '10 minutes', e.arrival_at, 'BP 100/64, HR 112, SpO2 94% on 4L O2, GCS 14',
       'Oxygen, IV cannula, immobilisation, dressing', CASE WHEN e.esi=1 THEN 8 ELSE 14 END, e.complaint, 'COMPLETED',
       'Pre-hospital handover received by ED triage nurse', (SELECT user_id FROM _staff s WHERE s.hcode=e.hcode AND s.designation LIKE '%Nurse%' LIMIT 1),
       e.dispatch_id, (SELECT id FROM emergency.ambulance a WHERE a.hospital_id=e.hid ORDER BY a.vehicle_number LIMIT 1),
       (SELECT id FROM emergency.emt t WHERE t.hospital_id=e.hid ORDER BY t.full_name LIMIT 1)
FROM _ed e WHERE e.arrival_mode='ambulance'
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.cashless_authorization (id, hospital_id, registration_id, patient_id, scheme_type, scheme_name, scheme_code, beneficiary_id, package_code, package_name, preauth_reference, requested_amount_inr, approved_amount_inr, status, requested_by, requested_at, decided_by, decided_at, decision_notes, valid_until, documents_notes, notes)
SELECT e.cashless_id, e.hid, e.reg_id, e.pid, 'GOVERNMENT', CASE WHEN e.seq%2=0 THEN 'Ayushman Bharat PM-JAY' ELSE 'Central Government Health Scheme (CGHS)' END,
       CASE WHEN e.seq%2=0 THEN 'PMJAY' ELSE 'CGHS' END, 'BEN-'||e.pfx||'-'||lpad(e.seq::text,5,'0'), 'TRX-PMJAY-CATARACT', 'Emergency stabilisation package',
       'PA-ED-'||e.pfx||'-'||lpad(e.seq::text,4,'0'), 25000, CASE WHEN e.seq%7=0 THEN 18000 ELSE 25000 END,
       CASE WHEN e.seq%7=0 THEN 'PARTIALLY_APPROVED' ELSE 'APPROVED' END, (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       e.arrival_at + interval '15 minutes', (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       e.arrival_at + interval '1 hour', 'Emergency cashless authorisation granted', e.arrival_at + interval '7 days',
       'Aadhaar/PMJAY card and emergency certificate collected', 'Cashless emergency authorisation'
FROM _ed e WHERE e.seq % 7 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.deposit_waiver (id, hospital_id, registration_id, patient_id, amount_inr, waiver_type, reason, status, requested_by, requested_at, approved_by, approved_at, linked_cashless_id, notes)
SELECT e.waiver_id, e.hid, e.reg_id, e.pid, 5000, 'deposit_waiver', 'Emergency stabilisation - deposit not insisted before treatment',
       CASE WHEN e.seq%2=0 THEN 'APPROVED' ELSE 'PENDING' END, (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1),
       e.arrival_at + interval '10 minutes', CASE WHEN e.seq%2=0 THEN (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1) ELSE NULL END,
       CASE WHEN e.seq%2=0 THEN e.arrival_at + interval '30 minutes' ELSE NULL END, CASE WHEN e.seq%7=0 THEN e.cashless_id ELSE NULL END,
       'Emergency deposit waiver per hospital policy'
FROM _ed e WHERE e.seq % 9 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.protocol_application (id, hospital_id, protocol_id, registration_id, patient_id, linked_order_set_code, orders_placed, applied_by, applied_at, notes)
SELECT pg_temp.sq_id('edprotoapp-'||e.seq), e.hid,
       (SELECT p.id FROM emergency.protocol p WHERE p.hospital_id=e.hid ORDER BY p.code LIMIT 1 OFFSET (e.seq % 3)), e.reg_id, e.pid,
       'OS-SEPSIS6', 5, (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), e.arrival_at + interval '10 minutes',
       'Emergency protocol applied and orders placed'
FROM _ed e WHERE e.esi <= 2
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.activation_worklist (id, hospital_id, incident_id, trauma_id, registration_id, patient_id, action_type, status, notes, triggered_by, triggered_at, completed_at)
SELECT pg_temp.sq_id('edact-'||e.seq||'-'||a.n), e.hid,
       CASE WHEN e.is_mass THEN pg_temp.sq_id('mci-'||e.hcode) ELSE NULL END,
       CASE WHEN e.is_trauma THEN e.trauma_id ELSE NULL END, e.reg_id, e.pid, a.action, 'COMPLETED', a.note,
       (SELECT user_id FROM _doc d WHERE d.hcode=e.hcode ORDER BY emp_id LIMIT 1), e.arrival_at + interval '2 minutes', e.arrival_at + interval '15 minutes'
FROM _ed e
CROSS JOIN (VALUES (1,'trauma_team_activation','Trauma team alerted'),(2,'blood_bank_intimation','Blood bank informed for cross-match')) AS a(n,action,note)
WHERE e.esi <= 2 OR e.is_trauma
ON CONFLICT (id) DO NOTHING;

INSERT INTO emergency.stock_alert (id, hospital_id, alert_key, alert_type, item_keyword, drug_name, quantity_on_hand, reorder_level, status, acknowledged_by, acknowledged_at, notes)
SELECT pg_temp.sq_id('edstock-'||h.hcode||'-'||s.n), h.hid, 'ED-STOCK-'||h.pfx||'-'||s.n, 'LOW_STOCK', s.kw, s.drug, s.qty, s.reorder,
       CASE WHEN s.n=1 THEN 'OPEN' ELSE 'ACKNOWLEDGED' END, CASE WHEN s.n=1 THEN NULL ELSE (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1) END,
       CASE WHEN s.n=1 THEN NULL ELSE now() - interval '1 hour' END, 'Emergency trolley stock below reorder level'
FROM _h h
CROSS JOIN (VALUES (1,'adrenaline','Inj Adrenaline 1 mg/mL',6,10),(2,'atropine','Inj Atropine 0.6 mg/mL',8,12),(3,'oxygen','Oxygen cylinder refill',4,6)) AS s(n,kw,drug,qty,reorder)
ON CONFLICT DO NOTHING;

INSERT INTO emergency.equipment_check (id, hospital_id, equipment_type, equipment_name, location, status, checklist_items, findings, corrective_action, checked_by, checked_at, next_due_at)
SELECT pg_temp.sq_id('edeq-'||h.hcode||'-'||c.n), h.hid, c.etype, c.ename, 'Emergency Department', 'OK',
       '["Power on","Battery backup","Self-test passed","Consumables available"]', 'All checks passed', NULL,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), now() - ((c.n) || ' days')::interval, now() + ((7-c.n) || ' days')::interval
FROM _h h
CROSS JOIN (VALUES (1,'defibrillator','Defibrillator - Crash Cart 1'),(2,'ventilator','Transport Ventilator'),(3,'infusion_pump','Syringe Infusion Pump'),(4,'suction','Emergency Suction Machine')) AS c(n,etype,ename)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.ed_bay (id, hospital_id, code, name, type, status)
SELECT pg_temp.sq_id('edbay-'||h.hcode||'-'||b.code), h.hid, b.code, b.name, b.type,
       CASE WHEN b.code IN ('BAY-1','BAY-2') AND h.hcode='DEMO' THEN 'occupied' ELSE 'available' END
FROM _h h CROSS JOIN (VALUES ('BAY-1','Resus 1','resus'),('BAY-2','Resus 2','resus'),('BAY-3','Triage Bay 1','triage'),('BAY-4','Isolation Bay','isolation')) AS b(code,name,type)
ON CONFLICT DO NOTHING;

INSERT INTO ops.ed_triage_scale (id, hospital_id, code, name, max_level, active)
SELECT pg_temp.sq_id('edscale-'||h.hcode), h.hid, 'ESI', 'Emergency Severity Index (5-level)', 5, true FROM _h h
ON CONFLICT DO NOTHING;

INSERT INTO ops.ed_encounter (id, hospital_id, patient_id, triage_level, chief_complaint, status, resus_activated, closed_at, triage_scale_code, bay_id, trauma_activated, trauma_activated_at)
SELECT pg_temp.sq_id('edenc-'||e.seq), e.hid, e.pid, e.esi, e.complaint,
       CASE WHEN e.is_bd THEN 'closed' WHEN e.esi<=2 THEN 'open' ELSE 'closed' END, e.esi=1,
       CASE WHEN e.is_bd OR e.esi>2 THEN e.arrival_at + interval '3 hours' ELSE NULL END, 'ESI',
       (SELECT id FROM ops.ed_bay b WHERE b.hospital_id=e.hid ORDER BY b.code LIMIT 1),
       e.is_trauma, CASE WHEN e.is_trauma THEN e.arrival_at + interval '5 minutes' ELSE NULL END
FROM _ed e
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.ed_drill (id, hospital_id, name, planned_casualties, created_casualties, triage_distribution, status, detail, declared_at, stood_down_at, elapsed_ms)
SELECT pg_temp.sq_id('eddrill-'||h.hcode), h.hid, 'Mass casualty tabletop and live drill', 10, 8,
       '{"red":2,"yellow":4,"green":2,"black":0}'::jsonb, 'COMPLETED', 'Quarterly ED mass casualty drill', now() - interval '45 days', now() - interval '45 days' + interval '75 minutes', 4500000
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO reception.downtime_log (id, hospital_id, reason, started_at, ended_at, notes)
SELECT pg_temp.sq_id('downtime-'||h.hcode||'-'||d.n), h.hid, CASE WHEN d.n=1 THEN 'HIS network maintenance' ELSE 'Power failover test' END,
       now() - ((d.n*20) || ' days')::interval, now() - ((d.n*20) || ' days')::interval + interval '25 minutes', 'Downtime pack used; registrations synced after restoration'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS d(n)
ON CONFLICT (id) DO NOTHING;

-- ---------- Vendors, pharmacy stock, dispensations, regulatory registers ----------
INSERT INTO master_data.vendor (id, hospital_id, code, name, contact_person, phone, email, address, tax_id, is_active)
SELECT pg_temp.sq_id('vendor-'||h.hcode||'-'||v.code), h.hid, v.code, v.name, v.contact, v.phone, lower(v.code)||'.sales@vendor.in', v.addr, v.tax, true
FROM _h h
CROSS JOIN (VALUES
 ('VND-SAHYADRI','Sahyadri Medical Supplies Pvt Ltd','Prakash Jadhav','+91 20 2567 8800','Hadapsar Industrial Estate, Pune','27AAACS1234A1Z5'),
 ('VND-DECCAN','Deccan Pharma Distributors','Shrikant Kulkarni','+91 20 2444 1122','Shivajinagar, Pune','27AABCD5678B1Z2'),
 ('VND-MEDTECH','MedTech India Devices','Neeraj Malhotra','+91 11 4055 7788','Okhla Phase II, New Delhi','07AABCM9012C1Z9'),
 ('VND-ORTHO','OrthoCare Implants India Pvt Ltd','Dinesh Shah','+91 22 6789 4400','Andheri East, Mumbai','27AAECO7788D1Z4'),
 ('VND-COLD','ColdChain Biologics India','Dr Anjali Bose','+91 80 4123 9900','Peenya Industrial Area, Bengaluru','29AAECC3344E1Z6')
) AS v(code,name,contact,phone,addr,tax)
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE _vendor AS
SELECT h.hcode, h.hid, v.id AS vendor_id, v.code, v.name
FROM _h h JOIN master_data.vendor v ON v.hospital_id=h.hid;

CREATE TEMP TABLE _stock AS
SELECT h.hcode, h.hid, h.pfx, d.id AS drug_id, d.code AS drug_code, d.name AS drug_name, d.schedule, d.gst_rate, d.hsn_code,
       pg_temp.sq_id('stock-'||h.hcode||'-'||d.code) AS stock_id,
       'TX-'||h.pfx||'-'||d.code||'-B01' AS batch_no,
       CASE WHEN (abs(hashtext(d.code)) % 9 = 0) THEN CURRENT_DATE + 25 + (abs(hashtext(d.code)) % 40)
            WHEN d.code IN ('INSULIN-R','ENOX-40','EPO-4000') THEN CURRENT_DATE + 150
            ELSE DATE '2028-06-30' END AS expiry,
       CASE WHEN d.schedule='X' THEN 20 + (abs(hashtext(d.code)) % 30) ELSE 60 + (abs(hashtext(h.hcode||d.code)) % 500) END AS qty,
       CASE WHEN d.schedule='X' THEN 10 ELSE 25 END AS reorder,
       CASE d.category WHEN 'Antibiotic' THEN 65 WHEN 'Chemotherapy' THEN 1850 WHEN 'ICU' THEN 48 WHEN 'Dialysis' THEN 320
            WHEN 'Antidiabetic' THEN 28 WHEN 'Antihypertensive' THEN 6 WHEN 'Opioid Analgesic' THEN 85 WHEN 'Anaesthetic' THEN 140
            WHEN 'Analgesic' THEN 4 WHEN 'Supplement' THEN 32 ELSE 18 END::numeric AS price,
       CASE WHEN d.code IN ('INSULIN-R','ENOX-40','EPO-4000') THEN 'Pharmacy Cold Room' WHEN d.schedule='X' THEN 'Pharmacy Controlled' ELSE 'Pharmacy Main' END AS loc,
       CASE WHEN d.schedule='X' THEN 'Controlled' ELSE 'Main' END AS ward,
       'BIN-'||h.pfx||'-'||substr(md5(d.code),1,3) AS bin,
       'BC-'||h.pfx||'-'||d.code||'-B01' AS barcode,
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN d.category='Chemotherapy' THEN 'VND-COLD' WHEN d.schedule='X' THEN 'VND-DECCAN' ELSE 'VND-DECCAN' END) AS vendor_id
FROM _h h
JOIN master_data.drug d ON d.code IN ('PARA-500','AMOX-500','AZITH-500','CEFT-1G','AMOXCLAV-625','LEVO-500','METRO-400','DOXY-100','IBU-400','DICLO-50','TRAM-50','ONDA-4','PANT-40','DOM-10','MET-500','GLIM-2','INSULIN-R','AMLO-5','TELMI-40','LOSAR-50','ATORVA-10','ASA-75','CLOPI-75','FURO-40','THYRO-50','PRED-10','DEXA-4','SALB-2','BUDES-200','CETI-10','DIAZ-5','WARF-5','ENOX-40','NORAD-4','ORS-01','IRON-FA','CALCIUM-500','VITD-60K','ZINC-20','ALBEN-400','FLUCO-150','MORPH-10','FENT-100','KETAM-50','HYDRO-100','HEPARIN-5000','CISPLAT-50','PACLI-300','EPO-4000')
WHERE h.hcode='DEMO' OR abs(hashtext(h.hcode||d.code)) % 2 = 0;

INSERT INTO pharmacy.pharmacy_stock (id, hospital_id, drug_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand, reorder_level, unit_price, location, is_active, schedule, ward, bin_code, barcode, vendor_id, consignment, gst_rate, hsn_code)
SELECT s.stock_id, s.hid, s.drug_id, s.drug_code, s.drug_name, s.batch_no, s.expiry, s.qty, s.reorder, s.price, s.loc, true, s.schedule, s.ward, s.bin, s.barcode, s.vendor_id, false, s.gst_rate, s.hsn_code
FROM _stock s
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.formulary_entry (id, hospital_id, drug_id, is_active, notes, is_generic_substitute_allowed, jan_aushadhi_available, substitution_requires_doctor_approval, brand_preferred)
SELECT pg_temp.sq_id('form-'||s.hcode||'-'||s.drug_id), s.hid, s.drug_id, true, 'Hospital formulary - '||s.drug_name, true,
       s.drug_code IN ('PARA-500','MET-500','AMLO-5','PANT-40'), false, s.drug_name
FROM _stock s
ON CONFLICT DO NOTHING;

INSERT INTO pharmacy.auto_reorder_rule (id, hospital_id, drug_id, drug_name, stock_id, threshold_qty, reorder_qty, enabled, lead_days, notes)
SELECT pg_temp.sq_id('reorder-'||s.hcode||'-'||s.drug_code), s.hid, s.drug_id, s.drug_name, s.stock_id, s.reorder, s.reorder*4, true, 3, 'Automatic reorder threshold'
FROM _stock s WHERE s.schedule <> 'X' AND abs(hashtext(s.hcode||s.drug_code)) % 5 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.reorder_proposal (id, hospital_id, drug_id, drug_name, stock_id, requested_quantity, status, note, proposed_by, decided_by, decided_at)
SELECT pg_temp.sq_id('reorderprop-'||s.hcode||'-'||s.drug_code), s.hid, s.drug_id, s.drug_name, s.stock_id, s.reorder*5,
       CASE WHEN abs(hashtext(s.drug_code)) % 3 = 0 THEN 'APPROVED' ELSE 'PROPOSED' END, 'Low stock proposal from auto-reorder',
       (SELECT user_id FROM _staff st WHERE st.hcode=s.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1),
       CASE WHEN abs(hashtext(s.drug_code)) % 3 = 0 THEN (SELECT user_id FROM _staff st WHERE st.hcode=s.hcode AND st.designation LIKE '%Finance%' LIMIT 1) ELSE NULL END,
       CASE WHEN abs(hashtext(s.drug_code)) % 3 = 0 THEN now() - interval '1 day' ELSE NULL END
FROM _stock s WHERE s.schedule <> 'X' AND abs(hashtext(s.hcode||s.drug_code)) % 9 = 0
ON CONFLICT DO NOTHING;

INSERT INTO pharmacy.stock_ledger (id, hospital_id, stock_id, movement, quantity_delta, balance_after, reference_type, reference_id, actor_id, note, occurred_at)
SELECT pg_temp.sq_id('stockled-'||s.hcode||'-'||s.drug_code||'-'||m.n), s.hid, s.stock_id, m.mov, m.delta,
       s.qty,
       m.rtype, NULL,
       (SELECT user_id FROM _staff st WHERE st.hcode=s.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), m.note,
       now() - ((m.n*7) || ' days')::interval
FROM _stock s
CROSS JOIN LATERAL (VALUES (1,'OPENING',s.qty-50,'opening_balance','Opening stock imported'),(2,'PURCHASE',50,'grn','GRN receipt from distributor'),(3,'DISPENSE',-10,'dispensation','OPD/IPD dispensing')) AS m(n,mov,delta,rtype,note)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.cold_chain_log (id, hospital_id, location, equipment_name, temperature_c, min_c, max_c, humidity_pct, status, recorded_at, recorded_by, corrective_action, notes)
SELECT pg_temp.sq_id('coldchain-'||h.hcode||'-'||c.n), h.hid, 'Pharmacy Cold Room', 'Vaccine & Insulin Refrigerator '||c.n,
       CASE WHEN c.n=2 AND h.hcode='KOCHI' THEN 9.4 ELSE 4.2 + ((c.n%3)*0.4) END, 2.0, 8.0, 52 + c.n,
       CASE WHEN c.n=2 AND h.hcode='KOCHI' THEN 'EXCURSION' ELSE 'OK' END,
       now() - ((c.n) || ' hours')::interval, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1),
       CASE WHEN c.n=2 AND h.hcode='KOCHI' THEN 'Door left ajar during load; stock quarantined and temperature normalised' ELSE NULL END,
       'Twice-daily temperature log'
FROM _h h CROSS JOIN generate_series(1,4) AS c(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.drug_licence (id, hospital_id, licence_type, licence_number, issued_by, premises_address, premises_type, pharmacist_name, pharmacist_reg_no, valid_from, valid_to, status, notes)
SELECT pg_temp.sq_id('druglic-'||h.hcode||'-'||l.ltype), h.hid, l.ltype,
       CASE WHEN l.ltype='retail_sale' THEN 'MH-'||h.pfx||'-RS-2019-1187' ELSE 'MH-'||h.pfx||'-WC-2020-4421' END,
       CASE h.hcode WHEN 'DEMO' THEN 'Food & Drug Administration, Maharashtra' WHEN 'KOCHI' THEN 'Kerala Drugs Control Department' ELSE 'Drugs Control Department, Delhi' END,
       h.city||' hospital premises', 'hospital_pharmacy', 'Ravi Kulkarni', 'MH-PH-2041', DATE '2024-04-01', DATE '2029-03-31', 'active', 'Hospital pharmacy sale licence'
FROM _h h CROSS JOIN (VALUES ('retail_sale'),('wholesale')) AS l(ltype)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.drug_recall (id, hospital_id, stock_id, drug_id, drug_name, batch_number, recall_number, recall_type, quantity, unit_price, credit_note_value, vendor_id, credit_note_ref, status, reason, initiated_at, dispatched_at, completed_at, notes)
SELECT pg_temp.sq_id('recall-'||h.hcode), h.hid, s.stock_id, s.drug_id, s.drug_name, s.batch_no, 'RCL-'||h.pfx||'-2026-01',
       'voluntary', 20, s.price, 20*s.price, s.vendor_id, 'CN-VND-2026-01', 'COMPLETED', 'Subpotent assay report from manufacturer for batch', now() - interval '25 days', now() - interval '24 days', now() - interval '22 days', 'Batch recalled and returned to distributor'
FROM _h h JOIN _stock s ON s.hcode=h.hcode AND s.drug_code='CEFT-1G'
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.distributor_credit_term (id, hospital_id, vendor_id, credit_days, credit_limit, consignment, settlement_terms, active, notes)
SELECT pg_temp.sq_id('credterm-'||v.hcode||'-'||v.code), v.hid, v.vendor_id, CASE WHEN v.code='VND-DECCAN' THEN 30 ELSE 45 END,
       CASE WHEN v.code='VND-ORTHO' THEN 2500000 ELSE 1000000 END, v.code='VND-COLD', 'NEFT within credit period', true, 'Distributor credit terms'
FROM _vendor v
ON CONFLICT DO NOTHING;

INSERT INTO pharmacy.prescription_audit (id, hospital_id, prescription_id, dispensation_id, patient_id, audit_type, severity, finding, recommendation, status, auditor_id, audited_at, resolved_at, resolution_notes)
SELECT pg_temp.sq_id('rxaudit-'||rx.seq||'-'||rx.vid||'-'||rx.n), rx.hid, rx.rx_id, NULL, rx.pid, 'prescription_review',
       CASE WHEN rx.n=2 AND rx.seq%4=0 THEN 'MODERATE' ELSE 'LOW' END,
       CASE WHEN rx.n=2 AND rx.seq%4=0 THEN 'Potential duplicate therapy with same drug class' ELSE 'No clinically significant interaction identified' END,
       CASE WHEN rx.n=2 AND rx.seq%4=0 THEN 'Prescriber informed to review duplication' ELSE 'Continue as prescribed' END,
       CASE WHEN rx.n=2 AND rx.seq%4=0 AND rx.seq%8=0 THEN 'OPEN' ELSE 'CLOSED' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=rx.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), rx.scheduled_at + interval '25 minutes',
       CASE WHEN rx.n=2 AND rx.seq%4=0 AND rx.seq%8=0 THEN NULL ELSE rx.scheduled_at + interval '1 hour' END,
       CASE WHEN rx.n=2 AND rx.seq%4=0 AND rx.seq%8=0 THEN NULL ELSE 'Reviewed by pharmacist' END
FROM _rx rx WHERE rx.n=1
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.substitution_rule (id, hospital_id, from_drug_id, from_drug_name, to_drug_id, to_drug_name, reason, approved, approved_by, approved_at, active, notes)
SELECT pg_temp.sq_id('subrule-'||h.hcode), h.hid, d1.id, d1.name, d2.id, d2.name, 'Generic Jan Aushadhi substitution allowed', true,
       (SELECT user_id FROM _doc d WHERE d.hcode=h.hcode ORDER BY emp_id LIMIT 1), now() - interval '30 days', true, 'Therapeutic equivalent substitution policy'
FROM _h h JOIN master_data.drug d1 ON d1.code='AMOXCLAV-625' JOIN master_data.drug d2 ON d2.code='AMOX-500'
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.substitution_approval (id, hospital_id, patient_id, from_drug_name, to_drug_name, is_jan_aushadhi, reason, doctor_id, status, decided_by, decided_at, notes)
SELECT pg_temp.sq_id('subapp-'||p.seq), p.hid, p.pid, 'Amoxicillin Clavulanate 625', 'Amoxicillin 500', false, 'Generic substitution to reduce cost',
       (SELECT user_id FROM _doc d WHERE d.hcode=p.hcode ORDER BY emp_id LIMIT 1), CASE WHEN p.seq%2=0 THEN 'APPROVED' ELSE 'PENDING' END,
       CASE WHEN p.seq%2=0 THEN (SELECT user_id FROM _doc d WHERE d.hcode=p.hcode ORDER BY emp_id LIMIT 1) ELSE NULL END,
       CASE WHEN p.seq%2=0 THEN now() - interval '2 days' ELSE NULL END, 'Substitution approval request'
FROM _pat p WHERE p.seq % 37 = 0
ON CONFLICT (id) DO NOTHING;

-- Dispensations for OPD prescriptions
INSERT INTO pharmacy.dispensation (id, hospital_id, prescription_id, patient_id, encounter_id, drug_id, drug_name, quantity, status, dispensed_by, dispensed_at, verified_by, verified_at, unit_price, total_price, notes, stock_id, batch_number, expiry_date, returned_quantity, schedule, prescription_number, prescriber_name, prescriber_reg_no, patient_name, patient_address, barcode, is_jan_aushadhi, billed, billed_at)
SELECT pg_temp.sq_id('disp-'||rx.seq||'-'||rx.vid||'-'||rx.n), rx.hid, rx.rx_id, rx.pid, rx.enc_id, rx.drug_id, rx.drug_name, rx.qty,
       'DISPENSED', (SELECT user_id FROM _staff st WHERE st.hcode=rx.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1),
       rx.scheduled_at + interval '35 minutes', (SELECT user_id FROM _staff st WHERE st.hcode=rx.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1),
       rx.scheduled_at + interval '40 minutes', s.price, s.price * rx.qty, 'Dispensed against OPD prescription',
       s.stock_id, s.batch_no, s.expiry, 0, s.schedule, 'RX-'||rx.pfx||'-'||lpad((rx.seq*10+rx.vid)::text,5,'0')||'-'||rx.n,
       rx.doc_name, rx.doc_reg, rx.pname, 'OPD patient', s.barcode, false, false, NULL
FROM _rx rx
JOIN _stock s ON s.hid=rx.hid AND s.drug_id=rx.drug_id
WHERE (rx.seq + rx.vid + rx.n) % 2 = 0
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.controlled_register (id, hospital_id, dispensation_id, drug_id, drug_name, batch_number, quantity, dispensed_by, second_authorizer_id, occurred_at, schedule, patient_id)
SELECT pg_temp.sq_id('ctrlreg-'||rx.seq||'-'||rx.vid||'-'||rx.n), rx.hid, pg_temp.sq_id('disp-'||rx.seq||'-'||rx.vid||'-'||rx.n), rx.drug_id, rx.drug_name,
       s.batch_no, rx.qty, (SELECT user_id FROM _staff st WHERE st.hcode=rx.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1),
       (SELECT user_id FROM _doc d WHERE d.hcode=rx.hcode ORDER BY emp_id LIMIT 1), rx.scheduled_at + interval '40 minutes', s.schedule, rx.pid
FROM _rx rx JOIN _stock s ON s.hid=rx.hid AND s.drug_id=rx.drug_id
WHERE (rx.seq + rx.vid + rx.n) % 2 = 0 AND s.schedule='X'
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.ndps_register (id, hospital_id, drug_id, drug_name, batch_number, transaction_type, quantity_in, quantity_out, balance_after, patient_id, prescriber, witness_name, reference_number, occurred_at, recorded_by, notes)
SELECT pg_temp.sq_id('ndps-'||h.hcode||'-'||n.n), h.hid, s.drug_id, s.drug_name, s.batch_no,
       CASE n.n WHEN 1 THEN 'RECEIPT' WHEN 2 THEN 'ISSUE' ELSE 'BALANCE' END,
       CASE n.n WHEN 1 THEN 20 ELSE 0 END, CASE n.n WHEN 2 THEN 2 ELSE 0 END, CASE n.n WHEN 1 THEN 20 WHEN 2 THEN 18 ELSE 18 END,
       CASE WHEN n.n=2 THEN (SELECT pid FROM _pat p WHERE p.hcode=h.hcode ORDER BY seq LIMIT 1) ELSE NULL END,
       'Dr Sanjay Gupta', 'Staff Nurse Fatima Khan', 'NDPS-'||h.pfx||'-'||lpad(n.n::text,2,'0'),
       now() - ((4-n.n) || ' days')::interval, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), 'NDPS controlled drug register'
FROM _h h
JOIN _stock s ON s.hid=h.hid AND s.drug_code='MORPH-10'
CROSS JOIN (VALUES (1),(2),(3)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.ndps_register (id, hospital_id, drug_id, drug_name, batch_number, transaction_type, quantity_in, quantity_out, balance_after, prescriber, witness_name, reference_number, occurred_at, recorded_by, notes)
SELECT pg_temp.sq_id('ndps-fent-'||h.hcode), h.hid, s.drug_id, s.drug_name, s.batch_no, 'RECEIPT', 15, 0, 15,
       'Dr Sanjay Gupta', 'Staff Nurse Fatima Khan', 'NDPS-'||h.pfx||'-FENT', now() - interval '5 days',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), 'Fentanyl receipt in NDPS register'
FROM _h h JOIN _stock s ON s.hid=h.hid AND s.drug_code='FENT-100'
ON CONFLICT (id) DO NOTHING;

-- ---------- OPD pharmacy sales, returns, IPD indents, ward stock, kitchen ----------
CREATE TEMP TABLE _stockrn AS
SELECT s.*, row_number() OVER (PARTITION BY s.hcode ORDER BY s.drug_code) AS rn, count(*) OVER (PARTITION BY s.hcode) AS cnt
FROM _stock s;

CREATE TEMP TABLE _saleline AS
SELECT p.seq, p.hcode, p.hid, p.pfx, p.pid, p.name AS pname, p.phone AS pphone, n.n AS sale_n, l.ln AS line_n,
       pg_temp.sq_id('sale-'||p.seq||'-'||n.n) AS sale_id,
       pg_temp.sq_id('saleline-'||p.seq||'-'||n.n||'-'||l.ln) AS line_id,
       s.drug_id, s.stock_id, s.drug_name, s.batch_no, s.expiry, s.barcode, s.schedule, s.price AS unit_price, s.gst_rate,
       (1 + ((p.seq + n.n + l.ln) % 3)) AS qty,
       round((1 + ((p.seq + n.n + l.ln) % 3)) * s.price * s.gst_rate / 100, 2) AS tax_amount,
       round((1 + ((p.seq + n.n + l.ln) % 3)) * s.price * (1 + s.gst_rate/100), 2) AS line_total,
       now() - ((p.seq % 20 + n.n) || ' days')::interval AS sale_at,
       CASE (p.seq + n.n) % 3 WHEN 0 THEN 'cash' WHEN 1 THEN 'upi' ELSE 'card' END AS pay_mode
FROM _pat p
CROSS JOIN (VALUES (1),(2)) AS n(n)
CROSS JOIN (VALUES (1),(2)) AS l(ln)
JOIN LATERAL (
  SELECT * FROM _stockrn s WHERE s.hid=p.hid AND s.rn = 1 + ((p.seq*3 + n.n*5 + l.ln*7) % (SELECT count(*) FROM _stockrn s2 WHERE s2.hid=p.hid)) LIMIT 1
) s ON l.ln <= 1 + ((p.seq + n.n) % 2)
WHERE p.seq % 3 = 0;

CREATE TEMP TABLE _sale AS
SELECT sl.seq, sl.hcode, sl.hid, sl.pfx, sl.pid, sl.pname, sl.pphone, sl.sale_n, sl.sale_id,
       'POS-'||sl.pfx||'-'||lpad((sl.seq*10+sl.sale_n)::text,5,'0') AS receipt_no,
       'Pharmacy OPD Counter '||sl.pfx AS counter_name,
       sl.sale_at, sl.pay_mode, sum(sl.qty*sl.unit_price) AS subtotal, sum(sl.tax_amount) AS tax_amount, sum(sl.line_total) AS total_amount
FROM _saleline sl
GROUP BY sl.seq, sl.hcode, sl.hid, sl.pfx, sl.pid, sl.pname, sl.pphone, sl.sale_n, sl.sale_id, sl.sale_at, sl.pay_mode;

INSERT INTO pharmacy.opd_sale (id, hospital_id, receipt_number, counter_name, patient_id, patient_name, phone, prescription_number, prescriber_name, prescriber_reg_no, sale_type, subtotal, discount, tax_amount, total_amount, payment_method, paid_amount, change_amount, status, billed, notes, created_at)
SELECT s.sale_id, s.hid, s.receipt_no, s.counter_name, s.pid, s.pname, s.pphone,
       'RX-'||s.pfx||'-'||lpad((s.seq*10+s.sale_n)::text,5,'0'),
       (SELECT dname FROM _doc d WHERE d.hcode=s.hcode ORDER BY emp_id LIMIT 1),
       (SELECT reg_no FROM _doc d WHERE d.hcode=s.hcode ORDER BY emp_id LIMIT 1),
       'opd', s.subtotal, 0, s.tax_amount, s.total_amount, s.pay_mode, s.total_amount, 0, 'COMPLETED', false, 'Over the counter / OPD pharmacy sale', s.sale_at
FROM _sale s
ON CONFLICT DO NOTHING;

INSERT INTO pharmacy.opd_sale_line (id, sale_id, drug_id, stock_id, drug_name, batch_number, expiry_date, barcode, schedule, quantity, unit_price, gst_rate, tax_amount, line_total, returned_quantity, created_at)
SELECT sl.line_id, sl.sale_id, sl.drug_id, sl.stock_id, sl.drug_name, sl.batch_no, sl.expiry, sl.barcode, sl.schedule, sl.qty, sl.unit_price, sl.gst_rate, sl.tax_amount, sl.line_total, 0, sl.sale_at
FROM _saleline sl
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.opd_sale_return (id, hospital_id, sale_id, return_number, reason, refund_amount, refund_method, restocked, processed_by, processed_at, notes)
SELECT pg_temp.sq_id('saleret-'||s.seq||'-'||s.sale_n), s.hid, s.sale_id, 'RET-'||s.pfx||'-'||lpad((s.seq*10+s.sale_n)::text,5,'0'),
       'Patient returned unused sealed strips', round(s.total_amount*0.4,2), s.pay_mode, true,
       (SELECT user_id FROM _staff st WHERE st.hcode=s.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), s.sale_at + interval '1 day', 'Return accepted after pharmacist verification'
FROM _sale s WHERE s.seq % 15 = 0 AND s.sale_n = 1
ON CONFLICT (id) DO NOTHING;

UPDATE pharmacy.opd_sale_line l SET returned_quantity = 1
WHERE l.id IN (
  SELECT sl.line_id FROM _saleline sl JOIN _sale s ON s.sale_id=sl.sale_id
  WHERE s.seq % 15 = 0 AND s.sale_n = 1 AND sl.line_n = 1
);

INSERT INTO pharmacy.indent (id, hospital_id, drug_id, drug_name, quantity_requested, quantity_received, status, note, requested_by, received_at, ward, quantity_issued, quantity_returned, issued_by, issued_at, bin_code, stock_id)
SELECT pg_temp.sq_id('indent-'||h.hcode||'-'||w.code||'-'||s.drug_code), h.hid, s.drug_id, s.drug_name, 30, 30, 'RECEIVED', 'Ward replenishment indent',
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), now() - interval '2 days',
       w.name, 30, 0, (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), now() - interval '2 days', s.bin, s.stock_id
FROM _h h
JOIN hospital_config.ward w ON w.hospital_id=h.hid AND w.code IN ('W-GEN','W-SURG','W-ICU')
JOIN _stock s ON s.hid=h.hid AND s.drug_code IN ('CEFT-1G','PANT-40','ENOX-40')
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.ipd_medication_order (id, hospital_id, admission_id, patient_id, drug_id, drug_name, dose, route, frequency, quantity, status, prescribed_by, verified_by, verified_at, dispensed_by, dispensed_at, notes, unit_price, total_price, billed, ward, bin_code, prescription_number, prescriber_name, prescriber_reg_no)
SELECT pg_temp.sq_id('ipdrx-'||i.seq||'-'||m.n), i.hid, i.adm_id, i.pid, s.drug_id, s.drug_name, m.dose, m.route, m.freq, m.qty,
       CASE WHEN i.status='discharged' THEN 'DISPENSED' ELSE 'VERIFIED' END, i.doc_id,
       (SELECT user_id FROM _staff st WHERE st.hcode=i.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), i.admitted_at + interval '20 minutes',
       CASE WHEN i.status='discharged' THEN (SELECT user_id FROM _staff st WHERE st.hcode=i.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1) ELSE NULL END,
       CASE WHEN i.status='discharged' THEN i.admitted_at + interval '40 minutes' ELSE NULL END, 'Inpatient medication order',
       s.price, s.price*m.qty, i.status='discharged', i.ward_name, s.bin, 'IPDRX-'||i.pfx||'-'||lpad(i.seq::text,4,'0')||'-'||m.n, i.doc_name, i.doc_reg
FROM _ipd i
CROSS JOIN (VALUES (1,'CEFT-1G','1 g','IV','BD',6),(2,'PANT-40','40 mg','IV','OD',4)) AS m(n,code,dose,route,freq,qty)
JOIN _stock s ON s.hid=i.hid AND s.drug_code=m.code
ON CONFLICT (id) DO NOTHING;

INSERT INTO pharmacy.iv_admixture (id, hospital_id, patient_id, admission_id, base_fluid, volume_ml, additives, diluent, rate_ml_hr, status, prepared_by, prepared_at, checked_by, checked_at, beyond_use_at, notes)
SELECT pg_temp.sq_id('ivadm-'||i.seq), i.hid, i.pid, i.adm_id, 'Normal Saline 0.9%', 500, 'Inj Potassium Chloride 20 mEq + Inj Pantoprazole 40 mg', 'NS 500 mL', 40,
       CASE WHEN i.status='discharged' THEN 'ADMINISTERED' ELSE 'CHECKED' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=i.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), i.admitted_at + interval '1 hour',
       (SELECT user_id FROM _staff st WHERE st.hcode=i.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), i.admitted_at + interval '1 hour 10 minutes',
       i.admitted_at + interval '25 hours', 'IV admixture prepared in clean room'
FROM _icu i
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.ward_stock_item (id, hospital_id, ward_id, item_code, item_name, category, unit, quantity_on_hand, reorder_level, is_active, notes)
SELECT pg_temp.sq_id('wardstock-'||h.hcode||'-'||w.code||'-'||it.code), h.hid, w.id, it.code, it.name, it.cat, it.unit, 40 + (abs(hashtext(w.code||it.code))%120), 15, true, 'Ward stock item'
FROM _h h
JOIN hospital_config.ward w ON w.hospital_id=h.hid AND w.code IN ('W-GEN','W-SURG','W-ICU','W-MAT','W-PED','W-NICU','W-DIAL','W-ONCO')
CROSS JOIN (VALUES ('WS-GLOVES','Nitrile examination gloves','Consumable','box'),('WS-SYRINGE','Disposable syringe 5 mL','Consumable','piece'),('WS-IVSET','IV infusion set','Consumable','piece')) AS it(code,name,cat,unit)
ON CONFLICT DO NOTHING;

INSERT INTO ipd.ward_stock_issue (id, hospital_id, admission_id, ward_id, item_id, item_name, quantity, issued_by, issued_at, notes)
SELECT pg_temp.sq_id('wardissue-'||i.seq||'-'||x.n), i.hid, i.adm_id, i.ward_id, pg_temp.sq_id('wardstock-'||i.hcode||'-'||i.ward_code||'-'||x.code),
       x.nm, x.qty, (SELECT user_id FROM _staff st WHERE st.hcode=i.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), i.admitted_at + interval '1 hour', 'Issued from ward stock to patient'
FROM _ipd i
CROSS JOIN (VALUES (1,'WS-GLOVES','Nitrile examination gloves',4),(2,'WS-SYRINGE','Disposable syringe 5 mL',6)) AS x(n,code,nm,qty)
WHERE EXISTS (SELECT 1 FROM ipd.ward_stock_item w WHERE w.hospital_id=i.hid AND w.ward_id=i.ward_id AND w.item_code=x.code)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ipd.menu_item (id, hospital_id, diet_type, meal, name, allergens, is_active)
SELECT pg_temp.sq_id('menu-'||h.hcode||'-'||m.dtype||'-'||m.meal||'-'||m.name), h.hid, m.dtype, m.meal, m.name, m.allergen, true
FROM _h h
CROSS JOIN (VALUES
 ('normal','breakfast','Poha with sprouts and tea','None'),
 ('normal','lunch','Chapati, dal, mixed vegetable, rice, curd','Gluten, milk'),
 ('diabetic','lunch','Multigrain roti, dal, bitter gourd sabzi, salad','Gluten'),
 ('renal','lunch','Low potassium rice, bottle gourd sabzi, dal','None'),
 ('soft','dinner','Khichdi with curd and stewed apple','Milk')
) AS m(dtype,meal,name,allergen)
ON CONFLICT DO NOTHING;

INSERT INTO ipd.kitchen_production (id, hospital_id, production_date, meal, diet_type, planned_count, status, started_at, ready_at)
SELECT pg_temp.sq_id('kitchen-'||h.hcode||'-'||d.d||'-'||m.meal||'-'||m.dtype), h.hid, CURRENT_DATE - d.d, m.meal, m.dtype, 18 + d.d*3, 'COMPLETED',
       (CURRENT_DATE - d.d)::timestamptz + interval '6 hours', (CURRENT_DATE - d.d)::timestamptz + interval '7 hours'
FROM _h h CROSS JOIN (VALUES (0),(1)) AS d(d)
CROSS JOIN (VALUES ('breakfast','normal'),('lunch','normal'),('lunch','diabetic'),('dinner','soft')) AS m(meal,dtype)
ON CONFLICT DO NOTHING;

INSERT INTO ipd.tray_delivery (id, hospital_id, diet_order_id, patient_id, production_date, meal, status, prepared_at, delivered_at, delivered_by)
SELECT pg_temp.sq_id('tray-'||diet.id||'-'||d.d||'-'||m.meal), diet.hospital_id, diet.id, diet.patient_id, CURRENT_DATE - d.d, m.meal, 'DELIVERED',
       (CURRENT_DATE - d.d)::timestamptz + interval '7 hours', (CURRENT_DATE - d.d)::timestamptz + interval '7 hours 20 minutes',
       (SELECT user_id FROM _staff st WHERE st.hcode=(SELECT h.hcode FROM _h h WHERE h.hid=diet.hospital_id) AND st.designation LIKE '%Nurse%' LIMIT 1)
FROM ipd.diet_order diet
CROSS JOIN (VALUES (0),(1)) AS d(d)
CROSS JOIN (VALUES ('breakfast'),('lunch')) AS m(meal)
WHERE diet.is_active OR d.d=1
ON CONFLICT DO NOTHING;

-- ---------- OT consumables, implants, OT issues ----------
INSERT INTO supplychain.consumable_stock (id, hospital_id, item_code, item_name, category, batch_number, serial_number, lot_number, catalog_number, manufacturer, expiry_date, quantity_on_hand, unit_price, gst_rate, hsn_code, barcode, location, vendor_id, is_implant, active, notes)
SELECT pg_temp.sq_id('consstock-'||h.hcode||'-'||c.code), h.hid, c.code, c.name, c.cat, 'TX-'||h.pfx||'-'||c.code||'-B01',
       CASE WHEN c.impl THEN 'SN-'||h.pfx||'-'||c.code||'-001' ELSE NULL END, 'LOT-'||h.pfx||'-'||c.code,
       CASE WHEN c.impl THEN 'CAT-'||c.code ELSE NULL END, c.mfr, DATE '2028-12-31', 30 + (abs(hashtext(h.hcode||c.code))%60), c.price, 12, '9018',
       'BC-'||h.pfx||'-'||c.code||'-B01', 'OT Store', (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN c.impl THEN 'VND-ORTHO' ELSE 'VND-SAHYADRI' END), c.impl, true, 'OT consumable / implant stock'
FROM _h h
CROSS JOIN (VALUES
 ('CONS-GLOVES','Sterile surgical gloves 7.5','Consumable',120,false,'Sahyadri Medical Supplies'),
 ('CONS-SUTURE-2','Absorbable suture 2-0','Consumable',450,false,'Sahyadri Medical Supplies'),
 ('CONS-SUTURE-3','Non-absorbable suture 3-0','Consumable',380,false,'Sahyadri Medical Supplies'),
 ('CONS-MESH','Hernia mesh 10x15 cm','Consumable',3200,false,'Sahyadri Medical Supplies'),
 ('CONS-CATH','Central venous catheter triple lumen','Consumable',1450,false,'MedTech India Devices'),
 ('IMPL-KNEE-FEM','Titanium knee femoral component','Implant',48000,true,'OrthoCare Implants India'),
 ('IMPL-KNEE-INS','Tibial insert UHMWPE','Implant',22000,true,'OrthoCare Implants India'),
 ('IMPL-STENT','Drug eluting coronary stent','Implant',32000,true,'MedTech India Devices'),
 ('IMPL-PACEMAKER','Dual chamber pacemaker','Implant',85000,true,'MedTech India Devices')
) AS c(code,name,cat,price,impl,mfr)
ON CONFLICT (id) DO NOTHING;

INSERT INTO supplychain.ot_issue (id, hospital_id, issue_number, surgery_schedule_id, patient_id, admission_id, theatre, issued_by, issued_at, status, notes)
SELECT pg_temp.sq_id('otissue-'||s.seq), s.hid, 'OTI-'||s.pfx||'-'||lpad(s.seq::text,4,'0'), s.surg_id, s.pid, s.adm_id, s.theatre,
       (SELECT user_id FROM _staff st WHERE st.hcode=s.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), s.surg_start - interval '20 minutes', 'ISSUED', 'OT consumables issued for surgery'
FROM _surg s WHERE s.surg_status IN ('completed','in_progress')
ON CONFLICT (id) DO NOTHING;

INSERT INTO supplychain.ot_issue_line (id, issue_id, consumable_id, item_code, item_name, category, batch_number, serial_number, lot_number, catalog_number, manufacturer, expiry_date, quantity, unit_price, gst_rate, hsn_code, is_implant, billed)
SELECT pg_temp.sq_id('otissue-line-'||s.seq||'-'||c.n), pg_temp.sq_id('otissue-'||s.seq), cs.id, cs.item_code, cs.item_name, cs.category,
       cs.batch_number, cs.serial_number, cs.lot_number, cs.catalog_number, cs.manufacturer, cs.expiry_date, c.qty, cs.unit_price, cs.gst_rate, cs.hsn_code, cs.is_implant, true
FROM _surg s
CROSS JOIN LATERAL (VALUES (1,'CONS-GLOVES',2,false),(2,'CONS-SUTURE-2',2,false),(3,CASE WHEN s.proc_code IN ('TKR','ORIF-FEMUR') THEN 'IMPL-KNEE-FEM' WHEN s.proc_code IN ('PTCA','CABG') THEN 'IMPL-STENT' ELSE 'CONS-MESH' END,1,true)) AS c(n,code,qty,impl)
JOIN supplychain.consumable_stock cs ON cs.hospital_id=s.hid AND cs.item_code=c.code
WHERE s.surg_status IN ('completed','in_progress') AND c.n <= 2 + (CASE WHEN s.proc_code IN ('TKR','ORIF-FEMUR','PTCA','CABG') THEN 1 ELSE 0 END)
ON CONFLICT (id) DO NOTHING;

INSERT INTO supplychain.implant_trace (id, hospital_id, consumable_id, issue_line_id, surgery_schedule_id, patient_id, implant_name, item_code, serial_number, lot_number, catalog_number, manufacturer, expiry_date, quantity, implanted_by, implanted_at, billing_status, notes)
SELECT pg_temp.sq_id('impltrace-'||s.seq||'-'||c.n), s.hid, cs.id, pg_temp.sq_id('otissue-line-'||s.seq||'-'||c.n), s.surg_id, s.pid,
       cs.item_name, cs.item_code, cs.serial_number, cs.lot_number, cs.catalog_number, cs.manufacturer, cs.expiry_date, 1, s.doc_id, s.surg_start + interval '45 minutes',
       'BILLED', 'Implant traceability record linked to surgery and patient'
FROM _surg s
CROSS JOIN LATERAL (VALUES (1,CASE WHEN s.proc_code IN ('TKR','ORIF-FEMUR') THEN 'IMPL-KNEE-FEM' WHEN s.proc_code IN ('PTCA','CABG') THEN 'IMPL-STENT' ELSE NULL END)) AS c(n,code)
JOIN supplychain.consumable_stock cs ON cs.hospital_id=s.hid AND cs.item_code=c.code
WHERE s.proc_code IN ('TKR','ORIF-FEMUR','PTCA','CABG') AND s.surg_status='completed'
ON CONFLICT (id) DO NOTHING;

-- ---------- Procurement: PR, PO, GRN, vendor invoices, tenders, contracts, scorecards, ITC ----------
INSERT INTO ops.purchase_requisition (id, hospital_id, number, department, status, notes, requested_by)
SELECT pg_temp.sq_id('pr-'||h.hcode||'-'||n.n), h.hid, 'PR-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'),
       CASE WHEN n.n=1 THEN 'Pharmacy' ELSE 'Surgical Store' END, CASE WHEN n.n=1 THEN 'APPROVED' ELSE 'COMPLETED' END,
       CASE WHEN n.n=1 THEN 'Monthly pharmacy replenishment' ELSE 'OT consumables replenishment' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1)
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.requisition_line (id, requisition_id, item_code, item_name, quantity, unit_price_qar, drug_id)
SELECT pg_temp.sq_id('prline-'||h.hcode||'-'||n.n||'-'||l.n), pg_temp.sq_id('pr-'||h.hcode||'-'||n.n),
       d.code, d.name, CASE n.n WHEN 1 THEN 500 ELSE 100 END,
       CASE d.code WHEN 'PARA-500' THEN 2.5 WHEN 'AMOX-500' THEN 8.0 WHEN 'MET-500' THEN 2.8 WHEN 'PANT-40' THEN 6.0 WHEN 'CEFT-1G' THEN 65 ELSE 320 END, d.id
FROM _h h
CROSS JOIN (VALUES (1),(2)) AS n(n)
CROSS JOIN (VALUES (1),(2),(3)) AS l(n)
JOIN LATERAL (
  SELECT * FROM master_data.drug d2
  WHERE d2.code = (ARRAY['PARA-500','AMOX-500','MET-500','PANT-40','CEFT-1G','ENOX-40'])[1 + ((n.n*3 + l.n - 1) % 6)]
  LIMIT 1
) d ON true
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.purchase_order (id, hospital_id, requisition_id, vendor_id, number, status, total_qar, issued_at)
SELECT pg_temp.sq_id('po-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('pr-'||h.hcode||'-'||n.n),
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN n.n=1 THEN 'VND-DECCAN' ELSE 'VND-SAHYADRI' END),
       'PO-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'), CASE WHEN n.n=1 THEN 'RECEIVED' ELSE 'ISSUED' END,
       CASE WHEN n.n=1 THEN 28500 ELSE 64000 END, now() - ((n.n*10) || ' days')::interval
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.goods_receipt (id, hospital_id, po_id, number, received_by, notes)
SELECT pg_temp.sq_id('grn-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('po-'||h.hcode||'-'||n.n), 'GRN-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), 'Goods received and verified against PO'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.goods_receipt_line (id, grn_id, item_code, quantity, drug_id, batch_number, expiry_date, unit_price)
SELECT pg_temp.sq_id('grnline-'||h.hcode||'-'||n.n||'-'||l.n), pg_temp.sq_id('grn-'||h.hcode||'-'||n.n), d.code,
       100 + l.n*50, d.id, 'TX-'||h.pfx||'-'||d.code||'-B01', DATE '2028-06-30',
       CASE d.code WHEN 'PARA-500' THEN 2.5 WHEN 'AMOX-500' THEN 8.0 WHEN 'MET-500' THEN 2.8 WHEN 'PANT-40' THEN 6.0 ELSE 12.0 END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2),(3)) AS l(n)
JOIN LATERAL (
  SELECT * FROM master_data.drug d2 WHERE d2.code = (ARRAY['PARA-500','AMOX-500','MET-500','PANT-40','CEFT-1G','ENOX-40'])[1 + ((n.n*3 + l.n - 1) % 6)] LIMIT 1
) d ON true
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.vendor_invoice (id, hospital_id, vendor_id, po_id, grn_id, invoice_number, invoice_date, subtotal, tax_amount, total_amount, matched_amount, match_status, paid_amount, notes, supplier_gstin, place_of_supply, invoice_type, cgst_amount, sgst_amount, igst_amount, cess_amount, tds_amount, reverse_charge, itc_eligible, itc_claimed, itc_claim_period, irn, eway_bill_no, due_date, credit_days, gst_match_status)
SELECT pg_temp.sq_id('vinv-'||h.hcode||'-'||n.n), h.hid,
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN n.n=1 THEN 'VND-DECCAN' ELSE 'VND-SAHYADRI' END),
       pg_temp.sq_id('po-'||h.hcode||'-'||n.n), pg_temp.sq_id('grn-'||h.hcode||'-'||n.n),
       'VINV-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'), CURRENT_DATE - 10*n.n,
       CASE WHEN n.n=1 THEN 24000 ELSE 54000 END, CASE WHEN n.n=1 THEN 3000 ELSE 6750 END,
       CASE WHEN n.n=1 THEN 27000 ELSE 60750 END, CASE WHEN n.n=1 THEN 27000 ELSE 60750 END, 'MATCHED',
       CASE WHEN n.n=1 THEN 27000 ELSE 0 END, 'Three-way matched vendor invoice',
       CASE WHEN n.n=1 THEN '27AABCD5678B1Z2' ELSE '27AAACS1234A1Z5' END, '27-Maharashtra', 'TAX_INVOICE',
       CASE WHEN n.n=1 THEN 1500 ELSE 3375 END, CASE WHEN n.n=1 THEN 1500 ELSE 3375 END, 0, 0, 0, false, true, true,
       to_char(CURRENT_DATE, 'YYYY-MM'), 'IRN-'||upper(substr(md5(h.hcode||n.n),1,16)), 'EWB-'||lpad((n.n*137)::text,9,'0'),
       CURRENT_DATE - 10*n.n + 30, 30, 'MATCHED'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

INSERT INTO ops.vendor_invoice_line (id, invoice_id, item_code, item_name, hsn_code, quantity, unit_price, taxable_value, gst_rate, cgst_amount, sgst_amount, igst_amount, cess_amount, line_total, matched_quantity, rate_variance)
SELECT pg_temp.sq_id('vinvline-'||h.hcode||'-'||n.n||'-'||l.n), pg_temp.sq_id('vinv-'||h.hcode||'-'||n.n),
       CASE l.n WHEN 1 THEN 'PARA-500' WHEN 2 THEN 'AMOX-500' ELSE 'PANT-40' END,
       CASE l.n WHEN 1 THEN 'Paracetamol 500 mg' WHEN 2 THEN 'Amoxicillin 500 mg' ELSE 'Pantoprazole 40 mg' END,
       '3004', 100, CASE l.n WHEN 1 THEN 2.5 WHEN 2 THEN 8.0 ELSE 6.0 END,
       100 * CASE l.n WHEN 1 THEN 2.5 WHEN 2 THEN 8.0 ELSE 6.0 END, 5,
       100 * CASE l.n WHEN 1 THEN 2.5 WHEN 2 THEN 8.0 ELSE 6.0 END * 0.025,
       100 * CASE l.n WHEN 1 THEN 2.5 WHEN 2 THEN 8.0 ELSE 6.0 END * 0.025, 0, 0,
       100 * CASE l.n WHEN 1 THEN 2.5 WHEN 2 THEN 8.0 ELSE 6.0 END * 1.05, 100, 0
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2),(3)) AS l(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.vendor_payment (id, hospital_id, vendor_id, po_id, amount_qar, method, reference, paid_at, notes)
SELECT pg_temp.sq_id('vpay-'||h.hcode||'-'||n.n), h.hid,
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN n.n=1 THEN 'VND-DECCAN' ELSE 'VND-SAHYADRI' END),
       pg_temp.sq_id('po-'||h.hcode||'-'||n.n), CASE WHEN n.n=1 THEN 27000 ELSE 30000 END, 'NEFT',
       'UTR-'||upper(substr(md5(h.hcode||'pay'||n.n),1,12)), now() - ((n.n*5) || ' days')::interval, 'Vendor payment against invoice'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.tender (id, hospital_id, tender_number, title, description, category, estimated_value, publish_date, submission_deadline, status, awarded_vendor_id, awarded_amount, award_notes, awarded_at)
SELECT pg_temp.sq_id('tender-'||h.hcode||'-'||n.n), h.hid, 'TND-'||h.pfx||'-2026-'||lpad(n.n::text,2,'0'),
       CASE WHEN n.n=1 THEN 'Annual consumables rate contract tender' ELSE 'Orthopaedic implants supply tender' END,
       'Competitive e-tender for annual supply contract', CASE WHEN n.n=1 THEN 'consumables' ELSE 'implants' END,
       CASE WHEN n.n=1 THEN 1800000 ELSE 4200000 END, CURRENT_DATE - 40, CURRENT_DATE + 5,
       CASE WHEN n.n=1 THEN 'AWARDED' ELSE 'EVALUATION' END,
       CASE WHEN n.n=1 THEN (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code='VND-SAHYADRI') ELSE NULL END,
       CASE WHEN n.n=1 THEN 1720000 ELSE NULL END, 'Technical and commercial evaluation completed', CASE WHEN n.n=1 THEN now() - interval '8 days' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.tender_item (id, hospital_id, tender_id, item_code, item_name, quantity, unit, estimated_rate)
SELECT pg_temp.sq_id('tenderitem-'||h.hcode||'-'||n.n||'-'||l.n), h.hid, pg_temp.sq_id('tender-'||h.hcode||'-'||n.n),
       CASE l.n WHEN 1 THEN 'CONS-GLOVES' WHEN 2 THEN 'CONS-SUTURE-2' ELSE 'IMPL-KNEE-FEM' END,
       CASE l.n WHEN 1 THEN 'Sterile surgical gloves' WHEN 2 THEN 'Absorbable suture 2-0' ELSE 'Titanium knee femoral component' END,
       CASE l.n WHEN 1 THEN 5000 WHEN 2 THEN 3000 ELSE 150 END, CASE l.n WHEN 3 THEN 'piece' ELSE 'box' END,
       CASE l.n WHEN 1 THEN 110 WHEN 2 THEN 420 ELSE 46000 END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2),(3)) AS l(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.tender_bid (id, hospital_id, tender_id, vendor_id, bid_amount, technical_score, commercial_score, status, notes, submitted_at)
SELECT pg_temp.sq_id('tenderbid-'||h.hcode||'-'||n.n||'-'||v.n), h.hid, pg_temp.sq_id('tender-'||h.hcode||'-'||n.n),
       (SELECT vendor_id FROM _vendor vv WHERE vv.hcode=h.hcode AND vv.code=CASE v.n WHEN 1 THEN 'VND-SAHYADRI' ELSE 'VND-DECCAN' END),
       CASE WHEN v.n=1 THEN 1720000 ELSE 1810000 END, 82 + v.n, 76 + v.n*2,
       'QUALIFIED', 'Bid submitted through e-procurement portal', now() - interval '20 days'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2)) AS v(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.rate_contract (id, hospital_id, vendor_id, contract_ref, item_code, item_name, rate, unit, min_quantity, valid_from, valid_to, status, notes)
SELECT pg_temp.sq_id('ratecontract-'||h.hcode||'-'||l.n), h.hid,
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN l.n=1 THEN 'VND-DECCAN' WHEN l.n=2 THEN 'VND-SAHYADRI' ELSE 'VND-ORTHO' END),
       'RC-'||h.pfx||'-2026-'||lpad(l.n::text,2,'0'),
       CASE l.n WHEN 1 THEN 'PARA-500' WHEN 2 THEN 'CONS-GLOVES' ELSE 'IMPL-KNEE-FEM' END,
       CASE l.n WHEN 1 THEN 'Paracetamol 500 mg' WHEN 2 THEN 'Sterile surgical gloves' ELSE 'Titanium knee femoral component' END,
       CASE l.n WHEN 1 THEN 2.3 WHEN 2 THEN 105 ELSE 45500 END, CASE l.n WHEN 3 THEN 'piece' ELSE 'unit' END,
       CASE l.n WHEN 1 THEN 1000 WHEN 2 THEN 200 ELSE 20 END, DATE '2026-04-01', DATE '2027-03-31', 'ACTIVE', 'Annual rate contract'
FROM _h h CROSS JOIN (VALUES (1),(2),(3)) AS l(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.vendor_scorecard (id, hospital_id, vendor_id, period_start, period_end, quality_score, delivery_score, price_score, service_score, overall_score, orders_count, on_time_count, defect_count, notes, scored_by)
SELECT pg_temp.sq_id('vscore-'||v.hcode||'-'||v.code), v.hid, v.vendor_id, CURRENT_DATE - 90, CURRENT_DATE - 1,
       86 + (abs(hashtext(v.code))%10), 82 + (abs(hashtext(v.code||'d'))%12), 78 + (abs(hashtext(v.code||'p'))%15), 84 + (abs(hashtext(v.code||'s'))%10),
       83 + (abs(hashtext(v.code||'o'))%10), 12, 11, 1, 'Quarterly vendor performance scorecard',
       (SELECT user_id FROM _staff st WHERE st.hcode=v.hcode AND st.designation LIKE '%Finance%' LIMIT 1)
FROM _vendor v
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.vendor_sla (id, hospital_id, vendor_id, contract_ref, response_hours, resolution_hours, uptime_target_pct, penalty_pct, starts_on, ends_on, status, notes)
SELECT pg_temp.sq_id('vsla-'||v.hcode||'-'||v.code), v.hid, v.vendor_id, 'SLA-'||v.hcode||'-'||v.code, 4, 24, 98.5, 2, DATE '2026-04-01', DATE '2027-03-31', 'ACTIVE', 'Vendor service level agreement'
FROM _vendor v WHERE v.code IN ('VND-DECCAN','VND-MEDTECH','VND-ORTHO')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.vendor_portal_access (id, hospital_id, vendor_id, portal_token, contact_email, active, expires_at, last_login_at, notes)
SELECT pg_temp.sq_id('vportal-'||v.hcode||'-'||v.code), v.hid, v.vendor_id, 'VPT-'||v.hcode||'-'||substr(md5(v.hcode||v.code),1,24),
       lower(v.code)||'.portal@vendor.in', true, now() + interval '180 days', now() - interval '1 day', 'Vendor portal access for PO/GRN/invoice submission'
FROM _vendor v WHERE v.code='VND-DECCAN'
ON CONFLICT DO NOTHING;

INSERT INTO ops.vendor_portal_submission (id, hospital_id, vendor_id, access_id, submission_type, reference_id, reference_number, payload, status, submitted_at, notes)
SELECT pg_temp.sq_id('vpsub-'||h.hcode||'-'||n.n), h.hid,
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code='VND-DECCAN'),
       (SELECT id FROM ops.vendor_portal_access a WHERE a.hospital_id=h.hid LIMIT 1),
       CASE WHEN n.n=1 THEN 'INVOICE' ELSE 'GRN_ACK' END, pg_temp.sq_id('vinv-'||h.hcode||'-1'),
       'VINV-'||h.pfx||'-2026-001', '{"amount":27000,"gstin":"27AABCD5678B1Z2"}', 'SUBMITTED', now() - interval '5 days', 'Vendor submitted invoice through portal'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.gst_itc_entry (id, hospital_id, vendor_invoice_id, vendor_id, supplier_gstin, invoice_number, invoice_date, taxable_value, cgst_amount, sgst_amount, igst_amount, cess_amount, total_itc, eligible, claimed, claim_period, status, notes)
SELECT pg_temp.sq_id('itc-'||h.hcode||'-'||n.n), h.hid, pg_temp.sq_id('vinv-'||h.hcode||'-'||n.n),
       (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code=CASE WHEN n.n=1 THEN 'VND-DECCAN' ELSE 'VND-SAHYADRI' END),
       CASE WHEN n.n=1 THEN '27AABCD5678B1Z2' ELSE '27AAACS1234A1Z5' END,
       'VINV-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'), CURRENT_DATE - 10*n.n,
       CASE WHEN n.n=1 THEN 24000 ELSE 54000 END, CASE WHEN n.n=1 THEN 1500 ELSE 3375 END, CASE WHEN n.n=1 THEN 1500 ELSE 3375 END, 0, 0,
       CASE WHEN n.n=1 THEN 3000 ELSE 6750 END, true, n.n=1, to_char(CURRENT_DATE, 'YYYY-MM'), CASE WHEN n.n=1 THEN 'CLAIMED' ELSE 'ELIGIBLE' END, 'GST input tax credit entry'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT DO NOTHING;

-- ---------- Stores, stock transfers, assets, CSSD, safety ----------
INSERT INTO ops.stock_item (id, hospital_id, item_code, item_name, quantity_on_hand, reorder_level)
SELECT pg_temp.sq_id('stockitem-'||h.hcode||'-'||s.code), h.hid, s.code, s.name, 80 + (abs(hashtext(h.hcode||s.code))%200), 30
FROM _h h
CROSS JOIN (VALUES ('ST-GLOVES','Nitrile gloves box'),('ST-SYRINGE','Syringe 5 mL'),('ST-IVSET','IV infusion set'),('ST-DRAPE','Sterile drape'),('ST-CATH','Foley catheter')) AS s(code,name)
ON CONFLICT DO NOTHING;

INSERT INTO ops.bin_stock (id, hospital_id, location, item_code, item_name, batch_number, expiry_date, quantity_on_hand, unit_price)
SELECT pg_temp.sq_id('binstock-'||h.hcode||'-'||s.code), h.hid, 'Central Store', s.code, s.name, 'TX-'||h.pfx||'-'||s.code||'-B01', DATE '2028-06-30',
       50 + (abs(hashtext(h.hcode||s.code))%100), s.price
FROM _h h
CROSS JOIN (VALUES ('ST-GLOVES','Nitrile gloves box',180),('ST-SYRINGE','Syringe 5 mL',4),('ST-IVSET','IV infusion set',28),('ST-DRAPE','Sterile drape',65),('ST-CATH','Foley catheter',140)) AS s(code,name,price)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.stock_transfer (id, hospital_id, transfer_number, from_location, to_location, requested_by, status, notes, shipped_at, received_at, bin_rebalanced)
SELECT pg_temp.sq_id('transfer-'||h.hcode||'-'||n.n), h.hid, 'ST-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'), 'Central Store',
       CASE WHEN n.n=1 THEN 'Pharmacy Store' ELSE 'OT Store' END,
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Pharmacist%' LIMIT 1), 'RECEIVED', 'Inter-store stock transfer',
       now() - ((n.n*3) || ' days')::interval, now() - ((n.n*3) || ' days')::interval + interval '2 hours', true
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.stock_transfer_line (id, transfer_id, item_code, item_name, quantity, batch_number, expiry_date, notes)
SELECT pg_temp.sq_id('transferline-'||h.hcode||'-'||n.n||'-'||l.n), pg_temp.sq_id('transfer-'||h.hcode||'-'||n.n),
       CASE l.n WHEN 1 THEN 'ST-GLOVES' ELSE 'ST-IVSET' END, CASE l.n WHEN 1 THEN 'Nitrile gloves box' ELSE 'IV infusion set' END,
       20, 'TX-'||h.pfx||'-'||CASE l.n WHEN 1 THEN 'ST-GLOVES' ELSE 'ST-IVSET' END||'-B01', DATE '2028-06-30', 'Transferred in good condition'
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n) CROSS JOIN (VALUES (1),(2)) AS l(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.stock_tag (id, hospital_id, item_code, item_name, tag_type, tag_value, batch_number, expiry_date, location, status, last_scanned_at, notes)
SELECT pg_temp.sq_id('stocktag-'||h.hcode||'-'||t.n), h.hid, t.code, t.name, t.tag, 'TAG-'||h.pfx||'-'||lpad(t.n::text,4,'0'),
       'TX-'||h.pfx||'-'||t.code||'-B01', DATE '2028-06-30', 'Central Store', 'ACTIVE', now() - interval '2 hours', 'RFID/barcode stock tag'
FROM _h h
CROSS JOIN (VALUES (1,'IMPL-KNEE-FEM','Titanium knee femoral component','RFID'),(2,'IMPL-STENT','Drug eluting coronary stent','RFID'),(3,'CONS-MESH','Hernia mesh 10x15 cm','BARCODE')) AS t(n,code,name,tag)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.asset (id, hospital_id, code, name, category, location, status, next_pm_on)
SELECT pg_temp.sq_id('asset-'||h.hcode||'-'||a.code), h.hid, a.code, a.name, a.cat, a.loc,
       CASE WHEN a.code='AST-ICU-01' AND h.hcode='DEMO' THEN 'under_maintenance' ELSE 'operational' END, CURRENT_DATE + 20 + a.n*5
FROM _h h
CROSS JOIN (VALUES (1,'AST-OT-01','OT Table 1','surgical','OT-1'),(2,'AST-ICU-01','ICU Ventilator 1','critical-care','ICU'),(3,'AST-RAD-01','CT Scanner','imaging','Radiology'),(4,'AST-PHARM-01','Vaccine Refrigerator','cold-chain','Pharmacy'),(5,'AST-GEN-01','Diesel Generator 500 kVA','power','Basement')) AS a(n,code,name,cat,loc)
ON CONFLICT DO NOTHING;

INSERT INTO ops.asset_pm_schedule (id, hospital_id, asset_id, schedule_type, frequency_days, last_done_on, next_due_on, vendor_id, active, notes)
SELECT pg_temp.sq_id('pmsched-'||h.hcode||'-'||a.n), h.hid, pg_temp.sq_id('asset-'||h.hcode||'-'||a.code), 'preventive', 90,
       CURRENT_DATE - 70, CURRENT_DATE + 20, (SELECT vendor_id FROM _vendor v WHERE v.hcode=h.hcode AND v.code='VND-MEDTECH'), true, 'Preventive maintenance schedule'
FROM _h h
CROSS JOIN (VALUES (1,'AST-OT-01'),(2,'AST-ICU-01'),(3,'AST-RAD-01'),(4,'AST-PHARM-01'),(5,'AST-GEN-01')) AS a(n,code)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.work_order (id, hospital_id, asset_id, number, type, status, description, downtime_minutes, completed_at)
SELECT pg_temp.sq_id('wo-'||h.hcode||'-'||n.n), h.hid,
       pg_temp.sq_id('asset-'||h.hcode||'-'||CASE WHEN n.n=1 THEN 'AST-ICU-01' ELSE 'AST-GEN-01' END),
       'WO-'||h.pfx||'-2026-'||lpad(n.n::text,3,'0'), CASE WHEN n.n=1 THEN 'preventive' ELSE 'corrective' END,
       CASE WHEN n.n=1 THEN 'COMPLETED' ELSE 'OPEN' END,
       CASE WHEN n.n=1 THEN 'Quarterly ventilator calibration and filter change' ELSE 'Generator battery bank replacement' END,
       CASE WHEN n.n=1 THEN 40 ELSE 0 END, CASE WHEN n.n=1 THEN now() - interval '10 days' ELSE NULL END
FROM _h h CROSS JOIN (VALUES (1),(2)) AS n(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.asset_downtime (id, hospital_id, asset_id, work_order_id, reason, started_at, ended_at, downtime_minutes, impact, notes, recorded_by)
SELECT pg_temp.sq_id('downtimeasset-'||h.hcode), h.hid, pg_temp.sq_id('asset-'||h.hcode||'-AST-ICU-01'),
       pg_temp.sq_id('wo-'||h.hcode||'-1'), 'Preventive maintenance calibration', now() - interval '10 days', now() - interval '10 days' + interval '40 minutes',
       40, 'low', 'Planned downtime; backup ventilator available', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1)
FROM _h h
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.cssd_tray (id, hospital_id, code, name, status)
SELECT pg_temp.sq_id('tray-'||h.hcode||'-'||t.code), h.hid, t.code, t.name, 'available'
FROM _h h CROSS JOIN (VALUES ('CSSD-TRAY-01','Major Laparotomy Set'),('CSSD-TRAY-02','Orthopaedic TKR Set'),('CSSD-TRAY-03','Obstetric Delivery Set')) AS t(code,name)
ON CONFLICT DO NOTHING;

INSERT INTO ops.cssd_cycle (id, hospital_id, tray_id, cycle_number, status, result, operator, completed_at)
SELECT pg_temp.sq_id('cssdcycle-'||h.hcode||'-'||t.n||'-'||c.n), h.hid, pg_temp.sq_id('tray-'||h.hcode||'-'||t.code),
       c.n, 'COMPLETED', 'PASS', 'CSSD Technician', now() - ((t.n + c.n) || ' days')::interval
FROM _h h
CROSS JOIN (VALUES (1,'CSSD-TRAY-01'),(2,'CSSD-TRAY-02'),(3,'CSSD-TRAY-03')) AS t(n,code)
CROSS JOIN (VALUES (1),(2)) AS c(n)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.cssd_issue (id, hospital_id, tray_id, surgery_schedule_id, issued_by, returned_at)
SELECT pg_temp.sq_id('cssdissue-'||h.hcode||'-'||t.n), h.hid, pg_temp.sq_id('tray-'||h.hcode||'-'||t.code),
       (SELECT surg_id FROM _surg s WHERE s.hid=h.hid ORDER BY s.seq OFFSET (t.n-1) LIMIT 1),
       (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode AND st.designation LIKE '%Nurse%' LIMIT 1), now() - interval '2 days'
FROM _h h
CROSS JOIN (VALUES (1,'CSSD-TRAY-01'),(2,'CSSD-TRAY-02'),(3,'CSSD-TRAY-03')) AS t(n,code)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ops.safety_check (id, hospital_id, check_type, location, checklist_item, frequency, due_on, performed_on, status, result_notes, performed_by, certificate_ref)
SELECT pg_temp.sq_id('safety-'||h.hcode||'-'||s.n), h.hid, s.ctype, s.loc, s.item, 'monthly', CURRENT_DATE + 15, CURRENT_DATE - 15,
       'PASS', 'Check completed with no deficiency', (SELECT user_id FROM _staff st WHERE st.hcode=h.hcode LIMIT 1), 'CERT-'||h.pfx||'-'||s.n
FROM _h h
CROSS JOIN (VALUES
 (1,'fire_extinguisher','Ground Floor Lobby','Fire extinguisher pressure and seal check'),
 (2,'oxygen_manifold','ICU','Oxygen manifold pressure and alarm test'),
 (3,'lift','Main Building','Lift emergency alarm and ARD test'),
 (4,'electrical','Basement','DG set weekly load test')
) AS s(n,ctype,loc,item)
ON CONFLICT (id) DO NOTHING;
