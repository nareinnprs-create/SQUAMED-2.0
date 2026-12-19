-- V246: seeded order sets and clinical pathway templates for CPOE demos (global templates, hospital_id NULL).
-- Rollback note: delete the seeded rows by their fixed ids/codes.

INSERT INTO clinical.order_set_template (id, hospital_id, code, name, description, category, is_active)
VALUES
    ('11111111-1111-4111-8111-111111111101', NULL, 'OS-SEPSIS6', 'Sepsis Six', 'Initial sepsis resuscitation bundle', 'emergency', TRUE),
    ('11111111-1111-4111-8111-111111111102', NULL, 'OS-AMI', 'Acute MI', 'Initial acute myocardial infarction orders', 'cardiology', TRUE),
    ('11111111-1111-4111-8111-111111111103', NULL, 'OS-CAP', 'Community Acquired Pneumonia', 'Initial CAP workup and treatment', 'respiratory', TRUE),
    ('11111111-1111-4111-8111-111111111104', NULL, 'OS-DKA', 'Diabetic Ketoacidosis', 'Initial DKA resuscitation orders', 'endocrine', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.order_set_item (id, template_id, order_type, order_code, order_name, default_priority, default_instructions, sort_order)
VALUES
    ('22222222-2222-4222-8222-222222222201', '11111111-1111-4111-8111-111111111101', 'lab', 'BLOOD-CULTURE', 'Blood cultures before antibiotics', 'stat', 'Two sets from separate sites', 1),
    ('22222222-2222-4222-8222-222222222202', '11111111-1111-4111-8111-111111111101', 'lab', 'LACTATE', 'Serum lactate', 'stat', 'Repeat if > 2 mmol/L', 2),
    ('22222222-2222-4222-8222-222222222203', '11111111-1111-4111-8111-111111111101', 'medication', 'ABX-BROAD', 'IV broad-spectrum antibiotics', 'stat', 'Within one hour of recognition', 3),
    ('22222222-2222-4222-8222-222222222204', '11111111-1111-4111-8111-111111111101', 'medication', 'NS-500', 'IV crystalloid 500 ml bolus', 'stat', 'Reassess after bolus', 4),
    ('22222222-2222-4222-8222-222222222205', '11111111-1111-4111-8111-111111111101', 'procedure', 'URINE-OUTPUT', 'Hourly urine output monitoring', 'routine', NULL, 5),
    ('22222222-2222-4222-8222-222222222206', '11111111-1111-4111-8111-111111111101', 'procedure', 'OXYGEN', 'Oxygen to target SpO2 94-98%', 'routine', NULL, 6),
    ('22222222-2222-4222-8222-222222222211', '11111111-1111-4111-8111-111111111102', 'procedure', 'ECG-12', '12-lead ECG', 'stat', 'Within 10 minutes', 1),
    ('22222222-2222-4222-8222-222222222212', '11111111-1111-4111-8111-111111111102', 'lab', 'TROPONIN', 'High-sensitivity troponin', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-222222222213', '11111111-1111-4111-8111-111111111102', 'medication', 'ASPIRIN', 'Aspirin 300 mg PO loading', 'stat', 'Chew if able', 3),
    ('22222222-2222-4222-8222-222222222214', '11111111-1111-4111-8111-111111111102', 'medication', 'ATORVASTATIN', 'Atorvastatin 80 mg PO', 'routine', NULL, 4),
    ('22222222-2222-4222-8222-222222222221', '11111111-1111-4111-8111-111111111103', 'lab', 'CBC', 'Complete blood count', 'routine', NULL, 1),
    ('22222222-2222-4222-8222-222222222222', '11111111-1111-4111-8111-111111111103', 'imaging', 'CXR', 'Chest X-ray PA', 'routine', NULL, 2),
    ('22222222-2222-4222-8222-222222222223', '11111111-1111-4111-8111-111111111103', 'medication', 'ABX-CAP', 'Empiric CAP antibiotics', 'routine', NULL, 3),
    ('22222222-2222-4222-8222-222222222231', '11111111-1111-4111-8111-111111111104', 'lab', 'ABG', 'Arterial blood gas', 'stat', NULL, 1),
    ('22222222-2222-4222-8222-222222222232', '11111111-1111-4111-8111-111111111104', 'lab', 'ELECTROLYTES', 'Serum electrolytes', 'stat', NULL, 2),
    ('22222222-2222-4222-8222-222222222233', '11111111-1111-4111-8111-111111111104', 'medication', 'NS-1000', 'IV normal saline 1 L over 1 hour', 'stat', NULL, 3),
    ('22222222-2222-4222-8222-222222222234', '11111111-1111-4111-8111-111111111104', 'medication', 'INSULIN-INF', 'IV insulin infusion', 'stat', 'Hourly glucose monitoring', 4)
ON CONFLICT (id) DO NOTHING;

INSERT INTO clinical.pathway_template (id, hospital_id, code, name, description, condition_name, steps_json, is_active)
VALUES
    ('33333333-3333-4333-8333-333333333301', NULL, 'PW-SEPSIS', 'Sepsis Pathway', 'Time-critical sepsis recognition and treatment', 'Sepsis',
     '[{"orderType":"lab","orderCode":"LACTATE","orderName":"Serum lactate","priority":"stat"},{"orderType":"lab","orderCode":"BLOOD-CULTURE","orderName":"Blood cultures","priority":"stat"},{"orderType":"medication","orderCode":"ABX-BROAD","orderName":"IV broad-spectrum antibiotics","priority":"stat","instructions":"Within one hour"}]', TRUE),
    ('33333333-3333-4333-8333-333333333302', NULL, 'PW-STEMI', 'STEMI Pathway', 'Acute coronary syndrome reperfusion pathway', 'ST-elevation myocardial infarction',
     '[{"orderType":"procedure","orderCode":"ECG-12","orderName":"12-lead ECG","priority":"stat"},{"orderType":"lab","orderCode":"TROPONIN","orderName":"High-sensitivity troponin","priority":"stat"},{"orderType":"medication","orderCode":"ASPIRIN","orderName":"Aspirin 300 mg PO loading","priority":"stat"}]', TRUE)
ON CONFLICT (id) DO NOTHING;
