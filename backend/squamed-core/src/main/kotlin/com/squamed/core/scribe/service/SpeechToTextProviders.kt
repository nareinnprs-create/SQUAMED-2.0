package com.squamed.core.scribe.service

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.stereotype.Service
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

interface SpeechToTextProvider {
  fun providerId(): String

  fun supportedLanguages(): List<String> = listOf("en", "hi", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa", "or", "as", "ur")

  fun transcribe(
    audioBytes: ByteArray,
    contentType: String?,
    language: String? = null,
  ): String
}

/**
 * Sandbox / echo STT provider: no external call, deterministic transcript for local demos and tests.
 * Selected when squamed.ai.stt.provider is unset, "echo" or "sandbox".
 */
@Service
@ConditionalOnExpression("'\${squamed.ai.stt.provider:echo}'.matches('echo|sandbox')")
class EchoSpeechToTextProvider(
  @Value("\${squamed.ai.stt.provider:echo}") private val provider: String = "echo",
) : SpeechToTextProvider {
  private val logger = KotlinLogging.logger {}

  override fun providerId(): String = provider.trim().lowercase().ifBlank { "echo" }

  override fun transcribe(
    audioBytes: ByteArray,
    contentType: String?,
    language: String?,
  ): String {
    if (audioBytes.isEmpty()) {
      throw IllegalArgumentException("SCRIBE_AUDIO_EMPTY")
    }
    val seconds = (audioBytes.size / 16000).coerceAtLeast(1)
    val locale =
      language
        ?.trim()
        ?.lowercase()
        ?.substringBefore('-')
        ?.substringBefore('_')
        ?.ifBlank { "en" } ?: "en"
    logger.info { "${providerId()} STT simulated request: ${audioBytes.size} bytes (${seconds}s) locale=$locale" }
    val patientLine =
      when (locale) {
        "hi" -> "मरीज: मुझे पिछले कुछ दिनों से बुखार और खांसी है।"
        "ta" -> "நோயாளி: எனக்கு கடந்த சில நாட்களாக காய்ச்சலும் இருமலும் உள்ளது."
        "te" -> "రోగి: నాకు గత కొన్ని రోజులుగా జ్వరం మరియు దగ్గు ఉంది."
        "bn" -> "রোগী: আমার কয়েকদিন ধরে জ্বর ও কাশি আছে।"
        "mr" -> "रुग्ण: मला गेल्या काही दिवसांपासून ताप आणि खोकला आहे."
        "gu" -> "દર્દી: મને છેલ્લા કેટલાક દિવસથી તાવ અને ખાંસી છે."
        "kn" -> "ರೋಗಿ: ನನಗೆ ಕೆಲವು ದಿನಗಳಿಂದ ಜ್ವರ ಮತ್ತು ಕೆಮ್ಮು ಇದೆ."
        "ml" -> "രോഗി: എനിക്ക് കുറച്ച് ദിവസമായി പനിയും ചുമയും ഉണ്ട്."
        "pa" -> "ਮਰੀਜ਼: ਮੈਨੂੰ ਕੁਝ ਦਿਨਾਂ ਤੋਂ ਬੁਖਾਰ ਅਤੇ ਖੰਘ ਹੈ।"
        "or" -> "ରୋଗୀ: ମୋତେ କିଛି ଦିନ ହେଲା ଜ୍ୱର ଓ କାଶ ଅଛି।"
        "as" -> "ৰোগী: মোৰ কেইদিনমানৰ পৰা জ্বৰ আৰু কাহ আছে।"
        "ur" -> "مریض: مجھے کچھ دنوں سے بخار اور کھانسی ہے۔"
        else -> "Patient: I have been unwell for about $seconds seconds of this consultation."
      }
    val doctorLine =
      when (locale) {
        "hi" -> "डॉक्टर: शुरुआती जांच में स्थिति स्थिर है।"
        "ta" -> "மருத்துவர்: ஆரம்ப பரிசோதனையில் நிலை நிலையானது."
        "te" -> "వైద్యుడు: ప్రాథమిక పరీక్షలో పరిస్థితి స్థిరంగా ఉంది."
        "bn" -> "ডাক্তার: প্রাথমিক পরীক্ষায় অবস্থা স্থিতিশীল।"
        "mr" -> "डॉक्टर: प्राथमिक तपासणीत स्थिती स्थिर आहे."
        "gu" -> "ડૉક્ટર: પ્રાથમિક તપાસમાં સ્થિતિ સ્થિર છે."
        "kn" -> "ವೈದ್ಯರು: ಪ್ರಾಥಮಿಕ ಪರೀಕ್ಷೆಯಲ್ಲಿ ಸ್ಥಿತಿ ಸ್ಥಿರವಾಗಿದೆ."
        "ml" -> "ഡോക്ടർ: പ്രാഥമിക പരിശോധനയിൽ നില സ്ഥിരമാണ്."
        "pa" -> "ਡਾਕਟਰ: ਸ਼ੁਰੂਆਤੀ ਜਾਂਚ ਵਿੱਚ ਹਾਲਤ ਸਥਿਰ ਹੈ।"
        "or" -> "ଡାକ୍ତର: ପ୍ରାଥମିକ ପରୀକ୍ଷାରେ ଅବସ୍ଥା ସ୍ଥିର ଅଛି।"
        "as" -> "চিকিৎসক: প্ৰাথমিক পৰীক্ষাত অৱস্থা স্থিৰ আছে।"
        "ur" -> "ڈاکٹر: ابتدائی معائنے میں حالت مستحکم ہے۔"
        else -> "Doctor: Baseline vitals were taken and appear stable."
      }
    return "$patientLine $doctorLine"
  }
}

/**
 * Configurable HTTP STT provider (OpenAI Whisper-compatible transcription endpoint or hospital's
 * on-prem ASR gateway). Configure via squamed.ai.stt.* properties or SQUAMED_STT_* env keys.
 */
@Service
@ConditionalOnExpression("'\${squamed.ai.stt.provider:echo}'.matches('openai|whisper|http|azure')")
class OpenAiWhisperProvider(
  @Value("\${squamed.ai.openai.api-key:}") private val apiKey: String,
  @Value("\${squamed.ai.openai.base-url:https://api.openai.com/v1}") private val baseUrl: String,
  @Value("\${squamed.ai.openai.whisper-model:whisper-1}") private val whisperModel: String,
  @Value("\${squamed.ai.stt.provider:openai}") private val provider: String = "openai",
) : SpeechToTextProvider {
  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  override fun providerId(): String = if (provider.trim().lowercase() in setOf("http", "azure")) "http-stt" else "openai-whisper"

  override fun transcribe(
    audioBytes: ByteArray,
    contentType: String?,
    language: String?,
  ): String {
    val key =
      apiKey.ifBlank { System.getenv("SQUAMED_STT_API_KEY") ?: System.getenv("SQUAMED_AI_API_KEY") ?: "" }
    if (key.isBlank()) {
      throw IllegalStateException("AI_STT_PROVIDER_MISCONFIGURED: STT API key not configured")
    }
    val targetBase = (System.getenv("SQUAMED_STT_BASE_URL")?.takeIf { it.isNotBlank() } ?: baseUrl).trim().removeSuffix("/")
    val model = (System.getenv("SQUAMED_STT_MODEL")?.takeIf { it.isNotBlank() } ?: whisperModel).trim()
    val boundary = "----SQUAMED-BOUNDARY-${System.currentTimeMillis()}"
    val extension =
      when (contentType?.lowercase()) {
        "audio/wav", "audio/x-wav" -> "wav"
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/m4a" -> "m4a"
        else -> "webm"
      }
    val body = buildByteArrayRequestBody(audioBytes, boundary, extension, model, language)
    val request =
      HttpRequest
        .newBuilder(URI.create("$targetBase/audio/transcriptions"))
        .header("Authorization", "Bearer $key")
        .header("Content-Type", "multipart/form-data; boundary=$boundary")
        .POST(HttpRequest.BodyPublishers.ofByteArray(body))
        .timeout(Duration.ofSeconds(60))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) {
      throw IllegalStateException("AI_STT_TRANSCRIPTION_FAILED status=${response.statusCode()}")
    }
    return response.body()
  }

  private fun buildByteArrayRequestBody(
    audioBytes: ByteArray,
    boundary: String,
    extension: String,
    model: String,
    language: String?,
  ): ByteArray {
    val preamble =
      (
        "--$boundary\r\n" +
          "Content-Disposition: form-data; name=\"file\"; filename=\"recording.$extension\"\r\n" +
          "Content-Type: application/octet-stream\r\n\r\n"
      ).toByteArray()
    val afterFile = "\r\n".toByteArray()
    val modelPart =
      (
        "--$boundary\r\n" +
          "Content-Disposition: form-data; name=\"model\"\r\n\r\n" +
          "$model\r\n"
      ).toByteArray()
    val formatPart =
      (
        "--$boundary\r\n" +
          "Content-Disposition: form-data; name=\"response_format\"\r\n\r\n" +
          "text\r\n"
      ).toByteArray()
    val languagePart =
      language?.trim()?.takeIf { it.isNotBlank() }?.let { locale ->
        (
          "--$boundary\r\n" +
            "Content-Disposition: form-data; name=\"language\"\r\n\r\n" +
            "${locale.substringBefore('-').substringBefore('_').lowercase()}\r\n"
        ).toByteArray()
      } ?: ByteArray(0)
    val trailer = "--$boundary--\r\n".toByteArray()
    return preamble + audioBytes + afterFile + modelPart + formatPart + languagePart + trailer
  }
}
