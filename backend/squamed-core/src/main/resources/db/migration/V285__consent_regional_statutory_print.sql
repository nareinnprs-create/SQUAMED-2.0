-- V285: consent witness ID/photo, printable signed copy, regional language templates beyond en/hi,
-- and procedure-specific statutory consent formats. Additive and idempotent.

ALTER TABLE consents.consent
    ADD COLUMN IF NOT EXISTS witness_id_type VARCHAR(40),
    ADD COLUMN IF NOT EXISTS witness_id_number VARCHAR(80),
    ADD COLUMN IF NOT EXISTS witness_photo_data TEXT,
    ADD COLUMN IF NOT EXISTS witness_photo_hash VARCHAR(128),
    ADD COLUMN IF NOT EXISTS statutory_form_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS procedure_code VARCHAR(60),
    ADD COLUMN IF NOT EXISTS procedure_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS print_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_printed_at TIMESTAMPTZ;

ALTER TABLE consents.consent_template
    ADD COLUMN IF NOT EXISTS statutory_form_code VARCHAR(60);

-- Regional language templates (Tamil, Telugu, Kannada, Malayalam, Marathi, Bengali, Gujarati, Punjabi)
INSERT INTO consents.consent_template
    (hospital_id, code, name, consent_type, template_version, language, title, body, requires_witness, requires_signature, statutory_form_code)
SELECT NULL, v.code, v.name, v.consent_type, 1, v.language, v.title, v.body, v.requires_witness, TRUE, NULL
FROM (VALUES
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'ta', 'அறுவை சிகிச்சை / செயல்முறை ஒப்புதல்',
     'இந்த மருத்துவமனையின் மருத்துவக் குழு எனக்கு விளக்கப்பட்ட செயல்முறையை, தேவையான மயக்க மருந்து மற்றும் அறுவை சிகிச்சைக்குப் பிந்தைய பராமரிப்புடன் செய்ய நான் அனுமதி அளிக்கிறேன். ஆபத்துகள், பயன்கள் மற்றும் மாற்று வழிகள் எனக்குப் புரியும் மொழியில் விளக்கப்பட்டுள்ளன.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'te', 'శస్త్రచికిత్స / ప్రక్రియ సమ్మతి',
     'ఈ ఆసుపత్రి వైద్య బృందం నాకు వివరించిన ప్రక్రియను, అవసరమైన అనస్థీషియా మరియు శస్త్రచికిత్స తర్వాత సంరక్షణతో చేయడానికి నేను అనుమతిస్తున్నాను. ప్రమాదాలు, ప్రయోజనాలు మరియు ప్రత్యామ్నాయాలు నాకు అర్థమయ్యే భాషలో వివరించబడ్డాయి.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'kn', 'ಶಸ್ತ್ರಚಿಕಿತ್ಸೆ / ಕಾರ್ಯವಿಧಾನ ಸಮ್ಮತಿ',
     'ಈ ಆಸ್ಪತ್ರೆಯ ವೈದ್ಯಕೀಯ ತಂಡವು ನನಗೆ ವಿವರಿಸಿದ ಕಾರ್ಯವಿಧಾನವನ್ನು, ಅಗತ್ಯವಿರುವ ಅರಿವಳಿಕೆ ಮತ್ತು ಶಸ್ತ್ರಚಿಕಿತ್ಸೆಯ ನಂತರದ ಆರೈಕೆಯೊಂದಿಗೆ ನಿರ್ವಹಿಸಲು ನಾನು ಅನುಮತಿಸುತ್ತೇನೆ. ಅಪಾಯಗಳು, ಲಾಭಗಳು ಮತ್ತು ಪರ್ಯಾಯಗಳನ್ನು ನಾನು ಅರ್ಥಮಾಡಿಕೊಳ್ಳುವ ಭಾಷೆಯಲ್ಲಿ ವಿವರಿಸಲಾಗಿದೆ.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'ml', 'ശസ്ത്രക്രിയ / നടപടിക്രമ സമ്മതം',
     'ഈ ആശുപത്രിയിലെ ക്ലിനിക്കൽ സംഘം എനിക്ക് വിശദീകരിച്ച നടപടിക്രമം, ആവശ്യമായ അനസ്തേഷ്യയും ശസ്ത്രക്രിയാനന്തര പരിചരണവും സഹിതം നടത്താൻ ഞാൻ അനുമതി നൽകുന്നു. അപകടസാധ്യതകൾ, നേട്ടങ്ങൾ, ബദലുകൾ എന്നിവ എനിക്ക് മനസ്സിലാകുന്ന ഭാഷയിൽ വിശദീകരിച്ചിട്ടുണ്ട്.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'mr', 'शस्त्रक्रिया / प्रक्रिया संमती',
     'या रुग्णालयातील वैद्यकीय पथकाने मला समजावून सांगितलेली प्रक्रिया, आवश्यक भूल आणि शस्त्रक्रियेनंतरची काळजी घेऊन करण्यास मी परवानगी देतो/देते. धोके, फायदे आणि पर्याय मला समजणाऱ्या भाषेत स्पष्ट केले आहेत.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'bn', 'অস্ত্রোপচার / পদ্ধতি সম্মতি',
     'এই হাসপাতালের চিকিৎসক দল আমার কাছে ব্যাখ্যা করা পদ্ধতিটি প্রয়োজনীয় অ্যানেস্থেসিয়া ও অস্ত্রোপচার-পরবর্তী পরিচর্যাসহ সম্পন্ন করার অনুমতি দিচ্ছি। ঝুঁকি, উপকারিতা ও বিকল্পগুলি আমার বোধগম্য ভাষায় ব্যাখ্যা করা হয়েছে।', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'gu', 'શસ્ત્રક્રિયા / પ્રક્રિયા સંમતિ',
     'આ હોસ્પિટલની તબીબી ટીમ મને સમજાવેલી પ્રક્રિયા, જરૂરી એનેસ્થેસિયા અને શસ્ત્રક્રિયા પછીની સંભાળ સાથે કરવાની હું પરવાનગી આપું છું. જોખમો, લાભો અને વિકલ્પો મને સમજાય તેવી ભાષામાં સમજાવવામાં આવ્યા છે.', TRUE),
    ('PROCEDURE-STD', 'Procedure / surgery consent', 'procedure', 'pa', 'ਸਰਜਰੀ / ਪ੍ਰਕਿਰਿਆ ਸਹਿਮਤੀ',
     'ਇਸ ਹਸਪਤਾਲ ਦੀ ਮੈਡੀਕਲ ਟੀਮ ਵੱਲੋਂ ਮੈਨੂੰ ਸਮਝਾਈ ਗਈ ਪ੍ਰਕਿਰਿਆ, ਲੋੜੀਂਦੀ ਐਨਸਥੀਸੀਆ ਅਤੇ ਸਰਜਰੀ ਤੋਂ ਬਾਅਦ ਦੀ ਦੇਖਭਾਲ ਸਮੇਤ ਕਰਨ ਦੀ ਮੈਂ ਇਜਾਜ਼ਤ ਦਿੰਦਾ/ਦਿੰਦੀ ਹਾਂ। ਜੋਖਮ, ਲਾਭ ਅਤੇ ਵਿਕਲਪ ਮੇਰੀ ਸਮਝ ਦੀ ਭਾਸ਼ਾ ਵਿੱਚ ਦੱਸੇ ਗਏ ਹਨ।', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'ta', 'மயக்க மருந்து ஒப்புதல்',
     'எனது மயக்க மருத்துவரின் மதிப்பீட்டின்படி பொதுவான / பிராந்திய / மயக்க மருந்து செலுத்துவதற்கு நான் ஒப்புக்கொள்கிறேன். தொடர்புடைய ஆபத்துகள் மற்றும் கண்காணிப்புத் திட்டத்தை நான் புரிந்துகொள்கிறேன்.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'te', 'అనస్థీషియా సమ్మతి',
     'అనస్థీషియాలజిస్ట్ అంచనా ప్రకారం జనరల్ / రీజినల్ / సెడేషన్ అనస్థీషియా ఇవ్వడానికి నేను సమ్మతిస్తున్నాను. సంబంధిత ప్రమాదాలు మరియు పర్యవేక్షణ ప్రణాళికను నేను అర్థం చేసుకున్నాను.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'kn', 'ಅರಿವಳಿಕೆ ಸಮ್ಮತಿ',
     'ಅರಿವಳಿಕೆ ತಜ್ಞರ ಮೌಲ್ಯಮಾಪನದಂತೆ ಸಾಮಾನ್ಯ / ಪ್ರಾದೇಶಿಕ / ಸೆಡೇಶನ್ ಅರಿವಳಿಕೆ ನೀಡಲು ನಾನು ಸಮ್ಮತಿಸುತ್ತೇನೆ. ಸಂಬಂಧಿತ ಅಪಾಯಗಳು ಮತ್ತು ಮೇಲ್ವಿಚಾರಣಾ ಯೋಜನೆಯನ್ನು ನಾನು ಅರ್ಥಮಾಡಿಕೊಂಡಿದ್ದೇನೆ.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'ml', 'അനസ്തേഷ്യ സമ്മതം',
     'അനസ്തേഷ്യോളജിസ്റ്റിന്റെ വിലയിരുത്തൽ പ്രകാരം ജനറൽ / റീജിയണൽ / സെഡേഷൻ അനസ്തേഷ്യ നൽകാൻ ഞാൻ സമ്മതിക്കുന്നു. ബന്ധപ്പെട്ട അപകടസാധ്യതകളും നിരീക്ഷണ പദ്ധതിയും ഞാൻ മനസ്സിലാക്കിയിട്ടുണ്ട്.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'mr', 'भूल संमती',
     'भूलतज्ज्ञांच्या मूल्यांकनानुसार जनरल / प्रादेशिक / सेडेशन भूल देण्यास मी संमती देतो/देते. संबंधित धोके आणि देखरेख योजना मला समजली आहे.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'bn', 'অ্যানেস্থেসিয়া সম্মতি',
     'অ্যানেস্থেসিওলজিস্টের মূল্যায়ন অনুযায়ী জেনারেল / রিজিওনাল / সেডেশন অ্যানেস্থেসিয়া প্রদানের সম্মতি দিচ্ছি। সংশ্লিষ্ট ঝুঁকি ও পর্যবেক্ষণ পরিকল্পনা আমি বুঝেছি।', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'gu', 'એનેસ્થેસિયા સંમતિ',
     'એનેસ્થેસિયોલોજિસ્ટના મૂલ્યાંકન મુજબ જનરલ / પ્રાદેશિક / સેડેશન એનેસ્થેસિયા આપવાની હું સંમતિ આપું છું. સંબંધિત જોખમો અને દેખરેખ યોજના હું સમજું છું.', TRUE),
    ('ANAESTHESIA-STD', 'Anaesthesia consent', 'anaesthesia', 'pa', 'ਐਨਸਥੀਸੀਆ ਸਹਿਮਤੀ',
     'ਐਨਸਥੀਸੀਓਲੋਜਿਸਟ ਦੇ ਮੁਲਾਂਕਣ ਅਨੁਸਾਰ ਜਨਰਲ / ਰੀਜਨਲ / ਸੇਡੇਸ਼ਨ ਐਨਸਥੀਸੀਆ ਦੇਣ ਦੀ ਮੈਂ ਸਹਿਮਤੀ ਦਿੰਦਾ/ਦਿੰਦੀ ਹਾਂ। ਸੰਬੰਧਿਤ ਜੋਖਮ ਅਤੇ ਨਿਗਰਾਨੀ ਯੋਜਨਾ ਮੈਂ ਸਮਝਦਾ/ਸਮਝਦੀ ਹਾਂ।', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'ta', 'இரத்த மாற்று ஒப்புதல்',
     'மருத்துவ ரீதியாக தேவைப்பட்டால் இரத்தம் அல்லது இரத்த கூறுகளைப் பெற நான் ஒப்புக்கொள்கிறேன். இரத்த மாற்று ஆபத்துகள், மாற்று வழிகள் மற்றும் மருத்துவமனையின் இரத்த மாற்று நடைமுறை எனக்கு விளக்கப்பட்டுள்ளன.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'te', 'రక్త మార్పిడి సమ్మతి',
     'వైద్యపరంగా అవసరమైతే రక్తం లేదా రక్త భాగాలను స్వీకరించడానికి నేను సమ్మతిస్తున్నాను. మార్పిడి ప్రమాదాలు, ప్రత్యామ్నాయాలు మరియు ఆసుపత్రి రక్త మార్పిడి విధానం నాకు వివరించబడ్డాయి.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'kn', 'ರಕ್ತ ವರ್ಗಾವಣೆ ಸಮ್ಮತಿ',
     'ವೈದ್ಯಕೀಯವಾಗಿ ಅಗತ್ಯವಿದ್ದರೆ ರಕ್ತ ಅಥವಾ ರಕ್ತದ ಘಟಕಗಳನ್ನು ಸ್ವೀಕರಿಸಲು ನಾನು ಸಮ್ಮತಿಸುತ್ತೇನೆ. ವರ್ಗಾವಣೆಯ ಅಪಾಯಗಳು, ಪರ್ಯಾಯಗಳು ಮತ್ತು ಆಸ್ಪತ್ರೆಯ ರಕ್ತ ವರ್ಗಾವಣೆ ನೀತಿಯನ್ನು ನನಗೆ ವಿವರಿಸಲಾಗಿದೆ.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'ml', 'രക്തപ്പകർച്ച സമ്മതം',
     'ചികിത്സാപരമായി ആവശ്യമെങ്കിൽ രക്തമോ രക്തഘടകങ്ങളോ സ്വീകരിക്കാൻ ഞാൻ സമ്മതിക്കുന്നു. പകർച്ചയുടെ അപകടസാധ്യതകൾ, ബദലുകൾ, ആശുപത്രിയുടെ രക്തപ്പകർച്ച നയം എന്നിവ എനിക്ക് വിശദീകരിച്ചിട്ടുണ്ട്.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'mr', 'रक्तसंक्रमण संमती',
     'वैद्यकीयदृष्ट्या आवश्यक असल्यास रक्त किंवा रक्तघटक घेण्यास मी संमती देतो/देते. संक्रमणाचे धोके, पर्याय आणि रुग्णालयाची रक्तसंक्रमण धोरणे मला समजावून सांगितली आहेत.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'bn', 'রক্ত সঞ্চালন সম্মতি',
     'চিকিৎসাগতভাবে প্রয়োজন হলে রক্ত বা রক্তের উপাদান গ্রহণের সম্মতি দিচ্ছি। সঞ্চালনের ঝুঁকি, বিকল্প এবং হাসপাতালের রক্ত সঞ্চালন নীতি আমার কাছে ব্যাখ্যা করা হয়েছে।', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'gu', 'રક્ત તબદીલી સંમતિ',
     'તબીબી રીતે જરૂરી હોય તો લોહી અથવા લોહીના ઘટકો લેવાની હું સંમતિ આપું છું. તબદીલીના જોખમો, વિકલ્પો અને હોસ્પિટલની રક્ત તબદીલી નીતિ મને સમજાવવામાં આવી છે.', TRUE),
    ('BLOOD-TRANSFUSION', 'Blood transfusion consent', 'blood', 'pa', 'ਖੂਨ ਚੜ੍ਹਾਉਣ ਦੀ ਸਹਿਮਤੀ',
     'ਡਾਕਟਰੀ ਲੋੜ ਹੋਣ ਤੇ ਖੂਨ ਜਾਂ ਖੂਨ ਦੇ ਹਿੱਸੇ ਲੈਣ ਦੀ ਮੈਂ ਸਹਿਮਤੀ ਦਿੰਦਾ/ਦਿੰਦੀ ਹਾਂ। ਚੜ੍ਹਾਉਣ ਦੇ ਜੋਖਮ, ਵਿਕਲਪ ਅਤੇ ਹਸਪਤਾਲ ਦੀ ਖੂਨ ਚੜ੍ਹਾਉਣ ਨੀਤੀ ਮੈਨੂੰ ਸਮਝਾਈ ਗਈ ਹੈ।', TRUE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'ta', 'தொலைமருத்துவ ஆலோசனை ஒப்புதல்',
     'ஒலி/காணொளி மூலம் தொலைநிலை ஆலோசனைக்கு நான் ஒப்புக்கொள்கிறேன். தொலை மதிப்பீட்டின் வரம்புகள், ஆலோசனை மருத்துவருடன் தரவு பங்கிடுதல் மற்றும் நேரில் சிகிச்சை பெறும் எனது உரிமையை நான் புரிந்துகொள்கிறேன்.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'te', 'టెలిమెడిసిన్ సంప్రదింపు సమ్మతి',
     'ఆడియో/వీడియో ద్వారా దూర సంప్రదింపుకు నేను అంగీకరిస్తున్నాను. దూర అంచనా పరిమితులు, సంప్రదింపు వైద్యుడితో డేటా భాగస్వామ్యం మరియు వ్యక్తిగతంగా చికిత్స పొందే నా హక్కును నేను అర్థం చేసుకున్నాను.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'kn', 'ಟೆಲಿಮೆಡಿಸಿನ್ ಸಮಾಲೋಚನೆ ಸಮ್ಮತಿ',
     'ಆಡಿಯೋ/ವೀಡಿಯೊ ಮೂಲಕ ದೂರ ಸಮಾಲೋಚನೆಗೆ ನಾನು ಒಪ್ಪುತ್ತೇನೆ. ದೂರ ಮೌಲ್ಯಮಾಪನದ ಮಿತಿಗಳು, ಸಲಹಾ ವೈದ್ಯರೊಂದಿಗೆ ಡೇಟಾ ಹಂಚಿಕೆ ಮತ್ತು ವೈಯಕ್ತಿಕವಾಗಿ ಚಿಕಿತ್ಸೆ ಪಡೆಯುವ ನನ್ನ ಹಕ್ಕನ್ನು ನಾನು ಅರ್ಥಮಾಡಿಕೊಂಡಿದ್ದೇನೆ.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'ml', 'ടെലിമെഡിസിൻ കൺസൾട്ടേഷൻ സമ്മതം',
     'ഓഡിയോ/വീഡിയോ വഴിയുള്ള റിമോട്ട് കൺസൾട്ടേഷന് ഞാൻ സമ്മതിക്കുന്നു. റിമോട്ട് വിലയിരുത്തലിന്റെ പരിധികൾ, കൺസൾട്ടിംഗ് ക്ലിനിഷ്യനുമായുള്ള ഡാറ്റ പങ്കിടൽ, നേരിട്ടുള്ള ചികിത്സയ്ക്കുള്ള അവകാശം എന്നിവ ഞാൻ മനസ്സിലാക്കുന്നു.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'mr', 'टेलिमेडिसिन सल्ला संमती',
     'ऑडिओ/व्हिडिओद्वारे दूरस्थ सल्ल्यास मी संमती देतो/देते. दूरस्थ मूल्यांकनाच्या मर्यादा, सल्लागार डॉक्टरांसोबत डेटा सामायिकरण आणि प्रत्यक्ष उपचाराचा माझा हक्क मला समजला आहे.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'bn', 'টেলিমেডিসিন পরামর্শ সম্মতি',
     'অডিও/ভিডিওর মাধ্যমে দূরবর্তী পরামর্শে আমি সম্মত। দূরবর্তী মূল্যায়নের সীমাবদ্ধতা, পরামর্শদাতা চিকিৎসকের সঙ্গে তথ্য ভাগাভাগি এবং সরাসরি চিকিৎসার অধিকার আমি বুঝেছি।', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'gu', 'ટેલિમેડિસિન પરામર્શ સંમતિ',
     'ઓડિયો/વિડિયો દ્વારા દૂરસ્થ પરામર્શ માટે હું સંમત છું. દૂરસ્થ મૂલ્યાંકનની મર્યાદા, પરામર્શ ચિકિત્સક સાથે ડેટા શેરિંગ અને વ્યક્તિગત સારવારનો મારો અધિકાર હું સમજું છું.', FALSE),
    ('TELEMEDICINE-STD', 'Telemedicine consultation consent', 'telemedicine', 'pa', 'ਟੈਲੀਮੈਡੀਸਨ ਸਲਾਹ ਸਹਿਮਤੀ',
     'ਆਡੀਓ/ਵੀਡੀਓ ਰਾਹੀਂ ਦੂਰੋਂ ਸਲਾਹ ਲੈਣ ਲਈ ਮੈਂ ਸਹਿਮਤ ਹਾਂ। ਦੂਰੋਂ ਮੁਲਾਂਕਣ ਦੀਆਂ ਸੀਮਾਵਾਂ, ਸਲਾਹ ਦੇਣ ਵਾਲੇ ਡਾਕਟਰ ਨਾਲ ਡਾਟਾ ਸਾਂਝਾ ਕਰਨਾ ਅਤੇ ਬਿਨਾਂ ਸਮੇਂ ਮਿਲਣ ਦਾ ਮੇਰਾ ਹੱਕ ਮੈਂ ਸਮਝਦਾ/ਸਮਝਦੀ ਹਾਂ।', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'ta', 'AI உதவி மருத்துவ ஆதரவு ஒப்புதல்',
     'ட்ரையாஜ், இமேஜிங் மதிப்பாய்வு அல்லது ஆபத்து எச்சரிக்கைகளில் AI கருவிகள் மருத்துவக் குழுவுக்கு உதவலாம் என்பதை நான் புரிந்துகொள்கிறேன். AI வெளியீடு ஆலோசனைக்கு மட்டுமே; தகுதியான மருத்துவரே என் சிகிச்சைக்குப் பொறுப்பு மற்றும் AI மதிப்பாய்வை நான் மறுக்கலாம்.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'te', 'AI క్లినికల్ నిర్ణయ మద్దతు సమ్మతి',
     'ట్రయాజ్, ఇమేజింగ్ సమీక్ష లేదా ప్రమాద హెచ్చరికల్లో AI సాధనాలు వైద్య బృందానికి సహాయపడవచ్చని నేను అర్థం చేసుకున్నాను. AI ఫలితం సలహా మాత్రమే; అర్హత గల వైద్యుడే నా చికిత్సకు బాధ్యుడు మరియు AI సహాయ సమీక్షను నేను తిరస్కరించవచ్చు.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'kn', 'AI ಕ್ಲಿನಿಕಲ್ ನಿರ್ಧಾರ ಬೆಂಬಲ ಸಮ್ಮತಿ',
     'ಟ್ರಯಾಜ್, ಇಮೇಜಿಂಗ್ ಪರಿಶೀಲನೆ ಅಥವಾ ಅಪಾಯ ಎಚ್ಚರಿಕೆಗಳಲ್ಲಿ AI ಪರಿಕರಗಳು ವೈದ್ಯಕೀಯ ತಂಡಕ್ಕೆ ಸಹಾಯ ಮಾಡಬಹುದು ಎಂದು ನಾನು ಅರ್ಥಮಾಡಿಕೊಂಡಿದ್ದೇನೆ. AI ಫಲಿತಾಂಶ ಸಲಹೆ ಮಾತ್ರ; ಅರ್ಹ ವೈದ್ಯರೇ ನನ್ನ ಆರೈಕೆಗೆ ಜವಾಬ್ದಾರರು ಮತ್ತು AI ಸಹಾಯ ಪರಿಶೀಲನೆಯನ್ನು ನಾನು ನಿರಾಕರಿಸಬಹುದು.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'ml', 'AI ക്ലിനിക്കൽ തീരുമാന പിന്തുണ സമ്മതം',
     'ട്രിയാജ്, ഇമേജിംഗ് അവലോകനം അല്ലെങ്കിൽ അപകട മുന്നറിയിപ്പുകളിൽ AI ഉപകരണങ്ങൾ ക്ലിനിക്കൽ സംഘത്തെ സഹായിക്കാമെന്ന് ഞാൻ മനസ്സിലാക്കുന്നു. AI ഔട്ട്പുട്ട് ഉപദേശം മാത്രമാണ്; യോഗ്യനായ ക്ലിനിഷ്യനാണ് എന്റെ പരിചരണത്തിന് ഉത്തരവാദി, AI സഹായ അവലോകനം ഞാൻ നിരസിക്കാം.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'mr', 'AI क्लिनिकल निर्णय समर्थन संमती',
     'ट्रायाज, इमेजिंग पुनरावलोकन किंवा जोखीम सूचनांमध्ये AI साधने वैद्यकीय पथकाला मदत करू शकतात हे मला समजले आहे. AI निष्कर्ष केवळ सल्ला आहे; पात्र डॉक्टरच माझ्या उपचारासाठी जबाबदार आहे आणि मी AI-सहाय्यित पुनरावलोकन नाकारू शकतो/शकते.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'bn', 'AI ক্লিনিক্যাল সিদ্ধান্ত সহায়তা সম্মতি',
     'ট্রায়াজ, ইমেজিং পর্যালোচনা বা ঝুঁকি সতর্কতায় AI সরঞ্জাম চিকিৎসক দলকে সাহায্য করতে পারে আমি বুঝেছি। AI ফলাফল শুধুমাত্র পরামর্শ; যোগ্য চিকিৎসকই আমার পরিচর্যার দায়িত্বে এবং আমি AI-সহায়িত পর্যালোচনা প্রত্যাখ্যান করতে পারি।', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'gu', 'AI ક્લિનિકલ નિર્ણય આધાર સંમતિ',
     'ટ્રાયેજ, ઇમેજિંગ સમીક્ષા અથવા જોખમ ચેતવણીઓમાં AI સાધનો તબીબી ટીમને મદદ કરી શકે તે હું સમજું છું. AI પરિણામ ફક્ત સલાહ છે; લાયક તબીબ જ મારી સંભાળ માટે જવાબદાર છે અને હું AI-સહાયિત સમીક્ષા નકારી શકું છું.', FALSE),
    ('AI-CLINICAL', 'AI clinical decision support consent', 'ai', 'pa', 'AI ਕਲੀਨਿਕਲ ਫੈਸਲਾ ਸਹਾਇਤਾ ਸਹਿਮਤੀ',
     'ਟ੍ਰਾਇਏਜ, ਇਮੇਜਿੰਗ ਸਮੀਖਿਆ ਜਾਂ ਜੋਖਮ ਚੇਤਾਵਨੀਆਂ ਵਿੱਚ AI ਸਾਧਨ ਮੈਡੀਕਲ ਟੀਮ ਦੀ ਮਦਦ ਕਰ ਸਕਦੇ ਹਨ, ਇਹ ਮੈਂ ਸਮਝਦਾ/ਸਮਝਦੀ ਹਾਂ। AI ਨਤੀਜਾ ਸਿਰਫ ਸਲਾਹ ਹੈ; ਯੋਗ ਡਾਕਟਰ ਹੀ ਮੇਰੀ ਦੇਖਭਾਲ ਲਈ ਜ਼ਿੰਮੇਵਾਰ ਹੈ ਅਤੇ ਮੈਂ AI ਸਹਾਇਤਾ ਵਾਲੀ ਸਮੀਖਿਆ ਨੂੰ ਮਨਾ ਕਰ ਸਕਦਾ/ਸਕਦੀ ਹਾਂ।', FALSE)
) AS v(code, name, consent_type, language, title, body, requires_witness)
WHERE NOT EXISTS (
    SELECT 1 FROM consents.consent_template t
    WHERE t.hospital_id IS NULL AND t.code = v.code AND t.template_version = 1 AND t.language = v.language
);

-- Procedure-specific statutory consent formats
INSERT INTO consents.consent_template
    (hospital_id, code, name, consent_type, template_version, language, title, body, requires_witness, requires_signature, statutory_form_code)
SELECT NULL, v.code, v.name, v.consent_type, 1, v.language, v.title, v.body, v.requires_witness, TRUE, v.statutory_form_code
FROM (VALUES
    ('MTP-CONSENT', 'MTP consent (MTP Act)', 'procedure', 'en', 'Consent for medical termination of pregnancy (MTP Act, 1971)',
     'I, the pregnant woman, confirm that the need for termination of pregnancy has been explained to me by the registered medical practitioner, including the gestational age, method, risks and follow-up. I consent to the procedure under the Medical Termination of Pregnancy Act, 1971 and rules. I understand that my consent is voluntary and that confidentiality will be maintained.', TRUE, 'MTP_FORM_C'),
    ('MTP-CONSENT', 'MTP consent (MTP Act)', 'procedure', 'hi', 'गर्भावस्था समाप्ति सहमति (MTP अधिनियम, 1971)',
     'मैं, गर्भवती महिला, पुष्टि करती हूँ कि पंजीकृत चिकित्सक द्वारा गर्भावस्था समाप्ति की आवश्यकता, गर्भकाल, विधि, जोखिम और अनुवर्ती देखभाल मुझे समझाई गई है। मैं चिकित्सकीय गर्भावस्था समाप्ति अधिनियम, 1971 और नियमों के अंतर्गत प्रक्रिया की सहमति देती हूँ। मेरी सहमति स्वैच्छिक है और गोपनीयता बनाए रखी जाएगी।', TRUE, 'MTP_FORM_C'),
    ('STERILIZATION-CONSENT', 'Sterilisation consent', 'procedure', 'en', 'Informed consent for sterilisation',
     'I voluntarily consent to sterilisation after the permanent nature of the procedure, alternatives, risks and benefits were explained to me in a language I understand. I confirm that this consent is given without coercion or inducement and that I may withdraw it before the procedure.', TRUE, 'STERILIZATION_FORM_I'),
    ('STERILIZATION-CONSENT', 'Sterilisation consent', 'procedure', 'hi', 'नसबंदी सहमति',
     'मैं स्वेच्छा से नसबंदी की सहमति देता/देती हूँ। प्रक्रिया की स्थायी प्रकृति, विकल्प, जोखिम और लाभ मुझे समझने योग्य भाषा में बताए गए हैं। मैं पुष्टि करता/करती हूँ कि यह सहमति बिना किसी दबाव या प्रलोभन के दी गई है और प्रक्रिया से पहले मैं इसे वापस ले सकता/सकती हूँ।', TRUE, 'STERILIZATION_FORM_I'),
    ('HIV-TEST-CONSENT', 'HIV testing consent', 'procedure', 'en', 'Consent for HIV testing and disclosure (HIV and AIDS Act, 2017)',
     'I consent to HIV testing after pre-test counselling. I understand that my HIV status will be kept confidential, disclosed only as permitted under the HIV and AIDS (Prevention and Control) Act, 2017, and that I can access post-test counselling and treatment linkage.', TRUE, 'HIV_TEST_FORM_I'),
    ('HIV-TEST-CONSENT', 'HIV testing consent', 'procedure', 'hi', 'एचआईवी परीक्षण सहमति (एचआईवी और एड्स अधिनियम, 2017)',
     'पूर्व-परीक्षण परामर्श के बाद मैं एचआईवी परीक्षण की सहमति देता/देती हूँ। मैं समझता/समझती हूँ कि मेरी एचआईवी स्थिति गोपनीय रखी जाएगी, केवल एचआईवी और एड्स (रोकथाम और नियंत्रण) अधिनियम, 2017 के अनुसार ही प्रकट की जाएगी, और मुझे परीक्षण-पश्चात परामर्श तथा उपचार सेवा उपलब्ध होगी।', TRUE, 'HIV_TEST_FORM_I'),
    ('ORGAN-DONATION-CONSENT', 'Organ donation consent', 'procedure', 'en', 'Consent for organ / tissue donation (THOTA, 1994)',
     'I consent to the retrieval of the specified organ(s)/tissue for therapeutic purposes in accordance with the Transplantation of Human Organs and Tissues Act, 1994 and rules. The purpose, risks, authorisation process and the role of the transplant coordinator have been explained to me and my next of kin.', TRUE, 'THOTA_FORM_7'),
    ('ORGAN-DONATION-CONSENT', 'Organ donation consent', 'procedure', 'hi', 'अंग दान सहमति (THOTA, 1994)',
     'मैं मानव अंग और ऊतक प्रत्यारोपण अधिनियम, 1994 और नियमों के अनुसार चिकित्सीय उद्देश्य के लिए निर्दिष्ट अंग/ऊतक प्राप्त करने की सहमति देता/देती हूँ। उद्देश्य, जोखिम, प्राधिकरण प्रक्रिया और प्रत्यारोपण समन्वयक की भूमिका मुझे तथा मेरे निकट संबंधी को समझाई गई है।', TRUE, 'THOTA_FORM_7')
) AS v(code, name, consent_type, language, title, body, requires_witness, statutory_form_code)
WHERE NOT EXISTS (
    SELECT 1 FROM consents.consent_template t
    WHERE t.hospital_id IS NULL AND t.code = v.code AND t.template_version = 1 AND t.language = v.language
);

-- NABH live indicator computation, evidence register and mock inspection closure loop
ALTER TABLE qms.mock_audit
    ADD COLUMN IF NOT EXISTS inspector VARCHAR(160),
    ADD COLUMN IF NOT EXISTS closure_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closure_notes TEXT;

ALTER TABLE qms.mock_audit_item
    ADD COLUMN IF NOT EXISTS capa_id UUID,
    ADD COLUMN IF NOT EXISTS closure_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS verified_by UUID,
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS qms.nabh_indicator_value (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    indicator_code  VARCHAR(60) NOT NULL,
    indicator_name  VARCHAR(255) NOT NULL,
    period          VARCHAR(20) NOT NULL,
    target          NUMERIC(12,2) NOT NULL DEFAULT 0,
    actual          NUMERIC(12,2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ON_TRACK',
    basis           VARCHAR(600),
    source_data     TEXT,
    computed_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_nabh_indicator_value_hospital ON qms.nabh_indicator_value (hospital_id, indicator_code, computed_at DESC);

CREATE TABLE IF NOT EXISTS qms.nabh_evidence (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID NOT NULL,
    indicator_code  VARCHAR(60),
    source_type     VARCHAR(40) NOT NULL,
    source_id       UUID,
    title           VARCHAR(255) NOT NULL,
    detail          TEXT,
    period          VARCHAR(30),
    file_ref        VARCHAR(400),
    status          VARCHAR(20) NOT NULL DEFAULT 'VALID',
    captured_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_nabh_evidence_hospital ON qms.nabh_evidence (hospital_id, indicator_code, captured_at DESC);

-- Permissions + role grants
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'consent', 'manage', 'print', 'Generate printable signed consent copies')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'consent:manage:print'),
        ('HOSPITAL_ADMIN', 'consent:manage:print'),
        ('DOCTOR', 'consent:manage:print'),
        ('NURSE', 'consent:manage:print'),
        ('RECEPTIONIST', 'consent:manage:print'),
        ('QMS_OFFICER', 'consent:manage:print'),
        ('GROUP_ADMIN', 'consent:manage:print'),
        ('READ_ONLY_VIEWER', 'consent:manage:print')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
