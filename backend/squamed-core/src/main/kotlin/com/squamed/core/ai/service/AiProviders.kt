package com.squamed.core.ai.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ai.domain.ModelConfig
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID

data class AiChatMessage(
  val role: String,
  val content: String,
)

data class AiCompletion(
  val text: String,
  val promptTokens: Int,
  val completionTokens: Int,
)

fun estimateTokens(text: String): Int =
  kotlin.math
    .ceil(text.length / 4.0)
    .toInt()
    .coerceAtLeast(1)

interface AiProvider {
  fun id(): String

  fun name(): String

  fun supports(providerCode: String): Boolean

  fun complete(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    intent: AiIntent,
    userMessage: String,
    hospitalId: UUID?,
  ): AiCompletion

  /** Structured (JSON) completion: providers that support response_format enforce it; others fall back. */
  fun completeStructured(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    intent: AiIntent,
    userMessage: String,
    hospitalId: UUID?,
  ): AiCompletion = complete(model, systemPrompt, messages, intent, userMessage, hospitalId)
}

@Component
class EchoAiProvider(
  private val intentService: AiIntentService,
) : AiProvider {
  override fun id() = "echo"

  override fun name() = "SQUAMED Local Assistant (offline rule-based)"

  override fun supports(providerCode: String) = providerCode.equals("ECHO", ignoreCase = true)

  override fun complete(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    intent: AiIntent,
    userMessage: String,
    hospitalId: UUID?,
  ): AiCompletion {
    val text = intentService.render(intent, userMessage, hospitalId)
    return AiCompletion(
      text = text,
      promptTokens = estimateTokens((systemPrompt ?: "") + messages.joinToString(" ") { it.content }),
      completionTokens = estimateTokens(text),
    )
  }
}

/**
 * Configurable HTTP provider for OpenAI-compatible chat endpoints (OpenAI, Azure gateway, Ollama,
 * vLLM, on-prem LLM). ModelConfig fields win; env keys are the deployment fallback:
 * SQUAMED_AI_PROVIDER, SQUAMED_AI_BASE_URL, SQUAMED_AI_API_KEY, SQUAMED_AI_MODEL.
 */
@Component
class OpenAiCompatibleProvider(
  private val objectMapper: ObjectMapper,
) : AiProvider {
  private val providerCode: String = (System.getenv("SQUAMED_AI_PROVIDER") ?: "OPENAI").trim().uppercase()

  override fun id() = if (providerCode == "ECHO") "openai" else providerCode.lowercase()

  override fun name() = "OpenAI-compatible Chat Completions (${id()})"

  override fun supports(providerCode: String): Boolean =
    providerCode.trim().uppercase() in setOf("OPENAI", "LOCAL", "HTTP", "CUSTOM", "OLLAMA", "VLLM", "AZURE_OPENAI")

  override fun complete(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    intent: AiIntent,
    userMessage: String,
    hospitalId: UUID?,
  ): AiCompletion = completeInternal(model, systemPrompt, messages, structured = false)

  override fun completeStructured(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    intent: AiIntent,
    userMessage: String,
    hospitalId: UUID?,
  ): AiCompletion = completeInternal(model, systemPrompt, messages, structured = true)

  private fun completeInternal(
    model: ModelConfig,
    systemPrompt: String?,
    messages: List<AiChatMessage>,
    structured: Boolean,
  ): AiCompletion {
    val baseUrl =
      model.baseUrl?.trim()?.removeSuffix("/")
        ?: System.getenv("SQUAMED_AI_BASE_URL")?.trim()?.removeSuffix("/")
        ?: "https://api.openai.com/v1"
    val provider = model.provider.trim().uppercase()
    val apiKey =
      model.apiKey?.takeIf { it.isNotBlank() }
        ?: System.getenv("SQUAMED_AI_API_KEY")?.takeIf { it.isNotBlank() }
        ?: System.getenv("SQUAMED_OPENAI_API_KEY")?.takeIf { it.isNotBlank() }
        ?: if (provider in setOf("LOCAL", "OLLAMA", "VLLM") && (baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1"))) {
          "local"
        } else {
          null
            ?: throw IllegalArgumentException("AI_API_KEY_NOT_CONFIGURED")
        }
    val modelName =
      model.modelName?.takeIf { it.isNotBlank() }
        ?: System.getenv("SQUAMED_AI_MODEL")?.takeIf { it.isNotBlank() }
        ?: model.name
    val url = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/chat/completions"
    val body =
      objectMapper.createObjectNode().apply {
        put("model", modelName)
        put("temperature", model.temperature)
        put("max_tokens", model.maxTokens)
        if (structured) {
          putObject("response_format").put("type", "json_object")
        }
        val arr = putArray("messages")
        if (!systemPrompt.isNullOrBlank()) {
          arr.addObject().put("role", "system").put("content", systemPrompt)
        }
        messages.takeLast(12).forEach { m ->
          arr.addObject().put("role", m.role).put("content", m.content)
        }
      }
    val timeoutSeconds = (System.getenv("SQUAMED_AI_TIMEOUT_SECONDS") ?: "60").toLongOrNull()?.coerceIn(5, 180) ?: 60
    val request =
      HttpRequest
        .newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(timeoutSeconds))
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
        .build()
    val response =
      HttpClient
        .newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()
        .send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) {
      throw IllegalStateException("AI_PROVIDER_ERROR status=${response.statusCode()} body=${response.body().take(500)}")
    }
    val root: JsonNode = objectMapper.readTree(response.body())
    val text =
      root
        .path("choices")
        .firstOrNull()
        ?.path("message")
        ?.path("content")
        ?.asText()
        ?: root
          .path("choices")
          .firstOrNull()
          ?.path("text")
          ?.asText()
        ?: throw IllegalStateException("AI_PROVIDER_EMPTY_RESPONSE")
    // 05.01: real usage when the endpoint reports it, else a character-based estimate.
    val usage = root.path("usage")
    val promptTokens = usage.path("prompt_tokens").asInt(0)
    val completionTokens = usage.path("completion_tokens").asInt(0)
    return AiCompletion(
      text = text,
      promptTokens = if (promptTokens > 0) promptTokens else estimateTokens((systemPrompt ?: "") + messages.joinToString(" ") { it.content }),
      completionTokens = if (completionTokens > 0) completionTokens else estimateTokens(text),
    )
  }
}

@Component
class AiModelRouter(
  private val providers: List<AiProvider>,
) {
  fun providerFor(providerCode: String): AiProvider =
    providers.firstOrNull { it.supports(providerCode) }
      ?: throw IllegalArgumentException("UNSUPPORTED_AI_PROVIDER: $providerCode")

  fun providerById(id: String): AiProvider = providers.firstOrNull { it.id() == id } ?: providers.first()

  fun activeProviderId(): String =
    (System.getenv("SQUAMED_AI_PROVIDER") ?: "ECHO").trim().uppercase().let { code ->
      providers.firstOrNull { it.supports(code) }?.id() ?: "echo"
    }
}
