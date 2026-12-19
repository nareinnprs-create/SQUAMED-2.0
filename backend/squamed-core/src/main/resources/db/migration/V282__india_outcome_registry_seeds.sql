-- V282: India outcome registry NABH indicator definitions + demo role grants and extra brand aliases.
-- Additive and idempotent. Rollback note: delete the seeded rows and added role grants.

-- ---------------------------------------------------------------------------
-- NABH / quality indicator definitions (values computed live from outcome registry)
-- ---------------------------------------------------------------------------
INSERT INTO clinical.nabh_indicator (code, name, description, target_percent, numerator_label, denominator_label, sort_order, is_active)
VALUES
    ('MORTALITY_RATE', 'Inpatient Mortality Rate', 'Finalized death summaries in the period divided by admissions in the period (NABH quality indicator).', 1.0, 'Finalized deaths', 'Admissions in period', 1, TRUE),
    ('MORBIDITY_RATE', 'Inpatient Morbidity Rate', 'Reported morbidity outcome events divided by admissions in the period.', 2.0, 'Morbidity events', 'Admissions in period', 2, TRUE),
    ('READMISSION_30D', '30-day Readmission Rate', 'Unplanned readmissions within 30 days divided by admissions in the period.', 5.0, 'Readmissions within 30 days', 'Admissions in period', 3, TRUE),
    ('SSI_RATE', 'Surgical Site Infection Rate', 'Reported surgical site infection events divided by admissions in the period.', 2.0, 'SSI events', 'Admissions in period', 4, TRUE),
    ('TRANSFUSION_REACTION_RATE', 'Transfusion Reaction Rate', 'Reported transfusion reaction events divided by admissions in the period.', 0.5, 'Transfusion reactions', 'Admissions in period', 5, TRUE)
ON CONFLICT (code) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Demo role grants for medication safety hooks used by prescribing/dispensing
-- ---------------------------------------------------------------------------
WITH grants(role_name, perm) AS (
    VALUES
        ('NURSE', 'medsafety:check:medication'),
        ('SURGEON', 'medsafety:check:medication'),
        ('SURGEON', 'medsafety:override:medication'),
        ('ANAESTHESIOLOGIST', 'medsafety:check:medication'),
        ('ANAESTHESIOLOGIST', 'medsafety:override:medication'),
        ('CMO', 'medsafety:check:medication'),
        ('CMO', 'medsafety:override:medication'),
        ('CMO', 'clinicalsafety:read:clinicalsafety'),
        ('CMO', 'clinicalsafety:write:clinicalsafety'),
        ('PHARMACIST', 'medsafety:override:medication')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Extra Indian brand / salt aliases (idempotent)
-- ---------------------------------------------------------------------------
WITH aliases(drug_code, alias, alias_type) AS (
    VALUES
        ('PARACETAMOL', 'Dolo 500', 'BRAND'),
        ('PARACETAMOL', 'Sumo', 'BRAND'),
        ('PARACETAMOL', 'Pyrigesic', 'BRAND'),
        ('AMOXICILLIN CLAVULANATE', 'Augmentin 625', 'BRAND'),
        ('AMOXICILLIN CLAVULANATE', 'Moxikind CV 625', 'BRAND'),
        ('AZITHROMYCIN', 'Azithral 500', 'BRAND'),
        ('AZITHROMYCIN', 'Azee 500', 'BRAND'),
        ('CEFTRIAXONE', 'Monocef 1g', 'BRAND'),
        ('CEFTRIAXONE', 'Taxim 1g', 'BRAND'),
        ('PANTOPRAZOLE', 'Pan-D', 'BRAND'),
        ('PANTOPRAZOLE', 'Pantocid D', 'BRAND'),
        ('METFORMIN', 'Glycomet GP', 'BRAND'),
        ('TELMISARTAN', 'Telma H', 'BRAND'),
        ('AMLODIPINE', 'Amlong AT', 'BRAND'),
        ('ATORVASTATIN', 'Atorva 20', 'BRAND'),
        ('ONDANSETRON', 'Emeset 4', 'BRAND'),
        ('ONDANSETRON', 'Emeset 8', 'BRAND'),
        ('DICLOFENAC', 'Voveran SR', 'BRAND'),
        ('ACECLOFENAC', 'Zerodol SP', 'BRAND'),
        ('CETIRIZINE', 'Okacet', 'BRAND'),
        ('CETIRIZINE', 'Alerid 10', 'BRAND'),
        ('SALBUTAMOL', 'Asthalin Inhaler', 'BRAND'),
        ('BUDESONIDE', 'Budecort 200', 'BRAND'),
        ('INSULIN', 'Huminsulin', 'BRAND'),
        ('INSULIN', 'Actrapid', 'BRAND'),
        ('LEVOTHYROXINE', 'Thyronorm 50', 'BRAND'),
        ('FERROUS SULFATE', 'Orofer XT', 'BRAND'),
        ('CALCIUM', 'Shelcal 500', 'BRAND'),
        ('VITAMIN D', 'Uprise D3', 'BRAND'),
        ('RABIES VACCINE', 'Rabivax', 'BRAND'),
        ('RABIES VACCINE', 'Verorab', 'BRAND'),
        ('ANTI-SNAKE VENOM', 'ASV', 'GENERIC'),
        ('ANTI-SNAKE VENOM', 'Snake Venom Antiserum', 'GENERIC'),
        ('ARTEMETHER LUMEFANTRINE', 'Coartem', 'BRAND'),
        ('ARTESUNATE', 'Falcigo', 'BRAND'),
        ('PRIMAQUINE', 'Primaquine', 'GENERIC'),
        ('CHLOROQUINE', 'Lariago', 'BRAND'),
        ('ISONIAZID', 'Isonex', 'BRAND'),
        ('RIFAMPICIN', 'Rifadin', 'BRAND'),
        ('PYRAZINAMIDE', 'PZA', 'GENERIC'),
        ('ETHAMBUTOL', 'Combutol', 'BRAND')
)
INSERT INTO medication.drug_alias (drug_code, alias, alias_type, is_active)
SELECT a.drug_code, a.alias, a.alias_type, TRUE
FROM aliases a
WHERE NOT EXISTS (
    SELECT 1 FROM medication.drug_alias x
    WHERE LOWER(x.alias) = LOWER(a.alias) AND x.drug_code = a.drug_code
);
