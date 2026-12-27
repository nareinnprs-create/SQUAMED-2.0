-- V441: Clinical, Print & Consent Translation Content
-- Phrase catalog, translations, locale packs, reviews, glossary and export jobs.
CREATE SCHEMA IF NOT EXISTS contenti18n;

CREATE TABLE IF NOT EXISTS contenti18n.content_phrase (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    phrase_key VARCHAR(160) NOT NULL,
    category VARCHAR(30) NOT NULL CHECK (category IN ('CONSENT', 'PRINT', 'CLINICAL', 'PATIENT_EDUCATION', 'NAV')),
    source_text TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_contenti18n_phrase UNIQUE (hospital_id, phrase_key)
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_phrase_hospital
    ON contenti18n.content_phrase (hospital_id, status, category);

CREATE TABLE IF NOT EXISTS contenti18n.content_translation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    phrase_id UUID REFERENCES contenti18n.content_phrase (id) ON DELETE SET NULL,
    locale_code VARCHAR(12) NOT NULL,
    translated_text TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    translated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_contenti18n_translation UNIQUE (hospital_id, phrase_id, locale_code)
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_translation_hospital
    ON contenti18n.content_translation (hospital_id, locale_code, status);
CREATE INDEX IF NOT EXISTS idx_contenti18n_translation_phrase
    ON contenti18n.content_translation (hospital_id, phrase_id);

CREATE TABLE IF NOT EXISTS contenti18n.content_locale_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    locale_code VARCHAR(12) NOT NULL,
    category VARCHAR(30) NOT NULL CHECK (category IN ('CONSENT', 'PRINT', 'CLINICAL', 'PATIENT_EDUCATION', 'NAV')),
    coverage_pct NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (coverage_pct >= 0 AND coverage_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_contenti18n_locale_pack UNIQUE (hospital_id, locale_code, category)
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_locale_pack_hospital
    ON contenti18n.content_locale_pack (hospital_id, status, locale_code);

CREATE TABLE IF NOT EXISTS contenti18n.content_review (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    phrase_id UUID REFERENCES contenti18n.content_phrase (id) ON DELETE SET NULL,
    locale_code VARCHAR(12) NOT NULL,
    reviewer_name VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_review_hospital
    ON contenti18n.content_review (hospital_id, status, locale_code);
CREATE INDEX IF NOT EXISTS idx_contenti18n_review_phrase
    ON contenti18n.content_review (hospital_id, phrase_id);

CREATE TABLE IF NOT EXISTS contenti18n.content_glossary (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    term VARCHAR(160) NOT NULL,
    definition TEXT,
    locale_code VARCHAR(12) NOT NULL DEFAULT 'en',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_contenti18n_glossary UNIQUE (hospital_id, locale_code, term)
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_glossary_hospital
    ON contenti18n.content_glossary (hospital_id, status, locale_code);

CREATE TABLE IF NOT EXISTS contenti18n.content_export (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    locale_code VARCHAR(12) NOT NULL,
    format VARCHAR(20) NOT NULL DEFAULT 'JSON',
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'COMPLETED', 'FAILED')),
    file_ref VARCHAR(240),
    exported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_contenti18n_export_hospital
    ON contenti18n.content_export (hospital_id, status, locale_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'contenti18n', 'read', 'content', 'Read clinical, print and consent phrases, translations, locale packs, reviews, glossary and exports'),
    (gen_random_uuid(), 'contenti18n', 'write', 'content', 'Manage clinical, print and consent phrases, translations, locale packs, reviews, glossary and exports'),
    (gen_random_uuid(), 'contenti18n', 'approve', 'content', 'Publish translations and approve or reject translation reviews')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'contenti18n:read:content'),
        ('SYSTEM_ADMIN', 'contenti18n:write:content'),
        ('SYSTEM_ADMIN', 'contenti18n:approve:content'),
        ('HOSPITAL_ADMIN', 'contenti18n:read:content'),
        ('HOSPITAL_ADMIN', 'contenti18n:write:content'),
        ('HOSPITAL_ADMIN', 'contenti18n:approve:content'),
        ('RECEPTIONIST', 'contenti18n:read:content'),
        ('RECEPTIONIST', 'contenti18n:write:content'),
        ('FRONT_DESK', 'contenti18n:read:content'),
        ('FRONT_DESK', 'contenti18n:write:content'),
        ('PATIENT_EXPERIENCE_OFFICER', 'contenti18n:read:content'),
        ('PATIENT_EXPERIENCE_OFFICER', 'contenti18n:write:content'),
        ('PATIENT_EXPERIENCE_OFFICER', 'contenti18n:approve:content'),
        ('DOCTOR', 'contenti18n:read:content'),
        ('DOCTOR', 'contenti18n:write:content'),
        ('NURSE', 'contenti18n:read:content'),
        ('NURSE', 'contenti18n:write:content'),
        ('DPO', 'contenti18n:read:content'),
        ('DPO', 'contenti18n:approve:content')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

INSERT INTO contenti18n.content_phrase (hospital_id, phrase_key, category, source_text)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'consent.informed_consent', 'CONSENT', 'Informed consent for treatment'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.witness', 'CONSENT', 'Patient or attendant witness signature'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.interpreter', 'CONSENT', 'Language interpreter required'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.risks_benefits', 'CONSENT', 'Risks and benefits explained'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.telemedicine', 'CONSENT', 'Telemedicine consultation consent'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.anesthesia', 'CONSENT', 'Anesthesia consent'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.blood_transfusion', 'CONSENT', 'Blood transfusion consent'),
    ('d0000000-0000-4000-8000-000000000001', 'consent.data_sharing', 'CONSENT', 'Consent for sharing health records'),
    ('d0000000-0000-4000-8000-000000000001', 'print.discharge_instructions', 'PRINT', 'Discharge instructions'),
    ('d0000000-0000-4000-8000-000000000001', 'print.medication_schedule', 'PRINT', 'Medication schedule'),
    ('d0000000-0000-4000-8000-000000000001', 'print.payment_receipt', 'PRINT', 'Payment receipt'),
    ('d0000000-0000-4000-8000-000000000001', 'print.patient_rights_charter', 'PRINT', 'Patient rights charter'),
    ('d0000000-0000-4000-8000-000000000001', 'print.mlc', 'PRINT', 'Medico-legal case certificate'),
    ('d0000000-0000-4000-8000-000000000001', 'print.birth_certificate', 'PRINT', 'Birth certificate'),
    ('d0000000-0000-4000-8000-000000000001', 'print.death_certificate', 'PRINT', 'Death certificate'),
    ('d0000000-0000-4000-8000-000000000001', 'print.pcpndt', 'PRINT', 'PCPNDT declaration form'),
    ('d0000000-0000-4000-8000-000000000001', 'print.ndps', 'PRINT', 'NDPS prescription record'),
    ('d0000000-0000-4000-8000-000000000001', 'print.estimate', 'PRINT', 'Cost estimate'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.triage', 'CLINICAL', 'Triage assessment'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.vitals', 'CLINICAL', 'Vital signs'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.allergy', 'CLINICAL', 'Known allergies'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.diagnosis', 'CLINICAL', 'Diagnosis'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.prescription', 'CLINICAL', 'Prescription'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.follow_up', 'CLINICAL', 'Follow-up visit'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.lab_report', 'CLINICAL', 'Laboratory report'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.radiology_report', 'CLINICAL', 'Radiology report'),
    ('d0000000-0000-4000-8000-000000000001', 'clinical.procedure_note', 'CLINICAL', 'Procedure note'),
    ('d0000000-0000-4000-8000-000000000001', 'education.diabetes_diet', 'PATIENT_EDUCATION', 'Diabetes diet plan'),
    ('d0000000-0000-4000-8000-000000000001', 'education.ors', 'PATIENT_EDUCATION', 'Oral rehydration salts (ORS) use'),
    ('d0000000-0000-4000-8000-000000000001', 'education.hand_hygiene', 'PATIENT_EDUCATION', 'Hand hygiene steps'),
    ('d0000000-0000-4000-8000-000000000001', 'education.vaccination', 'PATIENT_EDUCATION', 'Vaccination schedule'),
    ('d0000000-0000-4000-8000-000000000001', 'education.breastfeeding', 'PATIENT_EDUCATION', 'Breastfeeding guidance'),
    ('d0000000-0000-4000-8000-000000000001', 'education.hypertension_salt', 'PATIENT_EDUCATION', 'Low salt diet for hypertension'),
    ('d0000000-0000-4000-8000-000000000001', 'education.tb_medication', 'PATIENT_EDUCATION', 'TB medication adherence'),
    ('d0000000-0000-4000-8000-000000000001', 'education.dengue_prevention', 'PATIENT_EDUCATION', 'Dengue prevention'),
    ('d0000000-0000-4000-8000-000000000001', 'education.asthma_inhaler', 'PATIENT_EDUCATION', 'Asthma inhaler technique'),
    ('d0000000-0000-4000-8000-000000000001', 'education.wound_care', 'PATIENT_EDUCATION', 'Wound care at home'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.registration', 'NAV', 'Patient registration desk'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.billing_counter', 'NAV', 'Billing counter'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.pharmacy', 'NAV', 'Pharmacy'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.lab', 'NAV', 'Laboratory sample collection'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.radiology', 'NAV', 'Radiology department'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.emergency', 'NAV', 'Emergency department'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.ipd_admission', 'NAV', 'Inpatient admission'),
    ('d0000000-0000-4000-8000-000000000001', 'nav.discharge_desk', 'NAV', 'Discharge desk')
ON CONFLICT (hospital_id, phrase_key) DO NOTHING;

WITH tr(phrase_key, locale_code, translated_text) AS (
    VALUES
        ('consent.informed_consent', 'en', 'Informed consent for treatment'),
        ('consent.witness', 'en', 'Patient or attendant witness signature'),
        ('consent.interpreter', 'en', 'Language interpreter required'),
        ('consent.risks_benefits', 'en', 'Risks and benefits explained'),
        ('consent.telemedicine', 'en', 'Telemedicine consultation consent'),
        ('print.discharge_instructions', 'en', 'Discharge instructions'),
        ('print.medication_schedule', 'en', 'Medication schedule'),
        ('print.payment_receipt', 'en', 'Payment receipt'),
        ('clinical.triage', 'en', 'Triage assessment'),
        ('clinical.vitals', 'en', 'Vital signs'),
        ('clinical.allergy', 'en', 'Known allergies'),
        ('education.diabetes_diet', 'en', 'Diabetes diet plan'),
        ('consent.informed_consent', 'hi', 'उपचार के लिए सूचित सहमति'),
        ('consent.witness', 'hi', 'रोगी या साथी का गवाह हस्ताक्षर'),
        ('consent.interpreter', 'hi', 'भाषा दुभाषिया आवश्यक है'),
        ('consent.risks_benefits', 'hi', 'जोखिम और लाभ समझाए गए'),
        ('consent.telemedicine', 'hi', 'टेलीमेडिसिन परामर्श सहमति'),
        ('print.discharge_instructions', 'hi', 'छुट्टी के निर्देश'),
        ('print.medication_schedule', 'hi', 'दवा समय सारणी'),
        ('print.payment_receipt', 'hi', 'भुगतान रसीद'),
        ('clinical.triage', 'hi', 'ट्रायाज मूल्यांकन'),
        ('clinical.vitals', 'hi', 'महत्वपूर्ण संकेत'),
        ('clinical.allergy', 'hi', 'ज्ञात एलर्जी'),
        ('education.diabetes_diet', 'hi', 'मधुमेह आहार योजना'),
        ('consent.informed_consent', 'ta', 'சிகிச்சைக்கான அறிவிப்பு ஒப்புதல்'),
        ('consent.witness', 'ta', 'நோயாளி அல்லது துணைவரின் சாட்சி கையொப்பம்'),
        ('consent.interpreter', 'ta', 'மொழி மொழிபெயர்ப்பாளர் தேவை'),
        ('consent.risks_benefits', 'ta', 'அபாயங்கள் மற்றும் பயன்கள் விளக்கப்பட்டன'),
        ('consent.telemedicine', 'ta', 'தொலைமருத்துவ ஆலோசனை ஒப்புதல்'),
        ('print.discharge_instructions', 'ta', 'வெளியேற்ற அறிவுரைகள்'),
        ('print.medication_schedule', 'ta', 'மருந்து அட்டவணை'),
        ('print.payment_receipt', 'ta', 'கட்டண ரசீது'),
        ('clinical.triage', 'ta', 'ட்ரையாஜ் மதிப்பீடு'),
        ('clinical.vitals', 'ta', 'உயிர் அறிகுறிகள்'),
        ('clinical.allergy', 'ta', 'அறியப்பட்ட ஒவ்வாமைகள்'),
        ('education.diabetes_diet', 'ta', 'நீரிழிவு உணவுத் திட்டம்'),
        ('consent.informed_consent', 'mr', 'उपचारासाठी सूचित संमती'),
        ('consent.witness', 'mr', 'रुग्ण किंवा सोबत्याची साक्षीदार स्वाक्षरी'),
        ('consent.interpreter', 'mr', 'भाषा दुभाषी आवश्यक'),
        ('consent.risks_benefits', 'mr', 'धोके आणि फायदे स्पष्ट केले'),
        ('consent.telemedicine', 'mr', 'टेलिमेडिसिन सल्लामसलत संमती'),
        ('print.discharge_instructions', 'mr', 'डिस्चार्ज सूचना'),
        ('print.medication_schedule', 'mr', 'औषध वेळापत्रक'),
        ('print.payment_receipt', 'mr', 'पेमेंट पावती'),
        ('clinical.triage', 'mr', 'ट्रायाज मूल्यांकन'),
        ('clinical.vitals', 'mr', 'महत्त्वाची चिन्हे'),
        ('clinical.allergy', 'mr', 'ज्ञात अॅलर्जी'),
        ('education.diabetes_diet', 'mr', 'मधुमेह आहार योजना'),
        ('consent.informed_consent', 'bn', 'চিকিৎসার জন্য অবহিত সম্মতি'),
        ('consent.witness', 'bn', 'রোগী বা همراهের সাক্ষী স্বাক্ষর'),
        ('consent.interpreter', 'bn', 'ভাষা দোভাষী প্রয়োজন'),
        ('consent.risks_benefits', 'bn', 'ঝুঁকি ও উপকারিতা ব্যাখ্যা করা হয়েছে'),
        ('consent.telemedicine', 'bn', 'টেলিমেডিসিন পরামর্শ সম্মতি'),
        ('print.discharge_instructions', 'bn', 'ছাড়পত্রের নির্দেশনা'),
        ('print.medication_schedule', 'bn', 'ওষুধের সময়সূচি'),
        ('print.payment_receipt', 'bn', 'পেমেন্ট রসিদ'),
        ('clinical.triage', 'bn', 'ট্রায়াজ মূল্যায়ন'),
        ('clinical.vitals', 'bn', 'গুরুত্বপূর্ণ লক্ষণ'),
        ('clinical.allergy', 'bn', 'জ্ঞাত অ্যালার্জি'),
        ('education.diabetes_diet', 'bn', 'ডায়াবেটিস খাদ্য পরিকল্পনা'),
        ('consent.informed_consent', 'te', 'చికిత్సకు సమాచార సమ్మతి'),
        ('consent.witness', 'te', 'రోగి లేదా సహాయకుని సాక్షి సంతకం'),
        ('consent.interpreter', 'te', 'భాషా దుబాసీ అవసరం'),
        ('consent.risks_benefits', 'te', 'ప్రమాదాలు మరియు ప్రయోజనాలు వివరించబడ్డాయి'),
        ('consent.telemedicine', 'te', 'టెలిమెడిసిన్ సంప్రదింపు సమ్మతి'),
        ('print.discharge_instructions', 'te', 'డిశ్చార్జ్ సూచనలు'),
        ('print.medication_schedule', 'te', 'మందుల షెడ్యూల్'),
        ('print.payment_receipt', 'te', 'చెల్లింపు రసీదు'),
        ('clinical.triage', 'te', 'ట్రయాజ్ అంచనా'),
        ('clinical.vitals', 'te', 'ముఖ్యమైన సంకేతాలు'),
        ('clinical.allergy', 'te', 'తెలిసిన అలెర్జీలు'),
        ('education.diabetes_diet', 'te', 'మధుమేహ ఆహార ప్రణాళిక'),
        ('consent.informed_consent', 'kn', 'ಚಿಕಿತ್ಸೆಗಾಗಿ ಮಾಹಿತಿ ಸಮ್ಮತಿ'),
        ('consent.witness', 'kn', 'ರೋಗಿ ಅಥವಾ ಸಹಾಯಕರ ಸಾಕ್ಷಿ ಸಹಿ'),
        ('consent.interpreter', 'kn', 'ಭಾಷಾ ದುಭಾಷಿ ಅಗತ್ಯವಿದೆ'),
        ('consent.risks_benefits', 'kn', 'ಅಪಾಯಗಳು ಮತ್ತು ಲಾಭಗಳನ್ನು ವಿವರಿಸಲಾಗಿದೆ'),
        ('consent.telemedicine', 'kn', 'ಟೆಲಿಮೆಡಿಸಿನ್ ಸಮಾಲೋಚನೆ ಸಮ್ಮತಿ'),
        ('print.discharge_instructions', 'kn', 'ಡಿಸ್ಚಾರ್ಜ್ ಸೂಚನೆಗಳು'),
        ('print.medication_schedule', 'kn', 'ಔಷಧ ವೇಳಾಪಟ್ಟಿ'),
        ('print.payment_receipt', 'kn', 'ಪಾವತಿ ರಸೀದಿ'),
        ('clinical.triage', 'kn', 'ಟ್ರಯಾಜ್ ಮೌಲ್ಯಮಾಪನ'),
        ('clinical.vitals', 'kn', 'ಪ್ರಮುಖ ಚಿಹ್ನೆಗಳು'),
        ('clinical.allergy', 'kn', 'ತಿಳಿದಿರುವ ಅಲರ್ಜಿಗಳು'),
        ('education.diabetes_diet', 'kn', 'ಮಧುಮೇಹ ಆಹಾರ ಯೋಜನೆ'),
        ('consent.informed_consent', 'ml', 'ചികിത്സയ്ക്കുള്ള വിവരിത സമ്മതം'),
        ('consent.witness', 'ml', 'രോഗിയുടെയോ സഹായിയുടെയോ സാക്ഷി ഒപ്പ്'),
        ('consent.interpreter', 'ml', 'ഭാഷാ വ്യാഖ്യാതാവ് ആവശ്യമാണ്'),
        ('consent.risks_benefits', 'ml', 'അപകടങ്ങളും പ്രയോജനങ്ങളും വിശദീകരിച്ചു'),
        ('consent.telemedicine', 'ml', 'ടെലിമെഡിസിൻ കൂടിയാലോചന സമ്മതം'),
        ('print.discharge_instructions', 'ml', 'ഡിസ്ചാർജ് നിർദ്ദേശങ്ങൾ'),
        ('print.medication_schedule', 'ml', 'മരുന്ന് ഷെഡ്യൂൾ'),
        ('print.payment_receipt', 'ml', 'പേയ്മെന്റ് രസീത്'),
        ('clinical.triage', 'ml', 'ട്രിയാജ് വിലയിരുത്തൽ'),
        ('clinical.vitals', 'ml', 'പ്രധാന ലക്ഷണങ്ങൾ'),
        ('clinical.allergy', 'ml', 'അറിയപ്പെടുന്ന അലർജികൾ'),
        ('education.diabetes_diet', 'ml', 'പ്രമേഹ ഭക്ഷണ പദ്ധതി'),
        ('consent.informed_consent', 'gu', 'સારવાર માટે માહિતગાર સંમતિ'),
        ('consent.witness', 'gu', 'દર્દી અથવા સહાયકની સાક્ષી સહી'),
        ('consent.interpreter', 'gu', 'ભાષા દુભાષિયો જરૂરી'),
        ('consent.risks_benefits', 'gu', 'જોખમો અને ફાયદા સમજાવ્યા'),
        ('consent.telemedicine', 'gu', 'ટેલિમેડિસિન પરામર્શ સંમતિ'),
        ('print.discharge_instructions', 'gu', 'ડિસ્ચાર્જ સૂચનાઓ'),
        ('print.medication_schedule', 'gu', 'દવા સમયપત્રક'),
        ('print.payment_receipt', 'gu', 'ચુકવણી રસીદ'),
        ('clinical.triage', 'gu', 'ટ્રાયાજ મૂલ્યાંકન'),
        ('clinical.vitals', 'gu', 'મહત્વપૂર્ણ સંકેતો'),
        ('clinical.allergy', 'gu', 'જાણીતી એલર્જી'),
        ('education.diabetes_diet', 'gu', 'ડાયાબિટીસ આહાર યોજના'),
        ('consent.informed_consent', 'pa', 'ਇਲਾਜ ਲਈ ਜਾਣਕਾਰੀ ਸਹਿਮਤੀ'),
        ('consent.witness', 'pa', 'ਮਰੀਜ਼ ਜਾਂ ਸਾਥੀ ਦੀ ਗਵਾਹੀ ਦਸਤਖਤ'),
        ('consent.interpreter', 'pa', 'ਭਾਸ਼ਾ ਦੁਭਾਸ਼ੀਏ ਦੀ ਲੋੜ ਹੈ'),
        ('consent.risks_benefits', 'pa', 'ਖਤਰੇ ਅਤੇ ਲਾਭ ਸਮਝਾਏ ਗਏ'),
        ('consent.telemedicine', 'pa', 'ਟੈਲੀਮੈਡੀਸਨ ਸਲਾਹ ਸਹਿਮਤੀ'),
        ('print.discharge_instructions', 'pa', 'ਡਿਸਚਾਰਜ ਹਦਾਇਤਾਂ'),
        ('print.medication_schedule', 'pa', 'ਦਵਾਈ ਸਮਾਂ ਸਾਰਣੀ'),
        ('print.payment_receipt', 'pa', 'ਭੁਗਤਾਨ ਰਸੀਦ'),
        ('clinical.triage', 'pa', 'ਟ੍ਰਾਇਏਜ ਮੁਲਾਂਕਣ'),
        ('clinical.vitals', 'pa', 'ਮਹੱਤਵਪੂਰਨ ਸੰਕੇਤ'),
        ('clinical.allergy', 'pa', 'ਜਾਣੀਆਂ ਐਲਰਜੀਆਂ'),
        ('education.diabetes_diet', 'pa', 'ਸ਼ੂਗਰ ਖੁਰਾਕ ਯੋਜਨਾ'),
        ('consent.informed_consent', 'or', 'ଚିକିତ୍ସା ପାଇଁ ସୂଚିତ ସମ୍ମତି'),
        ('consent.witness', 'or', 'ରୋଗୀ କିମ୍ବା ସହାୟକଙ୍କ ସାକ୍ଷୀ ସ୍ୱାକ୍ଷର'),
        ('consent.interpreter', 'or', 'ଭାଷା ଅନୁବାଦକ ଆବଶ୍ୟକ'),
        ('consent.risks_benefits', 'or', 'ବିପଦ ଓ ଲାଭ ବୁଝାଯାଇଛି'),
        ('consent.telemedicine', 'or', 'ଟେଲିମେଡିସିନ ପରାମର୍ଶ ସମ୍ମତି'),
        ('print.discharge_instructions', 'or', 'ଡିସଚାର୍ଜ ନିର୍ଦ୍ଦେଶନା'),
        ('print.medication_schedule', 'or', 'ଔଷଧ ସମୟସୂଚୀ'),
        ('print.payment_receipt', 'or', 'ଦେୟ ରସିଦ'),
        ('clinical.triage', 'or', 'ଟ୍ରାୟାଜ ମୂଲ୍ୟାଙ୍କନ'),
        ('clinical.vitals', 'or', 'ପ୍ରମୁଖ ସଙ୍କେତ'),
        ('clinical.allergy', 'or', 'ଜଣା ଆଲର୍ଜି'),
        ('education.diabetes_diet', 'or', 'ମଧୁମେହ ଖାଦ୍ୟ ଯୋଜନା'),
        ('consent.informed_consent', 'as', 'চিকিৎসাৰ বাবে অৱগত সন্মতি'),
        ('consent.witness', 'as', 'ৰোগী বা সহায়কৰ সাক্ষী স্বাক্ষৰ'),
        ('consent.interpreter', 'as', 'ভাষা অনুবাদক প্ৰয়োজন'),
        ('consent.risks_benefits', 'as', 'বিপদ আৰু লাভ ব্যাখ্যা কৰা হৈছে'),
        ('consent.telemedicine', 'as', 'টেলিমেডিচিন পৰামৰ্শ সন্মতি'),
        ('print.discharge_instructions', 'as', 'ডিচাৰ্জ নিৰ্দেশনা'),
        ('print.medication_schedule', 'as', 'ঔষধৰ সময়সূচী'),
        ('print.payment_receipt', 'as', 'পেমেন্ট ৰচিদ'),
        ('clinical.triage', 'as', 'ট্ৰায়াজ মূল্যায়ন'),
        ('clinical.vitals', 'as', 'প্ৰধান লক্ষণ'),
        ('clinical.allergy', 'as', 'জ্ঞাত এলাৰ্জি'),
        ('education.diabetes_diet', 'as', 'মধুমেহ খাদ্য পৰিকল্পনা'),
        ('consent.informed_consent', 'ur', 'علاج کے لیے باخبر رضامندی'),
        ('consent.witness', 'ur', 'مریض یا ساتھی کے گواہ کے دستخط'),
        ('consent.interpreter', 'ur', 'زبان کا مترجم ضروری ہے'),
        ('consent.risks_benefits', 'ur', 'خطرات اور فوائد بیان کیے گئے'),
        ('consent.telemedicine', 'ur', 'ٹیلی میڈیسن مشاورت کی رضامندی'),
        ('print.discharge_instructions', 'ur', 'ڈسچارج ہدایات'),
        ('print.medication_schedule', 'ur', 'ادویات کا شیڈول'),
        ('print.payment_receipt', 'ur', 'ادائیگی کی رسید'),
        ('clinical.triage', 'ur', 'ٹریاج تشخیص'),
        ('clinical.vitals', 'ur', 'اہم علامات'),
        ('clinical.allergy', 'ur', 'معلوم الرجی'),
        ('education.diabetes_diet', 'ur', 'ذیابیطس غذا کا منصوبہ')
)
INSERT INTO contenti18n.content_translation (hospital_id, phrase_id, locale_code, translated_text, status)
SELECT p.hospital_id, p.id, tr.locale_code, tr.translated_text, 'PUBLISHED'
FROM tr
JOIN contenti18n.content_phrase p
    ON p.hospital_id = 'd0000000-0000-4000-8000-000000000001'
    AND p.phrase_key = tr.phrase_key
ON CONFLICT (hospital_id, phrase_id, locale_code) DO NOTHING;
