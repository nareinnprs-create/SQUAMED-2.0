-- V165: master data the demo screens need, as data (so it survives a snapshot restore too).
-- Departments for the DEMO hospital (kiosk + department pickers) and a starter formulary so the
-- pharmacy can dispense on a fresh or restored container. Idempotent: safe on every boot.
-- hospital_config.department has a unique (hospital_id, type) index, so each row uses its own type.

INSERT INTO hospital_config.department (hospital_id, name, code, type, status, created_at, updated_at, version)
SELECT h.id, d.name, d.code, d.type, 'active', NOW(), NOW(), 0
FROM hospital_config.hospital h
CROSS JOIN (
    VALUES
        ('Internal Medicine', 'IM', 'outpatient'),
        ('Surgery', 'SURG', 'surgical'),
        ('Obstetrics & Gynaecology', 'OBG', 'obstetrics'),
        ('Emergency', 'EMER', 'emergency')
) AS d(name, code, type)
WHERE h.code = 'DEMO'
  AND NOT EXISTS (SELECT 1 FROM hospital_config.department x WHERE x.hospital_id = h.id AND (x.code = d.code OR x.type = d.type));

INSERT INTO pharmacy.pharmacy_stock (hospital_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand, reorder_level, unit_price, schedule, is_active, created_at, updated_at, version)
SELECT h.id, s.drug_code, s.drug_name, s.batch_number, DATE '2027-12-31', s.qty, s.reorder, s.price, s.schedule, TRUE, NOW(), NOW(), 0
FROM hospital_config.hospital h
CROSS JOIN (
    VALUES
        ('PARA-500', 'Paracetamol', 'B-PARA-01', 200, 20, 2.50, 'OTC'),
        ('AMOX-500', 'Amoxicillin', 'B-AMOX-01', 120, 20, 8.00, 'H'),
        ('ORS-01', 'ORS', 'B-ORS-01', 150, 20, 12.00, 'OTC'),
        ('DIAZ-5', 'Diazepam', 'B-DIAZ-01', 30, 5, 12.00, 'H')
) AS s(drug_code, drug_name, batch_number, qty, reorder, price, schedule)
WHERE h.code = 'DEMO'
  AND NOT EXISTS (SELECT 1 FROM pharmacy.pharmacy_stock x WHERE x.hospital_id = h.id AND x.drug_code = s.drug_code);
