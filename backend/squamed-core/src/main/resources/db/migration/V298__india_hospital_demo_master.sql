-- V298: Indian multispecialty hospital demo master data (hospital-scoped).
-- Seeds DEMO / DEMO-KOCHI / DEMO-DELHI (and every other existing hospital) with Indian branding,
-- departments, wards/rooms/beds, tariffs, payers, price lists, rate cards, scheme packages/rules,
-- HR organogram/consultants/rosters/payroll/biometrics, vendors/pharmacy/consumables/assets.
-- Idempotent: natural-key lookups / ON CONFLICT DO NOTHING throughout.

INSERT INTO hospital_config.hospital (id, name, code, legal_name, country, region, city, address_line1, address_line2, postal_code, phone, email, license_number, timezone, currency, status, benchmarks_opt_in, created_at, updated_at, version)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'Squamed Pune Multispecialty Hospital', 'DEMO', 'Squamed Healthcare Private Limited', 'India', 'Maharashtra', 'Pune', 'Survey No. 12, Baner Road, Baner', 'Near Balewadi High Street', '411045', '+91 20 6720 4500', 'care.pune@squamed.in', 'NABH-2024-0451 / MMCHS Reg 2019-1187', 'Asia/Kolkata', 'INR', 'active', TRUE, NOW(), NOW(), 0),
    ('d0000000-0000-4000-8000-000000000002', 'Squamed Kochi Multispecialty Centre', 'DEMO-KOCHI', 'Squamed Healthcare Private Limited', 'India', 'Kerala', 'Kochi', 'NH 66, Kadavanthra Junction', 'Kadavanthra', '682020', '+91 484 280 1100', 'care.kochi@squamed.in', 'NABH-2023-0782 / KMC Reg 2015-4421', 'Asia/Kolkata', 'INR', 'active', TRUE, NOW(), NOW(), 0),
    ('d0000000-0000-4000-8000-000000000003', 'Squamed Delhi Clinic', 'DEMO-DELHI', 'Squamed Healthcare Private Limited', 'India', 'Delhi', 'New Delhi', 'C-12, Ring Road, Defence Colony', 'Defence Colony', '110024', '+91 11 4100 2200', 'care.delhi@squamed.in', 'NABH-2023-0319 / DMC Reg 2016-2207', 'Asia/Kolkata', 'INR', 'active', TRUE, NOW(), NOW(), 0)
ON CONFLICT (code) DO NOTHING;

UPDATE hospital_config.hospital
SET timezone = 'Asia/Kolkata', currency = 'INR', country = 'India', updated_at = NOW()
WHERE code IN ('DEMO', 'DEMO-KOCHI', 'DEMO-DELHI', 'SQUAMED-MAIN')
  AND (timezone <> 'Asia/Kolkata' OR currency <> 'INR' OR country <> 'India');

INSERT INTO grp.hospital_group (id, code, name, status)
VALUES ('d0000000-0000-4000-8000-000000000010', 'SHG', 'Squamed Health Group', 'active')
ON CONFLICT (code) DO NOTHING;

UPDATE hospital_config.hospital h
SET group_id = g.id, updated_at = NOW()
FROM grp.hospital_group g
WHERE g.code = 'SHG' AND h.group_id IS NULL
  AND h.code IN ('DEMO', 'DEMO-KOCHI', 'DEMO-DELHI', 'SQUAMED-MAIN');

-- 1. Hospital configuration documents (IST working hours, Indian holidays, shifts, scheduling policy)
INSERT INTO hospital_config.config_document (hospital_id, type, doc_version, content, status)
SELECT h.id, v.type, 1, v.content::jsonb, 'active'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('working-hours', '{"timezone":"Asia/Kolkata","days":[{"day":"mon","open":"08:00","close":"20:00"},{"day":"tue","open":"08:00","close":"20:00"},{"day":"wed","open":"08:00","close":"20:00"},{"day":"thu","open":"08:00","close":"20:00"},{"day":"fri","open":"08:00","close":"20:00"},{"day":"sat","open":"08:00","close":"18:00"},{"day":"sun","open":"09:00","close":"13:00","closed":true}]}'),
    ('holidays', '{"year":2026,"holidays":[{"date":"2026-01-26","name":"Republic Day"},{"date":"2026-03-04","name":"Holi"},{"date":"2026-03-21","name":"Eid-ul-Fitr"},{"date":"2026-04-03","name":"Good Friday"},{"date":"2026-08-15","name":"Independence Day"},{"date":"2026-09-14","name":"Ganesh Chaturthi"},{"date":"2026-10-02","name":"Gandhi Jayanti"},{"date":"2026-10-20","name":"Dussehra"},{"date":"2026-11-08","name":"Diwali"},{"date":"2026-11-24","name":"Guru Nanak Jayanti"},{"date":"2026-12-25","name":"Christmas"}]}'),
    ('shifts', '{"shifts":[{"name":"Morning","start":"08:00","end":"16:00"},{"name":"Evening","start":"16:00","end":"00:00","crossesMidnight":true},{"name":"Night","start":"00:00","end":"08:00"}]}'),
    ('scheduling', '{"overbookFactor":1.1,"noShowWindowDays":30,"noShowLimit":3}')
) AS v(type, content)
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.config_document d WHERE d.hospital_id = h.id AND d.type = v.type);

-- 1a. Main campus and hospital block
INSERT INTO hospital_config.campus (hospital_id, name, code, address_line1, city, timezone)
SELECT h.id, h.name || ' - Main Campus', 'MAIN', h.address_line1, h.city, 'Asia/Kolkata'
FROM hospital_config.hospital h
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.campus c WHERE c.hospital_id = h.id AND c.code = 'MAIN');

INSERT INTO hospital_config.building (hospital_id, campus_id, name, code, floors)
SELECT h.id, c.id, 'Main Hospital Block', 'MAIN-BLOCK', 6
FROM hospital_config.hospital h
JOIN hospital_config.campus c ON c.hospital_id = h.id AND c.code = 'MAIN'
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.building bl WHERE bl.hospital_id = h.id AND bl.code = 'MAIN-BLOCK');

-- 2. Departments and specialties (28 clinical and support departments per hospital)
INSERT INTO hospital_config.department (hospital_id, name, code, type, status, description)
SELECT h.id, v.name, v.code, v.type, 'active', v.description
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('IM', 'General Medicine', 'outpatient', 'Internal medicine outpatient and inpatient services'),
    ('SURG', 'General Surgery', 'surgical', 'General and laparoscopic surgery'),
    ('OBG', 'Obstetrics & Gynaecology', 'obstetrics', 'Antenatal, delivery and gynaecology care'),
    ('EMER', 'Emergency', 'emergency', '24x7 emergency and trauma care'),
    ('CARD', 'Cardiology', 'cardiology', 'Interventional and non-invasive cardiology'),
    ('NEURO', 'Neurology', 'neurology', 'Stroke, epilepsy and neurology clinic'),
    ('ORTHO', 'Orthopaedics', 'orthopaedics', 'Trauma, joint replacement and sports injury'),
    ('ONCO', 'Oncology', 'oncology', 'Medical oncology and day-care chemotherapy'),
    ('NEPH', 'Nephrology & Dialysis', 'nephrology', 'Nephrology clinic and haemodialysis unit'),
    ('PAED', 'Paediatrics & NICU', 'paediatrics', 'Paediatric ward, OPD and NICU'),
    ('ICU', 'Critical Care & ICU', 'critical-care', 'Intensive care, ventilated and step-down beds'),
    ('ANES', 'Anaesthesiology', 'anaesthesiology', 'Operation theatre anaesthesia and pain service'),
    ('RAD', 'Radiology', 'radiology', 'X-ray, ultrasound, CT and MRI'),
    ('PATH', 'Pathology', 'pathology', 'Laboratory medicine and histopathology'),
    ('ENT', 'ENT', 'ent', 'Ear, nose and throat clinic'),
    ('OPHTH', 'Ophthalmology', 'ophthalmology', 'Eye clinic and cataract surgery'),
    ('DERM', 'Dermatology', 'dermatology', 'Skin, hair and nail clinic'),
    ('PSYCH', 'Psychiatry', 'psychiatry', 'Mental health outpatient services'),
    ('PHYSIO', 'Physiotherapy', 'physiotherapy', 'Rehabilitation and physiotherapy'),
    ('DENTAL', 'Dental', 'dental', 'Dental surgery and conservative dentistry'),
    ('URO', 'Urology', 'urology', 'Urology clinic, endourology and stone surgery'),
    ('PULMO', 'Pulmonology', 'pulmonology', 'Respiratory medicine, chest clinic and bronchoscopy'),
    ('GASTRO', 'Gastroenterology', 'gastroenterology', 'Digestive diseases, endoscopy and hepatology'),
    ('ENDO', 'Endocrinology', 'endocrinology', 'Diabetes, thyroid and metabolic disorders'),
    ('RHEUM', 'Rheumatology', 'rheumatology', 'Autoimmune and joint disease clinic'),
    ('PLASTIC', 'Plastic & Reconstructive Surgery', 'plastic-surgery', 'Reconstructive, burns and cosmetic surgery'),
    ('BLOODBANK', 'Blood Bank & Transfusion', 'blood-bank', 'Blood centre, component separation and transfusion services'),
    ('PHARM', 'Pharmacy', 'pharmacy', 'Hospital pharmacy, clinical pharmacy and drug store')
) AS v(code, name, type, description)
WHERE NOT EXISTS (
    SELECT 1 FROM hospital_config.department x
    WHERE x.hospital_id = h.id AND (x.code = v.code OR x.type = v.type)
);

INSERT INTO hospital_config.specialty (hospital_id, name, code, department_id, description)
SELECT h.id, d.name, 'SP-' || d.code, d.id, d.description
FROM hospital_config.department d
JOIN hospital_config.hospital h ON h.id = d.hospital_id
WHERE d.code IN ('IM', 'SURG', 'OBG', 'EMER', 'CARD', 'NEURO', 'ORTHO', 'ONCO', 'NEPH', 'PAED', 'ICU', 'ANES', 'RAD', 'PATH', 'ENT', 'OPHTH', 'DERM', 'PSYCH', 'PHYSIO', 'DENTAL', 'URO', 'PULMO', 'GASTRO', 'ENDO', 'RHEUM', 'PLASTIC', 'BLOODBANK', 'PHARM')
  AND NOT EXISTS (SELECT 1 FROM hospital_config.specialty s WHERE s.hospital_id = h.id AND s.code = 'SP-' || d.code);

-- 2a. Hospital services directory
INSERT INTO hospital_config.hospital_service (hospital_id, name, code, category, is_active, description)
SELECT h.id, v.name, v.code, v.category, TRUE, v.description
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('SVC-EMERGENCY-24X7', '24x7 Emergency & Trauma Care', 'emergency', 'Emergency physicians, trauma bay and ambulance services round the clock'),
    ('SVC-PHARMACY-24X7', '24x7 Inpatient Pharmacy', 'pharmacy', 'Inpatient and ward pharmacy with Schedule H/H1/X custody'),
    ('SVC-AMBULANCE', 'Ambulance Services (BLS/ALS)', 'emergency', 'Basic and advanced life support ambulances'),
    ('SVC-BLOOD-BANK', 'Blood Bank & Component Therapy', 'diagnostics', 'Licensed blood centre with component separation'),
    ('SVC-DIALYSIS', 'Haemodialysis Unit', 'clinical', 'Maintenance and acute haemodialysis'),
    ('SVC-NICU', 'Level III NICU', 'clinical', 'Neonatal intensive care with ventilator support'),
    ('SVC-CATH-LAB', 'Cardiac Cath Lab', 'clinical', 'Coronary angiography, angioplasty and pacemaker implantation'),
    ('SVC-MRI-CT', 'CT and MRI Imaging', 'diagnostics', '128-slice CT and 1.5T MRI'),
    ('SVC-LAB-24X7', '24x7 NABL Laboratory', 'diagnostics', 'Routine, critical care and histopathology laboratory'),
    ('SVC-RADIOLOGY-24X7', '24x7 Radiology', 'diagnostics', 'X-ray, ultrasound and CT services'),
    ('SVC-OT-COMPLEX', 'Modular Operation Theatre Complex', 'surgical', 'Four modular OTs with laminar flow and CSSD'),
    ('SVC-MATERNITY', 'Maternity & Labour Suite', 'clinical', 'Antenatal, labour and postnatal care'),
    ('SVC-PHYSIOTHERAPY', 'Physiotherapy & Rehabilitation', 'clinical', 'Inpatient and outpatient physiotherapy'),
    ('SVC-DIETARY', 'Dietary Services', 'support', 'Therapeutic diets and kitchen services'),
    ('SVC-TELEMEDICINE', 'Teleconsultation Services', 'digital', 'Online specialist consultation')
) AS v(code, name, category, description)
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.hospital_service x WHERE x.hospital_id = h.id AND x.code = v.code);

-- 3. Wards, rooms and beds across General / Semi-Private / Private / Deluxe / ICU / HDU / NICU / OT / ED
INSERT INTO hospital_config.ward (hospital_id, department_id, name, code, type, room_count, bed_count)
SELECT h.id, (SELECT d.id FROM hospital_config.department d WHERE d.hospital_id = h.id AND d.code = v.dept_code LIMIT 1), v.name, v.code, v.type, v.room_count, v.bed_count
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('W-GEN', 'General Medicine Ward', 'general', 'IM', 6, 18),
    ('W-SURG', 'Surgical Ward', 'surgical', 'SURG', 3, 12),
    ('W-ICU', 'Intensive Care Unit', 'icu', 'ICU', 1, 8),
    ('W-NICU', 'Neonatal ICU', 'nicu', 'PAED', 1, 4),
    ('W-MAT', 'Maternity Ward', 'maternity', 'OBG', 2, 6),
    ('W-DIAL', 'Dialysis Unit', 'dialysis', 'NEPH', 1, 4),
    ('W-ONCO', 'Oncology Day Care', 'oncology', 'ONCO', 1, 4),
    ('W-PED', 'Paediatric Ward', 'pediatric', 'PAED', 1, 6),
    ('W-HDU', 'High Dependency Unit', 'hdu', 'ICU', 2, 8),
    ('W-DELUXE', 'Deluxe Suites', 'deluxe', 'IM', 3, 3),
    ('W-OT', 'Operation Theatre Complex', 'ot', 'SURG', 4, 4),
    ('W-ED', 'Emergency & Trauma', 'emergency', 'EMER', 3, 12),
    ('W-ISO', 'Isolation Ward', 'isolation', 'IM', 2, 4)
) AS v(code, name, type, dept_code, room_count, bed_count)
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.ward x WHERE x.hospital_id = h.id AND x.code = v.code);

INSERT INTO hospital_config.room (hospital_id, ward_id, floor, name, code, type, max_beds, tariff_per_day)
SELECT h.id, w.id, v.floor, v.name, v.code, v.type, v.max_beds, v.tariff_per_day
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('W-GEN', 'R-GEN-A', 'General Ward A', 'general', 6, 1500, 1),
    ('W-GEN', 'R-GEN-B', 'General Ward B', 'general', 6, 1500, 1),
    ('W-GEN', 'R-SEMI-A', 'Semi-Private Room 101', 'semi-private', 2, 3000, 1),
    ('W-GEN', 'R-SEMI-B', 'Semi-Private Room 102', 'semi-private', 2, 3000, 1),
    ('W-GEN', 'R-PVT-A', 'Private Room 201', 'private', 1, 5000, 2),
    ('W-GEN', 'R-PVT-B', 'Private Suite 202', 'private', 1, 8000, 2),
    ('W-SURG', 'R-SURG-GEN', 'Surgical General Ward', 'general', 6, 1800, 2),
    ('W-SURG', 'R-SURG-SEMI', 'Surgical Semi-Private', 'semi-private', 4, 3500, 2),
    ('W-SURG', 'R-SURG-PVT', 'Surgical Private Room', 'private', 2, 5500, 2),
    ('W-ICU', 'R-ICU', 'ICU Bay', 'icu', 8, 7500, 3),
    ('W-NICU', 'R-NICU', 'NICU Bay', 'nicu', 4, 6000, 3),
    ('W-MAT', 'R-MAT-GEN', 'Maternity General Ward', 'general', 4, 2000, 4),
    ('W-MAT', 'R-MAT-PVT', 'Maternity Private Suite', 'private', 2, 5000, 4),
    ('W-DIAL', 'R-DIAL', 'Dialysis Bay', 'dialysis', 4, 2500, 3),
    ('W-ONCO', 'R-ONCO', 'Oncology Day-Care Bay', 'oncology', 4, 3500, 4),
    ('W-PED', 'R-PED', 'Paediatric Ward', 'pediatric', 6, 1800, 4),
    ('W-HDU', 'R-HDU-A', 'HDU Bay A', 'hdu', 4, 5000, 3),
    ('W-HDU', 'R-HDU-B', 'HDU Bay B', 'hdu', 4, 5000, 3),
    ('W-DELUXE', 'R-DELUXE-101', 'Deluxe Suite 101', 'deluxe', 1, 12000, 5),
    ('W-DELUXE', 'R-DELUXE-102', 'Deluxe Suite 102', 'deluxe', 1, 15000, 5),
    ('W-DELUXE', 'R-DELUXE-103', 'Deluxe Suite 103', 'deluxe', 1, 15000, 5),
    ('W-OT', 'R-OT-1', 'Modular OT 1 - General Surgery', 'ot', 1, 8500, 2),
    ('W-OT', 'R-OT-2', 'OT 2 - Orthopaedics', 'ot', 1, 8500, 2),
    ('W-OT', 'R-OT-3', 'OT 3 - Obstetrics & Gynaecology', 'ot', 1, 8500, 2),
    ('W-OT', 'R-OT-4', 'OT 4 - Cardiac & Emergency', 'ot', 1, 12000, 2),
    ('W-ED', 'R-ED-RESUS', 'Emergency Resuscitation Bay', 'emergency', 2, 6000, 1),
    ('W-ED', 'R-ED-ACUTE', 'Emergency Acute Bay', 'emergency', 6, 2500, 1),
    ('W-ED', 'R-ED-OBS', 'Emergency Observation Ward', 'emergency', 4, 2000, 1),
    ('W-ISO', 'R-ISO-A', 'Isolation Room A', 'isolation', 2, 4000, 3),
    ('W-ISO', 'R-ISO-B', 'Isolation Room B', 'isolation', 2, 4000, 3)
) AS v(ward_code, code, name, type, max_beds, tariff_per_day, floor)
JOIN hospital_config.ward w ON w.hospital_id = h.id AND w.code = v.ward_code
WHERE NOT EXISTS (SELECT 1 FROM hospital_config.room x WHERE x.hospital_id = h.id AND x.code = v.code);

INSERT INTO hospital_config.bed (hospital_id, ward_id, room_id, label, type, status)
SELECT h.id, r.ward_id, r.id, r.code || '-B' || LPAD(gs::text, 2, '0'),
       CASE r.type WHEN 'icu' THEN 'icu' WHEN 'hdu' THEN 'hdu' WHEN 'nicu' THEN 'nicu' WHEN 'ot' THEN 'ot' WHEN 'emergency' THEN 'emergency' ELSE 'standard' END,
       'available'
FROM hospital_config.room r
JOIN hospital_config.hospital h ON h.id = r.hospital_id
CROSS JOIN LATERAL generate_series(1, r.max_beds) AS gs
WHERE r.code IN ('R-GEN-A', 'R-GEN-B', 'R-SEMI-A', 'R-SEMI-B', 'R-PVT-A', 'R-PVT-B', 'R-SURG-GEN', 'R-SURG-SEMI', 'R-SURG-PVT', 'R-ICU', 'R-NICU', 'R-MAT-GEN', 'R-MAT-PVT', 'R-DIAL', 'R-ONCO', 'R-PED', 'R-HDU-A', 'R-HDU-B', 'R-DELUXE-101', 'R-DELUXE-102', 'R-DELUXE-103', 'R-OT-1', 'R-OT-2', 'R-OT-3', 'R-OT-4', 'R-ED-RESUS', 'R-ED-ACUTE', 'R-ED-OBS', 'R-ISO-A', 'R-ISO-B')
ON CONFLICT (hospital_id, label) DO NOTHING;

-- 4. Billing tariffs from the charge item master (218 items per hospital)
INSERT INTO billing.tariff_item (id, hospital_id, code, name, category, price_qar, insurance_applicable, is_active, hsn_code)
SELECT md5('v298:tariff:' || h.id::text || ':' || c.code)::uuid, h.id, c.code, c.name, c.category, c.price_qar, TRUE, TRUE,
       CASE WHEN c.category = 'room' THEN '9963' WHEN c.category IN ('laboratory', 'lab', 'radiology', 'diagnostic') THEN '9993' WHEN c.category = 'pharmacy' THEN '3004' ELSE '9993' END
FROM hospital_config.hospital h
CROSS JOIN master_data.charge_item c
WHERE NOT EXISTS (SELECT 1 FROM billing.tariff_item t WHERE t.hospital_id = h.id AND t.code = c.code);

-- 4a. Payer-class rate cards (general/cash, TPA, CGHS, ESIC, corporate, PM-JAY, state scheme)
INSERT INTO billing.rate_card (id, hospital_id, payer_class, code, price_qar, is_active)
SELECT md5('v298:ratecard:' || h.id::text || ':' || cl.payer_class || ':' || t.code)::uuid, h.id, cl.payer_class, t.code,
       CASE WHEN cl.payer_class = 'pmjay' THEN 0 ELSE ROUND(t.price_qar * cl.mult, 2) END, TRUE
FROM hospital_config.hospital h
JOIN billing.tariff_item t ON t.hospital_id = h.id
CROSS JOIN (VALUES ('general', 1.00), ('tpa', 0.85), ('cghs', 0.75), ('esic', 0.65), ('corporate', 0.90), ('pmjay', 0.00), ('state_scheme', 0.60)) AS cl(payer_class, mult)
WHERE NOT EXISTS (
    SELECT 1 FROM billing.rate_card rc WHERE rc.hospital_id = h.id AND rc.payer_class = cl.payer_class AND rc.code = t.code AND rc.is_active
);

-- 4b. Master price lists (cash / TPA / CGHS / PM-JAY / ESIC / corporate / state scheme)
INSERT INTO master_data.price_list (hospital_id, code, name, currency, valid_from, valid_to, is_active)
SELECT h.id, v.code, v.name, 'INR', DATE '2026-04-01', DATE '2027-03-31', TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('CASH', 'Cash / Self-Pay Tariff', 1.00),
    ('TPA', 'TPA Rate List', 0.85),
    ('CGHS', 'CGHS Rate List', 0.75),
    ('PMJAY', 'PM-JAY Package Rate List', 0.00),
    ('ESIC', 'ESIC Rate List', 0.65),
    ('CORPORATE', 'Corporate Rate List', 0.90),
    ('STATE_SCHEME', 'State Scheme Rate List', 0.60)
) AS v(code, name, mult)
ON CONFLICT (hospital_id, code) DO NOTHING;

INSERT INTO master_data.price_list_item (hospital_id, price_list_id, charge_item_id, price_qar, is_active)
SELECT pl.hospital_id, pl.id, c.id, ROUND(c.price_qar * v.mult, 2), TRUE
FROM master_data.price_list pl
JOIN (VALUES
    ('CASH', 1.00),
    ('TPA', 0.85),
    ('CGHS', 0.75),
    ('PMJAY', 0.00),
    ('ESIC', 0.65),
    ('CORPORATE', 0.90),
    ('STATE_SCHEME', 0.60)
) AS v(code, mult) ON v.code = pl.code
CROSS JOIN master_data.charge_item c
WHERE NOT EXISTS (SELECT 1 FROM master_data.price_list_item x WHERE x.price_list_id = pl.id AND x.charge_item_id = c.id);

-- 4c. Billing price lists per payer/scheme with procedure and package rates
INSERT INTO billing.price_list (hospital_id, payer_class, scheme, name, effective_from, effective_to, is_active)
SELECT h.id, v.payer_class, v.scheme, v.name, DATE '2026-04-01', DATE '2027-03-31', TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('Cash / Self-Pay Tariff', 'general', 'CASH', 1.00),
    ('TPA Rate Card', 'tpa', 'TPA', 0.85),
    ('CGHS Rate List', 'cghs', 'CGHS', 0.75),
    ('PM-JAY Package Rate List', 'pmjay', 'PMJAY', 0.00),
    ('ESIC Rate List', 'esic', 'ESIC', 0.65),
    ('Corporate Rate Card', 'corporate', 'CORPORATE', 0.90),
    ('State Scheme Rate List', 'state_scheme', 'STATE_SCHEME', 0.60)
) AS v(name, payer_class, scheme, mult)
WHERE NOT EXISTS (SELECT 1 FROM billing.price_list pl WHERE pl.hospital_id = h.id AND pl.name = v.name);

INSERT INTO billing.price_list_item (price_list_id, code, name, category, procedure_code, price_qar, hsn_sac, tax_category, is_active)
SELECT pl.id, t.code, t.name, t.category, NULL, ROUND(t.price_qar * v.mult, 2), t.hsn_code, 'EXEMPT_SERVICE', TRUE
FROM billing.price_list pl
JOIN (VALUES
    ('Cash / Self-Pay Tariff', 1.00),
    ('TPA Rate Card', 0.85),
    ('CGHS Rate List', 0.75),
    ('PM-JAY Package Rate List', 0.00),
    ('ESIC Rate List', 0.65),
    ('Corporate Rate Card', 0.90),
    ('State Scheme Rate List', 0.60)
) AS v(name, mult) ON v.name = pl.name
JOIN billing.tariff_item t ON t.hospital_id = pl.hospital_id
WHERE NOT EXISTS (SELECT 1 FROM billing.price_list_item x WHERE x.price_list_id = pl.id AND x.code = t.code);

-- 5. Scheme and hospital packages (PM-JAY, CGHS, ESIC, state schemes and self-pay packages) with rates, inclusions and exclusions
INSERT INTO billing.billing_package (hospital_id, code, name, scheme, description, inclusions, exclusions, package_type, is_active)
SELECT NULL, v.code, v.name, v.scheme, v.description, v.inclusions, v.exclusions, v.package_type, TRUE
FROM (VALUES
    ('PMJAY-HBP-MED-01', 'PM-JAY HBP: Medical management, 3 days', 'PMJAY', 'Ayushman Bharat PM-JAY HBP medical management package for 3 days', 'Room rent (general ward), doctor visits, nursing, routine medicines and diagnostics for 3 days', 'Private room, non-listed medicines, cosmetic procedures and attendant food', 'SCHEME', 4500.00),
    ('PMJAY-HBP-SUR-01', 'PM-JAY HBP: Laparoscopic cholecystectomy', 'PMJAY', 'Ayushman Bharat PM-JAY HBP surgical package', 'Surgeon fee, anaesthesia, OT charges, implants (as per HBP list), ward stay and follow-up', 'Non-HBP implants, private room upgrade and unrelated procedures', 'SCHEME', 18500.00),
    ('PMJAY-HBP-OBG-01', 'PM-JAY HBP: Normal delivery', 'PMJAY', 'Ayushman Bharat PM-JAY HBP obstetric package', 'Obstetrician fee, labour room, nursing, routine medicines and newborn care', 'Elective caesarean unless medically indicated, private room and non-listed drugs', 'SCHEME', 9500.00),
    ('CGHS-OPD-CONSULT', 'CGHS: Specialist OPD consultation', 'CGHS', 'CGHS OPD specialist consultation rate', 'Specialist consultation and review as per CGHS OPD rate', 'Investigations, procedures and medicines not part of consultation', 'SCHEME', 500.00),
    ('CGHS-IPD-MED-01', 'CGHS: Medical management, per day', 'CGHS', 'CGHS per-day medical management package', 'Per-day medical management package: ward, nursing, doctor rounds and routine care', 'ICU upgrade, surgeries and non-formulary drugs', 'SCHEME', 1800.00),
    ('CGHS-DIAG-CBC', 'CGHS: Complete blood count', 'CGHS', 'CGHS diagnostic package for CBC', 'Complete blood count sample collection and report', 'Additional tests beyond CBC', 'SCHEME', 250.00),
    ('SEED-PMJAY-CATARACT', 'PM-JAY Cataract Package', 'PMJAY', 'PM-JAY cataract surgery package (per eye)', 'Phacoemulsification or SICS, foldable IOL, OT charges, pre-operative workup and one follow-up', 'Premium multifocal IOL, private room and unrelated ocular procedures', 'SCHEME', 15000.00),
    ('SEED-PMJAY-DELIVERY', 'PM-JAY Normal Delivery Package', 'PMJAY', 'PM-JAY normal delivery package', 'Obstetrician, labour room, nursing, routine medicines, newborn care and one follow-up', 'Elective caesarean, private room and non-listed drugs', 'SCHEME', 18000.00),
    ('SEED-CGHS-CHOLE', 'CGHS Laparoscopic Cholecystectomy Package', 'CGHS', 'CGHS laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 42000.00),
    ('SEED-CGHS-APPENDIX', 'CGHS Appendectomy Package', 'CGHS', 'CGHS laparoscopic appendectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 28000.00),
    ('PMJAY-HBP-CARD-PTCA', 'PM-JAY HBP: PTCA with single drug-eluting stent', 'PMJAY', 'Percutaneous transluminal coronary angioplasty with one DES', 'Cath lab, stent (one DES), balloons, guidewire, cardiologist fee, ward stay and follow-up', 'Additional stents, rotablation, IVUS/OCT and private room', 'SCHEME', 90000.00),
    ('PMJAY-HBP-CARD-CABG', 'PM-JAY HBP: Coronary artery bypass grafting', 'PMJAY', 'CABG with cardiopulmonary bypass', 'Cardiac OT, perfusion, surgeon and anaesthetist fees, ICU stay, grafts, routine consumables and follow-up', 'ECMO, IABP beyond 48 hours, non-listed devices and private room', 'SCHEME', 150000.00),
    ('PMJAY-HBP-CARD-PPM', 'PM-JAY HBP: Permanent pacemaker implantation', 'PMJAY', 'Single/dual chamber permanent pacemaker', 'Pacemaker generator and lead, cath lab, implantation and follow-up', 'CRT/ICD devices, upgrade and private room', 'SCHEME', 100000.00),
    ('PMJAY-HBP-CARD-AMI', 'PM-JAY HBP: Acute MI medical management', 'PMJAY', 'Medical management of acute myocardial infarction', 'CCU/ICU stay, thrombolysis, monitoring, drugs and cardiology review', 'Angioplasty, stents and private room', 'SCHEME', 45000.00),
    ('PMJAY-HBP-OBG-LSCS', 'PM-JAY HBP: Caesarean section', 'PMJAY', 'Lower segment caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, newborn care', 'Elective caesarean without indication, private room and non-listed drugs', 'SCHEME', 18000.00),
    ('PMJAY-HBP-OBG-HYST', 'PM-JAY HBP: Hysterectomy', 'PMJAY', 'Abdominal or vaginal hysterectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 45000.00),
    ('PMJAY-HBP-OPH-CATARACT', 'PM-JAY HBP: Cataract surgery', 'PMJAY', 'Cataract surgery with foldable IOL (per eye)', 'Pre-operative workup, surgery, foldable IOL, OT and post-operative review', 'Premium IOL and unrelated eye procedures', 'SCHEME', 15000.00),
    ('PMJAY-HBP-OPH-GLAUCOMA', 'PM-JAY HBP: Glaucoma surgery', 'PMJAY', 'Trabeculectomy or glaucoma drainage procedure', 'Surgery, consumables, OT, medicines and follow-up', 'Non-listed implants and private room', 'SCHEME', 12000.00),
    ('PMJAY-HBP-NEPH-DIALYSIS', 'PM-JAY HBP: Haemodialysis session', 'PMJAY', 'Maintenance haemodialysis package per session', 'Dialyser, blood lines, dialysate, nursing and machine charges', 'Erythropoietin, iron sucrose, hospitalisation and private room', 'SCHEME', 2000.00),
    ('PMJAY-HBP-ONCO-CHEMO', 'PM-JAY HBP: Day-care chemotherapy cycle', 'PMJAY', 'Day-care chemotherapy administration package per cycle', 'Day-care bed, chemotherapy administration, antiemetics, nursing and monitoring', 'Chemotherapy drugs beyond listed regimen, growth factors and private room', 'SCHEME', 15000.00),
    ('PMJAY-HBP-ONCO-RT', 'PM-JAY HBP: Radiotherapy course', 'PMJAY', 'External beam radiotherapy package', 'Planning, simulation, radiotherapy fractions, immobilisation and review', 'Brachytherapy, IGRT/IMRT upgrades and private room', 'SCHEME', 35000.00),
    ('PMJAY-HBP-ONCO-BREAST', 'PM-JAY HBP: Breast cancer surgery', 'PMJAY', 'Modified radical mastectomy / breast conservation package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, axillary dissection', 'Reconstruction, non-listed implants and private room', 'SCHEME', 60000.00),
    ('PMJAY-HBP-ONCO-ORAL', 'PM-JAY HBP: Oral cancer surgery', 'PMJAY', 'Composite resection with neck dissection', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, tracheostomy', 'Free flap reconstruction, non-listed implants and private room', 'SCHEME', 80000.00),
    ('PMJAY-HBP-GEN-APPEND', 'PM-JAY HBP: Appendectomy', 'PMJAY', 'Laparoscopic or open appendectomy', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 25000.00),
    ('PMJAY-HBP-GEN-CHOLE', 'PM-JAY HBP: Cholecystectomy', 'PMJAY', 'Laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 28000.00),
    ('PMJAY-HBP-GEN-HERNIA', 'PM-JAY HBP: Inguinal hernia repair', 'PMJAY', 'Inguinal hernia repair with mesh', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, standard mesh', 'Non-listed mesh, bilateral complex repair and private room', 'SCHEME', 30000.00),
    ('PMJAY-HBP-URO-TURP', 'PM-JAY HBP: TURP', 'PMJAY', 'Transurethral resection of prostate', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 40000.00),
    ('PMJAY-HBP-URO-PCNL', 'PM-JAY HBP: PCNL', 'PMJAY', 'Percutaneous nephrolithotomy for renal stone', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 45000.00),
    ('PMJAY-HBP-ORTHO-TKR', 'PM-JAY HBP: Total knee replacement', 'PMJAY', 'Primary total knee replacement', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, standard knee implant', 'Premium implants, revision surgery, private room and extended physiotherapy', 'SCHEME', 140000.00),
    ('PMJAY-HBP-ORTHO-THR', 'PM-JAY HBP: Total hip replacement', 'PMJAY', 'Primary total hip replacement', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, standard hip implant', 'Premium implants, revision surgery and private room', 'SCHEME', 125000.00),
    ('PMJAY-HBP-ORTHO-FRACTURE', 'PM-JAY HBP: Fracture fixation', 'PMJAY', 'ORIF for long bone fracture', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, standard implants', 'Non-listed implants and private room', 'SCHEME', 35000.00),
    ('PMJAY-HBP-ENT-TONSIL', 'PM-JAY HBP: Tonsillectomy', 'PMJAY', 'Tonsillectomy with or without adenoidectomy', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 12000.00),
    ('PMJAY-HBP-ENT-FESS', 'PM-JAY HBP: FESS', 'PMJAY', 'Functional endoscopic sinus surgery', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 25000.00),
    ('PMJAY-HBP-NEURO-STROKE', 'PM-JAY HBP: Stroke medical management', 'PMJAY', 'Acute stroke thrombolysis and medical management', 'ICU/ward stay, thrombolysis, imaging, medicines and neurology review', 'Mechanical thrombectomy, private room and non-listed drugs', 'SCHEME', 45000.00),
    ('PMJAY-HBP-NEURO-SPINE', 'PM-JAY HBP: Spine surgery', 'PMJAY', 'Lumbar discectomy / decompression and fixation', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation, standard spinal implants', 'Non-listed implants, navigation and private room', 'SCHEME', 120000.00),
    ('PMJAY-HBP-PAED-NICU', 'PM-JAY HBP: Neonatal intensive care', 'PMJAY', 'NICU care package', 'NICU bed, warmer, monitoring, routine drugs and neonatologist rounds', 'Surfactant, ventilator beyond package days, private room and non-listed drugs', 'SCHEME', 25000.00),
    ('PMJAY-HBP-PULMO-PNEUMONIA', 'PM-JAY HBP: Severe pneumonia medical management', 'PMJAY', 'Inpatient medical management of severe pneumonia', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 18000.00),
    ('PMJAY-HBP-EMER-TRAUMA', 'PM-JAY HBP: Polytrauma management', 'PMJAY', 'Emergency polytrauma stabilisation package', 'Emergency room, resuscitation, initial surgery, ward stay and routine diagnostics', 'Definitive complex reconstruction, ICU beyond 3 days and private room', 'SCHEME', 40000.00),
    ('CGHS-CATARACT', 'CGHS: Cataract surgery with IOL', 'CGHS', 'CGHS cataract surgery package per eye', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 22000.00),
    ('CGHS-CHOLE', 'CGHS: Laparoscopic cholecystectomy', 'CGHS', 'CGHS laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 42000.00),
    ('CGHS-APPEND', 'CGHS: Laparoscopic appendectomy', 'CGHS', 'CGHS laparoscopic appendectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 28000.00),
    ('CGHS-HERNIA', 'CGHS: Inguinal hernia repair', 'CGHS', 'CGHS inguinal hernia repair package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 36000.00),
    ('CGHS-LSCS', 'CGHS: Caesarean section', 'CGHS', 'CGHS lower segment caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 55000.00),
    ('CGHS-NORMAL-DELIVERY', 'CGHS: Normal delivery', 'CGHS', 'CGHS normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 30000.00),
    ('CGHS-HYSTERECTOMY', 'CGHS: Hysterectomy', 'CGHS', 'CGHS hysterectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 65000.00),
    ('CGHS-TURP', 'CGHS: TURP', 'CGHS', 'CGHS transurethral resection of prostate package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 55000.00),
    ('CGHS-TKR', 'CGHS: Total knee replacement', 'CGHS', 'CGHS total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 200000.00),
    ('CGHS-THR', 'CGHS: Total hip replacement', 'CGHS', 'CGHS total hip replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 220000.00),
    ('CGHS-PTCA', 'CGHS: PTCA with stent', 'CGHS', 'CGHS coronary angioplasty package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 150000.00),
    ('CGHS-CABG', 'CGHS: CABG', 'CGHS', 'CGHS coronary artery bypass grafting package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 250000.00),
    ('CGHS-DIALYSIS', 'CGHS: Haemodialysis session', 'CGHS', 'CGHS haemodialysis package per session', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 2200.00),
    ('CGHS-CHEMO', 'CGHS: Day-care chemotherapy cycle', 'CGHS', 'CGHS chemotherapy administration package', 'Day-care bed, administration, antiemetics and monitoring', 'Chemotherapy drugs and growth factors', 'SCHEME', 25000.00),
    ('CGHS-MRI-BRAIN', 'CGHS: MRI Brain', 'CGHS', 'CGHS MRI brain package', 'MRI brain without contrast and report', 'Contrast, anaesthesia and additional sequences', 'SCHEME', 8000.00),
    ('CGHS-CT-HEAD', 'CGHS: CT Head', 'CGHS', 'CGHS CT head package', 'CT head plain and report', 'Contrast and additional imaging', 'SCHEME', 3500.00),
    ('CGHS-ECHO', 'CGHS: 2D Echocardiography', 'CGHS', 'CGHS echocardiography package', '2D echo with colour Doppler and report', 'TEE, stress echo and contrast', 'SCHEME', 1800.00),
    ('CGHS-HEALTH-CHECK', 'CGHS: Annual health check-up', 'CGHS', 'CGHS annual health check-up package', 'Physician consultation, CBC, urine routine, blood sugar, lipid profile, ECG and chest X-ray', 'Additional investigations and specialist consultations', 'SCHEME', 5000.00),
    ('ESIC-NORMAL-DELIVERY', 'ESIC: Normal delivery', 'ESIC', 'ESIC normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 22000.00),
    ('ESIC-LSCS', 'ESIC: Caesarean section', 'ESIC', 'ESIC caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 45000.00),
    ('ESIC-CATARACT', 'ESIC: Cataract surgery', 'ESIC', 'ESIC cataract surgery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 16000.00),
    ('ESIC-APPEND', 'ESIC: Appendectomy', 'ESIC', 'ESIC appendectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 22000.00),
    ('ESIC-CHOLE', 'ESIC: Cholecystectomy', 'ESIC', 'ESIC laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 28000.00),
    ('ESIC-HERNIA', 'ESIC: Hernia repair', 'ESIC', 'ESIC inguinal hernia repair package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 26000.00),
    ('ESIC-TURP', 'ESIC: TURP', 'ESIC', 'ESIC TURP package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 38000.00),
    ('ESIC-TKR', 'ESIC: Total knee replacement', 'ESIC', 'ESIC total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 150000.00),
    ('ESIC-THR', 'ESIC: Total hip replacement', 'ESIC', 'ESIC total hip replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 160000.00),
    ('ESIC-PTCA', 'ESIC: PTCA with stent', 'ESIC', 'ESIC coronary angioplasty package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 100000.00),
    ('ESIC-CABG', 'ESIC: CABG', 'ESIC', 'ESIC CABG package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 180000.00),
    ('ESIC-DIALYSIS', 'ESIC: Haemodialysis session', 'ESIC', 'ESIC haemodialysis package per session', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 1800.00),
    ('ESIC-CHEMO', 'ESIC: Day-care chemotherapy cycle', 'ESIC', 'ESIC chemotherapy administration package', 'Day-care bed, administration, antiemetics and monitoring', 'Chemotherapy drugs and growth factors', 'SCHEME', 18000.00),
    ('ESIC-HEALTH-CHECK', 'ESIC: Health check-up', 'ESIC', 'ESIC basic health check-up package', 'Consultation, CBC, urine routine, blood sugar, ECG and chest X-ray', 'Additional investigations', 'SCHEME', 3500.00),
    ('MJPJAY-MH-NORMAL-DELIVERY', 'MJPJAY (Maharashtra): Normal delivery', 'MJPJAY', 'Mahatma Jyotiba Phule Jan Arogya Yojana normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 9000.00),
    ('MJPJAY-MH-LSCS', 'MJPJAY (Maharashtra): Caesarean section', 'MJPJAY', 'MJPJAY caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 18000.00),
    ('MJPJAY-MH-CATARACT', 'MJPJAY (Maharashtra): Cataract surgery', 'MJPJAY', 'MJPJAY cataract surgery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 15000.00),
    ('MJPJAY-MH-DIALYSIS', 'MJPJAY (Maharashtra): Haemodialysis session', 'MJPJAY', 'MJPJAY dialysis package per session', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 2000.00),
    ('MJPJAY-MH-CHEMO', 'MJPJAY (Maharashtra): Chemotherapy cycle', 'MJPJAY', 'MJPJAY day-care chemotherapy package', 'Day-care bed, administration, antiemetics and monitoring', 'Chemotherapy drugs and growth factors', 'SCHEME', 16000.00),
    ('MJPJAY-MH-PTCA', 'MJPJAY (Maharashtra): PTCA with stent', 'MJPJAY', 'MJPJAY coronary angioplasty package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 85000.00),
    ('MJPJAY-MH-TKR', 'MJPJAY (Maharashtra): Total knee replacement', 'MJPJAY', 'MJPJAY total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 130000.00),
    ('MJPJAY-MH-CHOLE', 'MJPJAY (Maharashtra): Cholecystectomy', 'MJPJAY', 'MJPJAY laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 28000.00),
    ('MJPJAY-MH-APPEND', 'MJPJAY (Maharashtra): Appendectomy', 'MJPJAY', 'MJPJAY appendectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 24000.00),
    ('MJPJAY-MH-HERNIA', 'MJPJAY (Maharashtra): Hernia repair', 'MJPJAY', 'MJPJAY inguinal hernia repair package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 29000.00),
    ('KASP-KL-NORMAL-DELIVERY', 'KASP (Kerala): Normal delivery', 'KASP', 'Karunya Arogya Suraksha Padhathi normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 12000.00),
    ('KASP-KL-LSCS', 'KASP (Kerala): Caesarean section', 'KASP', 'KASP caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 22000.00),
    ('KASP-KL-CATARACT', 'KASP (Kerala): Cataract surgery', 'KASP', 'KASP cataract surgery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 15000.00),
    ('KASP-KL-DIALYSIS', 'KASP (Kerala): Haemodialysis session', 'KASP', 'KASP dialysis package per session', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 2000.00),
    ('KASP-KL-CHEMO', 'KASP (Kerala): Chemotherapy cycle', 'KASP', 'KASP day-care chemotherapy package', 'Day-care bed, administration, antiemetics and monitoring', 'Chemotherapy drugs and growth factors', 'SCHEME', 18000.00),
    ('KASP-KL-PTCA', 'KASP (Kerala): PTCA with stent', 'KASP', 'KASP coronary angioplasty package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 90000.00),
    ('KASP-KL-TKR', 'KASP (Kerala): Total knee replacement', 'KASP', 'KASP total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 140000.00),
    ('KASP-KL-CHOLE', 'KASP (Kerala): Cholecystectomy', 'KASP', 'KASP laparoscopic cholecystectomy package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 30000.00),
    ('DAK-DL-NORMAL-DELIVERY', 'Delhi Arogya Kosh: Normal delivery', 'DAK', 'Delhi Arogya Kosh normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 15000.00),
    ('DAK-DL-LSCS', 'Delhi Arogya Kosh: Caesarean section', 'DAK', 'Delhi Arogya Kosh caesarean section package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 30000.00),
    ('DAK-DL-CATARACT', 'Delhi Arogya Kosh: Cataract surgery', 'DAK', 'Delhi Arogya Kosh cataract surgery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 18000.00),
    ('DAK-DL-DIALYSIS', 'Delhi Arogya Kosh: Haemodialysis session', 'DAK', 'Delhi Arogya Kosh dialysis package per session', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 2200.00),
    ('DAK-DL-PTCA', 'Delhi Arogya Kosh: PTCA with stent', 'DAK', 'Delhi Arogya Kosh coronary angioplasty package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 100000.00),
    ('DAK-DL-TKR', 'Delhi Arogya Kosh: Total knee replacement', 'DAK', 'Delhi Arogya Kosh total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 150000.00),
    ('STATE-SCHEME-CATARACT', 'State Scheme: Cataract surgery', 'STATE_SCHEME', 'Generic state scheme cataract package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 18000.00),
    ('STATE-SCHEME-DIALYSIS', 'State Scheme: Haemodialysis session', 'STATE_SCHEME', 'Generic state scheme dialysis package', 'Dialyser, lines, dialysate and nursing', 'EPO, iron and hospitalisation', 'SCHEME', 2200.00),
    ('STATE-SCHEME-DELIVERY', 'State Scheme: Normal delivery', 'STATE_SCHEME', 'Generic state scheme normal delivery package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 15000.00),
    ('STATE-SCHEME-CHEMO', 'State Scheme: Chemotherapy cycle', 'STATE_SCHEME', 'Generic state scheme day-care chemotherapy package', 'Day-care bed, administration, antiemetics and monitoring', 'Chemotherapy drugs and growth factors', 'SCHEME', 20000.00),
    ('STATE-SCHEME-TKR', 'State Scheme: Total knee replacement', 'STATE_SCHEME', 'Generic state scheme total knee replacement package', 'Procedure, surgeon and anaesthetist fees, OT charges, standard ward room rent, nursing care, routine consumables, routine medicines and diagnostics, and one follow-up consultation', 'Private or deluxe room upgrade, non-listed implants or devices, non-formulary or biologic drugs, attendant food, personal toiletries and unrelated procedures', 'SCHEME', 150000.00),
    ('PKG-HC-BASIC', 'Basic Health Check-up Package', 'SELF_PAY', 'Basic preventive health check-up for adults', 'Physician consultation, CBC, urine routine, fasting blood sugar, lipid profile, ECG and chest X-ray', 'Specialist consultations, imaging beyond chest X-ray and medicines', 'PACKAGE', 4999.00),
    ('PKG-HC-COMP', 'Comprehensive Health Check-up Package', 'SELF_PAY', 'Comprehensive annual health check-up', 'Physician and specialist consultation, CBC, LFT, KFT, lipid, HbA1c, TSH, urine routine, ECG, chest X-ray, ultrasound abdomen and 2D echo', 'CT/MRI, stress test, medicines and follow-up procedures', 'PACKAGE', 9999.00),
    ('PKG-HC-EXEC', 'Executive Health Check-up Package', 'SELF_PAY', 'Executive cardiac and metabolic health check-up', 'All comprehensive checks plus treadmill test, vitamin D, vitamin B12, PSA/Pap smear and dietitian consultation', 'CT coronary angiogram, advanced imaging and procedures', 'PACKAGE', 19999.00),
    ('PKG-MAT-NORMAL', 'Normal Delivery Package', 'SELF_PAY', 'Self-pay normal delivery package', 'Obstetrician fee, labour room, 2-day maternity ward stay, nursing, routine medicines and newborn care', 'Epidural, NICU admission, private room upgrade and non-listed drugs', 'PACKAGE', 45000.00),
    ('PKG-MAT-CSEC', 'Caesarean Section Package', 'SELF_PAY', 'Self-pay caesarean section package', 'Obstetrician and anaesthetist fees, OT, 3-day maternity ward stay, nursing, routine medicines and newborn care', 'NICU admission, private room upgrade and non-listed drugs', 'PACKAGE', 75000.00),
    ('PKG-CATARACT', 'Cataract Surgery Package (per eye)', 'SELF_PAY', 'Self-pay cataract surgery with foldable IOL', 'Pre-operative workup, phacoemulsification, foldable IOL, OT and two follow-ups', 'Premium multifocal IOL and unrelated eye procedures', 'PACKAGE', 28000.00),
    ('PKG-TKR', 'Total Knee Replacement Package', 'SELF_PAY', 'Self-pay total knee replacement package', 'Surgery, standard knee implant, OT, anaesthesia, 5-day private room stay, physiotherapy and follow-up', 'Premium implants, revision surgery and extended rehabilitation', 'PACKAGE', 250000.00),
    ('PKG-THR', 'Total Hip Replacement Package', 'SELF_PAY', 'Self-pay total hip replacement package', 'Surgery, standard hip implant, OT, anaesthesia, 5-day private room stay, physiotherapy and follow-up', 'Premium implants, revision surgery and extended rehabilitation', 'PACKAGE', 275000.00),
    ('PKG-LAP-CHOLE', 'Laparoscopic Cholecystectomy Package', 'SELF_PAY', 'Self-pay laparoscopic cholecystectomy package', 'Surgeon and anaesthetist fees, OT, 3-day semi-private stay, consumables, routine medicines and follow-up', 'Private room upgrade, ERCP and non-listed consumables', 'PACKAGE', 65000.00),
    ('PKG-APPEND', 'Laparoscopic Appendectomy Package', 'SELF_PAY', 'Self-pay laparoscopic appendectomy package', 'Surgeon and anaesthetist fees, OT, 3-day semi-private stay, consumables, routine medicines and follow-up', 'Private room upgrade, ICU stay and non-listed consumables', 'PACKAGE', 55000.00),
    ('PKG-HERNIA', 'Inguinal Hernia Repair Package', 'SELF_PAY', 'Self-pay inguinal hernia repair package', 'Surgery, standard mesh, OT, 2-day semi-private stay, routine medicines and follow-up', 'Private room upgrade, non-listed mesh and bilateral complex repair', 'PACKAGE', 60000.00),
    ('PKG-TURP', 'TURP Package', 'SELF_PAY', 'Self-pay TURP package', 'Surgery, OT, anaesthesia, 3-day semi-private stay, catheter care, routine medicines and follow-up', 'Private room upgrade, ICU stay and non-listed consumables', 'PACKAGE', 75000.00),
    ('PKG-ANGIO', 'Coronary Angioplasty Package', 'SELF_PAY', 'Self-pay coronary angioplasty with one DES', 'Cath lab, one drug-eluting stent, cardiologist fee, 3-day private stay and follow-up', 'Additional stents, rotablation, IABP and extended ICU stay', 'PACKAGE', 180000.00),
    ('PKG-DIALYSIS-MONTH', 'Haemodialysis Monthly Package (12 sessions)', 'SELF_PAY', 'Self-pay monthly maintenance haemodialysis package', '12 haemodialysis sessions including dialyser, lines, dialysate and nursing', 'EPO, iron sucrose, hospitalisation and isolation dialysis', 'PACKAGE', 24000.00),
    ('PKG-CHEMO-CYCLE', 'Chemotherapy Cycle Package', 'SELF_PAY', 'Self-pay day-care chemotherapy cycle package', 'Day-care bed, chemotherapy administration, antiemetics, nursing and monitoring', 'Chemotherapy drugs, growth factors and hospitalisation', 'PACKAGE', 35000.00),
    ('PKG-DAYCARE', 'Day-Care Procedure Package', 'SELF_PAY', 'Self-pay minor day-care procedure package', 'Day-care bed, procedure, local anaesthesia, consumables, routine medicines and follow-up', 'General anaesthesia, overnight admission and non-listed consumables', 'PACKAGE', 15000.00)
) AS v(code, name, scheme, description, inclusions, exclusions, package_type, price)
ON CONFLICT (code) DO NOTHING;

INSERT INTO billing.package_version (package_id, package_version, price_qar, effective_from, is_active)
SELECT p.id, 1, v.price, DATE '2026-04-01', TRUE
FROM billing.billing_package p
JOIN (VALUES
    ('PMJAY-HBP-MED-01', 4500.00),
    ('PMJAY-HBP-SUR-01', 18500.00),
    ('PMJAY-HBP-OBG-01', 9500.00),
    ('CGHS-OPD-CONSULT', 500.00),
    ('CGHS-IPD-MED-01', 1800.00),
    ('CGHS-DIAG-CBC', 250.00),
    ('SEED-PMJAY-CATARACT', 15000.00),
    ('SEED-PMJAY-DELIVERY', 18000.00),
    ('SEED-CGHS-CHOLE', 42000.00),
    ('SEED-CGHS-APPENDIX', 28000.00),
    ('PMJAY-HBP-CARD-PTCA', 90000.00),
    ('PMJAY-HBP-CARD-CABG', 150000.00),
    ('PMJAY-HBP-CARD-PPM', 100000.00),
    ('PMJAY-HBP-CARD-AMI', 45000.00),
    ('PMJAY-HBP-OBG-LSCS', 18000.00),
    ('PMJAY-HBP-OBG-HYST', 45000.00),
    ('PMJAY-HBP-OPH-CATARACT', 15000.00),
    ('PMJAY-HBP-OPH-GLAUCOMA', 12000.00),
    ('PMJAY-HBP-NEPH-DIALYSIS', 2000.00),
    ('PMJAY-HBP-ONCO-CHEMO', 15000.00),
    ('PMJAY-HBP-ONCO-RT', 35000.00),
    ('PMJAY-HBP-ONCO-BREAST', 60000.00),
    ('PMJAY-HBP-ONCO-ORAL', 80000.00),
    ('PMJAY-HBP-GEN-APPEND', 25000.00),
    ('PMJAY-HBP-GEN-CHOLE', 28000.00),
    ('PMJAY-HBP-GEN-HERNIA', 30000.00),
    ('PMJAY-HBP-URO-TURP', 40000.00),
    ('PMJAY-HBP-URO-PCNL', 45000.00),
    ('PMJAY-HBP-ORTHO-TKR', 140000.00),
    ('PMJAY-HBP-ORTHO-THR', 125000.00),
    ('PMJAY-HBP-ORTHO-FRACTURE', 35000.00),
    ('PMJAY-HBP-ENT-TONSIL', 12000.00),
    ('PMJAY-HBP-ENT-FESS', 25000.00),
    ('PMJAY-HBP-NEURO-STROKE', 45000.00),
    ('PMJAY-HBP-NEURO-SPINE', 120000.00),
    ('PMJAY-HBP-PAED-NICU', 25000.00),
    ('PMJAY-HBP-PULMO-PNEUMONIA', 18000.00),
    ('PMJAY-HBP-EMER-TRAUMA', 40000.00),
    ('CGHS-CATARACT', 22000.00),
    ('CGHS-CHOLE', 42000.00),
    ('CGHS-APPEND', 28000.00),
    ('CGHS-HERNIA', 36000.00),
    ('CGHS-LSCS', 55000.00),
    ('CGHS-NORMAL-DELIVERY', 30000.00),
    ('CGHS-HYSTERECTOMY', 65000.00),
    ('CGHS-TURP', 55000.00),
    ('CGHS-TKR', 200000.00),
    ('CGHS-THR', 220000.00),
    ('CGHS-PTCA', 150000.00),
    ('CGHS-CABG', 250000.00),
    ('CGHS-DIALYSIS', 2200.00),
    ('CGHS-CHEMO', 25000.00),
    ('CGHS-MRI-BRAIN', 8000.00),
    ('CGHS-CT-HEAD', 3500.00),
    ('CGHS-ECHO', 1800.00),
    ('CGHS-HEALTH-CHECK', 5000.00),
    ('ESIC-NORMAL-DELIVERY', 22000.00),
    ('ESIC-LSCS', 45000.00),
    ('ESIC-CATARACT', 16000.00),
    ('ESIC-APPEND', 22000.00),
    ('ESIC-CHOLE', 28000.00),
    ('ESIC-HERNIA', 26000.00),
    ('ESIC-TURP', 38000.00),
    ('ESIC-TKR', 150000.00),
    ('ESIC-THR', 160000.00),
    ('ESIC-PTCA', 100000.00),
    ('ESIC-CABG', 180000.00),
    ('ESIC-DIALYSIS', 1800.00),
    ('ESIC-CHEMO', 18000.00),
    ('ESIC-HEALTH-CHECK', 3500.00),
    ('MJPJAY-MH-NORMAL-DELIVERY', 9000.00),
    ('MJPJAY-MH-LSCS', 18000.00),
    ('MJPJAY-MH-CATARACT', 15000.00),
    ('MJPJAY-MH-DIALYSIS', 2000.00),
    ('MJPJAY-MH-CHEMO', 16000.00),
    ('MJPJAY-MH-PTCA', 85000.00),
    ('MJPJAY-MH-TKR', 130000.00),
    ('MJPJAY-MH-CHOLE', 28000.00),
    ('MJPJAY-MH-APPEND', 24000.00),
    ('MJPJAY-MH-HERNIA', 29000.00),
    ('KASP-KL-NORMAL-DELIVERY', 12000.00),
    ('KASP-KL-LSCS', 22000.00),
    ('KASP-KL-CATARACT', 15000.00),
    ('KASP-KL-DIALYSIS', 2000.00),
    ('KASP-KL-CHEMO', 18000.00),
    ('KASP-KL-PTCA', 90000.00),
    ('KASP-KL-TKR', 140000.00),
    ('KASP-KL-CHOLE', 30000.00),
    ('DAK-DL-NORMAL-DELIVERY', 15000.00),
    ('DAK-DL-LSCS', 30000.00),
    ('DAK-DL-CATARACT', 18000.00),
    ('DAK-DL-DIALYSIS', 2200.00),
    ('DAK-DL-PTCA', 100000.00),
    ('DAK-DL-TKR', 150000.00),
    ('STATE-SCHEME-CATARACT', 18000.00),
    ('STATE-SCHEME-DIALYSIS', 2200.00),
    ('STATE-SCHEME-DELIVERY', 15000.00),
    ('STATE-SCHEME-CHEMO', 20000.00),
    ('STATE-SCHEME-TKR', 150000.00),
    ('PKG-HC-BASIC', 4999.00),
    ('PKG-HC-COMP', 9999.00),
    ('PKG-HC-EXEC', 19999.00),
    ('PKG-MAT-NORMAL', 45000.00),
    ('PKG-MAT-CSEC', 75000.00),
    ('PKG-CATARACT', 28000.00),
    ('PKG-TKR', 250000.00),
    ('PKG-THR', 275000.00),
    ('PKG-LAP-CHOLE', 65000.00),
    ('PKG-APPEND', 55000.00),
    ('PKG-HERNIA', 60000.00),
    ('PKG-TURP', 75000.00),
    ('PKG-ANGIO', 180000.00),
    ('PKG-DIALYSIS-MONTH', 24000.00),
    ('PKG-CHEMO-CYCLE', 35000.00),
    ('PKG-DAYCARE', 15000.00)
) AS v(code, price) ON v.code = p.code
WHERE NOT EXISTS (SELECT 1 FROM billing.package_version pv WHERE pv.package_id = p.id AND pv.package_version = 1);

-- 5b. Package rates on the scheme price lists (PM-JAY / CGHS / ESIC / state scheme)
WITH hstate AS (
    SELECT h.id AS hospital_id, CASE h.region WHEN 'Maharashtra' THEN 'MH' WHEN 'Kerala' THEN 'KL' WHEN 'Delhi' THEN 'DL' ELSE 'IN' END AS state_code
    FROM hospital_config.hospital h
), pkg AS (
    SELECT p.id, p.code, p.name, p.scheme, pv.price_qar
    FROM billing.billing_package p
    JOIN LATERAL (SELECT price_qar FROM billing.package_version v WHERE v.package_id = p.id AND v.is_active ORDER BY v.package_version DESC LIMIT 1) pv ON TRUE
    WHERE p.scheme IN ('PMJAY', 'CGHS', 'ESIC', 'MJPJAY', 'KASP', 'DAK', 'STATE_SCHEME')
)
INSERT INTO billing.price_list_item (price_list_id, code, name, category, package_id, price_qar, hsn_sac, tax_category, is_active)
SELECT pl.id, p.code, p.name, 'package', p.id, p.price_qar, '9993', 'EXEMPT_SERVICE', TRUE
FROM billing.price_list pl
JOIN hstate hs ON hs.hospital_id = pl.hospital_id
JOIN pkg p ON (
    p.scheme = pl.scheme
    OR (pl.scheme = 'STATE_SCHEME' AND p.scheme IN ('MJPJAY', 'KASP', 'DAK', 'STATE_SCHEME')
        AND (p.scheme = 'STATE_SCHEME' OR (p.scheme = 'MJPJAY' AND hs.state_code = 'MH') OR (p.scheme = 'KASP' AND hs.state_code = 'KL') OR (p.scheme = 'DAK' AND hs.state_code = 'DL')))
)
WHERE pl.scheme IN ('PMJAY', 'CGHS', 'ESIC', 'STATE_SCHEME')
  AND NOT EXISTS (SELECT 1 FROM billing.price_list_item x WHERE x.price_list_id = pl.id AND x.code = p.code);

-- 5a. Scheme rate ceilings per hospital (published package rates plus overall scheme ceilings)
WITH hstate AS (
    SELECT h.id AS hospital_id, CASE h.region WHEN 'Maharashtra' THEN 'MH' WHEN 'Kerala' THEN 'KL' WHEN 'Delhi' THEN 'DL' ELSE 'IN' END AS state_code
    FROM hospital_config.hospital h
), pkg AS (
    SELECT p.id, p.code, p.scheme, pv.price_qar, pv.effective_from
    FROM billing.billing_package p
    JOIN LATERAL (SELECT price_qar, effective_from FROM billing.package_version v WHERE v.package_id = p.id AND v.is_active ORDER BY v.package_version DESC LIMIT 1) pv ON TRUE
    WHERE p.scheme IN ('PMJAY', 'CGHS', 'ESIC', 'MJPJAY', 'KASP', 'DAK', 'STATE_SCHEME')
)
INSERT INTO insurance.scheme_rule (hospital_id, scheme_code, state_code, package_code, package_id, rate_ceiling_qar, effective_from, effective_to, is_active, notes)
SELECT hs.hospital_id, p.scheme, CASE p.scheme WHEN 'MJPJAY' THEN 'MH' WHEN 'KASP' THEN 'KL' WHEN 'DAK' THEN 'DL' ELSE hs.state_code END,
       p.code, p.id, p.price_qar, p.effective_from, DATE '2027-03-31', TRUE, 'Published scheme package rate ceiling'
FROM hstate hs
CROSS JOIN pkg p
WHERE (p.scheme NOT IN ('MJPJAY', 'KASP', 'DAK')
       OR (p.scheme = 'MJPJAY' AND hs.state_code = 'MH')
       OR (p.scheme = 'KASP' AND hs.state_code = 'KL')
       OR (p.scheme = 'DAK' AND hs.state_code = 'DL'))
ON CONFLICT DO NOTHING;

WITH hstate AS (
    SELECT h.id AS hospital_id, CASE h.region WHEN 'Maharashtra' THEN 'MH' WHEN 'Kerala' THEN 'KL' WHEN 'Delhi' THEN 'DL' ELSE 'IN' END AS state_code
    FROM hospital_config.hospital h
)
INSERT INTO insurance.scheme_rule (hospital_id, scheme_code, state_code, package_code, package_id, rate_ceiling_qar, effective_from, effective_to, is_active, notes)
SELECT hs.hospital_id, v.scheme_code, hs.state_code, NULL, NULL, v.ceiling, DATE '2026-04-01', DATE '2027-03-31', TRUE, v.notes
FROM hstate hs
CROSS JOIN (VALUES
    ('PMJAY', 500000, 'PM-JAY annual family floater ceiling per hospitalisation'),
    ('CGHS', 300000, 'CGHS overall package ceiling for empanelled hospitals'),
    ('ESIC', 200000, 'ESIC super-speciality treatment ceiling'),
    ('STATE_SCHEME', 400000, 'State scheme annual treatment ceiling'),
    ('AYUSHMAN', 500000, 'Ayushman Bharat empanelled scheme ceiling')
) AS v(scheme_code, ceiling, notes)
ON CONFLICT DO NOTHING;

-- 6. Payers, TPAs, government schemes and corporate insurers (with scheme and empanelment metadata)
INSERT INTO insurance.payer (hospital_id, code, name, payer_type, scheme_code, empanelment_id, state_code, contact_email, active)
SELECT h.id, v.code, v.name, v.payer_type, v.scheme_code, 'EMP-' || h.code || '-' || v.code,
       CASE v.code WHEN 'MJPJAY' THEN 'MH' WHEN 'KASP' THEN 'KL' WHEN 'DAK' THEN 'DL'
                    ELSE CASE h.region WHEN 'Maharashtra' THEN 'MH' WHEN 'Kerala' THEN 'KL' WHEN 'Delhi' THEN 'DL' ELSE 'IN' END END,
       v.contact_email, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('STAR', 'Star Health and Allied Insurance', 'CORPORATE', NULL, 'tpa.desk@starhealth.in'),
    ('HDFC', 'HDFC ERGO General Insurance', 'CORPORATE', NULL, 'health.claims@hdfcergo.com'),
    ('NEWIND', 'New India Assurance', 'GOVERNMENT', NULL, 'health@newindia.co.in'),
    ('NATINS', 'National Insurance Company', 'GOVERNMENT', NULL, 'health@nationalinsurance.co.in'),
    ('MEDIASSIST', 'Medi Assist Healthcare TPA', 'TPA', NULL, 'claims@mediassist.in'),
    ('CGHS', 'Central Government Health Scheme (CGHS)', 'CGHS', 'CGHS', 'cghs@nic.in'),
    ('PMJAY', 'Ayushman Bharat PM-JAY', 'PMJAY', 'PMJAY', 'pmjay@nha.gov.in'),
    ('ESIC', 'Employees State Insurance Corporation', 'GOVERNMENT', 'ESIC', 'esic@esic.gov.in'),
    ('BAJAJ', 'Bajaj Allianz General Insurance', 'CORPORATE', NULL, 'health.claims@bajajallianz.co.in'),
    ('ICICI', 'ICICI Lombard General Insurance', 'CORPORATE', NULL, 'health.claims@icicilombard.com'),
    ('NIVA', 'Niva Bupa Health Insurance', 'CORPORATE', NULL, 'claims@nivabupa.com'),
    ('CARE', 'Care Health Insurance', 'CORPORATE', NULL, 'claims@careinsurance.com'),
    ('TATAAIG', 'Tata AIG General Insurance', 'CORPORATE', NULL, 'health.claims@tataaig.com'),
    ('RELIANCE', 'Reliance General Insurance', 'CORPORATE', NULL, 'health@reliancegeneral.co.in'),
    ('ACKO', 'ACKO General Insurance', 'CORPORATE', NULL, 'claims@acko.com'),
    ('DIGIT', 'Go Digit General Insurance', 'CORPORATE', NULL, 'claims@godigit.com'),
    ('UNITED', 'United India Insurance', 'GOVERNMENT', NULL, 'health@uiic.co.in'),
    ('ORIENTAL', 'Oriental Insurance Company', 'GOVERNMENT', NULL, 'health@orientalinsurance.org.in'),
    ('PARAMOUNT', 'Paramount Health Services TPA', 'TPA', NULL, 'claims@paramounttpa.com'),
    ('VIDAL', 'Vidal Health TPA', 'TPA', NULL, 'claims@vidalhealthtpa.com'),
    ('HEALTHINDIA', 'Health India TPA', 'TPA', NULL, 'claims@healthindiatpa.com'),
    ('RAKSHA', 'Raksha Health Insurance TPA', 'TPA', NULL, 'claims@rakshatpa.com'),
    ('FHPL', 'Family Health Plan TPA', 'TPA', NULL, 'claims@fhpl.net'),
    ('MDINDIA', 'MDIndia Health Insurance TPA', 'TPA', NULL, 'claims@mdindia.com'),
    ('MJPJAY', 'Mahatma Jyotiba Phule Jan Arogya Yojana', 'GOVERNMENT', 'MJPJAY', 'mjpay@maharashtra.gov.in'),
    ('KASP', 'Karunya Arogya Suraksha Padhathi', 'GOVERNMENT', 'KASP', 'kasp@kerala.gov.in'),
    ('DAK', 'Delhi Arogya Kosh', 'GOVERNMENT', 'DAK', 'dak@delhi.gov.in'),
    ('AYUSHMAN', 'Ayushman Bharat Empanelled Scheme', 'GOVERNMENT', 'AYUSHMAN', 'ayushman@nha.gov.in')
) AS v(code, name, payer_type, scheme_code, contact_email)
ON CONFLICT (hospital_id, code) DO NOTHING;

-- 7. Employees / consultants across departments (DEMO full roster, localised branch rosters)
INSERT INTO master_data.employee (hospital_id, code, first_name, last_name, gender, date_of_birth, phone, email, designation, department, qualification, license_number, license_expiry, is_active, user_id)
SELECT h.id, v.code, v.first_name, v.last_name, v.gender, v.dob::date, v.phone, v.email, v.designation, v.department, v.qualification, v.license_number, v.license_expiry::date, TRUE,
       CASE WHEN v.user_email IS NULL THEN NULL ELSE (
           SELECT u.id FROM identity.user u WHERE LOWER(u.email) = LOWER(v.user_email)
             AND NOT EXISTS (SELECT 1 FROM master_data.employee e2 WHERE e2.hospital_id = h.id AND e2.user_id = u.id)
           LIMIT 1) END
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('DOC-1', 'Arjun', 'Menon', 'male', '1981-04-12', '+91 98220 11001', 'arjun.menon@squamed.in', 'Consultant Physician', 'General Medicine', 'MBBS, MD (Internal Medicine)', 'RMP-1001', '2028-12-31', 'doctor@demo.squamed.local'),
    ('DOC-2', 'Kavita', 'Deshmukh', 'female', '1979-09-23', '+91 98220 11002', 'kavita.deshpukh@squamed.in', 'Consultant Cardiologist', 'Cardiology', 'MBBS, MD, DM (Cardiology)', 'RMP-1002', '2028-11-30', NULL),
    ('DOC-3', 'Rohan', 'Kulkarni', 'male', '1982-01-17', '+91 98220 11003', 'rohan.kulkarni@squamed.in', 'Consultant Neurologist', 'Neurology', 'MBBS, MD, DM (Neurology)', 'RMP-1003', '2028-10-31', NULL),
    ('DOC-4', 'Sneha', 'Iyer', 'female', '1984-06-05', '+91 98220 11004', 'sneha.iyer@squamed.in', 'Consultant Obstetrician & Gynaecologist', 'Obstetrics & Gynaecology', 'MBBS, MS (OBG)', 'RMP-1004', '2028-09-30', NULL),
    ('DOC-5', 'Vikram', 'Patil', 'male', '1978-11-02', '+91 98220 11005', 'vikram.patil@squamed.in', 'Consultant Orthopaedic Surgeon', 'Orthopaedics', 'MBBS, MS (Orthopaedics)', 'RMP-1005', '2028-08-31', 'surgeon@demo.squamed.local'),
    ('DOC-6', 'Ananya', 'Reddy', 'female', '1985-03-14', '+91 98220 11006', 'ananya.reddy@squamed.in', 'Consultant Paediatrician', 'Paediatrics & NICU', 'MBBS, MD (Paediatrics)', 'RMP-1006', '2028-07-31', NULL),
    ('DOC-7', 'Imran', 'Shaikh', 'male', '1980-08-21', '+91 98220 11007', 'imran.shaikh@squamed.in', 'Consultant Nephrologist', 'Nephrology & Dialysis', 'MBBS, MD, DM (Nephrology)', 'RMP-1007', '2028-06-30', NULL),
    ('DOC-8', 'Meera', 'Nair', 'female', '1983-12-09', '+91 98220 11008', 'meera.nair@squamed.in', 'Consultant Oncologist', 'Oncology', 'MBBS, MD, DM (Medical Oncology)', 'RMP-1008', '2028-05-31', NULL),
    ('DOC-9', 'Sanjay', 'Gupta', 'male', '1977-07-19', '+91 98220 11009', 'sanjay.gupta@squamed.in', 'Consultant Anaesthesiologist', 'Anaesthesiology', 'MBBS, MD (Anaesthesiology)', 'RMP-1009', '2028-04-30', 'anaesthetist@demo.squamed.local'),
    ('DOC-10', 'Priya', 'Sharma', 'female', '1981-02-27', '+91 98220 11010', 'priya.sharma@squamed.in', 'Consultant Radiologist', 'Radiology', 'MBBS, MD (Radiology)', 'RMP-1010', '2028-03-31', 'radiology@demo.squamed.local'),
    ('DOC-11', 'Neha', 'Joshi', 'female', '1984-10-16', '+91 98220 11011', 'neha.joshi@squamed.in', 'Consultant Pathologist', 'Pathology', 'MBBS, MD (Pathology)', 'RMP-1011', '2028-02-28', 'pathologist@demo.squamed.local'),
    ('DOC-12', 'Uday', 'Kulkarni', 'male', '1979-05-11', '+91 98220 11012', 'uday.kulkarni@squamed.in', 'Consultant Urologist', 'Urology', 'MBBS, MS, MCh (Urology)', 'RMP-1012', '2028-12-31', NULL),
    ('DOC-13', 'Shalini', 'Menon', 'female', '1982-08-30', '+91 98220 11013', 'shalini.menon@squamed.in', 'Consultant Pulmonologist', 'Pulmonology', 'MBBS, MD (Pulmonary Medicine)', 'RMP-1013', '2028-12-31', NULL),
    ('DOC-14', 'Harish', 'Pai', 'male', '1978-02-08', '+91 98220 11014', 'harish.pai@squamed.in', 'Consultant Gastroenterologist', 'Gastroenterology', 'MBBS, MD, DM (Gastroenterology)', 'RMP-1014', '2028-12-31', NULL),
    ('DOC-15', 'Ritu', 'Agarwal', 'female', '1983-06-25', '+91 98220 11015', 'ritu.agarwal@squamed.in', 'Consultant Endocrinologist', 'Endocrinology', 'MBBS, MD, DM (Endocrinology)', 'RMP-1015', '2028-12-31', NULL),
    ('DOC-16', 'Sameera', 'Reddy', 'female', '1984-04-03', '+91 98220 11016', 'sameera.reddy@squamed.in', 'Consultant Rheumatologist', 'Rheumatology', 'MBBS, MD (Rheumatology)', 'RMP-1016', '2028-12-31', NULL),
    ('DOC-17', 'Nilesh', 'Gupta', 'male', '1980-09-15', '+91 98220 11017', 'nilesh.gupta@squamed.in', 'Consultant Plastic Surgeon', 'Plastic & Reconstructive Surgery', 'MBBS, MS, MCh (Plastic Surgery)', 'RMP-1017', '2028-12-31', NULL),
    ('DOC-18', 'Anjali', 'Bose', 'female', '1985-11-20', '+91 98220 11018', 'anjali.bose@squamed.in', 'Consultant Psychiatrist', 'Psychiatry', 'MBBS, MD (Psychiatry)', 'RMP-1018', '2028-12-31', NULL),
    ('DOC-19', 'Karan', 'Malhotra', 'male', '1982-07-07', '+91 98220 11019', 'karan.malhotra@squamed.in', 'Consultant Dermatologist', 'Dermatology', 'MBBS, MD (Dermatology)', 'RMP-1019', '2028-12-31', NULL),
    ('DOC-20', 'Sneha', 'Kapoor', 'female', '1981-12-01', '+91 98220 11020', 'sneha.kapoor@squamed.in', 'Consultant ENT Surgeon', 'ENT', 'MBBS, MS (ENT)', 'RMP-1020', '2028-12-31', NULL),
    ('DOC-21', 'Vivek', 'Nair', 'male', '1979-10-22', '+91 98220 11021', 'vivek.nair@squamed.in', 'Consultant Ophthalmologist', 'Ophthalmology', 'MBBS, MS (Ophthalmology)', 'RMP-1021', '2028-12-31', NULL),
    ('DOC-22', 'Priyanka', 'Jain', 'female', '1986-03-19', '+91 98220 11022', 'priyanka.jain@squamed.in', 'Consultant Dentist', 'Dental', 'BDS, MDS (Conservative Dentistry)', 'DCI-1022', '2028-12-31', NULL),
    ('DOC-23', 'Farhan', 'Ali', 'male', '1983-05-29', '+91 98220 11023', 'farhan.ali@squamed.in', 'Consultant Emergency Physician', 'Emergency', 'MBBS, MD (Emergency Medicine)', 'RMP-1023', '2028-12-31', NULL),
    ('DOC-24', 'Deepa', 'Krishnan', 'female', '1981-01-31', '+91 98220 11024', 'deepa.krishnan@squamed.in', 'Consultant Intensivist', 'Critical Care & ICU', 'MBBS, MD, IDCCM', 'RMP-1024', '2028-12-31', NULL),
    ('DOC-25', 'Arvind', 'Pillai', 'male', '1978-08-18', '+91 98220 11025', 'arvind.pillai@squamed.in', 'Consultant General Surgeon', 'General Surgery', 'MBBS, MS (General Surgery)', 'RMP-1025', '2028-12-31', NULL),
    ('DOC-26', 'Manisha', 'Deshpande', 'female', '1984-02-14', '+91 98220 11026', 'manisha.deshpande@squamed.in', 'Consultant Oncologist', 'Oncology', 'MBBS, MD (Radiation Oncology)', 'RMP-1026', '2028-12-31', NULL),
    ('EXEC-1', 'Kavita', 'Krishnan', 'female', '1974-09-12', '+91 98220 12001', 'kavita.krishnan@squamed.in', 'Chief Executive Officer', 'Executive - chief executive', 'MBA (Healthcare Management)', NULL, NULL, 'ceo@demo.squamed.local'),
    ('EXEC-2', 'Sandeep', 'Bhatia', 'male', '1976-03-08', '+91 98220 12002', 'sandeep.bhatia@squamed.in', 'Chief Financial Officer', 'Executive - finance', 'CA, MBA (Finance)', NULL, NULL, 'cfo@demo.squamed.local'),
    ('EXEC-3', 'Meenakshi', 'Rao', 'female', '1972-11-25', '+91 98220 12003', 'meenakshi.rao@squamed.in', 'Chief Medical Officer', 'Executive - medical', 'MBBS, MS (General Surgery)', 'RMP-1027', '2028-12-31', 'cmo@demo.squamed.local'),
    ('EXEC-4', 'Arvind', 'Menon', 'male', '1977-06-17', '+91 98220 12004', 'arvind.menon@squamed.in', 'Chief Operating Officer', 'Executive - operations', 'MBA (Operations)', NULL, NULL, 'coo@demo.squamed.local'),
    ('EXEC-5', 'Anil', 'Deshpande', 'male', '1980-04-22', '+91 98220 12005', 'anil.deshpande@squamed.in', 'Hospital Administrator', 'Hospital administration', 'MHA', NULL, NULL, 'hospital.admin@demo.squamed.local'),
    ('HR-1', 'Meenakshi', 'Iyer', 'female', '1986-08-11', '+91 98220 12006', 'meenakshi.iyer@squamed.in', 'HR Manager', 'Human resources', 'MBA (HR)', NULL, NULL, 'hr@demo.squamed.local'),
    ('PROC-1', 'Deepak', 'Joshi', 'male', '1983-01-29', '+91 98220 12007', 'deepak.joshi@squamed.in', 'Procurement Officer', 'Procurement', 'MBA (Materials Management)', NULL, NULL, 'procurement@demo.squamed.local'),
    ('CSSD-1', 'Sandeep', 'Yadav', 'male', '1988-05-13', '+91 98220 12008', 'sandeep.yadav@squamed.in', 'CSSD Technician', 'CSSD / sterile services', 'Diploma in Sterile Services', NULL, NULL, 'cssd@demo.squamed.local'),
    ('QA-1', 'Shalini', 'Nair', 'female', '1984-10-06', '+91 98220 12009', 'shalini.nair@squamed.in', 'Quality Manager', 'Quality and safety', 'MHA, NABH Assessor', NULL, NULL, 'qms@demo.squamed.local'),
    ('TPA-1', 'Ashwini', 'Deshmukh', 'female', '1989-02-20', '+91 98220 12010', 'ashwini.deshpukh@squamed.in', 'TPA & Insurance Desk', 'TPA and insurance desk', 'BCom', NULL, NULL, 'tpa@demo.squamed.local'),
    ('MRD-1', 'Rekha', 'Menon', 'female', '1985-07-14', '+91 98220 12011', 'rekha.menon@squamed.in', 'Medical Records Officer', 'Medical records (MRD)', 'BSc (Medical Records)', NULL, NULL, 'mrd@demo.squamed.local'),
    ('RMO-1', 'Nikhil', 'Rao', 'male', '1991-03-05', '+91 98220 12012', 'nikhil.rao@squamed.in', 'Resident Medical Officer', 'Duty doctor / RMO', 'MBBS', 'RMP-2001', '2028-12-31', 'rmo@demo.squamed.local'),
    ('RMO-2', 'Pooja', 'Kulkarni', 'female', '1992-09-17', '+91 98220 12013', 'pooja.kulkarni@squamed.in', 'Resident Medical Officer', 'Duty doctor / RMO', 'MBBS', 'RMP-2002', '2028-12-31', NULL),
    ('RES-1', 'Aditi', 'Shah', 'female', '1995-06-28', '+91 98220 12014', 'aditi.shah@squamed.in', 'Resident Doctor', 'Resident doctors', 'MBBS', 'RMP-2003', '2028-12-31', 'resident@demo.squamed.local'),
    ('RES-2', 'Rahul', 'Nair', 'male', '1994-12-10', '+91 98220 12015', 'rahul.nair@squamed.in', 'Resident Doctor', 'Resident doctors', 'MBBS', 'RMP-2004', '2028-12-31', NULL),
    ('RES-3', 'Sneha', 'Verma', 'female', '1996-04-21', '+91 98220 12016', 'sneha.verma@squamed.in', 'Resident Doctor', 'Resident doctors', 'MBBS', 'RMP-2005', '2028-12-31', NULL),
    ('CONS-1', 'Prakash', 'Kulkarni', 'male', '1975-02-16', '+91 98220 12017', 'prakash.kulkarni@squamed.in', 'Visiting Consultant', 'Visiting consultants', 'MBBS, MS (Orthopaedics)', 'RMP-2006', '2028-12-31', 'visiting.consultant@demo.squamed.local'),
    ('ADM-1', 'Suresh', 'Chawla', 'male', '1987-04-09', '+91 98220 12018', 'suresh.chawla@squamed.in', 'Front Office Executive', 'Reception and triage', 'BCom', NULL, NULL, 'billing@demo.squamed.local'),
    ('ADM-2', 'Snehal', 'Patil', 'female', '1990-11-23', '+91 98220 12019', 'snehal.patil@squamed.in', 'Admission & Discharge Desk', 'Admission and discharge desk', 'BCom', NULL, NULL, 'admission@demo.squamed.local'),
    ('ADM-3', 'Priya', 'Kulkarni', 'female', '1993-05-02', '+91 98220 12020', 'priya.kulkarni@squamed.in', 'Receptionist', 'Reception and triage', 'BA', NULL, NULL, 'reception@demo.squamed.local'),
    ('NUR-1', 'Lakshmi', 'Pillai', 'female', '1980-08-12', '+91 98220 13001', 'lakshmi.pillai@squamed.in', 'Nursing Superintendent', 'Ward nursing', 'GNM, BSc Nursing', 'MH-NUR-1001', '2028-12-31', 'nurse@demo.squamed.local'),
    ('NUR-2', 'Fatima', 'Khan', 'female', '1988-03-27', '+91 98220 13002', 'fatima.khan@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'GNM', 'MH-NUR-1002', '2028-12-31', NULL),
    ('NUR-3', 'Deepa', 'Das', 'female', '1989-10-15', '+91 98220 13003', 'deepa.das@squamed.in', 'Staff Nurse - Maternity', 'Obstetrics & Gynaecology', 'GNM', 'MH-NUR-1003', '2028-12-31', NULL),
    ('NUR-4', 'Pooja', 'Verma', 'female', '1990-06-08', '+91 98220 13004', 'pooja.verma@squamed.in', 'Staff Nurse - Paediatrics', 'Paediatrics & NICU', 'GNM', 'MH-NUR-1004', '2028-12-31', NULL),
    ('NUR-5', 'Anjali', 'More', 'female', '1991-01-19', '+91 98220 13005', 'anjali.more@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'BSc Nursing', 'MH-NUR-1005', '2028-12-31', NULL),
    ('NUR-6', 'Shweta', 'Jadhav', 'female', '1992-07-24', '+91 98220 13006', 'shweta.jadhav@squamed.in', 'Staff Nurse - OT', 'Operation theatre', 'GNM', 'MH-NUR-1006', '2028-12-31', NULL),
    ('NUR-7', 'Kavita', 'Pawar', 'female', '1993-04-30', '+91 98220 13007', 'kavita.pawar@squamed.in', 'Staff Nurse - Emergency', 'Emergency', 'GNM', 'MH-NUR-1007', '2028-12-31', NULL),
    ('NUR-8', 'Rupali', 'Shinde', 'female', '1987-12-11', '+91 98220 13008', 'rupali.shinde@squamed.in', 'Staff Nurse - Dialysis', 'Nephrology & Dialysis', 'GNM, Dialysis Technician', 'MH-NUR-1008', '2028-12-31', NULL),
    ('NUR-9', 'Neha', 'Gaikwad', 'female', '1994-02-06', '+91 98220 13009', 'neha.gaikwad@squamed.in', 'Staff Nurse - Oncology', 'Oncology', 'BSc Nursing, Chemo Certification', 'MH-NUR-1009', '2028-12-31', NULL),
    ('NUR-10', 'Manisha', 'Sawant', 'female', '1990-09-21', '+91 98220 13010', 'manisha.sawant@squamed.in', 'Staff Nurse - General Ward', 'General Medicine', 'GNM', 'MH-NUR-1010', '2028-12-31', NULL),
    ('PHAR-1', 'Ravi', 'Kulkarni', 'male', '1984-05-18', '+91 98220 14001', 'ravi.kulkarni@squamed.in', 'Chief Pharmacist', 'Pharmacy', 'BPharm', 'MH-PHARM-2001', '2028-12-31', 'pharmacy@demo.squamed.local'),
    ('PHAR-2', 'Manoj', 'Kamble', 'male', '1990-08-02', '+91 98220 14002', 'manoj.kamble@squamed.in', 'Pharmacy Assistant', 'Pharmacy', 'DPharm', NULL, NULL, 'pharmacy.assistant@demo.squamed.local'),
    ('PHAR-3', 'Sneha', 'Patil', 'female', '1992-12-14', '+91 98220 14003', 'sneha.patil@squamed.in', 'Clinical Pharmacist', 'Pharmacy', 'PharmD', 'MH-PHARM-2002', '2028-12-31', NULL),
    ('LAB-1', 'Sunita', 'Rao', 'female', '1985-01-25', '+91 98220 15001', 'sunita.rao@squamed.in', 'Senior Lab Technician', 'Pathology', 'DMLT', 'MH-LAB-3001', '2028-12-31', 'lab@demo.squamed.local'),
    ('LAB-2', 'Kiran', 'Joshi', 'female', '1991-06-30', '+91 98220 15002', 'kiran.joshi@squamed.in', 'Lab Technician', 'Pathology', 'BSc MLT', 'MH-LAB-3002', '2028-12-31', NULL),
    ('LAB-3', 'Amit', 'Deshmukh', 'male', '1993-03-11', '+91 98220 15003', 'amit.deshpukh@squamed.in', 'Phlebotomist', 'Phlebotomy', 'DMLT', NULL, NULL, 'phlebotomist@demo.squamed.local'),
    ('RAD-1', 'Amit', 'Singh', 'male', '1987-09-09', '+91 98220 15004', 'amit.singh@squamed.in', 'Radiographer', 'Radiology', 'BSc Radiography', 'MH-RAD-4001', '2028-12-31', 'radiology.tech@demo.squamed.local'),
    ('RAD-2', 'Ritu', 'Sharma', 'female', '1992-04-18', '+91 98220 15005', 'ritu.sharma@squamed.in', 'Radiology Technician', 'Radiology', 'BSc Radiography', 'MH-RAD-4002', '2028-12-31', NULL),
    ('OT-1', 'Sagar', 'More', 'male', '1990-10-05', '+91 98220 15006', 'sagar.more@squamed.in', 'OT Technician', 'Operation theatre', 'Diploma in OT Technology', NULL, NULL, 'ot.technician@demo.squamed.local'),
    ('BME-1', 'Kiran', 'Shinde', 'male', '1988-02-12', '+91 98220 15007', 'kiran.shinde@squamed.in', 'Biomedical Engineer', 'Biomedical engineering', 'BE (Biomedical Engineering)', NULL, NULL, 'biomedical@demo.squamed.local'),
    ('BLOOD-1', 'Kavita', 'Rane', 'female', '1989-07-27', '+91 98220 15008', 'kavita.rane@squamed.in', 'Blood Bank Technician', 'Blood bank', 'DMLT, Blood Bank Technician', NULL, NULL, 'bloodbank@demo.squamed.local'),
    ('TRANS-1', 'Sameer', 'Joshi', 'male', '1986-05-21', '+91 98220 15009', 'sameer.joshi@squamed.in', 'Transplant Coordinator', 'Transplant coordination', 'BSc, Transplant Coordination', NULL, NULL, 'transplant@demo.squamed.local'),
    ('INF-1', 'Divya', 'Pillai', 'female', '1988-11-08', '+91 98220 15010', 'divya.pillai@squamed.in', 'Infection Control Nurse', 'Infection control', 'GNM, CIC', 'MH-NUR-1011', '2028-12-31', 'infection.control@demo.squamed.local'),
    ('NABH-1', 'Shweta', 'Nair', 'female', '1986-04-02', '+91 98220 15011', 'shweta.nair@squamed.in', 'NABH Coordinator', 'NABH coordination', 'MHA', NULL, NULL, 'nabh@demo.squamed.local'),
    ('DPO-1', 'Anjali', 'Kulkarni', 'female', '1983-12-19', '+91 98220 15012', 'anjali.kulkarni@squamed.in', 'Data Protection Officer', 'Data protection office', 'LLB, CIPP', NULL, NULL, 'dpo@demo.squamed.local'),
    ('THER-1', 'Pooja', 'Nair', 'female', '1990-03-15', '+91 98220 15013', 'pooja.nair@squamed.in', 'Physiotherapist', 'Physiotherapy', 'BPT', 'MH-PT-5001', '2028-12-31', 'therapist@demo.squamed.local'),
    ('THER-2', 'Rohit', 'Deshmukh', 'male', '1991-08-23', '+91 98220 15014', 'rohit.deshpukh@squamed.in', 'Physiotherapist', 'Physiotherapy', 'MPT (Orthopaedics)', 'MH-PT-5002', '2028-12-31', NULL),
    ('FIN-1', 'Nilesh', 'Bhatt', 'male', '1982-07-04', '+91 98220 16001', 'nilesh.bhatt@squamed.in', 'Finance Manager', 'Finance', 'MBA Finance, CA', NULL, NULL, 'finance@demo.squamed.local'),
    ('FIN-2', 'Rekha', 'Iyer', 'female', '1988-01-16', '+91 98220 16002', 'rekha.iyer@squamed.in', 'Accounts Executive', 'Finance', 'MCom', NULL, NULL, NULL),
    ('BILL-1', 'Manoj', 'Tiwari', 'male', '1984-06-12', '+91 98220 16003', 'manoj.tiwari@squamed.in', 'Billing Supervisor', 'Billing supervision', 'MCom', NULL, NULL, 'billing.supervisor@demo.squamed.local'),
    ('BILL-2', 'Neha', 'Kulkarni', 'female', '1992-10-29', '+91 98220 16004', 'neha.kulkarni@squamed.in', 'Billing Staff', 'Billing', 'BCom', NULL, NULL, NULL),
    ('CASH-1', 'Kiran', 'Patil', 'female', '1991-04-07', '+91 98220 16005', 'kiran.patil@squamed.in', 'Cashier', 'Cashier desk', 'BCom', NULL, NULL, 'cashier@demo.squamed.local'),
    ('COD-1', 'Divya', 'Menon', 'female', '1989-09-03', '+91 98220 16006', 'divya.menon@squamed.in', 'Medical Coder', 'Medical coding', 'BSc, CPC', NULL, NULL, 'coder@demo.squamed.local'),
    ('CC-1', 'Shreya', 'Iyer', 'female', '1994-01-22', '+91 98220 16007', 'shreya.iyer@squamed.in', 'Contact Centre Agent', 'Contact centre', 'BA', NULL, NULL, 'contact.centre@demo.squamed.local'),
    ('PX-1', 'Neelam', 'Joshi', 'female', '1988-05-19', '+91 98220 16008', 'neelam.joshi@squamed.in', 'Patient Experience Officer', 'Patient experience', 'MBA', NULL, NULL, 'patient.experience@demo.squamed.local'),
    ('FAC-1', 'Rajendra', 'Pawar', 'male', '1980-10-11', '+91 98220 16009', 'rajendra.pawar@squamed.in', 'Facilities Officer', 'Facilities', 'Diploma (Electrical)', NULL, NULL, 'facilities@demo.squamed.local'),
    ('KIT-1', 'Suresh', 'Kamble', 'male', '1985-02-26', '+91 98220 16010', 'suresh.kamble@squamed.in', 'Kitchen Staff', 'Kitchen / dietary', 'Diploma (Catering)', NULL, NULL, 'kitchen@demo.squamed.local'),
    ('IT-1', 'Rahul', 'Verma', 'male', '1987-08-14', '+91 98220 16011', 'rahul.verma@squamed.in', 'IT Administrator', 'IT / system administration', 'BCA', NULL, NULL, 'sysadmin@demo.squamed.local'),
    ('DEPT-1', 'Sneha', 'Kulkarni', 'female', '1989-12-01', '+91 98220 16012', 'sneha.kulkarni@squamed.in', 'Department Administrator', 'Department administration', 'MBA', NULL, NULL, 'dept.admin@demo.squamed.local'),
    ('SEC-1', 'Vijay', 'Chavan', 'male', '1982-03-17', '+91 98220 16013', 'vijay.chavan@squamed.in', 'Security Officer', 'Security', 'BA, Security Supervisor', NULL, NULL, 'security@demo.squamed.local'),
    ('EMT-1', 'Ganesh', 'Pawar', 'male', '1989-06-23', '+91 98220 16014', 'ganesh.pawar@squamed.in', 'Ambulance EMT', 'Ambulance services', 'Diploma in Emergency Care', NULL, NULL, 'ambulance@demo.squamed.local'),
    ('HK-1', 'Sunil', 'Gaikwad', 'male', '1983-09-28', '+91 98220 16015', 'sunil.gaikwad@squamed.in', 'Housekeeping Supervisor', 'Housekeeping', 'SSC', NULL, NULL, 'housekeeping@demo.squamed.local')
) AS v(code, first_name, last_name, gender, dob, phone, email, designation, department, qualification, license_number, license_expiry, user_email)
WHERE h.code NOT IN ('DEMO-KOCHI', 'DEMO-DELHI')
ON CONFLICT (hospital_id, code) DO NOTHING;

INSERT INTO master_data.employee (hospital_id, code, first_name, last_name, gender, date_of_birth, phone, email, designation, department, qualification, license_number, license_expiry, is_active, user_id)
SELECT h.id, v.code, v.first_name, v.last_name, v.gender, v.dob::date, v.phone, v.email, v.designation, v.department, v.qualification, v.license_number, v.license_expiry::date, TRUE,
       CASE WHEN v.user_email IS NULL THEN NULL ELSE (
           SELECT u.id FROM identity.user u WHERE LOWER(u.email) = LOWER(v.user_email)
             AND NOT EXISTS (SELECT 1 FROM master_data.employee e2 WHERE e2.hospital_id = h.id AND e2.user_id = u.id)
           LIMIT 1) END
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('DOC-1', 'Anand', 'Krishnan', 'male', '1980-03-15', '+91 98470 11001', 'anand.krishnan@squamed.in', 'Consultant Physician', 'General Medicine', 'MBBS, MD (Internal Medicine)', 'RMP-B1001', '2028-12-31', 'doctor.kochi@demo.squamed.local'),
    ('DOC-2', 'Lakshmi', 'Menon', 'female', '1979-07-22', '+91 98470 11002', 'lakshmi.menon@squamed.in', 'Consultant Cardiologist', 'Cardiology', 'MBBS, MD, DM (Cardiology)', 'RMP-B1002', '2028-12-31', NULL),
    ('DOC-3', 'Sreejith', 'Nair', 'male', '1982-01-11', '+91 98470 11003', 'sreejith.nair@squamed.in', 'Consultant Neurologist', 'Neurology', 'MBBS, MD, DM (Neurology)', 'RMP-B1003', '2028-12-31', NULL),
    ('DOC-4', 'Anitha', 'Pillai', 'female', '1984-05-19', '+91 98470 11004', 'anitha.pillai@squamed.in', 'Consultant Obstetrician & Gynaecologist', 'Obstetrics & Gynaecology', 'MBBS, MS (OBG)', 'RMP-B1004', '2028-12-31', NULL),
    ('DOC-5', 'Bindu', 'Thomas', 'male', '1978-10-05', '+91 98470 11005', 'bindu.thomas@squamed.in', 'Consultant Orthopaedic Surgeon', 'Orthopaedics', 'MBBS, MS (Orthopaedics)', 'RMP-B1005', '2028-12-31', NULL),
    ('DOC-6', 'Joseph', 'Mathew', 'female', '1985-02-27', '+91 98470 11006', 'joseph.mathew@squamed.in', 'Consultant Paediatrician', 'Paediatrics & NICU', 'MBBS, MD (Paediatrics)', 'RMP-B1006', '2028-12-31', NULL),
    ('DOC-7', 'Prakash', 'Varma', 'male', '1980-08-14', '+91 98470 11007', 'prakash.varma@squamed.in', 'Consultant Nephrologist', 'Nephrology & Dialysis', 'MBBS, MD, DM (Nephrology)', 'RMP-B1007', '2028-12-31', NULL),
    ('DOC-8', 'Sreeja', 'Krishnan', 'female', '1983-11-30', '+91 98470 11008', 'sreeja.krishnan@squamed.in', 'Consultant Oncologist', 'Oncology', 'MBBS, MD, DM (Medical Oncology)', 'RMP-B1008', '2028-12-31', NULL),
    ('DOC-9', 'Ramesh', 'Nambiar', 'male', '1977-06-16', '+91 98470 11009', 'ramesh.nambiar@squamed.in', 'Consultant Anaesthesiologist', 'Anaesthesiology', 'MBBS, MD (Anaesthesiology)', 'RMP-B1009', '2028-12-31', NULL),
    ('DOC-10', 'Ajith', 'Kumar', 'female', '1981-01-24', '+91 98470 11010', 'ajith.kumar@squamed.in', 'Consultant Radiologist', 'Radiology', 'MBBS, MD (Radiology)', 'RMP-B1010', '2028-12-31', 'radiologist.kochi@demo.squamed.local'),
    ('DOC-11', 'Geetha', 'Menon', 'female', '1984-09-09', '+91 98470 11011', 'geetha.menon@squamed.in', 'Consultant Pathologist', 'Pathology', 'MBBS, MD (Pathology)', 'RMP-B1011', '2028-12-31', 'pathologist.kochi@demo.squamed.local'),
    ('DOC-25', 'Vijay', 'Menon', 'male', '1978-04-12', '+91 98470 11025', 'vijay.menon@squamed.in', 'Consultant General Surgeon', 'General Surgery', 'MBBS, MS (General Surgery)', 'RMP-B1025', '2028-12-31', NULL),
    ('EXEC-1', 'Rejitha', 'Nair', 'female', '1974-05-10', '+91 98470 12001', 'rejitha.nair@squamed.in', 'Chief Executive Officer', 'Executive - chief executive', 'MBA (Healthcare Management)', NULL, NULL, NULL),
    ('EXEC-2', 'Suresh', 'Nair', 'male', '1976-01-18', '+91 98470 12002', 'suresh.nair@squamed.in', 'Chief Financial Officer', 'Executive - finance', 'CA, MBA (Finance)', NULL, NULL, 'finance.kochi@demo.squamed.local'),
    ('EXEC-3', 'Hari', 'Kumar', 'female', '1972-09-28', '+91 98470 12003', 'hari.kumar@squamed.in', 'Chief Medical Officer', 'Executive - medical', 'MBBS, MS (General Surgery)', 'RMP-B1027', '2028-12-31', NULL),
    ('EXEC-4', 'George', 'Varghese', 'male', '1977-04-21', '+91 98470 12004', 'george.varghese@squamed.in', 'Chief Operating Officer', 'Executive - operations', 'MBA (Operations)', NULL, NULL, NULL),
    ('HR-1', 'Anupama', 'Pillai', 'female', '1986-06-13', '+91 98470 12006', 'anupama.pillai@squamed.in', 'HR Manager', 'Human resources', 'MBA (HR)', NULL, NULL, NULL),
    ('PROC-1', 'Rajesh', 'Nair', 'male', '1983-03-07', '+91 98470 12007', 'rajesh.nair@squamed.in', 'Procurement Officer', 'Procurement', 'MBA (Materials Management)', NULL, NULL, NULL),
    ('QA-1', 'Shyam', 'Krishnan', 'female', '1984-08-16', '+91 98470 12009', 'shyam.krishnan@squamed.in', 'Quality Manager', 'Quality and safety', 'MHA', NULL, NULL, NULL),
    ('TPA-1', 'Neethu', 'Menon', 'female', '1989-04-23', '+91 98470 12010', 'neethu.menon@squamed.in', 'TPA & Insurance Desk', 'TPA and insurance desk', 'BCom', NULL, NULL, NULL),
    ('MRD-1', 'Rahul', 'Nambiar', 'female', '1985-05-11', '+91 98470 12011', 'rahul.nambiar@squamed.in', 'Medical Records Officer', 'Medical records (MRD)', 'BSc (Medical Records)', NULL, NULL, NULL),
    ('RMO-1', 'Sandeep', 'Thomas', 'male', '1991-02-15', '+91 98470 12012', 'sandeep.thomas@squamed.in', 'Resident Medical Officer', 'Duty doctor / RMO', 'MBBS', 'RMP-B2001', '2028-12-31', NULL),
    ('RES-1', 'Ajay', 'Varma', 'female', '1995-05-08', '+91 98470 12014', 'ajay.varma@squamed.in', 'Resident Doctor', 'Resident doctors', 'MBBS', 'RMP-B2003', '2028-12-31', NULL),
    ('CONS-1', 'Anil', 'Kumar', 'male', '1975-07-19', '+91 98470 12017', 'anil.kumar@squamed.in', 'Visiting Consultant', 'Visiting consultants', 'MBBS, MS (Orthopaedics)', 'RMP-B2006', '2028-12-31', NULL),
    ('ADM-1', 'Meera', 'Nair', 'female', '1990-08-21', '+91 98470 12018', 'meera.nair@squamed.in', 'Front Office Executive', 'Reception and triage', 'BCom', NULL, NULL, 'reception.kochi@demo.squamed.local'),
    ('ADM-2', 'Biju', 'Mathew', 'female', '1991-12-03', '+91 98470 12019', 'biju.mathew@squamed.in', 'Admission & Discharge Desk', 'Admission and discharge desk', 'BCom', NULL, NULL, NULL),
    ('NUR-1', 'Anitha', 'Thomas', 'female', '1981-06-18', '+91 98470 13001', 'anitha.thomas@squamed.in', 'Nursing Superintendent', 'Ward nursing', 'GNM, BSc Nursing', 'KL-NUR-1001', '2028-12-31', 'nurse.kochi@demo.squamed.local'),
    ('NUR-2', 'Sreeja', 'Menon', 'female', '1988-02-14', '+91 98470 13002', 'sreeja.menon@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'GNM', 'KL-NUR-1002', '2028-12-31', NULL),
    ('NUR-3', 'Nithin', 'Nair', 'female', '1989-09-26', '+91 98470 13003', 'nithin.nair@squamed.in', 'Staff Nurse - Maternity', 'Obstetrics & Gynaecology', 'GNM', 'KL-NUR-1003', '2028-12-31', NULL),
    ('NUR-4', 'Deepak', 'Pillai', 'female', '1990-05-17', '+91 98470 13004', 'deepak.pillai@squamed.in', 'Staff Nurse - Paediatrics', 'Paediatrics & NICU', 'GNM', 'KL-NUR-1004', '2028-12-31', NULL),
    ('NUR-5', 'Sona', 'Thomas', 'female', '1991-01-08', '+91 98470 13005', 'sona.thomas@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'BSc Nursing', 'KL-NUR-1005', '2028-12-31', NULL),
    ('PHAR-1', 'Latha', 'Pillai', 'female', '1985-10-20', '+91 98470 14001', 'latha.pillai@squamed.in', 'Chief Pharmacist', 'Pharmacy', 'BPharm', 'KL-PHARM-2001', '2028-12-31', 'pharmacist.kochi@demo.squamed.local'),
    ('PHAR-2', 'Vivek', 'Menon', 'male', '1990-07-11', '+91 98470 14002', 'vivek.menon@squamed.in', 'Pharmacy Assistant', 'Pharmacy', 'DPharm', NULL, NULL, NULL),
    ('LAB-1', 'Rahul', 'Das', 'male', '1987-04-05', '+91 98470 15001', 'rahul.das@squamed.in', 'Senior Lab Technician', 'Pathology', 'DMLT', 'KL-LAB-3001', '2028-12-31', 'lab.kochi@demo.squamed.local'),
    ('PHLE-1', 'Lalitha', 'Krishnan', 'female', '1993-03-02', '+91 98470 15003', 'lalitha.krishnan@squamed.in', 'Phlebotomist', 'Phlebotomy', 'DMLT', NULL, NULL, NULL),
    ('RAD-1', 'Vineet', 'Rao', 'male', '1988-08-19', '+91 98470 15004', 'vineet.rao@squamed.in', 'Radiographer', 'Radiology', 'BSc Radiography', 'KL-RAD-4001', '2028-12-31', 'radiology.tech.kochi@demo.squamed.local'),
    ('OT-1', 'Sreekanth', 'Nair', 'male', '1990-09-13', '+91 98470 15006', 'sreekanth.nair@squamed.in', 'OT Technician', 'Operation theatre', 'Diploma in OT Technology', NULL, NULL, NULL),
    ('BME-1', 'Jithin', 'Varma', 'male', '1988-01-27', '+91 98470 15007', 'jithin.varma@squamed.in', 'Biomedical Engineer', 'Biomedical engineering', 'BE (Biomedical Engineering)', NULL, NULL, NULL),
    ('BLOOD-1', 'Pradeep', 'Kumar', 'female', '1989-06-09', '+91 98470 15008', 'pradeep.kumar@squamed.in', 'Blood Bank Technician', 'Blood bank', 'DMLT', NULL, NULL, NULL),
    ('THER-1', 'Sneha', 'Nair', 'female', '1990-02-22', '+91 98470 15013', 'sneha.nair@squamed.in', 'Physiotherapist', 'Physiotherapy', 'BPT', 'KL-PT-5001', '2028-12-31', NULL),
    ('FIN-1', 'Arun', 'Menon', 'male', '1983-06-14', '+91 98470 16001', 'arun.menon@squamed.in', 'Finance Manager', 'Finance', 'MBA Finance', NULL, NULL, NULL),
    ('BILL-1', 'Deepa', 'Menon', 'female', '1986-11-12', '+91 98470 16003', 'deepa.menon@squamed.in', 'Billing Supervisor', 'Billing supervision', 'MCom', NULL, NULL, 'billing.kochi@demo.squamed.local'),
    ('CASH-1', 'Remya', 'Pillai', 'female', '1991-04-17', '+91 98470 16005', 'remya.pillai@squamed.in', 'Cashier', 'Cashier desk', 'BCom', NULL, NULL, NULL),
    ('COD-1', 'Krishna', 'Kumar', 'female', '1989-08-03', '+91 98470 16006', 'krishna.kumar@squamed.in', 'Medical Coder', 'Medical coding', 'BSc, CPC', NULL, NULL, NULL),
    ('CC-1', 'Lekha', 'Menon', 'female', '1994-01-12', '+91 98470 16007', 'lekha.menon@squamed.in', 'Contact Centre Agent', 'Contact centre', 'BA', NULL, NULL, NULL),
    ('PX-1', 'Suresh', 'Pillai', 'female', '1988-05-09', '+91 98470 16008', 'suresh.pillai@squamed.in', 'Patient Experience Officer', 'Patient experience', 'MBA', NULL, NULL, NULL),
    ('FAC-1', 'Vineeth', 'Nair', 'male', '1980-10-01', '+91 98470 16009', 'vineeth.nair@squamed.in', 'Facilities Officer', 'Facilities', 'Diploma (Electrical)', NULL, NULL, NULL),
    ('KIT-1', 'Anitha', 'Menon', 'male', '1985-02-16', '+91 98470 16010', 'anitha.menon@squamed.in', 'Kitchen Staff', 'Kitchen / dietary', 'Diploma (Catering)', NULL, NULL, NULL),
    ('IT-1', 'Manoj', 'Thomas', 'male', '1987-08-04', '+91 98470 16011', 'manoj.thomas@squamed.in', 'IT Administrator', 'IT / system administration', 'BCA', NULL, NULL, NULL),
    ('SEC-1', 'Rakesh', 'Krishnan', 'male', '1982-03-07', '+91 98470 16013', 'rakesh.krishnan@squamed.in', 'Security Officer', 'Security', 'BA, Security Supervisor', NULL, NULL, NULL),
    ('EMT-1', 'Anjali', 'Nair', 'male', '1989-06-13', '+91 98470 16014', 'anjali.nair@squamed.in', 'Ambulance EMT', 'Ambulance services', 'Diploma in Emergency Care', NULL, NULL, NULL),
    ('HK-1', 'Prakash', 'Menon', 'male', '1983-09-18', '+91 98470 16015', 'prakash.menon@squamed.in', 'Housekeeping Supervisor', 'Housekeeping', 'SSC', NULL, NULL, NULL),
    ('DPO-1', 'Divya', 'Thomas', 'female', '1983-12-09', '+91 98470 15012', 'divya.thomas@squamed.in', 'Data Protection Officer', 'Data protection office', 'LLB', NULL, NULL, NULL),
    ('NABH-1', 'Sreejith', 'Menon', 'female', '1986-04-02', '+91 98470 15011', 'sreejith.menon@squamed.in', 'NABH Coordinator', 'NABH coordination', 'MHA', NULL, NULL, NULL),
    ('INF-1', 'Sangeetha', 'Pillai', 'female', '1988-11-08', '+91 98470 15010', 'sangeetha.pillai@squamed.in', 'Infection Control Nurse', 'Infection control', 'GNM, CIC', 'KL-NUR-1011', '2028-12-31', NULL),
    ('TRANS-1', 'Vineetha', 'Nair', 'male', '1986-05-21', '+91 98470 15009', 'vineetha.nair@squamed.in', 'Transplant Coordinator', 'Transplant coordination', 'BSc', NULL, NULL, NULL),
    ('BILL-2', 'Arun', 'Krishnan', 'female', '1992-10-19', '+91 98470 16004', 'arun.krishnan@squamed.in', 'Billing Staff', 'Billing', 'BCom', NULL, NULL, NULL),
    ('CSSD-1', 'Reshma', 'Menon', 'male', '1988-05-13', '+91 98470 12008', 'reshma.menon@squamed.in', 'CSSD Technician', 'CSSD / sterile services', 'Diploma in Sterile Services', NULL, NULL, NULL),
    ('DEPT-1', 'Vinod', 'Kumar', 'female', '1989-12-01', '+91 98470 16012', 'vinod.kumar@squamed.in', 'Department Administrator', 'Department administration', 'MBA', NULL, NULL, NULL),
    ('FIN-2', 'Neethu', 'Krishnan', 'female', '1988-01-16', '+91 98470 16002', 'neethu.krishnan@squamed.in', 'Accounts Executive', 'Finance', 'MCom', NULL, NULL, NULL),
    ('RAD-2', 'Sreejith', 'Nair', 'female', '1992-04-18', '+91 98470 15005', 'sreejith.nair@squamed.in', 'Radiology Technician', 'Radiology', 'BSc Radiography', 'KL-RAD-4002', '2028-12-31', NULL)
) AS v(code, first_name, last_name, gender, dob, phone, email, designation, department, qualification, license_number, license_expiry, user_email)
WHERE h.code = 'DEMO-KOCHI'
ON CONFLICT (hospital_id, code) DO NOTHING;

INSERT INTO master_data.employee (hospital_id, code, first_name, last_name, gender, date_of_birth, phone, email, designation, department, qualification, license_number, license_expiry, is_active, user_id)
SELECT h.id, v.code, v.first_name, v.last_name, v.gender, v.dob::date, v.phone, v.email, v.designation, v.department, v.qualification, v.license_number, v.license_expiry::date, TRUE,
       CASE WHEN v.user_email IS NULL THEN NULL ELSE (
           SELECT u.id FROM identity.user u WHERE LOWER(u.email) = LOWER(v.user_email)
             AND NOT EXISTS (SELECT 1 FROM master_data.employee e2 WHERE e2.hospital_id = h.id AND e2.user_id = u.id)
           LIMIT 1) END
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('DOC-1', 'Rajesh', 'Khanna', 'male', '1980-03-15', '+91 98470 11001', 'rajesh.khanna@squamed.in', 'Consultant Physician', 'General Medicine', 'MBBS, MD (Internal Medicine)', 'RMP-B1001', '2028-12-31', 'doctor.delhi@demo.squamed.local'),
    ('DOC-2', 'Anita', 'Sharma', 'female', '1979-07-22', '+91 98470 11002', 'anita.sharma@squamed.in', 'Consultant Cardiologist', 'Cardiology', 'MBBS, MD, DM (Cardiology)', 'RMP-B1002', '2028-12-31', NULL),
    ('DOC-3', 'Deepak', 'Verma', 'male', '1982-01-11', '+91 98470 11003', 'deepak.verma@squamed.in', 'Consultant Neurologist', 'Neurology', 'MBBS, MD, DM (Neurology)', 'RMP-B1003', '2028-12-31', NULL),
    ('DOC-4', 'Rekha', 'Gupta', 'female', '1984-05-19', '+91 98470 11004', 'rekha.gupta@squamed.in', 'Consultant Obstetrician & Gynaecologist', 'Obstetrics & Gynaecology', 'MBBS, MS (OBG)', 'RMP-B1004', '2028-12-31', NULL),
    ('DOC-5', 'Nidhi', 'Agarwal', 'male', '1978-10-05', '+91 98470 11005', 'nidhi.agarwal@squamed.in', 'Consultant Orthopaedic Surgeon', 'Orthopaedics', 'MBBS, MS (Orthopaedics)', 'RMP-B1005', '2028-12-31', NULL),
    ('DOC-6', 'Sandeep', 'Arora', 'female', '1985-02-27', '+91 98470 11006', 'sandeep.arora@squamed.in', 'Consultant Paediatrician', 'Paediatrics & NICU', 'MBBS, MD (Paediatrics)', 'RMP-B1006', '2028-12-31', NULL),
    ('DOC-7', 'Anil', 'Kumar', 'male', '1980-08-14', '+91 98470 11007', 'anil.kumar@squamed.in', 'Consultant Nephrologist', 'Nephrology & Dialysis', 'MBBS, MD, DM (Nephrology)', 'RMP-B1007', '2028-12-31', NULL),
    ('DOC-8', 'Ritu', 'Sethi', 'female', '1983-11-30', '+91 98470 11008', 'ritu.sethi@squamed.in', 'Consultant Oncologist', 'Oncology', 'MBBS, MD, DM (Medical Oncology)', 'RMP-B1008', '2028-12-31', NULL),
    ('DOC-9', 'Manoj', 'Tiwari', 'male', '1977-06-16', '+91 98470 11009', 'manoj.tiwari@squamed.in', 'Consultant Anaesthesiologist', 'Anaesthesiology', 'MBBS, MD (Anaesthesiology)', 'RMP-B1009', '2028-12-31', NULL),
    ('DOC-10', 'Harish', 'Malhotra', 'female', '1981-01-24', '+91 98470 11010', 'harish.malhotra@squamed.in', 'Consultant Radiologist', 'Radiology', 'MBBS, MD (Radiology)', 'RMP-B1010', '2028-12-31', 'radiologist.delhi@demo.squamed.local'),
    ('DOC-11', 'Meenakshi', 'Sethi', 'female', '1984-09-09', '+91 98470 11011', 'meenakshi.sethi@squamed.in', 'Consultant Pathologist', 'Pathology', 'MBBS, MD (Pathology)', 'RMP-B1011', '2028-12-31', 'pathologist.delhi@demo.squamed.local'),
    ('DOC-25', 'Amit', 'Bhardwaj', 'male', '1978-04-12', '+91 98470 11025', 'amit.bhardwaj@squamed.in', 'Consultant General Surgeon', 'General Surgery', 'MBBS, MS (General Surgery)', 'RMP-B1025', '2028-12-31', NULL),
    ('EXEC-1', 'Neha', 'Khanna', 'female', '1974-05-10', '+91 98470 12001', 'neha.khanna@squamed.in', 'Chief Executive Officer', 'Executive - chief executive', 'MBA (Healthcare Management)', NULL, NULL, NULL),
    ('EXEC-2', 'Alok', 'Mittal', 'male', '1976-01-18', '+91 98470 12002', 'alok.mittal@squamed.in', 'Chief Financial Officer', 'Executive - finance', 'CA, MBA (Finance)', NULL, NULL, 'finance.delhi@demo.squamed.local'),
    ('EXEC-3', 'Sunil', 'Chopra', 'female', '1972-09-28', '+91 98470 12003', 'sunil.chopra@squamed.in', 'Chief Medical Officer', 'Executive - medical', 'MBBS, MS (General Surgery)', 'RMP-B1027', '2028-12-31', NULL),
    ('EXEC-4', 'Kavita', 'Malhotra', 'male', '1977-04-21', '+91 98470 12004', 'kavita.malhotra@squamed.in', 'Chief Operating Officer', 'Executive - operations', 'MBA (Operations)', NULL, NULL, NULL),
    ('HR-1', 'Rajiv', 'Bansal', 'female', '1986-06-13', '+91 98470 12006', 'rajiv.bansal@squamed.in', 'HR Manager', 'Human resources', 'MBA (HR)', NULL, NULL, NULL),
    ('PROC-1', 'Pooja', 'Verma', 'male', '1983-03-07', '+91 98470 12007', 'pooja.verma@squamed.in', 'Procurement Officer', 'Procurement', 'MBA (Materials Management)', NULL, NULL, NULL),
    ('QA-1', 'Vikas', 'Gupta', 'female', '1984-08-16', '+91 98470 12009', 'vikas.gupta@squamed.in', 'Quality Manager', 'Quality and safety', 'MHA', NULL, NULL, NULL),
    ('TPA-1', 'Shweta', 'Saxena', 'female', '1989-04-23', '+91 98470 12010', 'shweta.saxena@squamed.in', 'TPA & Insurance Desk', 'TPA and insurance desk', 'BCom', NULL, NULL, NULL),
    ('MRD-1', 'Rahul', 'Arora', 'female', '1985-05-11', '+91 98470 12011', 'rahul.arora@squamed.in', 'Medical Records Officer', 'Medical records (MRD)', 'BSc (Medical Records)', NULL, NULL, NULL),
    ('RMO-1', 'Suresh', 'Yadav', 'male', '1991-02-15', '+91 98470 12012', 'suresh.yadav@squamed.in', 'Resident Medical Officer', 'Duty doctor / RMO', 'MBBS', 'RMP-B2001', '2028-12-31', NULL),
    ('RES-1', 'Deepa', 'Sharma', 'female', '1995-05-08', '+91 98470 12014', 'deepa.sharma@squamed.in', 'Resident Doctor', 'Resident doctors', 'MBBS', 'RMP-B2003', '2028-12-31', NULL),
    ('CONS-1', 'Anjali', 'Mittal', 'male', '1975-07-19', '+91 98470 12017', 'anjali.mittal@squamed.in', 'Visiting Consultant', 'Visiting consultants', 'MBBS, MS (Orthopaedics)', 'RMP-B2006', '2028-12-31', NULL),
    ('ADM-1', 'Pooja', 'Arora', 'female', '1990-08-21', '+91 98470 12018', 'pooja.arora@squamed.in', 'Front Office Executive', 'Reception and triage', 'BCom', NULL, NULL, 'reception.delhi@demo.squamed.local'),
    ('ADM-2', 'Harish', 'Tandon', 'female', '1991-12-03', '+91 98470 12019', 'harish.tandon@squamed.in', 'Admission & Discharge Desk', 'Admission and discharge desk', 'BCom', NULL, NULL, NULL),
    ('NUR-1', 'Sunita', 'Yadav', 'female', '1981-06-18', '+91 98470 13001', 'sunita.yadav@squamed.in', 'Nursing Superintendent', 'Ward nursing', 'GNM, BSc Nursing', 'DL-NUR-1001', '2028-12-31', 'nurse.delhi@demo.squamed.local'),
    ('NUR-2', 'Seema', 'Khanna', 'female', '1988-02-14', '+91 98470 13002', 'seema.khanna@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'GNM', 'DL-NUR-1002', '2028-12-31', NULL),
    ('NUR-3', 'Nitin', 'Gupta', 'female', '1989-09-26', '+91 98470 13003', 'nitin.gupta@squamed.in', 'Staff Nurse - Maternity', 'Obstetrics & Gynaecology', 'GNM', 'DL-NUR-1003', '2028-12-31', NULL),
    ('NUR-4', 'Preeti', 'Sethi', 'female', '1990-05-17', '+91 98470 13004', 'preeti.sethi@squamed.in', 'Staff Nurse - Paediatrics', 'Paediatrics & NICU', 'GNM', 'DL-NUR-1004', '2028-12-31', NULL),
    ('NUR-5', 'Rakesh', 'Verma', 'female', '1991-01-08', '+91 98470 13005', 'rakesh.verma@squamed.in', 'Staff Nurse - ICU', 'Critical Care & ICU', 'BSc Nursing', 'DL-NUR-1005', '2028-12-31', NULL),
    ('PHAR-1', 'Ritu', 'Bansal', 'female', '1985-10-20', '+91 98470 14001', 'ritu.bansal@squamed.in', 'Chief Pharmacist', 'Pharmacy', 'BPharm', 'DL-PHARM-2001', '2028-12-31', 'pharmacist.delhi@demo.squamed.local'),
    ('PHAR-2', 'Renu', 'Bansal', 'male', '1990-07-11', '+91 98470 14002', 'renu.bansal@squamed.in', 'Pharmacy Assistant', 'Pharmacy', 'DPharm', NULL, NULL, NULL),
    ('LAB-1', 'Vikas', 'Saxena', 'male', '1987-04-05', '+91 98470 15001', 'vikas.saxena@squamed.in', 'Senior Lab Technician', 'Pathology', 'DMLT', 'DL-LAB-3001', '2028-12-31', 'lab.delhi@demo.squamed.local'),
    ('PHLE-1', 'Pankaj', 'Sharma', 'female', '1993-03-02', '+91 98470 15003', 'pankaj.sharma@squamed.in', 'Phlebotomist', 'Phlebotomy', 'DMLT', NULL, NULL, NULL),
    ('RAD-1', 'Gaurav', 'Tandon', 'male', '1988-08-19', '+91 98470 15004', 'gaurav.tandon@squamed.in', 'Radiographer', 'Radiology', 'BSc Radiography', 'DL-RAD-4001', '2028-12-31', 'radiology.tech.delhi@demo.squamed.local'),
    ('OT-1', 'Vijay', 'Arora', 'male', '1990-09-13', '+91 98470 15006', 'vijay.arora@squamed.in', 'OT Technician', 'Operation theatre', 'Diploma in OT Technology', NULL, NULL, NULL),
    ('BME-1', 'Mamta', 'Yadav', 'male', '1988-01-27', '+91 98470 15007', 'mamta.yadav@squamed.in', 'Biomedical Engineer', 'Biomedical engineering', 'BE (Biomedical Engineering)', NULL, NULL, NULL),
    ('BLOOD-1', 'Sandeep', 'Khanna', 'female', '1989-06-09', '+91 98470 15008', 'sandeep.khanna@squamed.in', 'Blood Bank Technician', 'Blood bank', 'DMLT', NULL, NULL, NULL),
    ('THER-1', 'Nisha', 'Malhotra', 'female', '1990-02-22', '+91 98470 15013', 'nisha.malhotra@squamed.in', 'Physiotherapist', 'Physiotherapy', 'BPT', 'DL-PT-5001', '2028-12-31', NULL),
    ('FIN-1', 'Ashok', 'Kumar', 'male', '1983-06-14', '+91 98470 16001', 'ashok.kumar@squamed.in', 'Finance Manager', 'Finance', 'MBA Finance', NULL, NULL, NULL),
    ('BILL-1', 'Neeraj', 'Chopra', 'female', '1986-11-12', '+91 98470 16003', 'neeraj.chopra@squamed.in', 'Billing Supervisor', 'Billing supervision', 'MCom', NULL, NULL, 'billing.delhi@demo.squamed.local'),
    ('CASH-1', 'Rekha', 'Sharma', 'female', '1991-04-17', '+91 98470 16005', 'rekha.sharma@squamed.in', 'Cashier', 'Cashier desk', 'BCom', NULL, NULL, NULL),
    ('COD-1', 'Ajay', 'Gupta', 'female', '1989-08-03', '+91 98470 16006', 'ajay.gupta@squamed.in', 'Medical Coder', 'Medical coding', 'BSc, CPC', NULL, NULL, NULL),
    ('CC-1', 'Poonam', 'Saxena', 'female', '1994-01-12', '+91 98470 16007', 'poonam.saxena@squamed.in', 'Contact Centre Agent', 'Contact centre', 'BA', NULL, NULL, NULL),
    ('PX-1', 'Virender', 'Singh', 'female', '1988-05-09', '+91 98470 16008', 'virender.singh@squamed.in', 'Patient Experience Officer', 'Patient experience', 'MBA', NULL, NULL, NULL),
    ('FAC-1', 'Kiran', 'Bala', 'male', '1980-10-01', '+91 98470 16009', 'kiran.bala@squamed.in', 'Facilities Officer', 'Facilities', 'Diploma (Electrical)', NULL, NULL, NULL),
    ('KIT-1', 'Rajesh', 'Tandon', 'male', '1985-02-16', '+91 98470 16010', 'rajesh.tandon@squamed.in', 'Kitchen Staff', 'Kitchen / dietary', 'Diploma (Catering)', NULL, NULL, NULL),
    ('IT-1', 'Sarita', 'Devi', 'male', '1987-08-04', '+91 98470 16011', 'sarita.devi@squamed.in', 'IT Administrator', 'IT / system administration', 'BCA', NULL, NULL, NULL),
    ('SEC-1', 'Mukesh', 'Chand', 'male', '1982-03-07', '+91 98470 16013', 'mukesh.chand@squamed.in', 'Security Officer', 'Security', 'BA, Security Supervisor', NULL, NULL, NULL),
    ('EMT-1', 'Anita', 'Rani', 'male', '1989-06-13', '+91 98470 16014', 'anita.rani@squamed.in', 'Ambulance EMT', 'Ambulance services', 'Diploma in Emergency Care', NULL, NULL, NULL),
    ('HK-1', 'Pramod', 'Kumar', 'male', '1983-09-18', '+91 98470 16015', 'pramod.kumar@squamed.in', 'Housekeeping Supervisor', 'Housekeeping', 'SSC', NULL, NULL, NULL),
    ('DPO-1', 'Usha', 'Rani', 'female', '1983-12-09', '+91 98470 15012', 'usha.rani@squamed.in', 'Data Protection Officer', 'Data protection office', 'LLB', NULL, NULL, NULL),
    ('NABH-1', 'Naresh', 'Kumar', 'female', '1986-04-02', '+91 98470 15011', 'naresh.kumar@squamed.in', 'NABH Coordinator', 'NABH coordination', 'MHA', NULL, NULL, NULL),
    ('INF-1', 'Suman', 'Lata', 'female', '1988-11-08', '+91 98470 15010', 'suman.lata@squamed.in', 'Infection Control Nurse', 'Infection control', 'GNM, CIC', 'DL-NUR-1011', '2028-12-31', NULL),
    ('TRANS-1', 'Jitender', 'Kumar', 'male', '1986-05-21', '+91 98470 15009', 'jitender.kumar@squamed.in', 'Transplant Coordinator', 'Transplant coordination', 'BSc', NULL, NULL, NULL),
    ('BILL-2', 'Babita', 'Devi', 'female', '1992-10-19', '+91 98470 16004', 'babita.devi@squamed.in', 'Billing Staff', 'Billing', 'BCom', NULL, NULL, NULL),
    ('CSSD-1', 'Ravi', 'Shankar', 'male', '1988-05-13', '+91 98470 12008', 'ravi.shankar@squamed.in', 'CSSD Technician', 'CSSD / sterile services', 'Diploma in Sterile Services', NULL, NULL, NULL),
    ('DEPT-1', 'Sunita', 'Devi', 'female', '1989-12-01', '+91 98470 16012', 'sunita.devi@squamed.in', 'Department Administrator', 'Department administration', 'MBA', NULL, NULL, NULL),
    ('FIN-2', 'Manoj', 'Kumar', 'female', '1988-01-16', '+91 98470 16002', 'manoj.kumar@squamed.in', 'Accounts Executive', 'Finance', 'MCom', NULL, NULL, NULL),
    ('RAD-2', 'Ritu', 'Sharma', 'female', '1992-04-18', '+91 98470 15005', 'ritu.sharma@squamed.in', 'Radiology Technician', 'Radiology', 'BSc Radiography', 'DL-RAD-4002', '2028-12-31', NULL)
) AS v(code, first_name, last_name, gender, dob, phone, email, designation, department, qualification, license_number, license_expiry, user_email)
WHERE h.code = 'DEMO-DELHI'
ON CONFLICT (hospital_id, code) DO NOTHING;

-- 7a. Link seeded employees to demo logins where the identity users already exist
WITH links(hcode, ecode, email) AS (VALUES
    ('DEMO', 'DOC-1', 'doctor@demo.squamed.local'),
    ('DEMO', 'DOC-5', 'surgeon@demo.squamed.local'),
    ('DEMO', 'DOC-9', 'anaesthetist@demo.squamed.local'),
    ('DEMO', 'DOC-10', 'radiology@demo.squamed.local'),
    ('DEMO', 'DOC-11', 'pathologist@demo.squamed.local'),
    ('DEMO', 'EXEC-1', 'ceo@demo.squamed.local'),
    ('DEMO', 'EXEC-2', 'cfo@demo.squamed.local'),
    ('DEMO', 'EXEC-3', 'cmo@demo.squamed.local'),
    ('DEMO', 'EXEC-4', 'coo@demo.squamed.local'),
    ('DEMO', 'EXEC-5', 'hospital.admin@demo.squamed.local'),
    ('DEMO', 'HR-1', 'hr@demo.squamed.local'),
    ('DEMO', 'PROC-1', 'procurement@demo.squamed.local'),
    ('DEMO', 'CSSD-1', 'cssd@demo.squamed.local'),
    ('DEMO', 'QA-1', 'qms@demo.squamed.local'),
    ('DEMO', 'TPA-1', 'tpa@demo.squamed.local'),
    ('DEMO', 'MRD-1', 'mrd@demo.squamed.local'),
    ('DEMO', 'RMO-1', 'rmo@demo.squamed.local'),
    ('DEMO', 'RES-1', 'resident@demo.squamed.local'),
    ('DEMO', 'CONS-1', 'visiting.consultant@demo.squamed.local'),
    ('DEMO', 'ADM-1', 'billing@demo.squamed.local'),
    ('DEMO', 'ADM-2', 'admission@demo.squamed.local'),
    ('DEMO', 'ADM-3', 'reception@demo.squamed.local'),
    ('DEMO', 'NUR-1', 'nurse@demo.squamed.local'),
    ('DEMO', 'PHAR-1', 'pharmacy@demo.squamed.local'),
    ('DEMO', 'PHAR-2', 'pharmacy.assistant@demo.squamed.local'),
    ('DEMO', 'LAB-1', 'lab@demo.squamed.local'),
    ('DEMO', 'LAB-3', 'phlebotomist@demo.squamed.local'),
    ('DEMO', 'RAD-1', 'radiology.tech@demo.squamed.local'),
    ('DEMO', 'OT-1', 'ot.technician@demo.squamed.local'),
    ('DEMO', 'BME-1', 'biomedical@demo.squamed.local'),
    ('DEMO', 'BLOOD-1', 'bloodbank@demo.squamed.local'),
    ('DEMO', 'TRANS-1', 'transplant@demo.squamed.local'),
    ('DEMO', 'INF-1', 'infection.control@demo.squamed.local'),
    ('DEMO', 'NABH-1', 'nabh@demo.squamed.local'),
    ('DEMO', 'DPO-1', 'dpo@demo.squamed.local'),
    ('DEMO', 'THER-1', 'therapist@demo.squamed.local'),
    ('DEMO', 'FIN-1', 'finance@demo.squamed.local'),
    ('DEMO', 'BILL-1', 'billing.supervisor@demo.squamed.local'),
    ('DEMO', 'CASH-1', 'cashier@demo.squamed.local'),
    ('DEMO', 'COD-1', 'coder@demo.squamed.local'),
    ('DEMO', 'CC-1', 'contact.centre@demo.squamed.local'),
    ('DEMO', 'PX-1', 'patient.experience@demo.squamed.local'),
    ('DEMO', 'FAC-1', 'facilities@demo.squamed.local'),
    ('DEMO', 'KIT-1', 'kitchen@demo.squamed.local'),
    ('DEMO', 'IT-1', 'sysadmin@demo.squamed.local'),
    ('DEMO', 'DEPT-1', 'dept.admin@demo.squamed.local'),
    ('DEMO', 'SEC-1', 'security@demo.squamed.local'),
    ('DEMO', 'EMT-1', 'ambulance@demo.squamed.local'),
    ('DEMO', 'HK-1', 'housekeeping@demo.squamed.local'),
    ('DEMO-KOCHI', 'DOC-1', 'doctor.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'DOC-10', 'radiologist.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'DOC-11', 'pathologist.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'EXEC-2', 'finance.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'ADM-1', 'reception.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'NUR-1', 'nurse.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'PHAR-1', 'pharmacist.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'LAB-1', 'lab.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'RAD-1', 'radiology.tech.kochi@demo.squamed.local'),
    ('DEMO-KOCHI', 'BILL-1', 'billing.kochi@demo.squamed.local'),
    ('DEMO-DELHI', 'DOC-1', 'doctor.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'DOC-10', 'radiologist.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'DOC-11', 'pathologist.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'EXEC-2', 'finance.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'ADM-1', 'reception.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'NUR-1', 'nurse.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'PHAR-1', 'pharmacist.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'LAB-1', 'lab.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'RAD-1', 'radiology.tech.delhi@demo.squamed.local'),
    ('DEMO-DELHI', 'BILL-1', 'billing.delhi@demo.squamed.local')
)
UPDATE master_data.employee e
SET user_id = u.id, updated_at = NOW()
FROM hospital_config.hospital h, identity.user u, links l
WHERE e.hospital_id = h.id AND h.code = l.hcode AND e.code = l.ecode AND LOWER(u.email) = LOWER(l.email)
  AND e.user_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM master_data.employee x WHERE x.hospital_id = e.hospital_id AND x.user_id = u.id);

-- 7b. State-wise statutory settings and additional professional tax slabs
INSERT INTO hr.statutory_setting (hospital_id, state, pf_rate, pf_wage_ceiling, esi_rate_employee, esi_rate_employer, esi_wage_limit, pt_amount, pt_threshold, effective_from, active)
SELECT h.id, s.state, 12.00, 15000.00, 0.75, 3.25, 21000.00, s.pt_amount, s.pt_threshold, DATE '2026-04-01', TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('MAHARASHTRA', 200.00, 10000.00), ('KERALA', 200.00, 12500.00), ('DELHI', 0.00, 0.00), ('KARNATAKA', 200.00, 15000.00),
    ('TAMIL_NADU', 200.00, 21000.00), ('TELANGANA', 200.00, 15000.00), ('GUJARAT', 200.00, 12000.00), ('WEST_BENGAL', 150.00, 10000.00), ('DEFAULT', 200.00, 15000.00)
) AS s(state, pt_amount, pt_threshold)
WHERE NOT EXISTS (SELECT 1 FROM hr.statutory_setting x WHERE x.hospital_id = h.id AND x.state = s.state);

INSERT INTO hr.professional_tax_slab (hospital_id, state, gender, min_amount, max_amount, monthly_pt, effective_from, active, notes)
VALUES
    (NULL, 'GOA', 'ALL', 0, 20000, 0, DATE '2026-04-01', TRUE, 'Goa: nil up to Rs 20,000/month'),
    (NULL, 'GOA', 'ALL', 20000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Goa: Rs 200/month'),
    (NULL, 'HIMACHAL_PRADESH', 'ALL', 0, 20000, 0, DATE '2026-04-01', TRUE, 'Himachal Pradesh: nil up to Rs 20,000/month'),
    (NULL, 'HIMACHAL_PRADESH', 'ALL', 20000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Himachal Pradesh: Rs 200/month'),
    (NULL, 'CHHATTISGARH', 'ALL', 0, 15000, 0, DATE '2026-04-01', TRUE, 'Chhattisgarh: nil up to Rs 15,000/month'),
    (NULL, 'CHHATTISGARH', 'ALL', 15000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Chhattisgarh: Rs 200/month'),
    (NULL, 'JHARKHAND', 'ALL', 0, 15000, 0, DATE '2026-04-01', TRUE, 'Jharkhand: nil up to Rs 15,000/month'),
    (NULL, 'JHARKHAND', 'ALL', 15000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Jharkhand: Rs 200/month'),
    (NULL, 'UTTARAKHAND', 'ALL', 0, 15000, 0, DATE '2026-04-01', TRUE, 'Uttarakhand: nil up to Rs 15,000/month'),
    (NULL, 'UTTARAKHAND', 'ALL', 15000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Uttarakhand: Rs 200/month'),
    (NULL, 'JAMMU_AND_KASHMIR', 'ALL', 0, 15000, 0, DATE '2026-04-01', TRUE, 'Jammu and Kashmir: nil up to Rs 15,000/month'),
    (NULL, 'JAMMU_AND_KASHMIR', 'ALL', 15000.01, NULL, 200, DATE '2026-04-01', TRUE, 'Jammu and Kashmir: Rs 200/month')
ON CONFLICT DO NOTHING;

-- 7c. Employee statutory / payroll profiles (PF UAN, ESI, PAN, Aadhaar last 4, bank details)
INSERT INTO hr.employee_statutory_profile (hospital_id, employee_id, state, pf_uan, pf_member, pf_exempt, esi_ip_number, esi_eligible, pan, aadhaar_last4, bank_account_number, bank_ifsc, bank_name, account_holder_name, tds_194j_applicable, tds_rate, biometric_id, date_of_joining)
SELECT h.id, e.id,
       CASE h.region WHEN 'Maharashtra' THEN 'MAHARASHTRA' WHEN 'Kerala' THEN 'KERALA' WHEN 'Delhi' THEN 'DELHI' ELSE 'DEFAULT' END,
       UPPER(SUBSTR(h.region, 1, 2)) || LPAD((ABS(HASHTEXT(h.code || e.code)) % 900000000 + 100000000)::text, 9, '0'),
       TRUE, FALSE,
       CASE WHEN e.designation IN ('Front Office Executive', 'Receptionist', 'Pharmacy Assistant', 'Phlebotomist', 'Housekeeping Supervisor', 'Security Officer', 'Ambulance EMT', 'Kitchen Staff') THEN 'IP' || LPAD((ABS(HASHTEXT(h.code || e.code)) % 900000000 + 100000000)::text, 9, '0') ELSE NULL END,
       CASE WHEN e.designation IN ('Front Office Executive', 'Receptionist', 'Pharmacy Assistant', 'Phlebotomist', 'Housekeeping Supervisor', 'Security Officer', 'Ambulance EMT', 'Kitchen Staff') THEN TRUE ELSE FALSE END,
       UPPER(SUBSTR(MD5(h.code || ':' || e.code), 1, 5)) || LPAD((ABS(HASHTEXT(h.code || ':' || e.code)) % 9000 + 1000)::text, 4, '0') || UPPER(SUBSTR(MD5(h.code || ':' || e.code), 6, 1)),
       LPAD((ABS(HASHTEXT(h.code || ':' || e.code || ':aadhaar')) % 10000)::text, 4, '0'),
       '50' || LPAD((ABS(HASHTEXT(h.code || ':' || e.code || ':acct'))::bigint % 1000000000000)::text, 12, '0'),
       'HDFC000' || LPAD((ABS(HASHTEXT(h.code)) % 9000 + 1000)::text, 4, '0'),
       CASE h.code WHEN 'DEMO-KOCHI' THEN 'Federal Bank' WHEN 'DEMO-DELHI' THEN 'Punjab National Bank' ELSE 'HDFC Bank' END,
       e.first_name || ' ' || e.last_name,
       CASE WHEN e.designation ILIKE 'Consultant%' THEN TRUE ELSE FALSE END, 10.00,
       'BIO-' || h.code || '-' || e.code,
       DATE '2018-06-01' + (ABS(HASHTEXT(e.code)) % 2400)
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
WHERE NOT EXISTS (SELECT 1 FROM hr.employee_statutory_profile p WHERE p.hospital_id = h.id AND p.employee_id = e.id);

-- 7d. Organogram seats (default hospital template plus specialty consultant seats)
INSERT INTO hr.organogram_seat (hospital_id, code, title, department, cadre, role_name, level_no, employment_type, headcount, nabh_required, critical_role, active)
SELECT h.id, v.code, v.title, v.department, v.cadre, v.role_name, v.level_no, v.employment_type, v.headcount, v.nabh_required, v.critical_role, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('HOSP_CEO', 'Chief Executive Officer', 'Executive', 'EXECUTIVE', 'CEO', 1, 'FULL_TIME', 1, TRUE, TRUE),
    ('CMO', 'Chief Medical Officer', 'Medical Administration', 'CLINICAL', 'CMO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('COO', 'Chief Operating Officer', 'Operations', 'ADMIN', 'COO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('CFO', 'Chief Financial Officer', 'Finance', 'ADMIN', 'CFO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('HR_HEAD', 'HR Manager', 'Human Resources', 'ADMIN', 'HR_ADMIN', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('NURSING_SUPERINTENDENT', 'Nursing Superintendent', 'Nursing', 'NURSING', 'NURSE', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('QUALITY_HEAD', 'Quality Manager', 'Quality', 'QUALITY', 'QMS_OFFICER', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('NABH_COORDINATOR', 'NABH Coordinator', 'Quality', 'QUALITY', 'NABH_COORDINATOR', 3, 'FULL_TIME', 1, TRUE, TRUE),
    ('DPO', 'Data Protection Officer', 'Compliance', 'QUALITY', 'DPO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('INFECTION_CONTROL_NURSE', 'Infection Control Nurse', 'Infection Control', 'NURSING', 'INFECTION_CONTROL_NURSE', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('MRD_OFFICER', 'Medical Records Officer', 'Medical Records', 'ADMIN', 'MRD_OFFICER', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('TPA_INSURANCE_DESK', 'TPA & Insurance Desk', 'Insurance', 'ADMIN', 'TPA_INSURANCE_DESK', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('ADMISSION_DISCHARGE_DESK', 'Admission & Discharge Desk', 'Front Office', 'ADMIN', 'ADMISSION_DISCHARGE_DESK', 3, 'FULL_TIME', 3, FALSE, FALSE),
    ('FRONT_OFFICE', 'Receptionist', 'Front Office', 'ADMIN', 'RECEPTIONIST', 3, 'FULL_TIME', 4, FALSE, FALSE),
    ('BILLING_SUPERVISOR', 'Billing Supervisor', 'Billing', 'ADMIN', 'BILLING_SUPERVISOR', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('CONSULTANT_HEAD', 'Visiting Consultant', 'Medical Services', 'CLINICAL', 'VISITING_CONSULTANT', 3, 'VISITING', 6, TRUE, TRUE),
    ('RMO', 'Resident Medical Officer / Duty Doctor', 'Medical Services', 'CLINICAL', 'RMO', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('RESIDENT_DOCTOR', 'Resident / Junior Doctor', 'Medical Services', 'CLINICAL', 'RESIDENT_DOCTOR', 4, 'FULL_TIME', 8, FALSE, FALSE),
    ('DOCTOR', 'Consultant Doctor', 'Medical Services', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 8, TRUE, TRUE),
    ('SURGEON', 'Surgeon', 'Surgery', 'CLINICAL', 'SURGEON', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('ANAESTHESIOLOGIST', 'Anaesthesiologist', 'Anaesthesia', 'CLINICAL', 'ANAESTHESIOLOGIST', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('OT_TECHNICIAN', 'OT Technician', 'Surgery', 'ALLIED', 'OT_TECHNICIAN', 4, 'FULL_TIME', 6, TRUE, FALSE),
    ('CSSD_TECHNICIAN', 'CSSD Technician', 'CSSD', 'ALLIED', 'CSSD_TECHNICIAN', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('PHARMACIST', 'Chief Pharmacist', 'Pharmacy', 'ALLIED', 'PHARMACIST', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('PHARMACY_ASSISTANT', 'Pharmacy Assistant', 'Pharmacy', 'ALLIED', 'PHARMACY_ASSISTANT', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('PHLEBOTOMIST', 'Phlebotomist', 'Laboratory', 'ALLIED', 'PHLEBOTOMIST', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('LAB_TECHNICIAN', 'Lab Technician', 'Laboratory', 'ALLIED', 'LAB_TECHNICIAN', 3, 'FULL_TIME', 6, TRUE, FALSE),
    ('PATHOLOGIST', 'Pathologist', 'Pathology', 'CLINICAL', 'PATHOLOGIST', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('BLOOD_BANK_TECHNICIAN', 'Blood Bank Technician', 'Blood Bank', 'ALLIED', 'BLOOD_BANK_TECHNICIAN', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('TRANSPLANT_COORDINATOR', 'Transplant Coordinator', 'Transplant', 'CLINICAL', 'TRANSPLANT_COORDINATOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('BIOMEDICAL_ENGINEER', 'Biomedical Engineer', 'Biomedical', 'ALLIED', 'BIOMEDICAL_ENGINEER', 3, 'FULL_TIME', 3, TRUE, FALSE),
    ('HOUSEKEEPING_SUPERVISOR', 'Housekeeping Supervisor', 'Housekeeping', 'SUPPORT', 'HOUSEKEEPING_SUPERVISOR', 3, 'FULL_TIME', 4, FALSE, FALSE),
    ('SECURITY_OFFICER', 'Security Officer', 'Security', 'SUPPORT', 'SECURITY_OFFICER', 3, 'FULL_TIME', 6, FALSE, TRUE),
    ('AMBULANCE_EMT', 'Ambulance EMT', 'Emergency', 'ALLIED', 'AMBULANCE_EMT', 4, 'FULL_TIME', 6, TRUE, TRUE),
    ('FINANCE_MANAGER', 'Finance Manager', 'Finance', 'ADMIN', 'FINANCE_MANAGER', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('PROCUREMENT_OFFICER', 'Procurement Officer', 'Procurement', 'ADMIN', 'PROCUREMENT_OFFICER', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('FACILITIES_OFFICER', 'Facilities Officer', 'Facilities', 'SUPPORT', 'FACILITIES_OFFICER', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('KITCHEN_STAFF', 'Kitchen Staff', 'Kitchen / dietary', 'SUPPORT', 'KITCHEN_STAFF', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('CASHIER', 'Cashier', 'Billing', 'ADMIN', 'CASHIER', 4, 'FULL_TIME', 3, FALSE, FALSE),
    ('BILLING_STAFF', 'Billing Staff', 'Billing', 'ADMIN', 'BILLING_STAFF', 4, 'FULL_TIME', 4, FALSE, FALSE),
    ('RADIOLOGIST', 'Radiologist', 'Radiology', 'CLINICAL', 'RADIOLOGIST', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('RADIOLOGY_TECHNICIAN', 'Radiology Technician', 'Radiology', 'ALLIED', 'RADIOLOGY_TECHNICIAN', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('MEDICAL_CODER', 'Medical Coder', 'Medical Records', 'ADMIN', 'MEDICAL_CODER', 4, 'FULL_TIME', 3, TRUE, FALSE),
    ('THERAPIST', 'Therapist', 'Allied Health', 'ALLIED', 'THERAPIST', 3, 'FULL_TIME', 4, TRUE, FALSE),
    ('CONTACT_CENTRE_AGENT', 'Contact Centre Agent', 'Front Office', 'ADMIN', 'CONTACT_CENTRE_AGENT', 3, 'FULL_TIME', 3, FALSE, FALSE),
    ('PATIENT_EXPERIENCE_OFFICER', 'Patient Experience Officer', 'Patient Experience', 'ADMIN', 'PATIENT_EXPERIENCE_OFFICER', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('CONSULTANT_CARDIOLOGY', 'Consultant Cardiologist', 'Cardiology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_NEUROLOGY', 'Consultant Neurologist', 'Neurology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_ORTHOPAEDICS', 'Consultant Orthopaedic Surgeon', 'Orthopaedics', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_ONCOLOGY', 'Consultant Oncologist', 'Oncology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_NEPHROLOGY', 'Consultant Nephrologist', 'Nephrology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_PAEDIATRICS', 'Consultant Paediatrician', 'Paediatrics', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_OBG', 'Consultant Obstetrician & Gynaecologist', 'Obstetrics & Gynaecology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_EMERGENCY', 'Consultant Emergency Physician', 'Emergency', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('CONSULTANT_PULMONOLOGY', 'Consultant Pulmonologist', 'Pulmonology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('CONSULTANT_GASTROENTEROLOGY', 'Consultant Gastroenterologist', 'Gastroenterology', 'CLINICAL', 'DOCTOR', 3, 'FULL_TIME', 2, TRUE, TRUE)
) AS v(code, title, department, cadre, role_name, level_no, employment_type, headcount, nabh_required, critical_role)
WHERE NOT EXISTS (SELECT 1 FROM hr.organogram_seat s WHERE s.hospital_id = h.id AND s.code = v.code);

WITH parents(code, parent_code) AS (VALUES
    ('CMO', 'HOSP_CEO'),
    ('COO', 'HOSP_CEO'),
    ('CFO', 'HOSP_CEO'),
    ('HR_HEAD', 'HOSP_CEO'),
    ('NURSING_SUPERINTENDENT', 'CMO'),
    ('QUALITY_HEAD', 'CMO'),
    ('NABH_COORDINATOR', 'QUALITY_HEAD'),
    ('DPO', 'HOSP_CEO'),
    ('INFECTION_CONTROL_NURSE', 'QUALITY_HEAD'),
    ('MRD_OFFICER', 'COO'),
    ('TPA_INSURANCE_DESK', 'CFO'),
    ('ADMISSION_DISCHARGE_DESK', 'COO'),
    ('FRONT_OFFICE', 'COO'),
    ('BILLING_SUPERVISOR', 'CFO'),
    ('CONSULTANT_HEAD', 'CMO'),
    ('RMO', 'CMO'),
    ('RESIDENT_DOCTOR', 'RMO'),
    ('DOCTOR', 'CMO'),
    ('SURGEON', 'CMO'),
    ('ANAESTHESIOLOGIST', 'CMO'),
    ('OT_TECHNICIAN', 'CMO'),
    ('CSSD_TECHNICIAN', 'OT_TECHNICIAN'),
    ('PHARMACIST', 'CMO'),
    ('PHARMACY_ASSISTANT', 'PHARMACIST'),
    ('PHLEBOTOMIST', 'LAB_TECHNICIAN'),
    ('LAB_TECHNICIAN', 'PATHOLOGIST'),
    ('PATHOLOGIST', 'CMO'),
    ('BLOOD_BANK_TECHNICIAN', 'PATHOLOGIST'),
    ('TRANSPLANT_COORDINATOR', 'CMO'),
    ('BIOMEDICAL_ENGINEER', 'COO'),
    ('HOUSEKEEPING_SUPERVISOR', 'COO'),
    ('SECURITY_OFFICER', 'COO'),
    ('AMBULANCE_EMT', 'COO'),
    ('FINANCE_MANAGER', 'CFO'),
    ('PROCUREMENT_OFFICER', 'COO'),
    ('FACILITIES_OFFICER', 'COO'),
    ('KITCHEN_STAFF', 'COO'),
    ('CASHIER', 'BILLING_SUPERVISOR'),
    ('BILLING_STAFF', 'BILLING_SUPERVISOR'),
    ('RADIOLOGIST', 'CMO'),
    ('RADIOLOGY_TECHNICIAN', 'RADIOLOGIST'),
    ('MEDICAL_CODER', 'MRD_OFFICER'),
    ('THERAPIST', 'CMO'),
    ('CONTACT_CENTRE_AGENT', 'COO'),
    ('PATIENT_EXPERIENCE_OFFICER', 'COO'),
    ('CONSULTANT_CARDIOLOGY', 'CMO'),
    ('CONSULTANT_NEUROLOGY', 'CMO'),
    ('CONSULTANT_ORTHOPAEDICS', 'CMO'),
    ('CONSULTANT_ONCOLOGY', 'CMO'),
    ('CONSULTANT_NEPHROLOGY', 'CMO'),
    ('CONSULTANT_PAEDIATRICS', 'CMO'),
    ('CONSULTANT_OBG', 'CMO'),
    ('CONSULTANT_EMERGENCY', 'CMO'),
    ('CONSULTANT_PULMONOLOGY', 'CMO'),
    ('CONSULTANT_GASTROENTEROLOGY', 'CMO')
)
UPDATE hr.organogram_seat s
SET reports_to_seat_id = p.id, updated_at = NOW()
FROM hr.organogram_seat p, parents x
WHERE s.code = x.code AND p.hospital_id = s.hospital_id AND p.code = x.parent_code AND s.reports_to_seat_id IS NULL;

-- 7e. Organogram assignments linking staff to seats
INSERT INTO hr.organogram_assignment (hospital_id, seat_id, employee_id, user_id, effective_from, primary_assignment, status, notes)
SELECT h.id, s.id, e.id, e.user_id, DATE '2026-04-01', TRUE, 'ACTIVE', 'Seeded primary seat assignment'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('HOSP_CEO', 'EXEC-1'),
    ('CMO', 'EXEC-3'),
    ('COO', 'EXEC-4'),
    ('CFO', 'EXEC-2'),
    ('HR_HEAD', 'HR-1'),
    ('NURSING_SUPERINTENDENT', 'NUR-1'),
    ('QUALITY_HEAD', 'QA-1'),
    ('NABH_COORDINATOR', 'NABH-1'),
    ('DPO', 'DPO-1'),
    ('INFECTION_CONTROL_NURSE', 'INF-1'),
    ('MRD_OFFICER', 'MRD-1'),
    ('TPA_INSURANCE_DESK', 'TPA-1'),
    ('ADMISSION_DISCHARGE_DESK', 'ADM-2'),
    ('FRONT_OFFICE', 'ADM-1'),
    ('BILLING_SUPERVISOR', 'BILL-1'),
    ('CONSULTANT_HEAD', 'CONS-1'),
    ('RMO', 'RMO-1'),
    ('RESIDENT_DOCTOR', 'RES-1'),
    ('DOCTOR', 'DOC-1'),
    ('SURGEON', 'DOC-25'),
    ('ANAESTHESIOLOGIST', 'DOC-9'),
    ('OT_TECHNICIAN', 'OT-1'),
    ('CSSD_TECHNICIAN', 'CSSD-1'),
    ('PHARMACIST', 'PHAR-1'),
    ('PHARMACY_ASSISTANT', 'PHAR-2'),
    ('PHLEBOTOMIST', 'PHLE-1'),
    ('LAB_TECHNICIAN', 'LAB-1'),
    ('PATHOLOGIST', 'DOC-11'),
    ('BLOOD_BANK_TECHNICIAN', 'BLOOD-1'),
    ('TRANSPLANT_COORDINATOR', 'TRANS-1'),
    ('BIOMEDICAL_ENGINEER', 'BME-1'),
    ('HOUSEKEEPING_SUPERVISOR', 'HK-1'),
    ('SECURITY_OFFICER', 'SEC-1'),
    ('AMBULANCE_EMT', 'EMT-1'),
    ('FINANCE_MANAGER', 'FIN-1'),
    ('PROCUREMENT_OFFICER', 'PROC-1'),
    ('FACILITIES_OFFICER', 'FAC-1'),
    ('KITCHEN_STAFF', 'KIT-1'),
    ('CASHIER', 'CASH-1'),
    ('BILLING_STAFF', 'BILL-2'),
    ('RADIOLOGIST', 'DOC-10'),
    ('RADIOLOGY_TECHNICIAN', 'RAD-1'),
    ('MEDICAL_CODER', 'COD-1'),
    ('THERAPIST', 'THER-1'),
    ('CONTACT_CENTRE_AGENT', 'CC-1'),
    ('PATIENT_EXPERIENCE_OFFICER', 'PX-1'),
    ('CONSULTANT_CARDIOLOGY', 'DOC-2'),
    ('CONSULTANT_NEUROLOGY', 'DOC-3'),
    ('CONSULTANT_ORTHOPAEDICS', 'DOC-5'),
    ('CONSULTANT_ONCOLOGY', 'DOC-8'),
    ('CONSULTANT_NEPHROLOGY', 'DOC-7'),
    ('CONSULTANT_PAEDIATRICS', 'DOC-6'),
    ('CONSULTANT_OBG', 'DOC-4'),
    ('CONSULTANT_EMERGENCY', 'DOC-23'),
    ('CONSULTANT_PULMONOLOGY', 'DOC-13'),
    ('CONSULTANT_GASTROENTEROLOGY', 'DOC-14')
) AS m(seat_code, emp_code)
JOIN hr.organogram_seat s ON s.hospital_id = h.id AND s.code = m.seat_code
JOIN master_data.employee e ON e.hospital_id = h.id AND e.code = m.emp_code
WHERE NOT EXISTS (
    SELECT 1 FROM hr.organogram_assignment a WHERE a.hospital_id = h.id AND a.seat_id = s.id AND a.employee_id = e.id AND a.status = 'ACTIVE'
);

-- 7f. Credentialing enforcement policy per hospital
INSERT INTO credentialing.policy (hospital_id, enforce_scheduling, enforce_prescribing, enforce_ot_booking, strict_mode, grace_days)
SELECT h.id, TRUE, TRUE, TRUE, FALSE, 7 FROM hospital_config.hospital h
WHERE NOT EXISTS (SELECT 1 FROM credentialing.policy p WHERE p.hospital_id = h.id);

-- 7g. Clinical credentials (medical, nursing, pharmacy, lab, radiology and physiotherapy registrations)
INSERT INTO hr.credential (hospital_id, employee_id, credential_type, identifier, expires_on, status)
SELECT h.id, e.id,
       CASE WHEN e.designation ILIKE '%Nurse%' THEN 'nursing_registration'
            WHEN e.designation ILIKE '%Pharmacist%' THEN 'pharmacy_registration'
            WHEN e.designation ILIKE '%Lab Technician%' OR e.designation ILIKE '%Phlebotomist%' THEN 'lab_tech_registration'
            WHEN e.designation ILIKE '%Radiographer%' OR e.designation ILIKE '%Radiology%' THEN 'radiology_registration'
            WHEN e.designation ILIKE '%Physiotherapist%' THEN 'physiotherapy_registration'
            ELSE 'medical_license' END,
       COALESCE(e.license_number, 'REG-' || h.code || '-' || e.code),
       COALESCE(e.license_expiry, CURRENT_DATE + INTERVAL '2 years')::date, 'ACTIVE'
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
WHERE (e.license_number IS NOT NULL OR e.designation ILIKE '%Nurse%' OR e.designation ILIKE '%Pharmacist%' OR e.designation ILIKE '%Lab Technician%' OR e.designation ILIKE '%Phlebotomist%' OR e.designation ILIKE '%Radiographer%' OR e.designation ILIKE '%Radiology%' OR e.designation ILIKE '%Physiotherapist%')
  AND NOT EXISTS (
      SELECT 1 FROM hr.credential c WHERE c.hospital_id = h.id AND c.employee_id = e.id AND c.credential_type = CASE
          WHEN e.designation ILIKE '%Nurse%' THEN 'nursing_registration'
          WHEN e.designation ILIKE '%Pharmacist%' THEN 'pharmacy_registration'
          WHEN e.designation ILIKE '%Lab Technician%' OR e.designation ILIKE '%Phlebotomist%' THEN 'lab_tech_registration'
          WHEN e.designation ILIKE '%Radiographer%' OR e.designation ILIKE '%Radiology%' THEN 'radiology_registration'
          WHEN e.designation ILIKE '%Physiotherapist%' THEN 'physiotherapy_registration'
          ELSE 'medical_license' END
  );

-- 7h. Clinical privileges for consultants / doctors / RMOs (OPD scheduling, prescribing, OT booking)
INSERT INTO hr.privilege (hospital_id, employee_id, privilege_code, privilege_name, scope, department, granted_on, expires_on, status, approved_at, notes)
SELECT h.id, e.id, v.privilege_code, v.privilege_name, v.scope, e.department, DATE '2026-04-01', DATE '2028-03-31', 'ACTIVE', NOW() - INTERVAL '30 days', 'Credentialing committee approved'
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
CROSS JOIN (VALUES
    ('SCHEDULE_OPD', 'OPD Scheduling and Consultation', 'OPD'),
    ('PRESCRIBE', 'Prescribe Medicines and Diagnostics', 'OPD/IPD'),
    ('BOOK_OT', 'Book Operation Theatre and Surgical Procedures', 'OT')
) AS v(privilege_code, privilege_name, scope)
WHERE (e.designation ILIKE 'Consultant%' OR e.designation ILIKE 'Resident Medical Officer%' OR e.designation ILIKE 'Resident Doctor%' OR e.designation = 'Visiting Consultant')
  AND (v.privilege_code <> 'BOOK_OT' OR e.designation ILIKE 'Consultant%' OR e.designation = 'Visiting Consultant')
  AND NOT EXISTS (
      SELECT 1 FROM hr.privilege p WHERE p.hospital_id = h.id AND p.employee_id = e.id AND p.privilege_code = v.privilege_code AND p.status = 'ACTIVE'
  );

-- 7i. Leave balances for the current year (casual, sick, earned)
INSERT INTO hr.leave_balance (hospital_id, employee_id, leave_type, year, entitled_days, used_days)
SELECT h.id, e.id, lt.leave_type, EXTRACT(YEAR FROM CURRENT_DATE)::int, lt.entitled,
       CASE lt.leave_type WHEN 'CASUAL' THEN ABS(HASHTEXT(e.code || h.code)) % 5 WHEN 'SICK' THEN ABS(HASHTEXT(e.code || h.code || 's')) % 4 ELSE ABS(HASHTEXT(e.code || h.code || 'e')) % 6 END
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
CROSS JOIN (VALUES ('CASUAL', 12.0), ('SICK', 10.0), ('EARNED', 15.0)) AS lt(leave_type, entitled)
ON CONFLICT (hospital_id, employee_id, leave_type, year) DO NOTHING;

-- 7j. Duty rosters and shifts for the current week (General Ward and ICU)
INSERT INTO hr.roster (hospital_id, ward_id, week_start, status, published_by, published_at)
SELECT h.id, w.id, DATE_TRUNC('week', CURRENT_DATE)::date, 'PUBLISHED', NULL, NOW() - INTERVAL '2 days'
FROM hospital_config.hospital h
JOIN hospital_config.ward w ON w.hospital_id = h.id AND w.code IN ('W-GEN', 'W-ICU')
ON CONFLICT (hospital_id, ward_id, week_start) DO NOTHING;

WITH staff(ward_code, emp_code, ord) AS (VALUES
    ('W-GEN', 'NUR-1', 1), ('W-GEN', 'NUR-3', 2), ('W-GEN', 'NUR-4', 3), ('W-GEN', 'NUR-10', 4), ('W-GEN', 'DOC-1', 5), ('W-GEN', 'DOC-2', 6), ('W-GEN', 'RMO-1', 7),
    ('W-ICU', 'NUR-2', 1), ('W-ICU', 'NUR-5', 2), ('W-ICU', 'DOC-9', 3), ('W-ICU', 'DOC-24', 4), ('W-ICU', 'RES-1', 5)
)
INSERT INTO hr.shift (hospital_id, roster_id, ward_id, employee_id, shift_date, shift_code, role)
SELECT h.id, r.id, w.id, e.id, r.week_start + gs, 
       (ARRAY['EARLY', 'LATE', 'NIGHT'])[1 + ((s.ord + gs) % 3)],
       CASE WHEN s.emp_code LIKE 'DOC-%' OR s.emp_code LIKE 'RMO-%' OR s.emp_code LIKE 'RES-%' THEN 'doctor' ELSE 'nurse' END
FROM hospital_config.hospital h
JOIN staff s ON TRUE
JOIN hospital_config.ward w ON w.hospital_id = h.id AND w.code = s.ward_code
JOIN hr.roster r ON r.hospital_id = h.id AND r.ward_id = w.id AND r.week_start = DATE_TRUNC('week', CURRENT_DATE)::date
JOIN master_data.employee e ON e.hospital_id = h.id AND e.code = s.emp_code
CROSS JOIN generate_series(0, 6) AS gs
ON CONFLICT (roster_id, employee_id, shift_date, shift_code) DO NOTHING;

-- 7k. Leave requests and today's attendance
INSERT INTO hr.leave_request (hospital_id, employee_id, leave_type, from_date, to_date, reason, status)
SELECT h.id, e.id, v.leave_type, CURRENT_DATE + v.start_days, CURRENT_DATE + v.end_days, v.reason, v.status
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('NUR-4', 'CASUAL', 5, 6, 'Family function', 'PENDING'),
    ('PHAR-2', 'SICK', 2, 3, 'Viral fever', 'APPROVED'),
    ('THER-1', 'EARNED', 12, 15, 'Annual leave', 'PENDING')
) AS v(emp_code, leave_type, start_days, end_days, reason, status)
JOIN master_data.employee e ON e.hospital_id = h.id AND e.code = v.emp_code
WHERE NOT EXISTS (
    SELECT 1 FROM hr.leave_request l WHERE l.hospital_id = h.id AND l.employee_id = e.id AND l.leave_type = v.leave_type AND l.from_date = CURRENT_DATE + v.start_days
);

INSERT INTO hr.attendance (hospital_id, employee_id, work_date, check_in_at, check_out_at, status, ward_id)
SELECT h.id, e.id, CURRENT_DATE,
       (CURRENT_DATE + TIME '08:00') AT TIME ZONE 'Asia/Kolkata',
       (CURRENT_DATE + TIME '16:00') AT TIME ZONE 'Asia/Kolkata', 'PRESENT', w.id
FROM hospital_config.hospital h
JOIN (VALUES ('NUR-1'), ('NUR-2'), ('DOC-1'), ('PHAR-1'), ('LAB-1'), ('ADM-1'), ('RAD-1'), ('THER-1'), ('SEC-1'), ('BILL-1')) AS v(emp_code) ON TRUE
JOIN master_data.employee e ON e.hospital_id = h.id AND e.code = v.emp_code
LEFT JOIN hospital_config.ward w ON w.hospital_id = h.id AND w.code = 'W-GEN'
ON CONFLICT (hospital_id, employee_id, work_date) DO NOTHING;

-- 7l. Biometric devices, enrolments and punches
INSERT INTO hr.biometric_device (hospital_id, device_code, name, vendor, model, serial_number, ip_address, port, protocol, api_key, location, sync_interval_minutes, direction_mode, active, last_sync_at, last_punch_at, last_sync_status)
SELECT h.id, v.device_code, v.name, v.vendor, v.model, 'SN-' || h.code || '-' || v.device_code, v.ip, 4370, 'PUSH_API', 'SQ-BIO-' || h.code || '-' || v.device_code, v.location, 15, 'BOTH', TRUE, NOW() - INTERVAL '5 minutes', NOW() - INTERVAL '20 minutes', 'SUCCESS'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('BIO-MAIN-01', 'Main Gate Biometric Reader', 'eSSL', 'X990', '10.20.1.11', 'Main Entrance'),
    ('BIO-OPD-01', 'OPD Reception Biometric Reader', 'ZKTeco', 'MB460', '10.20.1.12', 'OPD Reception'),
    ('BIO-ICU-01', 'ICU Access Biometric Reader', 'Matrix', 'Cosec Door', '10.20.1.13', 'ICU Entrance'),
    ('BIO-OT-01', 'OT Complex Face Reader', 'eSSL', 'FacePro', '10.20.1.14', 'OT Complex')
) AS v(device_code, name, vendor, model, ip, location)
ON CONFLICT (hospital_id, device_code) DO NOTHING;

INSERT INTO hr.biometric_enrollment (hospital_id, employee_id, biometric_id, device_id, finger_label, active, enrolled_on)
SELECT h.id, e.id, 'BIO-' || h.code || '-' || e.code, d.id, 'Right Thumb', TRUE, DATE '2026-04-01'
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
JOIN hr.biometric_device d ON d.hospital_id = h.id AND d.device_code = 'BIO-MAIN-01'
WHERE e.code IN ('DOC-1', 'DOC-2', 'NUR-1', 'NUR-2', 'NUR-3', 'NUR-4', 'PHAR-1', 'LAB-1', 'RAD-1', 'ADM-1', 'FIN-1', 'HR-1', 'SEC-1', 'HK-1', 'EMT-1', 'OT-1', 'BME-1', 'QA-1', 'BILL-1', 'CASH-1')
  AND NOT EXISTS (SELECT 1 FROM hr.biometric_enrollment x WHERE x.hospital_id = h.id AND x.employee_id = e.id AND x.biometric_id = 'BIO-' || h.code || '-' || e.code);

INSERT INTO hr.biometric_punch (id, hospital_id, device_id, employee_id, biometric_id, punched_at, direction, source, processed, notes)
SELECT md5('v298:punch:in:' || h.id::text || ':' || e.code)::uuid, h.id, 'BIO-MAIN-01', e.id, 'BIO-' || h.code || '-' || e.code,
       (CURRENT_DATE + TIME '08:45') AT TIME ZONE 'Asia/Kolkata', 'IN', 'BIOMETRIC', TRUE, 'Seeded morning punch'
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
WHERE e.code IN ('DOC-1', 'NUR-1', 'NUR-2', 'PHAR-1', 'LAB-1', 'RAD-1', 'ADM-1', 'SEC-1')
ON CONFLICT (id) DO NOTHING;

INSERT INTO hr.biometric_punch (id, hospital_id, device_id, employee_id, biometric_id, punched_at, direction, source, processed, notes)
SELECT md5('v298:punch:out:' || h.id::text || ':' || e.code)::uuid, h.id, 'BIO-MAIN-01', e.id, 'BIO-' || h.code || '-' || e.code,
       (CURRENT_DATE + TIME '17:05') AT TIME ZONE 'Asia/Kolkata', 'OUT', 'BIOMETRIC', TRUE, 'Seeded evening punch'
FROM hospital_config.hospital h
JOIN master_data.employee e ON e.hospital_id = h.id
WHERE e.code IN ('DOC-1', 'NUR-1', 'NUR-2', 'PHAR-1', 'LAB-1', 'RAD-1', 'ADM-1', 'SEC-1')
ON CONFLICT (id) DO NOTHING;

-- 7m. Payroll run for last month with PF, ESI, professional tax and TDS lines
INSERT INTO hr.payroll_run (hospital_id, period_start, period_end, status, approved_at, paid_at, notes)
SELECT h.id, (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date, (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 day')::date, 'PAID', NOW() - INTERVAL '12 days', NOW() - INTERVAL '10 days', 'Seeded monthly payroll run'
FROM hospital_config.hospital h
WHERE NOT EXISTS (SELECT 1 FROM hr.payroll_run r WHERE r.hospital_id = h.id AND r.period_start = (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date);

WITH sal AS (
    SELECT h.id AS hospital_id, e.id AS employee_id, e.code, e.designation,
           CASE h.region WHEN 'Maharashtra' THEN 'MAHARASHTRA' WHEN 'Kerala' THEN 'KERALA' WHEN 'Delhi' THEN 'DELHI' ELSE 'DEFAULT' END AS state,
           CASE
             WHEN e.code = 'EXEC-1' THEN 425000
             WHEN e.code = 'EXEC-3' THEN 450000
             WHEN e.code = 'EXEC-2' THEN 350000
             WHEN e.code = 'EXEC-4' THEN 325000
             WHEN e.code = 'EXEC-5' THEN 185000
             WHEN e.designation ILIKE 'Consultant%' THEN 220000 + (ABS(HASHTEXT(e.code || h.code)) % 60000)
             WHEN e.designation ILIKE 'Resident Medical Officer%' THEN 95000
             WHEN e.designation ILIKE 'Resident Doctor%' THEN 65000
             WHEN e.designation ILIKE '%Nursing Superintendent%' THEN 85000
             WHEN e.designation ILIKE '%Staff Nurse%' THEN 32000 + (ABS(HASHTEXT(e.code || h.code)) % 6000)
             WHEN e.designation ILIKE '%Chief Pharmacist%' THEN 48000
             WHEN e.designation ILIKE '%Pharmacist%' THEN 32000
             WHEN e.designation ILIKE '%Lab Technician%' OR e.designation ILIKE '%Radiographer%' OR e.designation ILIKE '%Radiology%' OR e.designation ILIKE '%Phlebotomist%' THEN 26000 + (ABS(HASHTEXT(e.code || h.code)) % 4000)
             WHEN e.designation ILIKE '%Manager%' OR e.designation ILIKE '%Officer%' OR e.designation ILIKE '%Engineer%' OR e.designation ILIKE '%Administrator%' THEN 45000 + (ABS(HASHTEXT(e.code || h.code)) % 40000)
             WHEN e.designation ILIKE '%Front Office%' OR e.designation ILIKE '%Receptionist%' OR e.designation ILIKE '%Billing%' OR e.designation ILIKE '%Cashier%' OR e.designation ILIKE '%Contact Centre%' OR e.designation ILIKE '%Medical Coder%' THEN 22000 + (ABS(HASHTEXT(e.code || h.code)) % 6000)
             WHEN e.designation ILIKE '%Housekeeping%' OR e.designation ILIKE '%Security%' OR e.designation ILIKE '%Kitchen%' OR e.designation ILIKE '%Ambulance%' THEN 18000 + (ABS(HASHTEXT(e.code || h.code)) % 6000)
             ELSE 30000 + (ABS(HASHTEXT(e.code || h.code)) % 10000)
           END::numeric AS salary
    FROM hospital_config.hospital h
    JOIN master_data.employee e ON e.hospital_id = h.id
), calc AS (
    SELECT s.*, ROUND(s.salary * 0.5, 2) AS basic, ROUND(s.salary * 0.5, 2) AS allowances, s.salary AS gross,
           ROUND(LEAST(s.salary * 0.5, 15000) * 0.12, 2) AS pf_employee,
           ROUND(LEAST(s.salary * 0.5, 15000) * 0.12, 2) AS pf_employer,
           CASE WHEN s.salary <= 21000 THEN ROUND(s.salary * 0.0075, 2) ELSE 0 END AS esi_employee,
           CASE WHEN s.salary <= 21000 THEN ROUND(s.salary * 0.0325, 2) ELSE 0 END AS esi_employer,
           CASE s.state WHEN 'MAHARASHTRA' THEN CASE WHEN s.salary >= 15000 THEN 200 ELSE 0 END WHEN 'KERALA' THEN CASE WHEN s.salary >= 12500 THEN 200 ELSE 0 END WHEN 'DELHI' THEN 0 ELSE 200 END AS pt,
           CASE WHEN s.designation ILIKE 'Consultant%' OR s.code LIKE 'EXEC-%' THEN ROUND(s.salary * 0.10, 2) ELSE 0 END AS tds
    FROM sal s
)
INSERT INTO hr.payroll_line (hospital_id, payroll_run_id, employee_id, basic, allowances, gross, pf_employee, pf_employer, esi_employee, esi_employer, professional_tax, tds, other_deductions, total_deductions, net_pay, days_present, days_absent, status)
SELECT c.hospital_id, r.id, c.employee_id, c.basic, c.allowances, c.gross, c.pf_employee, c.pf_employer, c.esi_employee, c.esi_employer, c.pt, c.tds, 0,
       c.pf_employee + c.esi_employee + c.pt + c.tds, c.gross - (c.pf_employee + c.esi_employee + c.pt + c.tds), 26, 0, 'PAID'
FROM calc c
JOIN hr.payroll_run r ON r.hospital_id = c.hospital_id AND r.period_start = (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date
WHERE NOT EXISTS (SELECT 1 FROM hr.payroll_line pl WHERE pl.payroll_run_id = r.id AND pl.employee_id = c.employee_id);

UPDATE hr.payroll_run r
SET total_gross = x.gross, total_deductions = x.ded, total_net = x.net
FROM (SELECT payroll_run_id, SUM(gross) AS gross, SUM(total_deductions) AS ded, SUM(net_pay) AS net FROM hr.payroll_line GROUP BY payroll_run_id) x
WHERE r.id = x.payroll_run_id AND r.status = 'PAID';

-- 8. Visiting consultants, their OPD sessions, onboarding, payouts and OPD calendar
INSERT INTO scheduling.visiting_consultant (hospital_id, full_name, registration_number, qualification, specialty, department_id, phone, email, visit_fee_inr, commission_percent, active)
SELECT h.id, v.full_name, v.reg_no, v.qualification, v.specialty,
       (SELECT d.id FROM hospital_config.department d WHERE d.hospital_id = h.id AND d.code = v.dept_code LIMIT 1),
       v.phone, v.email, v.fee, v.share_pct, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('Dr. Rajeev Menon', 'MH-VC-1001', 'MBBS, MD, DM (Cardiology)', 'Cardiology', 'CARD', '98230 21001', 'rajeev.menon@consultants.in', 1500.00, 60.00),
    ('Dr. Ananya Krishnan', 'MH-VC-1002', 'MBBS, MD, DM (Neurology)', 'Neurology', 'NEURO', '98230 21002', 'ananya.krishnan@consultants.in', 1400.00, 60.00),
    ('Dr. Suresh Kulkarni', 'MH-VC-1003', 'MBBS, MS (Orthopaedics)', 'Orthopaedics', 'ORTHO', '98230 21003', 'suresh.kulkarni@consultants.in', 1200.00, 55.00),
    ('Dr. Meera Pillai', 'MH-VC-1004', 'MBBS, MD, DM (Medical Oncology)', 'Oncology', 'ONCO', '98230 21004', 'meera.pillai@consultants.in', 1600.00, 60.00),
    ('Dr. Nikhil Deshmukh', 'MH-VC-1005', 'MBBS, MD, DM (Nephrology)', 'Nephrology', 'NEPH', '98230 21005', 'nikhil.deshpukh@consultants.in', 1300.00, 55.00),
    ('Dr. Shruti Joshi', 'MH-VC-1006', 'MBBS, MD (Paediatrics)', 'Paediatrics', 'PAED', '98230 21006', 'shruti.joshi@consultants.in', 1000.00, 50.00),
    ('Dr. Ritu Sharma', 'MH-VC-1007', 'MBBS, MS (OBG)', 'Obstetrics & Gynaecology', 'OBG', '98230 21007', 'ritu.sharma@consultants.in', 1200.00, 55.00),
    ('Dr. Prakash Rao', 'MH-VC-1008', 'MBBS, MS (ENT)', 'ENT', 'ENT', '98230 21008', 'prakash.rao@consultants.in', 1100.00, 55.00),
    ('Dr. Kavita Nair', 'MH-VC-1009', 'MBBS, MS (Ophthalmology)', 'Ophthalmology', 'OPHTH', '98230 21009', 'kavita.nair@consultants.in', 1000.00, 50.00),
    ('Dr. Rohit Agarwal', 'MH-VC-1010', 'MBBS, MD (Dermatology)', 'Dermatology', 'DERM', '98230 21010', 'rohit.agarwal@consultants.in', 900.00, 50.00),
    ('Dr. Sneha Kulkarni', 'MH-VC-1011', 'MBBS, MD (Psychiatry)', 'Psychiatry', 'PSYCH', '98230 21011', 'sneha.kulkarni@consultants.in', 1200.00, 55.00),
    ('Dr. Uday Shankar', 'MH-VC-1012', 'MBBS, MS, MCh (Urology)', 'Urology', 'URO', '98230 21012', 'uday.shankar@consultants.in', 1400.00, 60.00),
    ('Dr. Anil Kumar', 'MH-VC-1013', 'MBBS, MD (Pulmonary Medicine)', 'Pulmonology', 'PULMO', '98230 21013', 'anil.kumar@consultants.in', 1200.00, 55.00),
    ('Dr. Deepa Iyer', 'MH-VC-1014', 'MBBS, MD, DM (Gastroenterology)', 'Gastroenterology', 'GASTRO', '98230 21014', 'deepa.iyer@consultants.in', 1500.00, 60.00),
    ('Dr. Manish Gupta', 'MH-VC-1015', 'MBBS, MD, DM (Endocrinology)', 'Endocrinology', 'ENDO', '98230 21015', 'manish.gupta@consultants.in', 1300.00, 55.00),
    ('Dr. Sameera Khan', 'MH-VC-1016', 'MBBS, MD (Rheumatology)', 'Rheumatology', 'RHEUM', '98230 21016', 'sameera.khan@consultants.in', 1200.00, 55.00),
    ('Dr. Varun Malhotra', 'MH-VC-1017', 'MBBS, MS, MCh (Plastic Surgery)', 'Plastic & Reconstructive Surgery', 'PLASTIC', '98230 21017', 'varun.malhotra@consultants.in', 1500.00, 60.00),
    ('Dr. Leela Menon', 'MH-VC-1018', 'MBBS, MS (General Surgery)', 'General Surgery', 'SURG', '98230 21018', 'leela.menon@consultants.in', 1200.00, 55.00)
) AS v(full_name, reg_no, qualification, specialty, dept_code, phone, email, fee, share_pct)
WHERE NOT EXISTS (SELECT 1 FROM scheduling.visiting_consultant x WHERE x.hospital_id = h.id AND x.registration_number = v.reg_no);

INSERT INTO hr.consultant (hospital_id, doctor_name, registration_number, qualification, specialty, department, department_id, consultant_type, opd_days, sessions_per_week, session_fee, consultation_share_pct, tds_pct, tds_section, billing_service_code, scheduling_visiting_consultant_id, contract_ref, contract_start, contract_end, onboarding_status, pan, bank_account_number, bank_ifsc, bank_name, phone, email, status)
SELECT h.id, v.full_name, v.reg_no, v.qualification, v.specialty, d.name, d.id, 'VISITING', v.opd_days, v.sessions, v.fee, v.share_pct, 10.00, '194J', 'CONS-OPD', vc.id, 'VC-2026-' || SUBSTR(v.reg_no, 7), DATE '2026-04-01', DATE '2027-03-31', 'COMPLETED', v.pan, v.bank_ac, v.bank_ifsc, v.bank_name, v.phone, v.email, 'ACTIVE'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('Dr. Rajeev Menon', 'MH-VC-1001', 'MBBS, MD, DM (Cardiology)', 'Cardiology', 'CARD', 'Mon, Wed, Fri', 3, 1500, 60, 'ABCPM1234A', '50100011223344', 'HDFC0000123', 'HDFC Bank', '98230 21001', 'rajeev.menon@consultants.in'),
    ('Dr. Ananya Krishnan', 'MH-VC-1002', 'MBBS, MD, DM (Neurology)', 'Neurology', 'NEURO', 'Tue, Thu, Sat', 3, 1400, 60, 'ABCPK2345B', '50100011223345', 'HDFC0000123', 'HDFC Bank', '98230 21002', 'ananya.krishnan@consultants.in'),
    ('Dr. Suresh Kulkarni', 'MH-VC-1003', 'MBBS, MS (Orthopaedics)', 'Orthopaedics', 'ORTHO', 'Mon, Thu', 2, 1200, 55, 'ABCPK3456C', '50100011223346', 'HDFC0000123', 'HDFC Bank', '98230 21003', 'suresh.kulkarni@consultants.in'),
    ('Dr. Meera Pillai', 'MH-VC-1004', 'MBBS, MD, DM (Medical Oncology)', 'Oncology', 'ONCO', 'Wed, Fri', 2, 1600, 60, 'ABCPP4567D', '50100011223347', 'HDFC0000123', 'HDFC Bank', '98230 21004', 'meera.pillai@consultants.in'),
    ('Dr. Nikhil Deshmukh', 'MH-VC-1005', 'MBBS, MD, DM (Nephrology)', 'Nephrology', 'NEPH', 'Tue, Sat', 2, 1300, 55, 'ABCPD5678E', '50100011223348', 'HDFC0000123', 'HDFC Bank', '98230 21005', 'nikhil.deshpukh@consultants.in'),
    ('Dr. Shruti Joshi', 'MH-VC-1006', 'MBBS, MD (Paediatrics)', 'Paediatrics', 'PAED', 'Mon, Wed, Sat', 3, 1000, 50, 'ABCPJ6789F', '50100011223349', 'HDFC0000123', 'HDFC Bank', '98230 21006', 'shruti.joshi@consultants.in'),
    ('Dr. Ritu Sharma', 'MH-VC-1007', 'MBBS, MS (OBG)', 'Obstetrics & Gynaecology', 'OBG', 'Tue, Thu', 2, 1200, 55, 'ABCPS7890G', '50100011223350', 'HDFC0000123', 'HDFC Bank', '98230 21007', 'ritu.sharma@consultants.in'),
    ('Dr. Prakash Rao', 'MH-VC-1008', 'MBBS, MS (ENT)', 'ENT', 'ENT', 'Wed, Sat', 2, 1100, 55, 'ABCPR8901H', '50100011223351', 'HDFC0000123', 'HDFC Bank', '98230 21008', 'prakash.rao@consultants.in'),
    ('Dr. Kavita Nair', 'MH-VC-1009', 'MBBS, MS (Ophthalmology)', 'Ophthalmology', 'OPHTH', 'Mon, Fri', 2, 1000, 50, 'ABCPN9012I', '50100011223352', 'HDFC0000123', 'HDFC Bank', '98230 21009', 'kavita.nair@consultants.in'),
    ('Dr. Rohit Agarwal', 'MH-VC-1010', 'MBBS, MD (Dermatology)', 'Dermatology', 'DERM', 'Tue, Fri', 2, 900, 50, 'ABCPA0123J', '50100011223353', 'HDFC0000123', 'HDFC Bank', '98230 21010', 'rohit.agarwal@consultants.in'),
    ('Dr. Sneha Kulkarni', 'MH-VC-1011', 'MBBS, MD (Psychiatry)', 'Psychiatry', 'PSYCH', 'Wed, Sat', 2, 1200, 55, 'ABCPK1234K', '50100011223354', 'HDFC0000123', 'HDFC Bank', '98230 21011', 'sneha.kulkarni@consultants.in'),
    ('Dr. Uday Shankar', 'MH-VC-1012', 'MBBS, MS, MCh (Urology)', 'Urology', 'URO', 'Mon, Thu', 2, 1400, 60, 'ABCPS2345L', '50100011223355', 'HDFC0000123', 'HDFC Bank', '98230 21012', 'uday.shankar@consultants.in'),
    ('Dr. Anil Kumar', 'MH-VC-1013', 'MBBS, MD (Pulmonary Medicine)', 'Pulmonology', 'PULMO', 'Tue, Fri', 2, 1200, 55, 'ABCPK3456M', '50100011223356', 'HDFC0000123', 'HDFC Bank', '98230 21013', 'anil.kumar@consultants.in'),
    ('Dr. Deepa Iyer', 'MH-VC-1014', 'MBBS, MD, DM (Gastroenterology)', 'Gastroenterology', 'GASTRO', 'Wed, Sat', 2, 1500, 60, 'ABCPI4567N', '50100011223357', 'HDFC0000123', 'HDFC Bank', '98230 21014', 'deepa.iyer@consultants.in'),
    ('Dr. Manish Gupta', 'MH-VC-1015', 'MBBS, MD, DM (Endocrinology)', 'Endocrinology', 'ENDO', 'Mon, Thu', 2, 1300, 55, 'ABCPG5678O', '50100011223358', 'HDFC0000123', 'HDFC Bank', '98230 21015', 'manish.gupta@consultants.in'),
    ('Dr. Sameera Khan', 'MH-VC-1016', 'MBBS, MD (Rheumatology)', 'Rheumatology', 'RHEUM', 'Tue, Sat', 2, 1200, 55, 'ABCPK6789P', '50100011223359', 'HDFC0000123', 'HDFC Bank', '98230 21016', 'sameera.khan@consultants.in'),
    ('Dr. Varun Malhotra', 'MH-VC-1017', 'MBBS, MS, MCh (Plastic Surgery)', 'Plastic & Reconstructive Surgery', 'PLASTIC', 'Fri', 1, 1500, 60, 'ABCPM7890Q', '50100011223360', 'HDFC0000123', 'HDFC Bank', '98230 21017', 'varun.malhotra@consultants.in'),
    ('Dr. Leela Menon', 'MH-VC-1018', 'MBBS, MS (General Surgery)', 'General Surgery', 'SURG', 'Mon, Wed, Fri', 3, 1200, 55, 'ABCPM8901R', '50100011223361', 'HDFC0000123', 'HDFC Bank', '98230 21018', 'leela.menon@consultants.in')
) AS v(full_name, reg_no, qualification, specialty, dept_code, opd_days, sessions, fee, share_pct, pan, bank_ac, bank_ifsc, bank_name, phone, email)
JOIN hospital_config.department d ON d.hospital_id = h.id AND d.code = v.dept_code
JOIN scheduling.visiting_consultant vc ON vc.hospital_id = h.id AND vc.registration_number = v.reg_no
WHERE NOT EXISTS (SELECT 1 FROM hr.consultant x WHERE x.hospital_id = h.id AND x.registration_number = v.reg_no AND x.doctor_name = v.full_name);

-- 8a. Consultant onboarding checklist items
INSERT INTO hr.consultant_onboarding_item (hospital_id, consultant_id, item_code, item_name, mandatory, status, due_on, completed_on, document_ref)
SELECT c.hospital_id, c.id, v.item_code, v.item_name, TRUE, 'COMPLETED', DATE '2026-04-08', DATE '2026-04-05', 'CRED-' || c.contract_ref || '-' || v.item_code
FROM hr.consultant c
CROSS JOIN (VALUES
    ('LICENSE_VERIFICATION', 'Council registration / licence verification'),
    ('DEGREE_VERIFICATION', 'Qualification and degree verification'),
    ('INDEMNITY_INSURANCE', 'Professional indemnity insurance certificate'),
    ('NABH_ORIENTATION', 'NABH / hospital orientation'),
    ('IT_ACCESS', 'EMR / IT access and confidentiality undertaking'),
    ('CREDENTIALING_COMMITTEE', 'Credentialing committee approval')
) AS v(item_code, item_name)
ON CONFLICT (consultant_id, item_code) DO NOTHING;

-- 8b. Weekly OPD sessions for visiting consultants
WITH ranked AS (
    SELECT vc.id AS vc_id, vc.hospital_id, vc.department_id, vc.full_name, vc.visit_fee_inr,
           ROW_NUMBER() OVER (PARTITION BY vc.hospital_id ORDER BY vc.registration_number) AS rn
    FROM scheduling.visiting_consultant vc
)
INSERT INTO scheduling.opd_session (hospital_id, visiting_consultant_id, department_id, weekday, session, start_time, end_time, token_cap, room_number, consultant_type, valid_from, valid_to, active)
SELECT r.hospital_id, r.vc_id, r.department_id, v.weekday, v.session, v.start_time, v.end_time, 30, 'OPD-' || LPAD(r.rn::text, 2, '0'), 'visiting', DATE '2026-04-01', DATE '2027-03-31', TRUE
FROM ranked r
CROSS JOIN LATERAL (VALUES
    (1 + ((r.rn - 1) % 5), 'morning', TIME '09:00', TIME '13:00'),
    (1 + ((r.rn + 1) % 5), 'evening', TIME '17:00', TIME '20:00')
) AS v(weekday, session, start_time, end_time)
WHERE NOT EXISTS (
    SELECT 1 FROM scheduling.opd_session s WHERE s.hospital_id = r.hospital_id AND s.visiting_consultant_id = r.vc_id AND s.weekday = v.weekday AND s.session = v.session
);

-- 8c. Consultant sessions for the next 14 days
WITH ranked AS (
    SELECT c.id AS consultant_id, c.hospital_id, c.department_id, c.session_fee,
           ROW_NUMBER() OVER (PARTITION BY c.hospital_id ORDER BY c.registration_number) AS rn
    FROM hr.consultant c
), days AS (
    SELECT r.*, (CURRENT_DATE + gs) AS session_date, EXTRACT(ISODOW FROM (CURRENT_DATE + gs))::int AS dow
    FROM ranked r CROSS JOIN generate_series(1, 14) AS gs
)
INSERT INTO hr.consultant_session (hospital_id, consultant_id, department_id, session_date, weekday, start_time, end_time, session_type, room, token_cap, fee_amount, status)
SELECT d.hospital_id, d.consultant_id, d.department_id, d.session_date, d.dow,
       CASE WHEN d.dow = 1 + ((d.rn - 1) % 5) THEN TIME '09:00' ELSE TIME '17:00' END,
       CASE WHEN d.dow = 1 + ((d.rn - 1) % 5) THEN TIME '13:00' ELSE TIME '20:00' END,
       'OPD', 'OPD-' || LPAD(d.rn::text, 2, '0'), 30, d.session_fee, 'SCHEDULED'
FROM days d
WHERE d.dow IN (1 + ((d.rn - 1) % 5), 1 + ((d.rn + 1) % 5))
  AND NOT EXISTS (
      SELECT 1 FROM hr.consultant_session s WHERE s.hospital_id = d.hospital_id AND s.consultant_id = d.consultant_id AND s.session_date = d.session_date
        AND s.start_time = CASE WHEN d.dow = 1 + ((d.rn - 1) % 5) THEN TIME '09:00' ELSE TIME '17:00' END
  );

-- 8d. Consultant payout statements for last month (TDS 194J)
INSERT INTO hr.consultant_payout (hospital_id, consultant_id, period_start, period_end, sessions_count, session_fee_total, consultation_gross, consultation_share_amount, tds_section, tds_rate, tds_amount, other_deductions, net_payout, status, invoice_ref, paid_at)
SELECT c.hospital_id, c.id,
       (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date,
       (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 day')::date,
       c.sessions_per_week * 4,
       c.session_fee * c.sessions_per_week * 4,
       c.session_fee * c.sessions_per_week * 4 * 1.5,
       ROUND(c.session_fee * c.sessions_per_week * 4 * 1.5 * c.consultation_share_pct / 100, 2),
       c.tds_section, c.tds_pct,
       ROUND(c.session_fee * c.sessions_per_week * 4 * 1.5 * c.consultation_share_pct / 100 * c.tds_pct / 100, 2),
       0,
       ROUND(c.session_fee * c.sessions_per_week * 4 * 1.5 * c.consultation_share_pct / 100, 2) - ROUND(c.session_fee * c.sessions_per_week * 4 * 1.5 * c.consultation_share_pct / 100 * c.tds_pct / 100, 2),
       'PAID', 'INV-' || c.contract_ref, NOW() - INTERVAL '8 days'
FROM hr.consultant c
WHERE NOT EXISTS (
    SELECT 1 FROM hr.consultant_payout p WHERE p.hospital_id = c.hospital_id AND p.consultant_id = c.id AND p.period_start = (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date
);

-- 8e. Emergency duty roster for the next 7 days
WITH duty(emp_code, shift, ord) AS (VALUES
    ('RMO-1', 'morning', 1), ('DOC-23', 'evening', 2), ('RMO-2', 'night', 3),
    ('DOC-1', 'morning', 4), ('DOC-3', 'evening', 5), ('RES-2', 'night', 6)
)
INSERT INTO scheduling.emergency_duty_roster (hospital_id, duty_date, shift, staff_name, department_id, duty_role, phone, active, notes)
SELECT h.id, CURRENT_DATE + gs, d.shift, e.first_name || ' ' || e.last_name,
       (SELECT dep.id FROM hospital_config.department dep WHERE dep.hospital_id = h.id AND dep.code = 'EMER' LIMIT 1),
       CASE WHEN d.shift = 'night' THEN 'duty_doctor' ELSE 'emergency_consultant' END,
       e.phone, TRUE, 'Seeded ED duty roster'
FROM hospital_config.hospital h
CROSS JOIN generate_series(0, 6) AS gs
JOIN duty d ON TRUE
JOIN master_data.employee e ON e.hospital_id = h.id AND e.code = d.emp_code
WHERE NOT EXISTS (
    SELECT 1 FROM scheduling.emergency_duty_roster r WHERE r.hospital_id = h.id AND r.duty_date = CURRENT_DATE + gs AND r.shift = d.shift AND r.staff_name = e.first_name || ' ' || e.last_name
);

-- 9. Vendors / suppliers with GSTIN, contact and credit metadata
INSERT INTO master_data.vendor (hospital_id, code, name, contact_person, phone, email, address, tax_id, is_active)
SELECT h.id, v.code, v.name, v.contact_person, v.phone, v.email, v.address, v.tax_id, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('VND-SAHYADRI', 'Sahyadri Medical Supplies Pvt Ltd', 'Prakash Jadhav', '+91 20 2567 8800', 'sales@vnd-sahyadri.in', 'Hadapsar Industrial Estate, Pune', '27AAACS1234A1Z5'),
    ('VND-DECCAN', 'Deccan Pharma Distributors', 'Shrikant Kulkarni', '+91 20 2444 1122', 'sales@vnd-deccan.in', 'Shivajinagar, Pune', '27AABCD5678B1Z2'),
    ('VND-MEDTECH', 'MedTech India Devices', 'Neeraj Malhotra', '+91 11 4055 7788', 'sales@vnd-medtech.in', 'Okhla Phase II, New Delhi', '07AABCM9012C1Z9'),
    ('VND-APEX', 'Apex Surgical Implants Pvt Ltd', 'Rakesh Sharma', '+91 22 6789 1200', 'sales@apeximplants.in', 'Andheri East, Mumbai', '27AABCA2345D1Z7'),
    ('VND-BHARAT-ORTHO', 'Bharat Ortho Implants Pvt Ltd', 'Dr. Suresh Mehta', '+91 79 2654 3300', 'sales@bharatortho.in', 'Navrangpura, Ahmedabad, Gujarat', '24AABCB3456E1Z8'),
    ('VND-CARDIOCARE', 'CardioCare Devices India Pvt Ltd', 'Nandini Rao', '+91 80 4123 5600', 'sales@cardiocare.in', 'Peenya Industrial Area, Bengaluru, Karnataka', '29AABCC4567F1Z9'),
    ('VND-KERALA-DRUG', 'Kerala Drug House', 'Mohammed Rafi', '+91 484 235 7788', 'sales@keraladrughouse.in', 'MG Road, Kochi, Kerala', '32AABCD5678G1Z1'),
    ('VND-DELHI-LAB', 'Delhi Scientific Labs', 'Amit Bansal', '+91 11 4567 8900', 'sales@delhiscientific.in', 'Okhla Industrial Area, New Delhi', '07AABCD6789H1Z2'),
    ('VND-LIFELINE', 'Lifeline Oxygen & Gases Pvt Ltd', 'Suresh Pillai', '+91 20 2789 4500', 'sales@lifelineoxygen.in', 'Bhosari MIDC, Pune', '27AABCL7890I1Z3'),
    ('VND-PRIME-DIAG', 'Prime Diagnostics Reagents', 'Ritu Agarwal', '+91 22 2678 9000', 'sales@primediagnostics.in', 'Turbhe MIDC, Navi Mumbai', '27AABCP8901J1Z4'),
    ('VND-SANJIVANI', 'Sanjivani Blood Bank Supplies', 'Karan Mehta', '+91 20 2456 7800', 'sales@sanjivanisupplies.in', 'Kothrud, Pune', '27AABCS9012K1Z5'),
    ('VND-CLEANCARE', 'CleanCare Facility Services', 'Sunita More', '+91 20 2678 1122', 'sales@cleancare.in', 'Baner, Pune', '27AABCC0123L1Z6'),
    ('VND-ANNAPURNA', 'Annapurna Dietary Services', 'Ramesh Kamat', '+91 20 2567 3344', 'sales@annapurnadiet.in', 'Aundh, Pune', '27AABCA1234M1Z7'),
    ('VND-BIOMED', 'BioMed Engineering Services Pvt Ltd', 'Vinod Kulkarni', '+91 20 2789 6677', 'service@biomedeng.in', 'Chinchwad, Pune', '27AABCB2345N1Z8'),
    ('VND-NOVA-LOG', 'Nova Pharma Logistics Pvt Ltd', 'Farah Khan', '+91 22 4055 9900', 'ops@novapharma.in', 'Bhiwandi, Maharashtra', '27AABCN3456O1Z9'),
    ('VND-GLOBAL-SURG', 'Global Surgical Sutures India Ltd', 'Prakash Menon', '+91 44 4567 1200', 'sales@globalsurg.in', 'Ambattur, Chennai, Tamil Nadu', '33AABCG4567P1Z1')
) AS v(code, name, contact_person, phone, email, address, tax_id)
ON CONFLICT (hospital_id, code) DO NOTHING;

-- 9a. Hospital pharmacy drug licences (Retail 20B/20C, Wholesale 20B/21B, NDPS)
INSERT INTO pharmacy.drug_licence (hospital_id, licence_type, licence_number, issued_by, premises_address, premises_type, pharmacist_name, pharmacist_reg_no, valid_from, valid_to, status, notes)
SELECT h.id, v.licence_type, v.prefix || '-' || h.code || '-' || v.suffix, v.issued_by,
       h.address_line1 || ', ' || h.city || ' - ' || h.postal_code, 'HOSPITAL_PHARMACY',
       COALESCE((SELECT e.first_name || ' ' || e.last_name FROM master_data.employee e WHERE e.hospital_id = h.id AND e.code = 'PHAR-1' LIMIT 1), 'Chief Pharmacist'),
       'PHARM-' || h.code || '-2001', DATE '2024-04-01', DATE '2029-03-31', 'ACTIVE', v.notes
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('RETAIL_20B_20C', 'FDA', '20B-2024-0451', 'Retail sale of drugs - Form 20B / 21C', 'Hospital retail pharmacy licence'),
    ('WHOLESALE_20B_21B', 'FDA', '20B-21B-2024-0452', 'Wholesale distribution - Form 20B / 21B', 'Institutional supply licence for wards and OT'),
    ('NDPS_FORM_20', 'NDPS', 'NDPS-2024-0453', 'State Drugs Controller / NDPS Licensing Authority', 'Custody of Schedule X / NDPS drugs in double-locked safe')
) AS v(licence_type, prefix, suffix, issued_by, notes)
WHERE NOT EXISTS (SELECT 1 FROM pharmacy.drug_licence l WHERE l.hospital_id = h.id AND l.licence_number = v.prefix || '-' || h.code || '-' || v.suffix);

-- 9b. Distributor credit terms and consignment arrangements
INSERT INTO pharmacy.distributor_credit_term (hospital_id, vendor_id, credit_days, credit_limit, consignment, settlement_terms, active, notes)
SELECT h.id, v.id,
       CASE v.code WHEN 'VND-DECCAN' THEN 30 WHEN 'VND-NOVA-LOG' THEN 45 WHEN 'VND-KERALA-DRUG' THEN 30 WHEN 'VND-APEX' THEN 60 WHEN 'VND-CARDIOCARE' THEN 60 WHEN 'VND-BHARAT-ORTHO' THEN 60 ELSE 30 END,
       CASE v.code WHEN 'VND-APEX' THEN 2500000 WHEN 'VND-CARDIOCARE' THEN 3000000 WHEN 'VND-BHARAT-ORTHO' THEN 2000000 WHEN 'VND-DECCAN' THEN 1500000 WHEN 'VND-NOVA-LOG' THEN 1200000 ELSE 500000 END,
       CASE WHEN v.code IN ('VND-CARDIOCARE', 'VND-APEX') THEN TRUE ELSE FALSE END,
       CASE WHEN v.code IN ('VND-CARDIOCARE', 'VND-APEX') THEN 'Consignment stock reconciled monthly; invoice raised on implantation/issue; 60-day payment cycle' ELSE 'NEFT/RTGS within credit period; 2% early payment discount within 10 days' END, TRUE, 'Seeded credit term'
FROM hospital_config.hospital h
JOIN master_data.vendor v ON v.hospital_id = h.id
WHERE v.code IN ('VND-SAHYADRI', 'VND-DECCAN', 'VND-MEDTECH', 'VND-APEX', 'VND-BHARAT-ORTHO', 'VND-CARDIOCARE', 'VND-KERALA-DRUG', 'VND-NOVA-LOG', 'VND-GLOBAL-SURG')
ON CONFLICT (hospital_id, vendor_id) DO NOTHING;

-- 9c. Rate contracts with suppliers (drugs, consumables, implants, lab reagents)
INSERT INTO ops.rate_contract (hospital_id, vendor_id, contract_ref, item_code, item_name, rate, unit, min_quantity, valid_from, valid_to, status, notes)
SELECT h.id, v.id, 'RC-2026-' || SUBSTR(v.code, 5), r.item_code, r.item_name, r.rate, r.unit, r.min_qty, DATE '2026-04-01', DATE '2027-03-31', 'ACTIVE', 'Seeded annual rate contract'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('PARA-500', 'Paracetamol 500 mg tablet', 'VND-DECCAN', 'TAB', 2.20, 1000),
    ('AMOX-500', 'Amoxicillin 500 mg capsule', 'VND-DECCAN', 'CAP', 7.20, 500),
    ('AZITH-500', 'Azithromycin 500 mg tablet', 'VND-DECCAN', 'TAB', 25.00, 300),
    ('CEFT-1G', 'Ceftriaxone 1 g injection', 'VND-DECCAN', 'VIAL', 58.00, 200),
    ('MERONEM-1G', 'Meropenem 1 g injection', 'VND-DECCAN', 'VIAL', 480.00, 100),
    ('PIPTAZ-4.5', 'Piperacillin Tazobactam 4.5 g injection', 'VND-DECCAN', 'VIAL', 320.00, 100),
    ('NS-500', 'Normal Saline 500 mL', 'VND-DECCAN', 'BTL', 32.00, 500),
    ('RL-500', 'Ringer Lactate 500 mL', 'VND-DECCAN', 'BTL', 38.00, 500),
    ('INSULIN-R', 'Human Regular Insulin 100 IU/mL', 'VND-DECCAN', 'VIAL', 165.00, 100),
    ('ENOX-40', 'Enoxaparin 40 mg/0.4 mL', 'VND-DECCAN', 'SYR', 285.00, 200),
    ('CONS-SYRINGE-5', 'Disposable Syringe 5 mL with needle', 'VND-SAHYADRI', 'PCS', 4.20, 5000),
    ('CONS-SYRINGE-10', 'Disposable Syringe 10 mL with needle', 'VND-SAHYADRI', 'PCS', 5.50, 5000),
    ('CONS-IV-CANNULA-20', 'IV Cannula 20G', 'VND-SAHYADRI', 'PCS', 12.00, 2000),
    ('CONS-IV-SET', 'IV Infusion Set with drip chamber', 'VND-SAHYADRI', 'PCS', 18.00, 2000),
    ('CONS-GLOVES-NITRILE-M', 'Nitrile Examination Gloves Medium', 'VND-SAHYADRI', 'BOX', 280.00, 500),
    ('CONS-GLOVES-SURG-7.5', 'Sterile Surgical Gloves 7.5', 'VND-SAHYADRI', 'PAIR', 42.00, 1000),
    ('CONS-ECG-ELECTRODE', 'ECG Electrode Pad', 'VND-SAHYADRI', 'PACK', 180.00, 300),
    ('CONS-VACUTAINER-EDTA', 'EDTA Vacutainer Tube', 'VND-PRIME-DIAG', 'PCS', 8.50, 2000),
    ('CONS-VACUTAINER-PLAIN', 'Plain Vacutainer Tube', 'VND-PRIME-DIAG', 'PCS', 8.00, 2000),
    ('CONS-URINE-BAG', 'Urine Collection Bag 2000 mL', 'VND-SAHYADRI', 'PCS', 28.00, 500),
    ('CONS-CATHETER-FOLEY', 'Foley Balloon Catheter 16Fr', 'VND-SAHYADRI', 'PCS', 85.00, 500),
    ('CONS-ET-TUBE-7.5', 'Endotracheal Tube cuffed 7.5', 'VND-SAHYADRI', 'PCS', 95.00, 300),
    ('CONS-SUCTION-CATH', 'Suction Catheter 12Fr', 'VND-SAHYADRI', 'PCS', 22.00, 500),
    ('CONS-VENT-CIRCUIT', 'Ventilator Circuit Adult', 'VND-SAHYADRI', 'SET', 280.00, 200),
    ('CONS-OXYGEN-MASK', 'Oxygen Mask with tubing', 'VND-SAHYADRI', 'PCS', 45.00, 500),
    ('CONS-NEB-MASK', 'Nebulizer Mask Adult', 'VND-SAHYADRI', 'PCS', 38.00, 500),
    ('CONS-DRESSING-SET', 'Sterile Dressing Set', 'VND-SAHYADRI', 'SET', 65.00, 1000),
    ('CONS-SUTURE-3-0', 'Polyglactin 910 Suture 3-0', 'VND-GLOBAL-SURG', 'PCS', 145.00, 500),
    ('CONS-SUTURE-2-0', 'Silk Suture 2-0', 'VND-GLOBAL-SURG', 'PCS', 95.00, 500),
    ('CONS-SUTURE-SKIN', 'Skin Stapler 35W', 'VND-GLOBAL-SURG', 'PCS', 380.00, 200),
    ('CONS-DIALYZER', 'Hollow Fibre Dialyzer 1.8 sqm', 'VND-PRIME-DIAG', 'PCS', 850.00, 200),
    ('CONS-BLOODLINE', 'Dialysis Blood Tubing Set', 'VND-PRIME-DIAG', 'SET', 240.00, 200),
    ('CONS-AV-NEEDLE', 'AV Fistula Needle 16G', 'VND-PRIME-DIAG', 'PCS', 35.00, 1000),
    ('CONS-BLOOD-BAG', 'Blood Collection Bag CPDA-1 350 mL', 'VND-SANJIVANI', 'PCS', 180.00, 300),
    ('CONS-TRANSFUSION-SET', 'Blood Transfusion Set', 'VND-SANJIVANI', 'PCS', 42.00, 500),
    ('CONS-CHEMO-SET', 'Chemotherapy Infusion Set', 'VND-SAHYADRI', 'SET', 210.00, 300),
    ('CONS-CENTRAL-LINE', 'Central Venous Catheter Triple Lumen', 'VND-SAHYADRI', 'PCS', 950.00, 150),
    ('CONS-ARTERIAL-LINE', 'Arterial Line Catheter 20G', 'VND-SAHYADRI', 'PCS', 650.00, 100),
    ('IMPL-TKR-KNEE', 'Total Knee Replacement Implant System', 'VND-APEX', 'SET', 78000.00, 5),
    ('IMPL-THR-HIP', 'Total Hip Replacement Implant System', 'VND-APEX', 'SET', 85000.00, 5),
    ('IMPL-ACL-SCREW', 'ACL Interference Screw PEEK', 'VND-APEX', 'PCS', 12500.00, 20),
    ('IMPL-TIBIA-NAIL', 'Tibial Intramedullary Nail', 'VND-BHARAT-ORTHO', 'SET', 18500.00, 20),
    ('IMPL-LOCKING-PLATE', 'Locking Compression Plate 3.5 mm', 'VND-BHARAT-ORTHO', 'PCS', 9500.00, 30),
    ('IMPL-DES-STENT', 'Drug Eluting Coronary Stent', 'VND-CARDIOCARE', 'PCS', 28500.00, 20),
    ('IMPL-PACEMAKER', 'Dual Chamber Permanent Pacemaker', 'VND-CARDIOCARE', 'PCS', 62000.00, 5),
    ('IMPL-IOL', 'Foldable Intraocular Lens', 'VND-MEDTECH', 'PCS', 6500.00, 30),
    ('IMPL-HERNIA-MESH', 'Polypropylene Hernia Mesh', 'VND-MEDTECH', 'PCS', 5200.00, 50),
    ('IMPL-SPINAL-SCREW', 'Pedicle Screw and Rod System', 'VND-APEX', 'SET', 38000.00, 10),
    ('LAB-REAGENT-BIO', 'Biochemistry Analyzer Reagent Pack', 'VND-DELHI-LAB', 'KIT', 4200.00, 20),
    ('LAB-REAGENT-HEMA', 'Hematology Analyzer Reagent Pack', 'VND-DELHI-LAB', 'KIT', 3600.00, 20)
) AS r(item_code, item_name, vendor_code, unit, rate, min_qty)
JOIN master_data.vendor v ON v.hospital_id = h.id AND v.code = r.vendor_code
WHERE NOT EXISTS (SELECT 1 FROM ops.rate_contract rc WHERE rc.hospital_id = h.id AND rc.vendor_id = v.id AND rc.item_code = r.item_code AND rc.contract_ref = 'RC-2026-' || SUBSTR(v.code, 5));

-- 10. Pharmacy stock: one main batch per drug with near-expiry, controlled and cold-chain placements
INSERT INTO pharmacy.pharmacy_stock (hospital_id, drug_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand, reorder_level, unit_price, location, schedule, ward, bin_code, barcode, vendor_id, consignment, gst_rate, hsn_code, is_active)
SELECT h.id, d.id, d.code, d.name, 'MAIN-' || d.code,
       CASE WHEN ABS(HASHTEXT(d.code)) % 19 = 0 THEN CURRENT_DATE + (20 + ABS(HASHTEXT(d.code)) % 40)
            WHEN ABS(HASHTEXT(d.code)) % 11 = 0 THEN CURRENT_DATE + (60 + ABS(HASHTEXT(d.code)) % 30)
            ELSE CURRENT_DATE + (300 + ABS(HASHTEXT(d.code)) % 500) END,
       50 + ABS(HASHTEXT(d.code || h.code)) % 700,
       20 + ABS(HASHTEXT(d.code)) % 80,
       CASE
            WHEN d.category = 'Oncology' THEN ROUND((1200 + ABS(HASHTEXT(d.code)) % 18000)::numeric, 2)
            WHEN d.category = 'Vaccine' THEN ROUND((350 + ABS(HASHTEXT(d.code)) % 2500)::numeric, 2)
            WHEN d.category = 'Antibiotic' THEN CASE WHEN d.schedule = 'H1' THEN ROUND((350 + ABS(HASHTEXT(d.code)) % 2800)::numeric, 2) ELSE ROUND((25 + ABS(HASHTEXT(d.code)) % 350)::numeric + 0.50, 2) END
            WHEN d.category IN ('Antifungal', 'Antiviral', 'Antimalarial', 'Antitubercular') THEN ROUND((25 + ABS(HASHTEXT(d.code)) % 350)::numeric + 0.50, 2)
            WHEN d.category IN ('Cardiac', 'ICU', 'Anticoagulant', 'Nephrology', 'Immunosuppressant', 'Anaesthetic') THEN ROUND((45 + ABS(HASHTEXT(d.code)) % 900)::numeric + 0.50, 2)
            WHEN d.category IN ('IV Fluid', 'Electrolyte') THEN ROUND((40 + ABS(HASHTEXT(d.code)) % 120)::numeric, 2)
            WHEN d.category IN ('Supplement', 'Hormone', 'Respiratory', 'Ophthalmic', 'Dermatology') THEN ROUND((30 + ABS(HASHTEXT(d.code)) % 450)::numeric, 2)
            ELSE ROUND((5 + ABS(HASHTEXT(d.code)) % 180)::numeric + 0.50, 2) END,
       CASE WHEN d.is_controlled OR d.schedule = 'X' THEN 'Pharmacy Controlled / NDPS Safe'
            WHEN d.category = 'Vaccine' OR d.name ILIKE '%Insulin%' OR d.name ILIKE '%Erythropoietin%' OR d.name ILIKE '%Filgrastim%' OR d.name ILIKE '%Rabies%' THEN 'Pharmacy Cold Room'
            ELSE 'Pharmacy Main' END,
       COALESCE(d.schedule, 'OTC'), NULL,
       CASE WHEN d.is_controlled OR d.schedule = 'X' THEN 'NDPS-BIN-' || LPAD((ABS(HASHTEXT(d.code)) % 5 + 1)::text, 2, '0')
            ELSE 'PH-BIN-' || LPAD((ABS(HASHTEXT(d.code)) % 40 + 1)::text, 2, '0') END,
       'PH-' || h.code || '-' || d.code,
       (SELECT v.id FROM master_data.vendor v WHERE v.hospital_id = h.id AND v.code = CASE h.code WHEN 'DEMO-KOCHI' THEN 'VND-KERALA-DRUG' WHEN 'DEMO-DELHI' THEN 'VND-DECCAN' ELSE 'VND-DECCAN' END LIMIT 1),
       FALSE, COALESCE(d.gst_rate, 5.00), d.hsn_code, TRUE
FROM hospital_config.hospital h
CROSS JOIN master_data.drug d
WHERE NOT EXISTS (
    SELECT 1 FROM pharmacy.pharmacy_stock s WHERE s.hospital_id = h.id AND s.drug_code = d.code AND s.batch_number = 'MAIN-' || d.code AND s.location = CASE WHEN d.is_controlled OR d.schedule = 'X' THEN 'Pharmacy Controlled / NDPS Safe' WHEN d.category = 'Vaccine' OR d.name ILIKE '%Insulin%' OR d.name ILIKE '%Erythropoietin%' OR d.name ILIKE '%Filgrastim%' OR d.name ILIKE '%Rabies%' THEN 'Pharmacy Cold Room' ELSE 'Pharmacy Main' END
);

-- 10a. Near-expiry batches (15-90 days) flagged for expiry return / FEFO
INSERT INTO pharmacy.pharmacy_stock (hospital_id, drug_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand, reorder_level, unit_price, location, schedule, bin_code, barcode, vendor_id, gst_rate, hsn_code, is_active)
SELECT h.id, d.id, d.code, d.name, 'NEAR-' || d.code, CURRENT_DATE + v.days, v.qty, 20,
       ROUND((15 + ABS(HASHTEXT(d.code)) % 250)::numeric + 0.50, 2), 'Pharmacy Main', COALESCE(d.schedule, 'OTC'), 'PH-NEAR-EXP', NULL,
       (SELECT v2.id FROM master_data.vendor v2 WHERE v2.hospital_id = h.id AND v2.code = 'VND-DECCAN' LIMIT 1),
       COALESCE(d.gst_rate, 5.00), d.hsn_code, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('PARA-500', 20, 80),
    ('AMOX-500', 30, 45),
    ('AZITH-500', 45, 30),
    ('CEFT-1G', 25, 60),
    ('NS-500', 30, 150),
    ('RL-500', 40, 120),
    ('ORS-01', 60, 200),
    ('ONDA-4', 75, 90),
    ('PAN-D', 90, 60),
    ('MET-500', 55, 110),
    ('AMLO-5', 35, 100),
    ('CETI-10', 80, 75)
) AS v(drug_code, days, qty)
JOIN master_data.drug d ON d.code = v.drug_code
WHERE NOT EXISTS (
    SELECT 1 FROM pharmacy.pharmacy_stock s WHERE s.hospital_id = h.id AND s.drug_code = d.code AND s.batch_number = 'NEAR-' || d.code
);

-- 10b. Ward bin stock (ICU, OT, Emergency, NICU, Maternity, Dialysis, Oncology, General Ward)
INSERT INTO pharmacy.pharmacy_stock (hospital_id, drug_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand, reorder_level, unit_price, location, schedule, ward, bin_code, vendor_id, gst_rate, hsn_code, is_active)
SELECT h.id, d.id, d.code, d.name, 'WARD-' || v.ward || '-' || d.code, CURRENT_DATE + 180, v.qty, 10,
       ROUND((15 + ABS(HASHTEXT(d.code)) % 350)::numeric + 0.50, 2), 'Ward Bin - ' || v.ward, COALESCE(d.schedule, 'OTC'), v.ward, v.bin_code,
       (SELECT v2.id FROM master_data.vendor v2 WHERE v2.hospital_id = h.id AND v2.code = 'VND-DECCAN' LIMIT 1),
       COALESCE(d.gst_rate, 5.00), d.hsn_code, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('ICU', 'ICU-BIN-A1', 'NORAD-4', 30, 200),
    ('ICU', 'ICU-BIN-A1', 'ADRENALINE-1', 40, 250),
    ('ICU', 'ICU-BIN-A1', 'ATROPINE-0.6', 40, 250),
    ('ICU', 'ICU-BIN-A2', 'MIDAZOLAM-5', 20, 180),
    ('ICU', 'ICU-BIN-A2', 'MORPHINE-10', 15, 120),
    ('ICU', 'ICU-BIN-A2', 'FENTANYL-100', 15, 150),
    ('ICU', 'ICU-BIN-A3', 'NS-500', 80, 400),
    ('ICU', 'ICU-BIN-A3', 'KCL-10', 30, 200),
    ('ICU', 'ICU-BIN-A3', 'CALCIUM-GLUC-10', 25, 200),
    ('ICU', 'ICU-BIN-A4', 'NORAD-4', 20, 180),
    ('ICU', 'ICU-BIN-A4', 'MANNITOL-100', 20, 180),
    ('ICU', 'ICU-BIN-A4', 'DOPAMINE-200', 20, 180),
    ('OT', 'OT-BIN-A1', 'PROPOFOL-200', 30, 250),
    ('OT', 'OT-BIN-A1', 'SEVOFLURANE', 6, 2500),
    ('OT', 'OT-BIN-A1', 'ATROPINE-0.6', 30, 220),
    ('OT', 'OT-BIN-A2', 'CEFT-1G', 40, 350),
    ('OT', 'OT-BIN-A2', 'NS-500', 60, 300),
    ('OT', 'OT-BIN-A2', 'PIPTAZ-4.5', 15, 1200),
    ('Emergency', 'ED-BIN-A1', 'ADRENALINE-1', 30, 220),
    ('Emergency', 'ED-BIN-A1', 'ATROPINE-0.6', 30, 220),
    ('Emergency', 'ED-BIN-A1', 'AMIODARONE-150', 20, 280),
    ('Emergency', 'ED-BIN-A2', 'NS-500', 80, 350),
    ('Emergency', 'ED-BIN-A2', 'RL-500', 60, 380),
    ('Emergency', 'ED-BIN-A2', 'D5-500', 40, 300),
    ('NICU', 'NICU-BIN-A1', 'CEFT-1G', 20, 300),
    ('NICU', 'NICU-BIN-A1', 'NS-500', 30, 300),
    ('NICU', 'NICU-BIN-A1', 'D10-500', 20, 280),
    ('Maternity', 'MAT-BIN-A1', 'RL-500', 40, 350),
    ('Maternity', 'MAT-BIN-A1', 'NS-500', 40, 350),
    ('Maternity', 'MAT-BIN-A1', 'ONDA-4', 40, 200),
    ('Dialysis', 'DIAL-BIN-A1', 'NS-500', 100, 300),
    ('Dialysis', 'DIAL-BIN-A1', 'HEPARIN-5000', 20, 450),
    ('Dialysis', 'DIAL-BIN-A1', 'IRON-SUCROSE', 15, 900),
    ('Oncology', 'ONCO-BIN-A1', 'ONDA-4', 60, 180),
    ('Oncology', 'ONCO-BIN-A1', 'DEXA-4', 40, 200),
    ('Oncology', 'ONCO-BIN-A1', 'NS-500', 80, 300),
    ('General Ward', 'GEN-BIN-A1', 'PARA-500', 100, 150),
    ('General Ward', 'GEN-BIN-A1', 'MET-500', 80, 120),
    ('General Ward', 'GEN-BIN-A1', 'AMLO-5', 60, 180),
    ('General Ward', 'GEN-BIN-A2', 'PANT-40', 60, 200),
    ('General Ward', 'GEN-BIN-A2', 'ONDA-4', 60, 180),
    ('General Ward', 'GEN-BIN-A2', 'CETI-10', 60, 100)
) AS v(ward, bin_code, drug_code, qty, price_hint)
JOIN master_data.drug d ON d.code = v.drug_code
WHERE NOT EXISTS (
    SELECT 1 FROM pharmacy.pharmacy_stock s WHERE s.hospital_id = h.id AND s.drug_code = d.code AND s.batch_number = 'WARD-' || v.ward || '-' || d.code AND s.location = 'Ward Bin - ' || v.ward
);

-- 10c. Controlled / Schedule X register entries for double-locked safe stock
INSERT INTO pharmacy.controlled_register (id, hospital_id, drug_id, drug_name, batch_number, quantity, second_authorizer_id, occurred_at, schedule)
SELECT md5('v298:ctrl:' || h.id::text || ':' || d.code)::uuid, h.id, d.id, d.name, 'MAIN-' || d.code, 2,
       md5('v298:authorizer:' || h.id::text)::uuid, NOW() - INTERVAL '2 days', 'X'
FROM hospital_config.hospital h
CROSS JOIN master_data.drug d
WHERE d.schedule = 'X'
ON CONFLICT (id) DO NOTHING;

-- 10d. Hospital formulary entries for every drug (generic substitution and Jan Aushadhi flags)
INSERT INTO pharmacy.formulary_entry (hospital_id, drug_id, is_active, notes, is_generic_substitute_allowed, jan_aushadhi_available, substitution_requires_doctor_approval, brand_preferred)
SELECT h.id, d.id, TRUE, 'Hospital formulary - Indian brands and Jan Aushadhi generics', TRUE, d.is_jan_aushadhi, d.schedule IN ('X', 'H1'), d.brand_name
FROM hospital_config.hospital h
CROSS JOIN master_data.drug d
ON CONFLICT (hospital_id, drug_id) DO NOTHING;

-- 11. Surgical consumables and implants stock (supplychain.consumable_stock)
INSERT INTO supplychain.consumable_stock (hospital_id, item_code, item_name, category, batch_number, serial_number, lot_number, catalog_number, manufacturer, expiry_date, quantity_on_hand, unit_price, gst_rate, hsn_code, barcode, location, vendor_id, is_implant, active, notes)
SELECT h.id, v.item_code, v.item_name, v.category,
       'LOT-' || h.code || '-' || v.item_code, 
       CASE WHEN v.tracking = 'SERIAL' THEN 'SN-' || h.code || '-' || v.item_code || '-' || LPAD((ABS(HASHTEXT(v.item_code || h.code)) % 900 + 100)::text, 3, '0') ELSE NULL END,
       'LOT-' || SUBSTR(MD5(h.code || v.item_code), 1, 8), 'CAT-' || v.item_code, v.manufacturer,
       CASE WHEN v.category = 'IMPLANT' THEN CURRENT_DATE + 900 + ABS(HASHTEXT(v.item_code)) % 500 ELSE CURRENT_DATE + v.expiry_days END,
       v.qty, v.unit_price, v.gst_rate, v.hsn_code, 'CS-' || h.code || '-' || v.item_code, v.location,
       (SELECT ven.id FROM master_data.vendor ven WHERE ven.hospital_id = h.id AND ven.code = v.vendor_code LIMIT 1),
       v.category = 'IMPLANT', TRUE, CASE WHEN v.category = 'IMPLANT' THEN 'UDI traceability required; implant sticker to be affixed to case record' ELSE 'FEFO issue; verify expiry before dispensing' END
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('CONS-SYRINGE-5', 'Disposable Syringe 5 mL with needle', 'CONSUMABLE', 'BATCH', 'Hindustan Syringes', 365, 1500, 4.20, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-SYRINGE-10', 'Disposable Syringe 10 mL with needle', 'CONSUMABLE', 'BATCH', 'Hindustan Syringes', 365, 1200, 5.50, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-IV-CANNULA-20', 'IV Cannula 20G', 'CONSUMABLE', 'BATCH', 'Polymed', 540, 800, 12.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-IV-CANNULA-22', 'IV Cannula 22G', 'CONSUMABLE', 'BATCH', 'Polymed', 540, 600, 11.50, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-IV-SET', 'IV Infusion Set with drip chamber', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 900, 18.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-GLOVES-NITRILE-M', 'Nitrile Examination Gloves Medium', 'CONSUMABLE', 'BATCH', 'Romsons', 720, 180, 280.00, 12.00, '4015', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-GLOVES-SURG-7.5', 'Sterile Surgical Gloves 7.5', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 300, 42.00, 12.00, '4015', 'VND-SAHYADRI', 'OT Store'),
    ('CONS-ECG-ELECTRODE', 'ECG Electrode Pad', 'CONSUMABLE', 'BATCH', 'BPL Medical', 365, 120, 180.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-VACUTAINER-EDTA', 'EDTA Vacutainer Tube', 'CONSUMABLE', 'BATCH', 'BD India', 365, 1000, 8.50, 12.00, '3926', 'VND-PRIME-DIAG', 'Lab Store'),
    ('CONS-VACUTAINER-PLAIN', 'Plain Vacutainer Tube', 'CONSUMABLE', 'BATCH', 'BD India', 365, 800, 8.00, 12.00, '3926', 'VND-PRIME-DIAG', 'Lab Store'),
    ('CONS-URINE-BAG', 'Urine Collection Bag 2000 mL', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 250, 28.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-CATHETER-FOLEY', 'Foley Balloon Catheter 16Fr', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 220, 85.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-ET-TUBE-7.5', 'Endotracheal Tube cuffed 7.5', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 140, 95.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-SUCTION-CATH', 'Suction Catheter 12Fr', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 400, 22.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-VENT-CIRCUIT', 'Ventilator Circuit Adult', 'CONSUMABLE', 'BATCH', 'Romsons', 365, 90, 280.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-OXYGEN-MASK', 'Oxygen Mask with tubing', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 260, 45.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-NEB-MASK', 'Nebulizer Mask Adult', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 240, 38.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-DRESSING-SET', 'Sterile Dressing Set', 'CONSUMABLE', 'BATCH', 'Romsons', 365, 500, 65.00, 12.00, '3005', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-SUTURE-3-0', 'Polyglactin 910 Suture 3-0', 'CONSUMABLE', 'BATCH', 'Ethicon India', 540, 220, 145.00, 12.00, '3006', 'VND-GLOBAL-SURG', 'OT Store'),
    ('CONS-SUTURE-2-0', 'Silk Suture 2-0', 'CONSUMABLE', 'BATCH', 'Ethicon India', 540, 260, 95.00, 12.00, '3006', 'VND-GLOBAL-SURG', 'OT Store'),
    ('CONS-SUTURE-SKIN', 'Skin Stapler 35W', 'CONSUMABLE', 'BATCH', 'Ethicon India', 540, 100, 380.00, 12.00, '9018', 'VND-GLOBAL-SURG', 'OT Store'),
    ('CONS-DIALYZER', 'Hollow Fibre Dialyzer 1.8 sqm', 'CONSUMABLE', 'BATCH', 'Fresenius Medical', 540, 80, 850.00, 12.00, '9018', 'VND-PRIME-DIAG', 'Dialysis Store'),
    ('CONS-BLOODLINE', 'Dialysis Blood Tubing Set', 'CONSUMABLE', 'BATCH', 'Fresenius Medical', 540, 90, 240.00, 12.00, '9018', 'VND-PRIME-DIAG', 'Dialysis Store'),
    ('CONS-AV-NEEDLE', 'AV Fistula Needle 16G', 'CONSUMABLE', 'BATCH', 'Fresenius Medical', 540, 400, 35.00, 12.00, '9018', 'VND-PRIME-DIAG', 'Dialysis Store'),
    ('CONS-BLOOD-BAG', 'Blood Collection Bag CPDA-1 350 mL', 'CONSUMABLE', 'BATCH', 'Terumo Penpol', 540, 150, 180.00, 12.00, '3926', 'VND-SANJIVANI', 'Blood Bank'),
    ('CONS-TRANSFUSION-SET', 'Blood Transfusion Set', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 200, 42.00, 12.00, '9018', 'VND-SANJIVANI', 'Blood Bank'),
    ('CONS-CHEMO-SET', 'Chemotherapy Infusion Set', 'CONSUMABLE', 'BATCH', 'B Braun', 540, 120, 210.00, 12.00, '9018', 'VND-SAHYADRI', 'Oncology Store'),
    ('CONS-CENTRAL-LINE', 'Central Venous Catheter Triple Lumen', 'CONSUMABLE', 'BATCH', 'B Braun', 540, 60, 950.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-ARTERIAL-LINE', 'Arterial Line Catheter 20G', 'CONSUMABLE', 'BATCH', 'B Braun', 540, 50, 650.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-FEEDING-TUBE', 'Ryles Tube / Feeding Tube 14Fr', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 220, 48.00, 12.00, '9018', 'VND-SAHYADRI', 'Central Store'),
    ('CONS-ENDOTRACHEAL', 'Endotracheal Tube 8.0 cuffed', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 100, 100.00, 12.00, '9018', 'VND-SAHYADRI', 'ICU Store'),
    ('CONS-CORD-CLAMP', 'Umbilical Cord Clamp', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 200, 12.00, 12.00, '9018', 'VND-SAHYADRI', 'Maternity Store'),
    ('CONS-DELIVERY-KIT', 'Sterile Delivery Kit', 'CONSUMABLE', 'BATCH', 'Romsons', 365, 120, 320.00, 12.00, '3005', 'VND-SAHYADRI', 'Maternity Store'),
    ('CONS-CPAP-MASK', 'Neonatal CPAP Mask', 'CONSUMABLE', 'BATCH', 'Romsons', 540, 60, 650.00, 12.00, '9018', 'VND-SAHYADRI', 'NICU Store'),
    ('CONS-WARMER-PROBE', 'Radiant Warmer Skin Probe', 'CONSUMABLE', 'BATCH', 'Phoenix Medical', 540, 50, 950.00, 12.00, '9018', 'VND-SAHYADRI', 'NICU Store'),
    ('IMPL-TKR-KNEE', 'Total Knee Replacement Implant System', 'IMPLANT', 'SERIAL', 'Zimmer Biomet India', 1460, 6, 78000.00, 12.00, '9021', 'VND-APEX', 'Implant Store'),
    ('IMPL-THR-HIP', 'Total Hip Replacement Implant System', 'IMPLANT', 'SERIAL', 'Zimmer Biomet India', 1460, 5, 85000.00, 12.00, '9021', 'VND-APEX', 'Implant Store'),
    ('IMPL-ACL-SCREW', 'ACL Interference Screw PEEK', 'IMPLANT', 'SERIAL', 'Arthrex India', 1095, 18, 12500.00, 12.00, '9021', 'VND-APEX', 'Implant Store'),
    ('IMPL-TIBIA-NAIL', 'Tibial Intramedullary Nail', 'IMPLANT', 'SERIAL', 'Bharat Ortho', 1460, 16, 18500.00, 12.00, '9021', 'VND-BHARAT-ORTHO', 'Implant Store'),
    ('IMPL-LOCKING-PLATE', 'Locking Compression Plate 3.5 mm', 'IMPLANT', 'SERIAL', 'Bharat Ortho', 1460, 24, 9500.00, 12.00, '9021', 'VND-BHARAT-ORTHO', 'Implant Store'),
    ('IMPL-DES-STENT', 'Drug Eluting Coronary Stent', 'IMPLANT', 'SERIAL', 'Abbott Vascular', 540, 18, 28500.00, 12.00, '9021', 'VND-CARDIOCARE', 'Cath Lab Store'),
    ('IMPL-PACEMAKER', 'Dual Chamber Permanent Pacemaker', 'IMPLANT', 'SERIAL', 'Medtronic India', 730, 6, 62000.00, 12.00, '9021', 'VND-CARDIOCARE', 'Cath Lab Store'),
    ('IMPL-IOL', 'Foldable Intraocular Lens', 'IMPLANT', 'SERIAL', 'Alcon India', 730, 28, 6500.00, 12.00, '9021', 'VND-MEDTECH', 'OT Store'),
    ('IMPL-HERNIA-MESH', 'Polypropylene Hernia Mesh', 'IMPLANT', 'BATCH', 'Ethicon India', 1095, 40, 5200.00, 12.00, '9021', 'VND-MEDTECH', 'OT Store'),
    ('IMPL-SPINAL-SCREW', 'Pedicle Screw and Rod System', 'IMPLANT', 'SERIAL', 'Medtronic India', 1460, 10, 38000.00, 12.00, '9021', 'VND-APEX', 'Implant Store'),
    ('IMPL-VASCULAR-GRAFT', 'Vascular Graft PTFE 6 mm', 'IMPLANT', 'SERIAL', 'Getinge India', 1095, 8, 22000.00, 12.00, '9021', 'VND-CARDIOCARE', 'Implant Store'),
    ('IMPL-STAPLER', 'Endoscopic Linear Cutter Stapler', 'IMPLANT', 'BATCH', 'Ethicon India', 730, 20, 16500.00, 12.00, '9018', 'VND-GLOBAL-SURG', 'OT Store'),
    ('IMPL-CRANIO-PLATE', 'Titanium Craniotomy Fixation Plate', 'IMPLANT', 'SERIAL', 'Synthes India', 1460, 12, 14500.00, 12.00, '9021', 'VND-APEX', 'Implant Store'),
    ('LAB-REAGENT-BIO', 'Biochemistry Analyzer Reagent Pack', 'CONSUMABLE', 'BATCH', 'Roche Diagnostics', 270, 18, 4200.00, 12.00, '3822', 'VND-DELHI-LAB', 'Lab Store'),
    ('LAB-REAGENT-HEMA', 'Hematology Analyzer Reagent Pack', 'CONSUMABLE', 'BATCH', 'Sysmex India', 270, 16, 3600.00, 12.00, '3822', 'VND-DELHI-LAB', 'Lab Store'),
    ('LAB-CULTURE-PLATE', 'Blood Agar Culture Plate', 'CONSUMABLE', 'BATCH', 'HiMedia Labs', 90, 120, 85.00, 12.00, '3821', 'VND-DELHI-LAB', 'Lab Store')
) AS v(item_code, item_name, category, tracking, manufacturer, expiry_days, qty, unit_price, gst_rate, hsn_code, vendor_code, location)
WHERE NOT EXISTS (
    SELECT 1 FROM supplychain.consumable_stock s WHERE s.hospital_id = h.id AND s.item_code = v.item_code AND s.batch_number = 'LOT-' || h.code || '-' || v.item_code
);

-- 11a. Stores stock items and bin-level stock
INSERT INTO ops.stock_item (hospital_id, item_code, item_name, quantity_on_hand, reorder_level)
SELECT hospital_id, item_code, MIN(item_name), SUM(quantity_on_hand)::int, 20
FROM supplychain.consumable_stock
GROUP BY hospital_id, item_code
ON CONFLICT (hospital_id, item_code) DO NOTHING;

INSERT INTO ops.bin_stock (hospital_id, location, item_code, item_name, batch_number, expiry_date, quantity_on_hand, unit_price)
SELECT h.id, v.location, v.item_code, v.item_name, 'BIN-' || h.code || '-' || v.item_code,
       CURRENT_DATE + v.expiry_days, v.qty, v.unit_price
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('CONS-SYRINGE-5', 'Disposable Syringe 5 mL with needle', 'Central Store', 365, 375, 4.20),
    ('CONS-IV-CANNULA-20', 'IV Cannula 20G', 'Central Store', 540, 200, 12.00),
    ('CONS-IV-SET', 'IV Infusion Set with drip chamber', 'Central Store', 540, 225, 18.00),
    ('CONS-GLOVES-SURG-7.5', 'Sterile Surgical Gloves 7.5', 'OT Store', 540, 75, 42.00),
    ('CONS-VACUTAINER-EDTA', 'EDTA Vacutainer Tube', 'Lab Store', 365, 250, 8.50),
    ('CONS-URINE-BAG', 'Urine Collection Bag 2000 mL', 'Central Store', 540, 63, 28.00),
    ('CONS-ET-TUBE-7.5', 'Endotracheal Tube cuffed 7.5', 'ICU Store', 540, 35, 95.00),
    ('CONS-VENT-CIRCUIT', 'Ventilator Circuit Adult', 'ICU Store', 365, 23, 280.00),
    ('CONS-NEB-MASK', 'Nebulizer Mask Adult', 'Central Store', 540, 60, 38.00),
    ('CONS-SUTURE-3-0', 'Polyglactin 910 Suture 3-0', 'OT Store', 540, 55, 145.00),
    ('CONS-SUTURE-SKIN', 'Skin Stapler 35W', 'OT Store', 540, 25, 380.00),
    ('CONS-BLOODLINE', 'Dialysis Blood Tubing Set', 'Dialysis Store', 540, 23, 240.00),
    ('CONS-BLOOD-BAG', 'Blood Collection Bag CPDA-1 350 mL', 'Blood Bank', 540, 38, 180.00),
    ('CONS-CHEMO-SET', 'Chemotherapy Infusion Set', 'Oncology Store', 540, 30, 210.00),
    ('CONS-ARTERIAL-LINE', 'Arterial Line Catheter 20G', 'ICU Store', 540, 20, 650.00),
    ('CONS-ENDOTRACHEAL', 'Endotracheal Tube 8.0 cuffed', 'ICU Store', 540, 25, 100.00),
    ('CONS-DELIVERY-KIT', 'Sterile Delivery Kit', 'Maternity Store', 365, 30, 320.00),
    ('CONS-WARMER-PROBE', 'Radiant Warmer Skin Probe', 'NICU Store', 540, 20, 950.00),
    ('IMPL-THR-HIP', 'Total Hip Replacement Implant System', 'Implant Store', 1460, 20, 85000.00),
    ('IMPL-TIBIA-NAIL', 'Tibial Intramedullary Nail', 'Implant Store', 1460, 20, 18500.00),
    ('IMPL-DES-STENT', 'Drug Eluting Coronary Stent', 'Cath Lab Store', 540, 20, 28500.00),
    ('IMPL-IOL', 'Foldable Intraocular Lens', 'OT Store', 730, 20, 6500.00),
    ('IMPL-SPINAL-SCREW', 'Pedicle Screw and Rod System', 'Implant Store', 1460, 20, 38000.00),
    ('IMPL-STAPLER', 'Endoscopic Linear Cutter Stapler', 'OT Store', 730, 20, 16500.00),
    ('LAB-REAGENT-BIO', 'Biochemistry Analyzer Reagent Pack', 'Lab Store', 270, 20, 4200.00),
    ('LAB-CULTURE-PLATE', 'Blood Agar Culture Plate', 'Lab Store', 90, 30, 85.00)
) AS v(item_code, item_name, location, expiry_days, qty, unit_price)
WHERE NOT EXISTS (
    SELECT 1 FROM ops.bin_stock b WHERE b.hospital_id = h.id AND b.location = v.location AND b.item_code = v.item_code AND b.batch_number = 'BIN-' || h.code || '-' || v.item_code
);

-- 11b. Ward stock / bin items (ipd.ward_stock_item) across all wards
INSERT INTO ipd.ward_stock_item (hospital_id, ward_id, item_code, item_name, category, unit, quantity_on_hand, reorder_level, is_active, notes)
SELECT h.id, w.id, v.item_code, v.item_name, v.category, v.unit, v.qty, v.reorder, TRUE, 'Seeded ward stock bin'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('W-GEN', 'CONS-IV-SET', 'IV Infusion Set', 'Consumable', 'PCS', 80, 20),
    ('W-GEN', 'CONS-IV-CANNULA-20', 'IV Cannula 20G', 'Consumable', 'PCS', 60, 15),
    ('W-GEN', 'CONS-SYRINGE-5', 'Disposable Syringe 5 mL', 'Consumable', 'PCS', 120, 30),
    ('W-GEN', 'CONS-GLOVES-NITRILE-M', 'Nitrile Gloves Medium', 'Consumable', 'BOX', 12, 4),
    ('W-GEN', 'CONS-DRESSING-SET', 'Sterile Dressing Set', 'Consumable', 'SET', 40, 10),
    ('W-GEN', 'CONS-FEEDING-TUBE', 'Ryles Tube 14Fr', 'Consumable', 'PCS', 25, 8),
    ('W-GEN', 'CONS-CATHETER-FOLEY', 'Foley Catheter 16Fr', 'Consumable', 'PCS', 20, 5),
    ('W-GEN', 'CONS-URINE-BAG', 'Urine Collection Bag', 'Consumable', 'PCS', 20, 5),
    ('W-ICU', 'CONS-VENT-CIRCUIT', 'Ventilator Circuit Adult', 'Critical Care', 'SET', 20, 5),
    ('W-ICU', 'CONS-ET-TUBE-7.5', 'Endotracheal Tube 7.5', 'Critical Care', 'PCS', 15, 5),
    ('W-ICU', 'CONS-SUCTION-CATH', 'Suction Catheter 12Fr', 'Critical Care', 'PCS', 50, 15),
    ('W-ICU', 'CONS-CENTRAL-LINE', 'Central Venous Catheter', 'Critical Care', 'PCS', 10, 3),
    ('W-ICU', 'CONS-ARTERIAL-LINE', 'Arterial Line Catheter', 'Critical Care', 'PCS', 10, 3),
    ('W-ICU', 'CONS-IV-SET', 'IV Infusion Set', 'Consumable', 'PCS', 60, 15),
    ('W-HDU', 'CONS-IV-SET', 'IV Infusion Set', 'Consumable', 'PCS', 50, 12),
    ('W-HDU', 'CONS-SYRINGE-10', 'Disposable Syringe 10 mL', 'Consumable', 'PCS', 80, 20),
    ('W-HDU', 'CONS-OXYGEN-MASK', 'Oxygen Mask', 'Consumable', 'PCS', 25, 8),
    ('W-HDU', 'CONS-NEB-MASK', 'Nebulizer Mask', 'Consumable', 'PCS', 25, 8),
    ('W-OT', 'CONS-GLOVES-SURG-7.5', 'Sterile Surgical Gloves 7.5', 'OT', 'PAIR', 60, 20),
    ('W-OT', 'CONS-SUTURE-3-0', 'Polyglactin Suture 3-0', 'OT', 'PCS', 50, 15),
    ('W-OT', 'CONS-SUTURE-2-0', 'Silk Suture 2-0', 'OT', 'PCS', 50, 15),
    ('W-OT', 'CONS-SUTURE-SKIN', 'Skin Stapler 35W', 'OT', 'PCS', 15, 5),
    ('W-OT', 'CONS-DRESSING-SET', 'Sterile Dressing Set', 'OT', 'SET', 40, 10),
    ('W-ED', 'CONS-IV-SET', 'IV Infusion Set', 'Emergency', 'PCS', 70, 20),
    ('W-ED', 'CONS-IV-CANNULA-20', 'IV Cannula 20G', 'Emergency', 'PCS', 60, 15),
    ('W-ED', 'CONS-OXYGEN-MASK', 'Oxygen Mask', 'Emergency', 'PCS', 30, 10),
    ('W-ED', 'CONS-NEB-MASK', 'Nebulizer Mask', 'Emergency', 'PCS', 30, 10),
    ('W-ED', 'CONS-DRESSING-SET', 'Sterile Dressing Set', 'Emergency', 'SET', 50, 15),
    ('W-NICU', 'CONS-CPAP-MASK', 'Neonatal CPAP Mask', 'NICU', 'PCS', 15, 5),
    ('W-NICU', 'CONS-WARMER-PROBE', 'Radiant Warmer Probe', 'NICU', 'PCS', 10, 3),
    ('W-NICU', 'CONS-FEEDING-TUBE', 'Feeding Tube 6Fr', 'NICU', 'PCS', 25, 8),
    ('W-NICU', 'CONS-IV-SET', 'IV Infusion Set', 'NICU', 'PCS', 30, 10),
    ('W-MAT', 'CONS-DELIVERY-KIT', 'Sterile Delivery Kit', 'Maternity', 'SET', 20, 5),
    ('W-MAT', 'CONS-CORD-CLAMP', 'Umbilical Cord Clamp', 'Maternity', 'PCS', 50, 15),
    ('W-MAT', 'CONS-IV-SET', 'IV Infusion Set', 'Maternity', 'PCS', 40, 12),
    ('W-MAT', 'CONS-DRESSING-SET', 'Sterile Dressing Set', 'Maternity', 'SET', 30, 10),
    ('W-DIAL', 'CONS-DIALYZER', 'Hollow Fibre Dialyzer', 'Dialysis', 'PCS', 25, 8),
    ('W-DIAL', 'CONS-BLOODLINE', 'Dialysis Blood Tubing Set', 'Dialysis', 'SET', 25, 8),
    ('W-DIAL', 'CONS-AV-NEEDLE', 'AV Fistula Needle 16G', 'Dialysis', 'PCS', 100, 30),
    ('W-ONCO', 'CONS-CHEMO-SET', 'Chemotherapy Infusion Set', 'Oncology', 'SET', 25, 8),
    ('W-ONCO', 'CONS-IV-SET', 'IV Infusion Set', 'Oncology', 'PCS', 40, 12),
    ('W-ONCO', 'CONS-GLOVES-NITRILE-M', 'Nitrile Gloves Medium', 'Oncology', 'BOX', 10, 4),
    ('W-PED', 'CONS-IV-SET', 'IV Infusion Set', 'Paediatric', 'PCS', 40, 12),
    ('W-PED', 'CONS-FEEDING-TUBE', 'Feeding Tube 8Fr', 'Paediatric', 'PCS', 20, 6),
    ('W-PED', 'CONS-NEB-MASK', 'Nebulizer Mask Paediatric', 'Paediatric', 'PCS', 20, 6),
    ('W-ISO', 'CONS-GLOVES-NITRILE-M', 'Nitrile Gloves Medium', 'Isolation', 'BOX', 12, 4),
    ('W-ISO', 'CONS-DRESSING-SET', 'Sterile Dressing Set', 'Isolation', 'SET', 20, 6),
    ('W-ISO', 'CONS-IV-SET', 'IV Infusion Set', 'Isolation', 'PCS', 25, 8)
) AS v(ward_code, item_code, item_name, category, unit, qty, reorder)
JOIN hospital_config.ward w ON w.hospital_id = h.id AND w.code = v.ward_code
WHERE NOT EXISTS (
    SELECT 1 FROM ipd.ward_stock_item s WHERE s.hospital_id = h.id AND s.ward_id = w.id AND s.item_code = v.item_code
);

-- 12. Equipment registry and facility assets with preventive maintenance schedules
INSERT INTO master_data.equipment (hospital_id, code, name, category, vendor_id, serial_number, location, purchase_date, warranty_until, is_active)
SELECT h.id, v.code, v.name, v.category,
       (SELECT ven.id FROM master_data.vendor ven WHERE ven.hospital_id = h.id AND ven.code = v.vendor_code LIMIT 1),
       v.serial_number || '-' || h.code, v.location, v.purchase_date::date, v.warranty_until::date, TRUE
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('EQ-ICU-VENT-01', 'ICU Ventilator', 'Critical care', 'VND-MEDTECH', 'SN-VENT-001', 'ICU', '2022-05-10', '2027-05-09'),
    ('EQ-OT-ANAES-01', 'Anaesthesia Workstation', 'OT', 'VND-MEDTECH', 'SN-ANAES-001', 'OT-1', '2022-08-15', '2027-08-14'),
    ('EQ-CT-01', '128-slice CT Scanner', 'Imaging', 'VND-MEDTECH', 'SN-CT-001', 'Radiology', '2021-11-20', '2026-11-19'),
    ('EQ-DIAL-01', 'Haemodialysis Machine', 'Dialysis', 'VND-MEDTECH', 'SN-DIAL-001', 'Dialysis Unit', '2023-01-12', '2028-01-11'),
    ('EQ-MRI-01', '1.5T MRI Scanner', 'Imaging', 'VND-MEDTECH', 'SN-MRI-001', 'MRI Suite', '2022-02-18', '2027-02-17'),
    ('EQ-USG-01', 'Colour Doppler Ultrasound Machine', 'Imaging', 'VND-MEDTECH', 'SN-USG-001', 'Radiology', '2023-03-22', '2028-03-21'),
    ('EQ-XR-01', 'Digital X-Ray System', 'Imaging', 'VND-MEDTECH', 'SN-XR-001', 'Radiology', '2022-09-05', '2027-09-04'),
    ('EQ-ECG-01', '12-Channel ECG Machine', 'Cardiology', 'VND-MEDTECH', 'SN-ECG-001', 'Cardiology OPD', '2023-06-14', '2028-06-13'),
    ('EQ-DEFIB-01', 'Biphasic Defibrillator', 'Critical care', 'VND-MEDTECH', 'SN-DEF-001', 'Emergency', '2023-04-02', '2028-04-01'),
    ('EQ-MON-01', 'Multiparameter Patient Monitor', 'Critical care', 'VND-MEDTECH', 'SN-MON-001', 'ICU', '2023-07-19', '2028-07-18'),
    ('EQ-VENT-02', 'ICU Ventilator (Backup)', 'Critical care', 'VND-MEDTECH', 'SN-VENT-002', 'ICU', '2024-01-10', '2029-01-09'),
    ('EQ-HFNC-01', 'High Flow Nasal Cannula Unit', 'Critical care', 'VND-MEDTECH', 'SN-HFNC-001', 'ICU', '2024-02-15', '2029-02-14'),
    ('EQ-OT-TABLE-01', 'Electro-Hydraulic OT Table', 'OT', 'VND-MEDTECH', 'SN-OTT-001', 'OT-1', '2022-10-11', '2027-10-10'),
    ('EQ-OT-LIGHT-01', 'LED Shadowless OT Light', 'OT', 'VND-MEDTECH', 'SN-OTL-001', 'OT-2', '2022-10-11', '2027-10-10'),
    ('EQ-OT-LAP-01', 'Laparoscopy Tower', 'OT', 'VND-MEDTECH', 'SN-LAP-001', 'OT-1', '2023-02-20', '2028-02-19'),
    ('EQ-OT-CARM-01', 'Mobile C-Arm Fluoroscopy', 'Imaging', 'VND-MEDTECH', 'SN-CARM-001', 'OT-2', '2023-08-09', '2028-08-08'),
    ('EQ-NICU-WARM-01', 'Radiant Warmer', 'Neonatal', 'VND-MEDTECH', 'SN-WARM-001', 'NICU', '2023-05-05', '2028-05-04'),
    ('EQ-NICU-CPAP-01', 'Neonatal CPAP Machine', 'Neonatal', 'VND-MEDTECH', 'SN-NCPAP-001', 'NICU', '2023-05-05', '2028-05-04'),
    ('EQ-NICU-VENT-01', 'Neonatal Ventilator', 'Neonatal', 'VND-MEDTECH', 'SN-NVENT-001', 'NICU', '2024-03-12', '2029-03-11'),
    ('EQ-DIAL-02', 'Haemodialysis Machine (Backup)', 'Dialysis', 'VND-MEDTECH', 'SN-DIAL-002', 'Dialysis Unit', '2024-04-08', '2029-04-07'),
    ('EQ-BLOOD-FRIDGE-01', 'Blood Bank Refrigerator 4C', 'Blood bank', 'VND-SANJIVANI', 'SN-BFR-001', 'Blood Bank', '2022-12-01', '2027-11-30'),
    ('EQ-PHARM-FRIDGE-01', 'Vaccine Refrigerator 2-8C', 'Cold chain', 'VND-MEDTECH', 'SN-VFR-001', 'Pharmacy', '2023-09-17', '2028-09-16'),
    ('EQ-LAB-ANALYZER-01', 'Biochemistry Analyzer', 'Laboratory', 'VND-DELHI-LAB', 'SN-BIO-001', 'Laboratory', '2022-07-07', '2027-07-06'),
    ('EQ-LAB-HAEM-01', 'Hematology Analyzer', 'Laboratory', 'VND-DELHI-LAB', 'SN-HEMA-001', 'Laboratory', '2022-07-07', '2027-07-06'),
    ('EQ-LAB-COAG-01', 'Coagulation Analyzer', 'Laboratory', 'VND-DELHI-LAB', 'SN-COAG-001', 'Laboratory', '2023-11-23', '2028-11-22'),
    ('EQ-STERILIZER-01', 'Steam Sterilizer / Autoclave 400L', 'CSSD', 'VND-MEDTECH', 'SN-AUTO-001', 'CSSD', '2022-04-19', '2027-04-18'),
    ('EQ-AMBU-01', 'ALS Ambulance', 'Ambulance', 'VND-MEDTECH', 'SN-AMBU-001', 'Ambulance Bay', '2023-10-30', '2028-10-29'),
    ('EQ-WASHER-01', 'Bed Pan Washer Disinfector', 'Facilities', 'VND-CLEANCARE', 'SN-WASH-001', 'Utility Room', '2023-03-14', '2028-03-13')
) AS v(code, name, category, vendor_code, serial_number, location, purchase_date, warranty_until)
ON CONFLICT (hospital_id, code) DO NOTHING;

INSERT INTO ops.asset (hospital_id, code, name, category, location, status, next_pm_on)
SELECT h.id, v.code, v.name, v.category, v.location, 'ACTIVE',
       CURRENT_DATE + CASE WHEN v.category IN ('imaging', 'critical-care', 'laboratory') THEN 10 + (ABS(HASHTEXT(v.code)) % 20) WHEN v.category IN ('surgical', 'cold-chain') THEN 20 + (ABS(HASHTEXT(v.code)) % 30) ELSE 30 + (ABS(HASHTEXT(v.code)) % 60) END
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('AST-OT-01', 'OT Table 1', 'surgical', 'OT-1'),
    ('AST-ICU-01', 'ICU Ventilator 1', 'critical-care', 'ICU'),
    ('AST-RAD-01', 'CT Scanner', 'imaging', 'Radiology'),
    ('AST-PHARM-01', 'Vaccine Refrigerator', 'cold-chain', 'Pharmacy'),
    ('AST-GEN-01', 'Diesel Generator 500 kVA', 'power', 'Basement'),
    ('AST-MRI-01', '1.5T MRI Scanner', 'imaging', 'MRI Suite'),
    ('AST-USG-01', 'Colour Doppler Ultrasound', 'imaging', 'Radiology'),
    ('AST-XR-01', 'Digital X-Ray System', 'imaging', 'Radiology'),
    ('AST-DEFIB-01', 'Biphasic Defibrillator', 'critical-care', 'Emergency'),
    ('AST-MON-01', 'Multiparameter Monitor', 'critical-care', 'ICU'),
    ('AST-VENT-02', 'ICU Ventilator 2', 'critical-care', 'ICU'),
    ('AST-OT-02', 'OT Table 2', 'surgical', 'OT-2'),
    ('AST-LAP-01', 'Laparoscopy Tower', 'surgical', 'OT-1'),
    ('AST-CARM-01', 'Mobile C-Arm', 'imaging', 'OT-2'),
    ('AST-NICU-WARM-01', 'Radiant Warmer', 'critical-care', 'NICU'),
    ('AST-NICU-CPAP-01', 'Neonatal CPAP', 'critical-care', 'NICU'),
    ('AST-DIAL-02', 'Dialysis Machine 2', 'critical-care', 'Dialysis Unit'),
    ('AST-BLOOD-FRIDGE-01', 'Blood Bank Refrigerator', 'cold-chain', 'Blood Bank'),
    ('AST-LAB-ANALYZER-01', 'Biochemistry Analyzer', 'laboratory', 'Laboratory'),
    ('AST-LAB-HAEM-01', 'Hematology Analyzer', 'laboratory', 'Laboratory'),
    ('AST-STERILIZER-01', 'Autoclave 400L', 'surgical', 'CSSD'),
    ('AST-AMBU-01', 'ALS Ambulance', 'transport', 'Ambulance Bay'),
    ('AST-LIFT-01', 'Passenger Lift 8-Person', 'facility', 'Lobby'),
    ('AST-FIRE-01', 'Fire Hydrant and Sprinkler System', 'safety', 'Basement'),
    ('AST-WATER-01', 'Reverse Osmosis Water Plant', 'facility', 'Dialysis Unit'),
    ('AST-SOLAR-01', 'Solar Water Heating System', 'facility', 'Terrace'),
    ('AST-AC-01', 'Central Air Handling Units', 'facility', 'Terrace')
) AS v(code, name, category, location)
ON CONFLICT (hospital_id, code) DO NOTHING;

INSERT INTO ops.asset_pm_schedule (hospital_id, asset_id, schedule_type, frequency_days, last_done_on, next_due_on, vendor_id, active, notes)
SELECT h.id, a.id, v.schedule_type, v.freq,
       CURRENT_DATE - v.freq + CASE WHEN v.schedule_type = 'CALIBRATION' THEN 5 ELSE 20 END,
       CURRENT_DATE + CASE WHEN v.schedule_type = 'CALIBRATION' THEN 5 + (ABS(HASHTEXT(a.code)) % 15) WHEN v.schedule_type = 'SAFETY_CHECK' THEN 30 + (ABS(HASHTEXT(a.code)) % 30) ELSE 20 + (ABS(HASHTEXT(a.code)) % 40) END,
       (SELECT ven.id FROM master_data.vendor ven WHERE ven.hospital_id = h.id AND ven.code = v.vendor_code LIMIT 1), TRUE, v.notes
FROM hospital_config.hospital h
JOIN ops.asset a ON a.hospital_id = h.id
JOIN (VALUES
    ('AST-OT-01', 'VND-MEDTECH'),
    ('AST-ICU-01', 'VND-MEDTECH'),
    ('AST-RAD-01', 'VND-MEDTECH'),
    ('AST-PHARM-01', 'VND-MEDTECH'),
    ('AST-GEN-01', 'VND-BIOMED'),
    ('AST-MRI-01', 'VND-MEDTECH'),
    ('AST-USG-01', 'VND-MEDTECH'),
    ('AST-XR-01', 'VND-MEDTECH'),
    ('AST-DEFIB-01', 'VND-MEDTECH'),
    ('AST-MON-01', 'VND-MEDTECH'),
    ('AST-VENT-02', 'VND-MEDTECH'),
    ('AST-OT-02', 'VND-MEDTECH'),
    ('AST-LAP-01', 'VND-MEDTECH'),
    ('AST-CARM-01', 'VND-MEDTECH'),
    ('AST-NICU-WARM-01', 'VND-MEDTECH'),
    ('AST-NICU-CPAP-01', 'VND-MEDTECH'),
    ('AST-DIAL-02', 'VND-MEDTECH'),
    ('AST-BLOOD-FRIDGE-01', 'VND-SANJIVANI'),
    ('AST-LAB-ANALYZER-01', 'VND-DELHI-LAB'),
    ('AST-LAB-HAEM-01', 'VND-DELHI-LAB'),
    ('AST-STERILIZER-01', 'VND-MEDTECH'),
    ('AST-AMBU-01', 'VND-MEDTECH'),
    ('AST-LIFT-01', 'VND-BIOMED'),
    ('AST-FIRE-01', 'VND-BIOMED'),
    ('AST-WATER-01', 'VND-BIOMED'),
    ('AST-SOLAR-01', 'VND-BIOMED'),
    ('AST-AC-01', 'VND-BIOMED')
) AS av(code, vendor_code) ON av.code = a.code
CROSS JOIN LATERAL (VALUES
    ('PM', 90, av.vendor_code, 'Quarterly preventive maintenance'),
    ('CALIBRATION', 180, av.vendor_code, 'Biomedical calibration and performance verification'),
    ('SAFETY_CHECK', 365, av.vendor_code, 'Annual electrical and fire safety check')
) AS v(schedule_type, freq, vendor_code, notes)
WHERE NOT EXISTS (
    SELECT 1 FROM ops.asset_pm_schedule p WHERE p.hospital_id = h.id AND p.asset_id = a.id AND p.schedule_type = v.schedule_type AND p.frequency_days = v.freq
);

-- 12a. Vendor SLAs, scorecards and portal access for equipment/service suppliers
INSERT INTO ops.vendor_sla (hospital_id, vendor_id, contract_ref, response_hours, resolution_hours, uptime_target_pct, penalty_pct, starts_on, ends_on, status, notes)
SELECT h.id, ven.id, 'SLA-2026-' || SUBSTR(ven.code, 5), v.response_hours, v.resolution_hours, v.uptime, v.penalty, DATE '2026-04-01', DATE '2027-03-31', 'ACTIVE', v.notes
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('VND-MEDTECH', 4, 24, 98.00, 2.00, 'Imaging and critical-care equipment comprehensive AMC'),
    ('VND-CARDIOCARE', 2, 12, 99.00, 3.00, 'Cath lab and cardiac devices response SLA'),
    ('VND-BIOMED', 4, 24, 97.00, 1.50, 'Biomedical and facility equipment maintenance'),
    ('VND-LIFELINE', 2, 8, 99.50, 2.00, 'Medical oxygen and gas pipeline support'),
    ('VND-DELHI-LAB', 6, 48, 96.00, 1.00, 'Laboratory analyzer and reagent support')
) AS v(vendor_code, response_hours, resolution_hours, uptime, penalty, notes)
JOIN master_data.vendor ven ON ven.hospital_id = h.id AND ven.code = v.vendor_code
WHERE NOT EXISTS (SELECT 1 FROM ops.vendor_sla s WHERE s.hospital_id = h.id AND s.vendor_id = ven.id AND s.contract_ref = 'SLA-2026-' || SUBSTR(ven.code, 5));

INSERT INTO ops.vendor_scorecard (hospital_id, vendor_id, period_start, period_end, quality_score, delivery_score, price_score, service_score, overall_score, orders_count, on_time_count, defect_count, notes)
SELECT h.id, ven.id, (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date, (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 day')::date,
       v.quality, v.delivery, v.price, v.service, ROUND((v.quality + v.delivery + v.price + v.service) / 4, 2), v.orders, v.on_time, v.defects, 'Seeded monthly vendor scorecard'
FROM hospital_config.hospital h
CROSS JOIN (VALUES
    ('VND-DECCAN', 94, 92, 90, 93, 42, 39, 1),
    ('VND-SAHYADRI', 91, 89, 88, 92, 38, 34, 2),
    ('VND-MEDTECH', 96, 94, 87, 95, 18, 17, 0),
    ('VND-APEX', 95, 91, 86, 93, 12, 11, 1),
    ('VND-KERALA-DRUG', 92, 93, 91, 94, 30, 28, 1)
) AS v(vendor_code, quality, delivery, price, service, orders, on_time, defects)
JOIN master_data.vendor ven ON ven.hospital_id = h.id AND ven.code = v.vendor_code
WHERE NOT EXISTS (
    SELECT 1 FROM ops.vendor_scorecard s WHERE s.hospital_id = h.id AND s.vendor_id = ven.id AND s.period_start = (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date
);

INSERT INTO ops.vendor_portal_access (hospital_id, vendor_id, portal_token, contact_email, active, expires_at, notes)
SELECT h.id, v.id, 'VP-' || h.code || '-' || v.code, v.email, TRUE, NOW() + INTERVAL '180 days', 'Seeded vendor portal access'
FROM hospital_config.hospital h
JOIN master_data.vendor v ON v.hospital_id = h.id
WHERE v.code IN ('VND-DECCAN', 'VND-SAHYADRI', 'VND-MEDTECH')
ON CONFLICT DO NOTHING;
