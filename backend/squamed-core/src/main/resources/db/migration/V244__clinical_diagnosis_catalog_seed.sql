-- V244: clinical diagnosis catalog entries used by the curated demo journeys.
-- clinical.diagnosis_catalog is what EncounterService validates; the master-data catalog is separate.
INSERT INTO clinical.diagnosis_catalog (hospital_id, code, system, display, is_active)
SELECT NULL, d.code, 'ICD-10', d.display, TRUE
FROM (
    VALUES
        ('I10', 'Essential (primary) hypertension'),
        ('I21.9', 'Acute myocardial infarction, unspecified'),
        ('I25.9', 'Chronic ischaemic heart disease, unspecified'),
        ('I63.9', 'Cerebral infarction, unspecified'),
        ('E11.9', 'Type 2 diabetes mellitus without complications'),
        ('E03.9', 'Hypothyroidism, unspecified'),
        ('G43.909', 'Migraine, unspecified, without status migrainosus'),
        ('H66.90', 'Otitis media, unspecified'),
        ('J02.9', 'Acute pharyngitis, unspecified'),
        ('J06.9', 'Acute upper respiratory infection, unspecified'),
        ('J44.9', 'Chronic obstructive pulmonary disease, unspecified'),
        ('J45.909', 'Unspecified asthma, uncomplicated'),
        ('K80.2', 'Calculus of gallbladder without cholecystitis'),
        ('N18.5', 'Chronic kidney disease, stage 5'),
        ('N40', 'Benign prostatic hyperplasia'),
        ('R50.9', 'Fever, unspecified'),
        ('S72.0', 'Fracture of neck of femur'),
        ('Z00.0', 'Encounter for general adult medical examination'),
        ('C50.9', 'Malignant neoplasm of breast, unspecified')
) AS d(code, display)
WHERE NOT EXISTS (
    SELECT 1 FROM clinical.diagnosis_catalog c
    WHERE c.hospital_id IS NULL AND c.system = 'ICD-10' AND c.code = d.code
);
