package com.squamed.core.ai.service

/**
 * Indian-language prompt templates and local-language fallback headings for workflow outputs.
 * The LLM path uses the same language instruction; the echo/local path uses the label table so
 * discharge summaries and triage notes are still readable when no external provider is configured.
 */
object IndianLanguages {
  val SUPPORTED: List<String> = listOf("en", "hi", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa", "or", "as", "ur")

  private val NAMES: Map<String, String> =
    mapOf(
      "en" to "English",
      "hi" to "Hindi",
      "ta" to "Tamil",
      "te" to "Telugu",
      "bn" to "Bengali",
      "mr" to "Marathi",
      "gu" to "Gujarati",
      "kn" to "Kannada",
      "ml" to "Malayalam",
      "pa" to "Punjabi",
      "or" to "Odia",
      "as" to "Assamese",
      "ur" to "Urdu",
    )

  private val LABELS: Map<String, Map<String, String>> =
    mapOf(
      "en" to
        mapOf(
          "title" to "DISCHARGE SUMMARY",
          "patient" to "Patient",
          "admission" to "Admission",
          "diagnosis" to "Diagnosis",
          "course" to "Course in hospital",
          "medications" to "Medications at discharge",
          "followUp" to "Follow-up",
          "instructions" to "Instructions",
          "disclaimer" to "AI-generated draft. Clinician review and signature are mandatory before issue.",
          "reviewPending" to "Pending clinician review",
        ),
      "hi" to
        mapOf(
          "title" to "डिस्चार्ज सारांश",
          "patient" to "रोगी",
          "admission" to "भर्ती",
          "diagnosis" to "निदान",
          "course" to "अस्पताल में उपचार का क्रम",
          "medications" to "डिस्चार्ज पर दवाइयाँ",
          "followUp" to "फॉलो-अप",
          "instructions" to "निर्देश",
          "disclaimer" to "AI द्वारा तैयार मसौदा। जारी करने से पहले चिकित्सक की समीक्षा और हस्ताक्षर आवश्यक हैं।",
          "reviewPending" to "चिकित्सक समीक्षा लंबित",
        ),
      "ta" to
        mapOf(
          "title" to "வெளியேற்ற சுருக்கம்",
          "patient" to "நோயாளி",
          "admission" to "சேர்க்கை",
          "diagnosis" to "நோய் கண்டறிதல்",
          "course" to "மருத்துவமனையில் சிகிச்சை வரலாறு",
          "medications" to "வெளியேற்ற மருந்துகள்",
          "followUp" to "தொடர்சிகிச்சை",
          "instructions" to "அறிவுரைகள்",
          "disclaimer" to "AI உருவாக்கிய வரைவு. வழங்குவதற்கு முன் மருத்துவர் மதிப்பாய்வு மற்றும் கையொப்பம் கட்டாயம்.",
          "reviewPending" to "மருத்துவர் மதிப்பாய்வு நிலுவையில்",
        ),
      "te" to
        mapOf(
          "title" to "డిశ్చార్జ్ సారాంశం",
          "patient" to "రోగి",
          "admission" to "అడ్మిషన్",
          "diagnosis" to "నిర్ధారణ",
          "course" to "ఆసుపత్రిలో చికిత్స కోర్సు",
          "medications" to "డిశ్చార్జ్ మందులు",
          "followUp" to "ఫాలో-అప్",
          "instructions" to "సూచనలు",
          "disclaimer" to "AI రూపొందించిన డ్రాఫ్ట్. జారీ చేయడానికి ముందు వైద్యుని సమీక్ష మరియు సంతకం తప్పనిసరి.",
          "reviewPending" to "వైద్యుని సమీక్ష పెండింగ్‌లో ఉంది",
        ),
      "bn" to
        mapOf(
          "title" to "ডিসচার্জ সারসংক্ষেপ",
          "patient" to "রোগী",
          "admission" to "ভর্তি",
          "diagnosis" to "রোগ নির্ণয়",
          "course" to "হাসপাতালে চিকিৎসার ধারা",
          "medications" to "ডিসচার্জের ওষুধ",
          "followUp" to "ফলো-আপ",
          "instructions" to "নির্দেশনা",
          "disclaimer" to "AI-প্রস্তুত খসড়া। প্রকাশের আগে চিকিৎসকের পর্যালোচনা ও স্বাক্ষর বাধ্যতামূলক।",
          "reviewPending" to "চিকিৎসকের পর্যালোচনা অপেক্ষমাণ",
        ),
      "mr" to
        mapOf(
          "title" to "डिस्चार्ज सारांश",
          "patient" to "रुग्ण",
          "admission" to "दाखल",
          "diagnosis" to "निदान",
          "course" to "रुग्णालयातील उपचारक्रम",
          "medications" to "डिस्चार्जच्या वेळी औषधे",
          "followUp" to "फॉलो-अप",
          "instructions" to "सूचना",
          "disclaimer" to "AI-तयार मसुदा. जारी करण्यापूर्वी वैद्यकीय पुनरावलोकन आणि स्वाक्षरी आवश्यक.",
          "reviewPending" to "वैद्यकीय पुनरावलोकन प्रलंबित",
        ),
      "gu" to
        mapOf(
          "title" to "ડિસ્ચાર્જ સારાંશ",
          "patient" to "દર્દી",
          "admission" to "દાખલ",
          "diagnosis" to "નિદાન",
          "course" to "હોસ્પિટલમાં સારવારનો ક્રમ",
          "medications" to "ડિસ્ચાર્જ સમયે દવાઓ",
          "followUp" to "ફોલો-અપ",
          "instructions" to "સૂચનાઓ",
          "disclaimer" to "AI-તૈયાર મુસદ્દો. જારી કરતા પહેલા તબીબી સમીક્ષા અને સહી ફરજિયાત છે.",
          "reviewPending" to "તબીબી સમીક્ષા બાકી",
        ),
      "kn" to
        mapOf(
          "title" to "ಡಿಸ್ಚಾರ್ಜ್ ಸಾರಾಂಶ",
          "patient" to "ರೋಗಿ",
          "admission" to "ದಾಖಲಾತಿ",
          "diagnosis" to "ರೋಗನಿರ್ಣಯ",
          "course" to "ಆಸ್ಪತ್ರೆಯಲ್ಲಿ ಚಿಕಿತ್ಸೆಯ ಕ್ರಮ",
          "medications" to "ಡಿಸ್ಚಾರ್ಜ್ ಔಷಧಗಳು",
          "followUp" to "ಫಾಲೋ-ಅಪ್",
          "instructions" to "ಸೂಚನೆಗಳು",
          "disclaimer" to "AI ತಯಾರಿಸಿದ ಕರಡು. ಬಿಡುಗಡೆ ಮಾಡುವ ಮೊದಲು ವೈದ್ಯರ ಪರಿಶೀಲನೆ ಮತ್ತು ಸಹಿ ಕಡ್ಡಾಯ.",
          "reviewPending" to "ವೈದ್ಯರ ಪರಿಶೀಲನೆ ಬಾಕಿ ಇದೆ",
        ),
      "ml" to
        mapOf(
          "title" to "ഡിസ്ചാർജ് സംഗ്രഹം",
          "patient" to "രോഗി",
          "admission" to "പ്രവേശനം",
          "diagnosis" to "രോഗനിർണയം",
          "course" to "ആശുപത്രിയിലെ ചികിത്സാ ഗതി",
          "medications" to "ഡിസ്ചാർജ് മരുന്നുകൾ",
          "followUp" to "ഫോളോ-അപ്പ്",
          "instructions" to "നിർദ്ദേശങ്ങൾ",
          "disclaimer" to "AI തയ്യാറാക്കിയ കരട്. പുറത്തിറക്കുന്നതിന് മുമ്പ് ഡോക്ടറുടെ പരിശോധനയും ഒപ്പും നിർബന്ധമാണ്.",
          "reviewPending" to "ഡോക്ടറുടെ പരിശോധന ബാക്കിയുണ്ട്",
        ),
      "pa" to
        mapOf(
          "title" to "ਡਿਸਚਾਰਜ ਸਾਰ",
          "patient" to "ਮਰੀਜ਼",
          "admission" to "ਦਾਖਲਾ",
          "diagnosis" to "ਨਿਦਾਨ",
          "course" to "ਹਸਪਤਾਲ ਵਿੱਚ ਇਲਾਜ ਦਾ ਕ੍ਰਮ",
          "medications" to "ਡਿਸਚਾਰਜ ਸਮੇਂ ਦਵਾਈਆਂ",
          "followUp" to "ਫਾਲੋ-ਅੱਪ",
          "instructions" to "ਹਦਾਇਤਾਂ",
          "disclaimer" to "AI ਵੱਲੋਂ ਤਿਆਰ ਡਰਾਫਟ। ਜਾਰੀ ਕਰਨ ਤੋਂ ਪਹਿਲਾਂ ਡਾਕਟਰ ਦੀ ਸਮੀਖਿਆ ਅਤੇ ਦਸਤਖਤ ਲਾਜ਼ਮੀ ਹਨ।",
          "reviewPending" to "ਡਾਕਟਰ ਸਮੀਖਿਆ ਬਾਕੀ",
        ),
      "or" to
        mapOf(
          "title" to "ଡିସଚାର୍ଜ ସାରାଂଶ",
          "patient" to "ରୋଗୀ",
          "admission" to "ଭର୍ତ୍ତି",
          "diagnosis" to "ନିର୍ଣ୍ଣୟ",
          "course" to "ହସ୍ପିଟାଲରେ ଚିକିତ୍ସା ଧାରା",
          "medications" to "ଡିସଚାର୍ଜ ସମୟରେ ଔଷଧ",
          "followUp" to "ଫଲୋ-ଅପ୍",
          "instructions" to "ନିର୍ଦ୍ଦେଶ",
          "disclaimer" to "AI ଦ୍ୱାରା ପ୍ରସ୍ତୁତ ଡ୍ରାଫ୍ଟ। ପ୍ରକାଶ ପୂର୍ବରୁ ଡାକ୍ତରୀ ସମୀକ୍ଷା ଓ ଦସ୍ତଖତ ଆବଶ୍ୟକ।",
          "reviewPending" to "ଡାକ୍ତରୀ ସମୀକ୍ଷା ବାକି ଅଛି",
        ),
      "as" to
        mapOf(
          "title" to "ডিচাৰ্জ সাৰাংশ",
          "patient" to "ৰোগী",
          "admission" to "ভৰ্তি",
          "diagnosis" to "ৰোগ নিৰ্ণয়",
          "course" to "চিকিৎসালয়ত চিকিৎসাৰ ধাৰা",
          "medications" to "ডিচাৰ্জৰ ঔষধ",
          "followUp" to "ফলো-আপ",
          "instructions" to "নিৰ্দেশনা",
          "disclaimer" to "AI-য়ে প্ৰস্তুত কৰা খচৰা। প্ৰকাশৰ আগতে চিকিৎসকৰ পৰ্যালোচনা আৰু স্বাক্ষৰ বাধ্যতামূলক।",
          "reviewPending" to "চিকিৎসকৰ পৰ্যালোচনা বাকী",
        ),
      "ur" to
        mapOf(
          "title" to "ڈسچارج خلاصہ",
          "patient" to "مریض",
          "admission" to "داخلہ",
          "diagnosis" to "تشخیص",
          "course" to "ہسپتال میں علاج کا تسلسل",
          "medications" to "ڈسچارج پر ادویات",
          "followUp" to "فالو اپ",
          "instructions" to "ہدایات",
          "disclaimer" to "AI کا تیار کردہ مسودہ۔ جاری کرنے سے پہلے ڈاکٹر کا جائزہ اور دستخط لازمی ہیں۔",
          "reviewPending" to "ڈاکٹر کا جائزہ باقی ہے",
        ),
    )

  fun normalize(locale: String?): String {
    val code =
      locale
        ?.trim()
        ?.lowercase()
        ?.substringBefore('-')
        ?.substringBefore('_')
        .orEmpty()
    return if (code in SUPPORTED) code else "en"
  }

  fun name(locale: String?): String = NAMES[normalize(locale)] ?: "English"

  fun label(
    locale: String?,
    key: String,
  ): String {
    val code = normalize(locale)
    return LABELS[code]?.get(key) ?: LABELS.getValue("en").getValue(key)
  }

  fun labels(locale: String?): Map<String, String> = LABELS[normalize(locale)] ?: LABELS.getValue("en")
}

object IndianPromptTemplates {
  const val ED_TRIAGE_PROMPT_VERSION = "in-ed-triage-v1"
  const val DISCHARGE_SUMMARY_PROMPT_VERSION = "in-discharge-v1"
  const val CLAIM_SCRUB_PROMPT_VERSION = "in-claim-scrub-v1"
  const val PRIOR_AUTH_PROMPT_VERSION = "in-prior-auth-v1"
  const val FORECAST_PROMPT_VERSION = "in-forecast-v1"

  fun systemPrompt(locale: String?): String {
    val code = IndianLanguages.normalize(locale)
    return "You are a clinical decision-support assistant for an Indian hospital. " +
      "Answer in ${IndianLanguages.name(code)} (locale=$code). " +
      "Use Indian clinical terminology, drug names and INR amounts where relevant. " +
      "Do not invent findings, doses, codes or policy rules; state uncertainty explicitly. " +
      "Never echo direct identifiers (Aadhaar, ABHA, phone, email, MRN) in the output. " +
      "Your output is a draft for clinician review and must not be presented as a final diagnosis or order. " +
      "When structured JSON is requested, return only valid JSON."
  }

  fun dischargeSummaryUserPrompt(
    locale: String?,
    contextJson: String,
  ): String {
    val labels = IndianLanguages.labels(locale)
    return "Generate a hospital discharge summary in ${IndianLanguages.name(locale)} using these sections: " +
      "${labels["title"]}, ${labels["patient"]}, ${labels["admission"]}, ${labels["diagnosis"]}, " +
      "${labels["course"]}, ${labels["medications"]}, ${labels["followUp"]}, ${labels["instructions"]}. " +
      "Include the disclaimer: ${labels["disclaimer"]}. Use only the supplied clinical context:\n$contextJson"
  }

  fun edTriageUserPrompt(
    locale: String?,
    contextJson: String,
  ): String =
    "Review the emergency registration context and give a concise ED triage and deterioration suggestion in " +
      "${IndianLanguages.name(locale)}. Include suggested ESI level (1-5), deterioration risk, contributing factors and immediate actions. " +
      "The deterministic rules already computed are in the context; explain them without inventing new vitals:\n$contextJson"

  fun claimScrubUserPrompt(contextJson: String): String =
    "Review this Indian hospital insurance claim context. Identify denial-prevention gaps (ICD codes, pre-authorisation, " +
      "policy validity, documents, line totals, duplicate lines, payer denial history) and return JSON with findings and prevention actions:\n$contextJson"

  fun priorAuthUserPrompt(contextJson: String): String =
    "Check this Indian hospital pre-authorisation request for document completeness and payer readiness. " +
      "Return JSON with missing documents, warnings, readiness score and suggested actions:\n$contextJson"
}
